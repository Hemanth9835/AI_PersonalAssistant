package com.praxis.orbit.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.praxis.orbit.BuildConfig
import com.praxis.orbit.benchmark.BenchmarkCandidates
import com.praxis.orbit.benchmark.BenchmarkRunState
import com.praxis.orbit.benchmark.BudgetPhoneProfile
import com.praxis.orbit.benchmark.SlmBenchmarkRunner
import com.praxis.orbit.data.RoomTaskRepository
import com.praxis.orbit.data.TaskDatabase
import com.praxis.orbit.execution.ActionExecutionResult
import com.praxis.orbit.execution.AlarmAdapter
import com.praxis.orbit.execution.CalendarAdapter
import com.praxis.orbit.input.PromptValidation
import com.praxis.orbit.input.SpeechInputManager
import com.praxis.orbit.input.TextInputManager
import com.praxis.orbit.input.VoiceEvent
import com.praxis.orbit.input.VoiceInputController
import com.praxis.orbit.intelligence.MockSLMEngine
import com.praxis.orbit.intelligence.OnDeviceSLMEngine
import com.praxis.orbit.intelligence.SLMEngine
import com.praxis.orbit.modelmanager.AndroidNetworkMonitor
import com.praxis.orbit.modelmanager.DataStoreModelMetadataStore
import com.praxis.orbit.modelmanager.ModelDownloader
import com.praxis.orbit.modelmanager.ModelInstallState
import com.praxis.orbit.modelmanager.ModelManager
import com.praxis.orbit.modelmanager.ModelStorage
import com.praxis.orbit.modelmanager.ModelVerifier
import com.praxis.orbit.models.AppState
import com.praxis.orbit.models.InputMode
import com.praxis.orbit.models.ModelStatus
import com.praxis.orbit.models.OrbitScreen
import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.VoiceRecognitionState
import com.praxis.orbit.orchestrator.ActionOrchestrator
import com.praxis.orbit.orchestrator.ProposalStatus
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
    private val modelManager: ModelManager? = null,
    private val benchmarkRunner: SlmBenchmarkRunner? = null,
    private val onDeviceEngine: SLMEngine? = null,
    private val actionOrchestrator: ActionOrchestrator = ActionOrchestrator(),
    private val appContext: Context? = null
) : ViewModel() {

    private var activeEngine: SLMEngine = slmEngine

    private val _uiState = MutableStateFlow(
        AppState(
            activeEngineName = slmEngine.engineName,
            modelInstallState = modelManager?.state?.value
        )
    )
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null
    private var benchmarkJob: Job? = null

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
                if (installState is ModelInstallState.Installed && onDeviceEngine != null) {
                    val ready = onDeviceEngine.initialize()
                    if (ready) {
                        activeEngine = onDeviceEngine
                        _uiState.update {
                            it.copy(
                                modelStatus = ModelStatus.READY,
                                activeEngineName = onDeviceEngine.engineName
                            )
                        }
                    }
                } else if (installState !is ModelInstallState.Installed && activeEngine !== slmEngine) {
                    onDeviceEngine?.release()
                    activeEngine = slmEngine
                    _uiState.update {
                        it.copy(
                            modelStatus = ModelStatus.MOCK_READY,
                            activeEngineName = slmEngine.engineName
                        )
                    }
                }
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
                        val response = activeEngine.extractTasks(validation.text)
                        val proposals = actionOrchestrator.prepareProposals(response)
                        _uiState.update {
                            it.copy(
                                isUnderstanding = false,
                                lastTaskResponse = response,
                                proposedActions = proposals,
                                actionStatusMessage = null,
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

    fun onApproveProposal(index: Int) {
        val target = _uiState.value.proposedActions.getOrNull(index) ?: return
        when (target.task.actionType) {
            TaskActionType.CALENDAR_EVENT -> onLaunchCalendar(index)
            TaskActionType.ALARM -> onLaunchAlarm(index)
            TaskActionType.TASK_ONLY -> {
                viewModelScope.launch {
                    val updated = actionOrchestrator.recordDecision(target, ProposalStatus.EXECUTED)
                    updateProposalAt(index, updated, "Saved \"${target.task.title}\" locally.")
                }
            }
        }
    }

    fun onLaunchCalendar(index: Int) {
        val target = _uiState.value.proposedActions.getOrNull(index) ?: return
        viewModelScope.launch {
            var updated = actionOrchestrator.recordDecision(target, ProposalStatus.APPROVED)
            val ctx = appContext
            val msg = if (ctx != null) {
                when (val res = CalendarAdapter.launchInsertEvent(ctx, updated)) {
                    is ActionExecutionResult.Launched -> {
                        updated = actionOrchestrator.recordDecision(updated, ProposalStatus.EXECUTED)
                        res.message
                    }
                    is ActionExecutionResult.Unavailable -> res.reason
                }
            } else {
                "Approved \"${target.task.title}\"."
            }
            updateProposalAt(index, updated, msg)
        }
    }

    fun onLaunchAlarm(index: Int) {
        val target = _uiState.value.proposedActions.getOrNull(index) ?: return
        viewModelScope.launch {
            var updated = actionOrchestrator.recordDecision(target, ProposalStatus.APPROVED)
            val ctx = appContext
            val msg = if (ctx != null) {
                when (val res = AlarmAdapter.launchSetAlarm(ctx, updated)) {
                    is ActionExecutionResult.Launched -> {
                        updated = actionOrchestrator.recordDecision(updated, ProposalStatus.EXECUTED)
                        res.message
                    }
                    is ActionExecutionResult.Unavailable -> res.reason
                }
            } else {
                "Approved \"${target.task.title}\"."
            }
            updateProposalAt(index, updated, msg)
        }
    }

    private fun updateProposalAt(index: Int, updated: com.praxis.orbit.orchestrator.ProposedTaskAction, msg: String) {
        _uiState.update { state ->
            val nextList = state.proposedActions.toMutableList().apply {
                if (index in indices) this[index] = updated
            }
            state.copy(proposedActions = nextList, actionStatusMessage = msg)
        }
    }

    fun onRejectProposal(index: Int) {
        val list = _uiState.value.proposedActions
        val target = list.getOrNull(index) ?: return
        viewModelScope.launch {
            val updated = actionOrchestrator.recordDecision(target, ProposalStatus.REJECTED)
            _uiState.update { state ->
                val nextList = state.proposedActions.toMutableList().apply {
                    if (index in indices) this[index] = updated
                }
                state.copy(
                    proposedActions = nextList,
                    actionStatusMessage = "Rejected \"${target.task.title}\"."
                )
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
        _uiState.update { it.copy(showDeleteModelConfirm = false, benchmarkState = BenchmarkRunState.Idle) }
        val manager = modelManager ?: return
        viewModelScope.launch {
            manager.deleteModel()
        }
    }

    fun onSelectBenchmarkCandidate(modelId: String) {
        val candidate = BenchmarkCandidates.findByModelId(modelId) ?: return
        _uiState.update {
            it.copy(
                selectedCandidateId = candidate.manifest.modelId,
                benchmarkState = BenchmarkRunState.Idle
            )
        }
        val manager = modelManager ?: return
        manager.setCandidateManifest(candidate.manifest)
        viewModelScope.launch {
            manager.refreshState()
        }
    }

    fun onRunBudgetPhoneBenchmark() {
        val runner = benchmarkRunner ?: return
        val installed = _uiState.value.modelInstallState as? ModelInstallState.Installed ?: return
        if (benchmarkJob?.isActive == true) return

        val candidate = BenchmarkCandidates.findByModelId(installed.manifest.modelId)
        val useNoThink = candidate?.useNoThinkTag ?: false

        benchmarkJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    benchmarkState = BenchmarkRunState.Running(
                        modelId = installed.manifest.modelId,
                        completedPrompts = 0,
                        totalPrompts = 55,
                        currentPssMb = 0.0
                    )
                )
            }
            val result = runner.runBenchmark(
                manifest = installed.manifest,
                modelFile = installed.modelFile,
                useNoThinkTag = useNoThink,
                profile = BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY
            ) { progress ->
                _uiState.update { it.copy(benchmarkState = progress) }
            }
            _uiState.update { it.copy(benchmarkState = result) }
        }
    }

    fun onOpenModelInfo() {
        onOpenModelSetup()
    }

    fun onDismissModelInfo() {
        _uiState.update { it.copy(showModelInfoDialog = false) }
    }

    override fun onCleared() {
        benchmarkJob?.cancel()
        downloadJob?.cancel()
        modelManager?.cancelDownload(discardPartial = false)
        voiceInputController.release()
        onDeviceEngine?.release()
        slmEngine.release()
        super.onCleared()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val safeAppContext = appContext.applicationContext
            val storage = ModelStorage(File(safeAppContext.filesDir, "models"))
            val manager = ModelManager(
                storage = storage,
                downloader = ModelDownloader(),
                verifier = ModelVerifier(),
                networkMonitor = AndroidNetworkMonitor(safeAppContext),
                metadataStore = DataStoreModelMetadataStore(safeAppContext),
                appVersion = BuildConfig.VERSION_NAME
            )
            val repo = RoomTaskRepository(TaskDatabase.getInstance(safeAppContext).taskDao())
            return OrbitViewModel(
                slmEngine = MockSLMEngine(),
                textInputManager = TextInputManager(),
                voiceInputController = SpeechInputManager(safeAppContext),
                modelManager = manager,
                benchmarkRunner = SlmBenchmarkRunner(safeAppContext),
                onDeviceEngine = OnDeviceSLMEngine(storage = storage),
                actionOrchestrator = ActionOrchestrator(repository = repo),
                appContext = safeAppContext
            ) as T
        }
    }
}
