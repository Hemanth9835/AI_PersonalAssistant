package com.praxis.orbit.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.praxis.orbit.BuildConfig
import com.praxis.orbit.input.PromptValidation
import com.praxis.orbit.input.SpeechInputManager
import com.praxis.orbit.input.TextInputManager
import com.praxis.orbit.input.VoiceEvent
import com.praxis.orbit.input.VoiceInputController
import com.praxis.orbit.intelligence.MockSLMEngine
import com.praxis.orbit.intelligence.SLMEngine
import com.praxis.orbit.modelmanager.AndroidNetworkMonitor
import com.praxis.orbit.modelmanager.DataStoreModelMetadataStore
import com.praxis.orbit.modelmanager.ModelDownloader
import com.praxis.orbit.modelmanager.ModelManager
import com.praxis.orbit.modelmanager.ModelStorage
import com.praxis.orbit.modelmanager.ModelVerifier
import com.praxis.orbit.models.AppState
import com.praxis.orbit.models.InputMode
import com.praxis.orbit.models.ModelStatus
import com.praxis.orbit.models.OrbitScreen
import com.praxis.orbit.models.VoiceRecognitionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Central reactive state holder for Orbit UI, input modes, SLMEngine, and Option B ModelManager.
 */
class OrbitViewModel(
    private val slmEngine: SLMEngine = MockSLMEngine(),
    private val textInputManager: TextInputManager = TextInputManager(),
    private val voiceInputController: VoiceInputController,
    private val modelManager: ModelManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppState(
            activeEngineName = slmEngine.engineName,
            modelInstallState = modelManager?.state?.value
        )
    )
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null

    init {
        initializeEngine()
        observeModelManager()
    }

    private fun observeModelManager() {
        val manager = modelManager ?: return
        viewModelScope.launch {
            manager.refreshState()
        }
        viewModelScope.launch {
            manager.state.collect { installState ->
                _uiState.update { it.copy(modelInstallState = installState) }
            }
        }
    }

    private fun initializeEngine() {
        _uiState.update { it.copy(modelStatus = ModelStatus.INITIALIZING) }
        viewModelScope.launch {
            val ok = try {
                slmEngine.initialize()
            } catch (_: Exception) {
                false
            }
            _uiState.update { state ->
                state.copy(
                    modelStatus = when {
                        !ok -> ModelStatus.ERROR
                        slmEngine.isMock -> ModelStatus.MOCK_READY
                        else -> ModelStatus.READY
                    },
                    activeEngineName = slmEngine.engineName
                )
            }
        }
    }

    fun onSelectTextMode() {
        if (_uiState.value.voiceState == VoiceRecognitionState.LISTENING) {
            voiceInputController.stopListening()
        }
        _uiState.update {
            it.copy(
                inputMode = InputMode.TEXT,
                voiceState = VoiceRecognitionState.IDLE,
                partialTranscript = "",
                errorMessage = null
            )
        }
    }

    fun onInputTextChanged(rawText: String) {
        val clamped = textInputManager.clampLength(rawText)
        _uiState.update {
            it.copy(
                inputText = clamped,
                errorMessage = null
            )
        }
    }

    fun onClearInput() {
        _uiState.update {
            it.copy(
                inputText = "",
                partialTranscript = "",
                errorMessage = null,
                voiceStatusMessage = null
            )
        }
    }

    fun onMicPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        _uiState.update {
            it.copy(
                micPermissionGranted = granted,
                micPermissionRationaleNeeded = !granted && shouldShowRationale,
                voiceState = if (granted) VoiceRecognitionState.IDLE else VoiceRecognitionState.PERMISSION_DENIED,
                voiceStatusMessage = if (granted) {
                    null
                } else {
                    "Microphone permission was denied. You can continue using text input."
                },
                inputMode = if (granted) it.inputMode else InputMode.TEXT
            )
        }
        if (granted) {
            startVoiceCapture()
        }
    }

    fun startVoiceCapture() {
        _uiState.update {
            it.copy(
                inputMode = InputMode.VOICE,
                micPermissionGranted = true,
                micPermissionRationaleNeeded = false,
                partialTranscript = "",
                voiceStatusMessage = "Checking on-device speech recognition...",
                errorMessage = null
            )
        }

        voiceInputController.startListening { event ->
            when (event) {
                is VoiceEvent.ListeningStarted -> {
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceRecognitionState.LISTENING,
                            voiceStatusMessage = "Listening on-device... speak your tasks."
                        )
                    }
                }

                is VoiceEvent.PartialTranscript -> {
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceRecognitionState.LISTENING,
                            partialTranscript = textInputManager.clampLength(event.text)
                        )
                    }
                }

                is VoiceEvent.FinalTranscript -> {
                    _uiState.update { state ->
                        val combined = listOf(state.inputText.trim(), event.text.trim())
                            .filter { it.isNotEmpty() }
                            .joinToString(" ")
                        state.copy(
                            inputText = textInputManager.clampLength(combined),
                            partialTranscript = "",
                            voiceState = VoiceRecognitionState.IDLE,
                            voiceStatusMessage = "Speech captured locally."
                        )
                    }
                }

                is VoiceEvent.OfflineUnavailable -> {
                    _uiState.update {
                        it.copy(
                            inputMode = InputMode.TEXT,
                            voiceState = VoiceRecognitionState.UNAVAILABLE_OFFLINE,
                            voiceStatusMessage = event.message,
                            partialTranscript = ""
                        )
                    }
                }

                is VoiceEvent.Error -> {
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceRecognitionState.ERROR,
                            voiceStatusMessage = event.message,
                            partialTranscript = ""
                        )
                    }
                }

                is VoiceEvent.Stopped -> {
                    _uiState.update { state ->
                        if (state.voiceState == VoiceRecognitionState.LISTENING) {
                            state.copy(
                                voiceState = VoiceRecognitionState.IDLE,
                                partialTranscript = "",
                                voiceStatusMessage = null
                            )
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun onStopVoiceCapture() {
        voiceInputController.stopListening()
    }

    fun onSubmitInput() {
        val currentState = _uiState.value
        if (currentState.isUnderstanding) return

        val candidate = currentState.previewText
        when (val validation = textInputManager.validate(candidate)) {
            is PromptValidation.EmptyOrInvalid -> {
                _uiState.update { it.copy(errorMessage = validation.message) }
            }

            is PromptValidation.Ready -> {
                _uiState.update {
                    it.copy(
                        inputText = validation.text,
                        partialTranscript = "",
                        isUnderstanding = true,
                        errorMessage = null
                    )
                }
                viewModelScope.launch {
                    try {
                        val response = slmEngine.extractTasks(validation.text)
                        _uiState.update {
                            it.copy(
                                isUnderstanding = false,
                                lastTaskResponse = response,
                                currentScreen = OrbitScreen.TaskPreview
                            )
                        }
                    } catch (ex: Exception) {
                        _uiState.update {
                            it.copy(
                                isUnderstanding = false,
                                errorMessage = "Unable to analyze input: ${ex.message ?: "unexpected error"}"
                            )
                        }
                    }
                }
            }
        }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(currentScreen = OrbitScreen.Home) }
    }

    fun onOpenModelSetup() {
        _uiState.update { it.copy(currentScreen = OrbitScreen.ModelSetup) }
        onRefreshModelState()
    }

    fun onRefreshModelState() {
        val manager = modelManager ?: return
        viewModelScope.launch {
            manager.refreshState()
        }
    }

    fun onRequestModelDownload() {
        val manager = modelManager ?: return
        viewModelScope.launch {
            manager.requestDownloadConfirmation()
        }
    }

    fun onToggleAllowMetered(allow: Boolean) {
        _uiState.update { it.copy(allowMeteredDownload = allow) }
    }

    fun onConfirmModelDownload() {
        val manager = modelManager ?: return
        if (downloadJob?.isActive == true) return
        val allowMetered = _uiState.value.allowMeteredDownload
        downloadJob = viewModelScope.launch {
            manager.confirmAndStartDownload(allowMetered = allowMetered)
        }
    }

    fun onCancelModelDownload() {
        modelManager?.cancelDownload(discardPartial = false)
    }

    fun onRequestDeleteModel() {
        _uiState.update { it.copy(showDeleteModelConfirm = true) }
    }

    fun onDismissDeleteModel() {
        _uiState.update { it.copy(showDeleteModelConfirm = false) }
    }

    fun onConfirmDeleteModel() {
        _uiState.update { it.copy(showDeleteModelConfirm = false) }
        val manager = modelManager ?: return
        viewModelScope.launch {
            manager.deleteModel()
        }
    }

    fun onOpenModelInfo() {
        onOpenModelSetup()
    }

    fun onDismissModelInfo() {
        _uiState.update { it.copy(showModelInfoDialog = false) }
    }

    override fun onCleared() {
        downloadJob?.cancel()
        modelManager?.cancelDownload(discardPartial = false)
        voiceInputController.release()
        slmEngine.release()
        super.onCleared()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val safeAppContext = appContext.applicationContext
            val manager = ModelManager(
                storage = ModelStorage(File(safeAppContext.filesDir, "models")),
                downloader = ModelDownloader(),
                verifier = ModelVerifier(),
                networkMonitor = AndroidNetworkMonitor(safeAppContext),
                metadataStore = DataStoreModelMetadataStore(safeAppContext),
                appVersion = BuildConfig.VERSION_NAME
            )
            return OrbitViewModel(
                slmEngine = MockSLMEngine(),
                textInputManager = TextInputManager(),
                voiceInputController = SpeechInputManager(safeAppContext),
                modelManager = manager
            ) as T
        }
    }
}
