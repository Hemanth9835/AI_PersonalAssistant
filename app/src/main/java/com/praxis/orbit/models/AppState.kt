package com.praxis.orbit.models

import com.praxis.orbit.benchmark.BenchmarkRunState
import com.praxis.orbit.modelmanager.ModelInstallState
import com.praxis.orbit.orchestrator.ProposedTaskAction

enum class ModelStatus {
    NOT_INSTALLED,
    MOCK_READY,
    INITIALIZING,
    READY,
    ERROR
}

enum class InputMode {
    TEXT,
    VOICE
}

enum class VoiceRecognitionState {
    IDLE,
    LISTENING,
    PROCESSING,
    UNAVAILABLE_OFFLINE,
    PERMISSION_DENIED,
    ERROR
}

sealed interface OrbitScreen {
    data object Home : OrbitScreen
    data object TaskPreview : OrbitScreen
    data object ModelSetup : OrbitScreen
}

/**
 * Reactive UI state for Orbit.
 */
data class AppState(
    val currentScreen: OrbitScreen = OrbitScreen.Home,
    val inputMode: InputMode = InputMode.TEXT,
    val inputText: String = "",
    val partialTranscript: String = "",
    val voiceState: VoiceRecognitionState = VoiceRecognitionState.IDLE,
    val voiceStatusMessage: String? = null,
    val micPermissionGranted: Boolean = false,
    val micPermissionRationaleNeeded: Boolean = false,
    val modelStatus: ModelStatus = ModelStatus.NOT_INSTALLED,
    val activeEngineName: String = "Mock SLM Engine (M1 Preview)",
    val modelInstallState: ModelInstallState? = null,
    val selectedCandidateId: String? = null,
    val benchmarkState: BenchmarkRunState = BenchmarkRunState.Idle,
    val allowMeteredDownload: Boolean = false,
    val showDeleteModelConfirm: Boolean = false,
    val showModelInfoDialog: Boolean = false,
    val isUnderstanding: Boolean = false,
    val lastTaskResponse: TaskResponse? = null,
    val proposedActions: List<ProposedTaskAction> = emptyList(),
    val actionStatusMessage: String? = null,
    val errorMessage: String? = null
) {
    /**
     * Live preview text shown to the user before submitting for task extraction.
     */
    val previewText: String
        get() = when {
            voiceState == VoiceRecognitionState.LISTENING && partialTranscript.isNotBlank() ->
                listOf(inputText.trim(), partialTranscript.trim())
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
            else -> inputText
        }
}
