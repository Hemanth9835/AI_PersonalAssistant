package com.praxis.orbit.benchmark

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import com.praxis.orbit.intelligence.OutputParseResult
import com.praxis.orbit.intelligence.OutputParser
import com.praxis.orbit.intelligence.PromptBuilder
import com.praxis.orbit.modelmanager.ModelManifest
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToLong

sealed interface BenchmarkRunState {
    data object Idle : BenchmarkRunState
    data class Running(
        val modelId: String,
        val completedPrompts: Int,
        val totalPrompts: Int,
        val currentPssMb: Double
    ) : BenchmarkRunState

    data class Completed(
        val summary: BenchmarkSummary,
        val resultsFilePath: String,
        val summaryFilePath: String
    ) : BenchmarkRunState

    data class Failed(val reason: String) : BenchmarkRunState
}

data class BenchmarkSummary(
    val modelId: String,
    val modelSizeMb: Double,
    val profileName: String,
    val threads: Int,
    val contextSize: Int,
    val gpuLayers: Int,
    val totalPrompts: Int,
    val validJsonCount: Int,
    val coldStartMs: Long,
    val baselinePssMb: Double,
    val peakPssMb: Double,
    val vmHwmMb: Double,
    val medianTtftMs: Long,
    val medianTokensPerSec: Double,
    val batteryLevelDeltaPct: Int,
    val batteryTempDeltaC: Double,
    val inferenceFailures: Int
)

/**
 * Executes the 55-prompt Orbit M3 benchmark directly on a physical Android phone
 * using CPU-only llama.cpp configured to mimic a 4 GB ₹5k-₹6k entry-level phone.
 */
class SlmBenchmarkRunner(private val context: Context) {

    suspend fun runBenchmark(
        manifest: ModelManifest,
        modelFile: File,
        useNoThinkTag: Boolean,
        profile: BudgetPhoneProfile = BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY,
        onProgress: (BenchmarkRunState.Running) -> Unit
    ): BenchmarkRunState = withContext(Dispatchers.Default) {
        if (!modelFile.exists()) {
            return@withContext BenchmarkRunState.Failed("Model file missing: ${modelFile.absolutePath}")
        }

        val prompts = loadDatasetPrompts()
        if (prompts.isEmpty()) {
            return@withContext BenchmarkRunState.Failed("Benchmark dataset asset is empty.")
        }

        val outputDir = File(context.filesDir, "benchmarks").apply { mkdirs() }
        val resultsFile = File(outputDir, "results_${manifest.modelId}.jsonl")
        val summaryFile = File(outputDir, "summary_${manifest.modelId}.json")

        val batteryBefore = readBatteryStats()
        val baselinePssMb = readCurrentPssMb()
        var peakPssMb = baselinePssMb

        val llamaConfig = LlamaConfig(
            contextSize = profile.contextSize,
            threads = profile.threads,
            gpuLayers = profile.gpuLayers,
            temperature = profile.temperature,
            topP = profile.topP,
            topK = profile.topK,
            seed = profile.seed
        )

        val loadStartNs = System.nanoTime()
        val loadedModel = try {
            Llama.loadModel(modelFile.absolutePath, llamaConfig)
        } catch (ex: Exception) {
            return@withContext BenchmarkRunState.Failed("Model load failed: ${ex.message}")
        }
        val coldStartMs = ((System.nanoTime() - loadStartNs) / 1_000_000.0).roundToLong()

        val systemPrompt = PromptBuilder.buildSystemPrompt()
        val ttftList = mutableListOf<Long>()
        val tpsList = mutableListOf<Double>()
        var validJsonCount = 0
        var inferenceFailures = 0

        try {
            val resultLines = mutableListOf<String>()
            prompts.forEachIndexed { index, (id, inputText) ->
                coroutineContext.ensureActive()
                val userPrompt = PromptBuilder.buildUserPrompt(
                    userInput = inputText,
                    disableThinkingTag = useNoThinkTag
                )

                val lineObj = JSONObject().put("id", id)
                try {
                    val res = Llama.complete(
                        model = loadedModel,
                        prompt = userPrompt,
                        systemPrompt = systemPrompt,
                        maxTokens = profile.maxTokens
                    )
                    val parsed = OutputParser.parse(res.text, inputText)
                    val isValid = parsed is OutputParseResult.Valid
                    if (isValid) validJsonCount++

                    ttftList += res.promptEvalTimeMs
                    tpsList += res.tokensPerSecond.toDouble()

                    lineObj.put("raw_output", res.text)
                    lineObj.put("json_valid", isValid)
                    lineObj.put("ttft_ms", res.promptEvalTimeMs)
                    lineObj.put("generate_ms", res.generateTimeMs)
                    lineObj.put("tokens_generated", res.tokensGenerated)
                    lineObj.put("tokens_per_sec", res.tokensPerSecond.toDouble())
                } catch (ex: Exception) {
                    inferenceFailures++
                    lineObj.put("raw_output", "")
                    lineObj.put("json_valid", false)
                    lineObj.put("error", ex.message ?: "inference error")
                }

                val currentPss = readCurrentPssMb()
                if (currentPss > peakPssMb) peakPssMb = currentPss
                lineObj.put("pss_mb", currentPss)
                resultLines += lineObj.toString()

                onProgress(
                    BenchmarkRunState.Running(
                        modelId = manifest.modelId,
                        completedPrompts = index + 1,
                        totalPrompts = prompts.size,
                        currentPssMb = currentPss
                    )
                )
            }

            resultsFile.writeText(resultLines.joinToString("\n"))

            val batteryAfter = readBatteryStats()
            val modelSizeMb = (manifest.sizeBytes / (1024.0 * 1024.0))
            val summary = BenchmarkSummary(
                modelId = manifest.modelId,
                modelSizeMb = (modelSizeMb * 10).roundToLong() / 10.0,
                profileName = profile.profileName,
                threads = profile.threads,
                contextSize = profile.contextSize,
                gpuLayers = profile.gpuLayers,
                totalPrompts = prompts.size,
                validJsonCount = validJsonCount,
                coldStartMs = coldStartMs,
                baselinePssMb = (baselinePssMb * 10).roundToLong() / 10.0,
                peakPssMb = (peakPssMb * 10).roundToLong() / 10.0,
                vmHwmMb = (readVmHwmMb() * 10).roundToLong() / 10.0,
                medianTtftMs = medianLong(ttftList),
                medianTokensPerSec = ((medianDouble(tpsList) * 100).roundToLong() / 100.0),
                batteryLevelDeltaPct = batteryAfter.first - batteryBefore.first,
                batteryTempDeltaC = ((batteryAfter.second - batteryBefore.second) * 10).roundToLong() / 10.0,
                inferenceFailures = inferenceFailures
            )

            summaryFile.writeText(summaryToJson(summary, Llama.getSystemInfo()))

            BenchmarkRunState.Completed(
                summary = summary,
                resultsFilePath = resultsFile.absolutePath,
                summaryFilePath = summaryFile.absolutePath
            )
        } finally {
            Llama.releaseModel(loadedModel)
        }
    }

