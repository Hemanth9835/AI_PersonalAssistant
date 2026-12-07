package com.praxis.orbit.intelligence

import com.praxis.orbit.benchmark.BenchmarkCandidates
import com.praxis.orbit.benchmark.BudgetPhoneProfile
import com.praxis.orbit.modelmanager.ModelStorage
import com.praxis.orbit.models.TaskIntent
import com.praxis.orbit.models.TaskResponse
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Local llama.cpp-backed SLMEngine running verified GGUF weights from private storage
 * under BudgetPhoneProfile (CPU-only, gpuLayers = 0, threads = 2, contextSize = 768).
 */
class OnDeviceSLMEngine(
    private val storage: ModelStorage,
    private val profile: BudgetPhoneProfile = BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY
) : SLMEngine {

    override val engineName: String = "OnDeviceSLMEngine (llama.cpp CPU)"
    override val isMock: Boolean = false

    private val mutex = Mutex()
    private var loadedModel: LlamaModel? = null
    private var loadedModelId: String? = null
    private var useNoThinkTag: Boolean = false

    override suspend fun initialize(): Boolean = mutex.withLock {
        initializeLocked()
    }

    private suspend fun initializeLocked(): Boolean = withContext(Dispatchers.Default) {
        val manifest = storage.readInstalledManifest() ?: return@withContext false
        val modelFile = storage.getActiveModelFile(manifest) ?: return@withContext false

        if (loadedModel != null && loadedModelId == manifest.modelId) {
            return@withContext true
        }

        releaseInternal()

        val config = LlamaConfig(
            contextSize = profile.contextSize,
            threads = profile.threads,
            gpuLayers = profile.gpuLayers,
            temperature = profile.temperature,
            topP = profile.topP,
            topK = profile.topK,
            seed = profile.seed
        )

        return@withContext try {
            loadedModel = Llama.loadModel(modelFile.absolutePath, config)
            loadedModelId = manifest.modelId
            useNoThinkTag = BenchmarkCandidates.findByModelId(manifest.modelId)?.useNoThinkTag ?: false
            true
        } catch (_: Exception) {
            releaseInternal()
            false
        }
    }

    override suspend fun extractTasks(userInput: String): TaskResponse = mutex.withLock {
        val cleaned = userInput.trim()
        if (cleaned.isBlank()) {
            return@withLock TaskResponse(
                intent = TaskIntent.UNKNOWN,
                tasks = emptyList(),
                missingInformation = listOf("Please enter or dictate a task description."),
                requiresClarification = true,
                requiresApproval = true,
                rawInput = userInput
            )
        }

        val model = loadedModel ?: run {
            if (!initializeLocked()) {
                return@withLock fallbackErrorResponse(
                    rawInput = cleaned,
                    reason = "On-device model is not installed or failed to initialize."
                )
            }
            loadedModel
        } ?: return@withLock fallbackErrorResponse(cleaned, "On-device model is unavailable.")

        return@withLock withContext(Dispatchers.Default) {
            try {
                val prompt = PromptBuilder.buildUserPrompt(
                    userInput = cleaned,
                    disableThinkingTag = useNoThinkTag
                )
                val result = Llama.complete(
                    model = model,
                    prompt = prompt,
                    systemPrompt = PromptBuilder.buildSystemPrompt(),
                    maxTokens = profile.maxTokens
                )
                when (val parsed = OutputParser.parse(result.text, cleaned)) {
                    is OutputParseResult.Valid -> parsed.response
                    is OutputParseResult.Invalid -> fallbackErrorResponse(
                        rawInput = cleaned,
                        reason = "Model returned invalid structure (${parsed.reason}). Please rephrase or edit."
                    )
                }
            } catch (ex: Exception) {
                fallbackErrorResponse(
                    rawInput = cleaned,
                    reason = "On-device inference failed: ${ex.message ?: "unexpected error"}"
                )
            }
        }
    }

    override fun release() {
        releaseInternal()
    }

    private fun releaseInternal() {
        loadedModel?.let { model ->
            runCatching { Llama.releaseModel(model) }
        }
        loadedModel = null
        loadedModelId = null
        useNoThinkTag = false
    }

    private fun fallbackErrorResponse(rawInput: String, reason: String): TaskResponse {
        return TaskResponse(
            schemaVersion = PromptBuilder.SCHEMA_VERSION,
            intent = TaskIntent.UNKNOWN,
            tasks = emptyList(),
            missingInformation = listOf(reason),
            requiresClarification = true,
            requiresApproval = true,
            rawInput = rawInput
        )
    }
}
