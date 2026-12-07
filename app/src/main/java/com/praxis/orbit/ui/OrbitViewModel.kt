package com.praxis.orbit.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.praxis.orbit.input.PromptValidation
import com.praxis.orbit.input.SpeechInputManager
import com.praxis.orbit.input.TextInputManager
import com.praxis.orbit.input.VoiceEvent
import com.praxis.orbit.input.VoiceInputController
import com.praxis.orbit.intelligence.MockSLMEngine
import com.praxis.orbit.intelligence.SLMEngine
import com.praxis.orbit.models.AppState
import com.praxis.orbit.models.InputMode
import com.praxis.orbit.models.ModelStatus
import com.praxis.orbit.models.OrbitScreen
import com.praxis.orbit.models.VoiceRecognitionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central reactive state holder for Orbit M1 UI, input modes, and SLMEngine execution.
 */
class OrbitViewModel(
    private val slmEngine: SLMEngine = MockSLMEngine(),
    private val textInputManager: TextInputManager = TextInputManager(),
    private val voiceInputController: VoiceInputController
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppState(activeEngineName = slmEngine.engineName)
    )
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()

    init {
        initializeEngine()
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

    fun onOpenModelInfo() {
        _uiState.update { it.copy(showModelInfoDialog = true) }
    }

    fun onDismissModelInfo() {
        _uiState.update { it.copy(showModelInfoDialog = false) }
    }

    override fun onCleared() {
        voiceInputController.release()
        slmEngine.release()
        super.onCleared()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrbitViewModel(
                slmEngine = MockSLMEngine(),
                textInputManager = TextInputManager(),
                voiceInputController = SpeechInputManager(appContext.applicationContext)
            ) as T
        }
    }
}