    private fun loadDatasetPrompts(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        context.assets.open("benchmarks/orbit_bench_v1.jsonl").bufferedReader().useLines { lines ->
            lines.forEach { raw ->
                val trimmed = raw.trim()
                if (trimmed.isNotEmpty()) {
                    val obj = JSONObject(trimmed)
                    list += obj.getString("id") to obj.getString("input")
                }
            }
        }
        return list
    }

    private fun readCurrentPssMb(): Double {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        return memInfo.totalPss / 1024.0
    }

    private fun readVmHwmMb(): Double {
        return runCatching {
            val status = File("/proc/self/status").readText()
            val match = Regex("""VmHWM:\s+(\d+)\s+kB""").find(status)
            val kb = match?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
            kb / 1024.0
        }.getOrDefault(0.0)
    }

    private fun readBatteryStats(): Pair<Int, Double> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return level to (tempTenths / 10.0)
    }

    private fun medianLong(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }

    private fun medianDouble(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }

    private fun summaryToJson(summary: BenchmarkSummary, llamaSysInfo: String): String {
        return JSONObject()
            .put("model_id", summary.modelId)
            .put("model_size_mb", summary.modelSizeMb)
            .put("profile_name", summary.profileName)
            .put("threads", summary.threads)
            .put("context_size", summary.contextSize)
            .put("gpu_layers", summary.gpuLayers)
            .put("total_prompts", summary.totalPrompts)
            .put("valid_json_count", summary.validJsonCount)
            .put("cold_start_ms", summary.coldStartMs)
            .put("baseline_pss_mb", summary.baselinePssMb)
            .put("peak_pss_mb", summary.peakPssMb)
            .put("vm_hwm_mb", summary.vmHwmMb)
            .put("median_ttft_ms", summary.medianTtftMs)
            .put("median_tokens_per_sec", summary.medianTokensPerSec)
            .put("battery_level_delta_pct", summary.batteryLevelDeltaPct)
            .put("battery_temp_delta_c", summary.batteryTempDeltaC)
            .put("inference_failures", summary.inferenceFailures)
            .put("llama_sys_info", llamaSysInfo)
            .toString(2)
    }
}
