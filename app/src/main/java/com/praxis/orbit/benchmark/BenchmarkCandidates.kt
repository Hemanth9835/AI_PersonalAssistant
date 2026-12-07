package com.praxis.orbit.benchmark

import com.praxis.orbit.modelmanager.ModelManifest

data class BenchmarkCandidate(
    val manifest: ModelManifest,
    val licenseName: String,
    val useNoThinkTag: Boolean,
    val notes: String
)

/**
 * Verified sub-400 MB Q4_K_M GGUF candidate models shortlisted for 4 GB budget Android phones.
 * Exact sizes and SHA-256 hashes verified against Hugging Face model repositories.
 */
object BenchmarkCandidates {

    val budgetTierCandidates: List<BenchmarkCandidate> = listOf(
        BenchmarkCandidate(
            manifest = ModelManifest(
                modelId = "gemma-3-270m-it-q4km",
                displayName = "Gemma 3 270M IT (Q4_K_M)",
                version = "1.0.0",
                runtime = "llama.cpp",
                format = "gguf",
                fileName = "gemma-3-270m-it-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/gemma-3-270m-it-GGUF/resolve/main/gemma-3-270m-it-Q4_K_M.gguf",
                sizeBytes = 253_115_424L,
                sha256 = "b1baabd6b729e4041822220d3e648e00d99cac5df86b10dffb77bcccf0688e39",
                minimumAppVersion = "0.1.0"
            ),
            licenseName = "Gemma Terms of Use",
            useNoThinkTag = false,
            notes = "Smallest general-purpose candidate (241.4 MB); lowest RAM footprint."
        ),
        BenchmarkCandidate(
            manifest = ModelManifest(
                modelId = "functiongemma-270m-it-q4km",
                displayName = "FunctionGemma 270M IT (Q4_K_M)",
                version = "1.0.0",
                runtime = "llama.cpp",
                format = "gguf",
                fileName = "functiongemma-270m-it-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/functiongemma-270m-it-GGUF/resolve/main/functiongemma-270m-it-Q4_K_M.gguf",
                sizeBytes = 253_127_904L,
                sha256 = "7474135cf63b5de86bd29d2feb92c644d48e9df5e1ac31550662af373c67d0fc",
                minimumAppVersion = "0.1.0"
            ),
            licenseName = "Gemma Terms of Use",
            useNoThinkTag = false,
            notes = "241.4 MB specialized function-calling fine-tune; needs M3 JSON accuracy check."
        ),
        BenchmarkCandidate(
            manifest = ModelManifest(
                modelId = "qwen3-0.6b-q4km",
                displayName = "Qwen3 0.6B (Q4_K_M, /no_think)",
                version = "1.0.0",
                runtime = "llama.cpp",
                format = "gguf",
                fileName = "Qwen3-0.6B-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
                sizeBytes = 396_705_472L,
                sha256 = "ac2d97712095a558e31573f62f466a3f9d93990898b0ec79d7c974c1780d524a",
                minimumAppVersion = "0.1.0"
            ),
            licenseName = "Apache-2.0",
            useNoThinkTag = true,
            notes = "378.3 MB Apache-2.0 candidate using /no_think mode to save budget CPU latency."
        ),
        BenchmarkCandidate(
            manifest = ModelManifest(
                modelId = "qwen2.5-0.5b-instruct-q4km",
                displayName = "Qwen2.5 0.5B Instruct (Q4_K_M)",
                version = "1.0.0",
                runtime = "llama.cpp",
                format = "gguf",
                fileName = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/bartowski/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf",
                sizeBytes = 397_808_192L,
                sha256 = "6eb923e7d26e9cea28811e1a8e852009b21242fb157b26149d3b188f3a8c8653",
                minimumAppVersion = "0.1.0"
            ),
            licenseName = "Apache-2.0",
            useNoThinkTag = false,
            notes = "379.4 MB Apache-2.0 non-thinking baseline control candidate."
        )
    )

    fun findByModelId(modelId: String): BenchmarkCandidate? {
        return budgetTierCandidates.firstOrNull { it.manifest.modelId == modelId }
    }
}
