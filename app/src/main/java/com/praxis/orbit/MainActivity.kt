package com.praxis.orbit

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.praxis.orbit.models.OrbitScreen
import com.praxis.orbit.permissions.PermissionManager
import com.praxis.orbit.ui.HomeScreen
import com.praxis.orbit.ui.ModelSetupScreen
import com.praxis.orbit.ui.OrbitViewModel
import com.praxis.orbit.ui.TaskPreviewScreen
import com.praxis.orbit.ui.theme.OrbitTheme

/**
 * Main entry activity for Orbit.
 * Coordinates Compose screens, runtime microphone permission on demand, and OrbitViewModel.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val permissionManager = PermissionManager(applicationContext)
        val viewModelFactory = OrbitViewModel.Factory(applicationContext)

        setContent {
            OrbitTheme {
                val orbitViewModel: OrbitViewModel = viewModel(factory = viewModelFactory)
                val uiState by orbitViewModel.uiState.collectAsStateWithLifecycle()

                val micPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                        this@MainActivity,
                        Manifest.permission.RECORD_AUDIO
                    )
                    orbitViewModel.onMicPermissionResult(
                        granted = granted,
                        shouldShowRationale = shouldShowRationale
                    )
                }

                val onVoiceClick = remember(orbitViewModel, permissionManager) {
                    {
                        if (permissionManager.isMicrophonePermissionGranted()) {
                            orbitViewModel.startVoiceCapture()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }

                BackHandler(enabled = uiState.currentScreen != OrbitScreen.Home) {
                    orbitViewModel.onNavigateHome()
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (uiState.currentScreen) {
                        OrbitScreen.Home -> {
                            HomeScreen(
                                state = uiState,
                                onSelectTextMode = orbitViewModel::onSelectTextMode,
                                onVoiceButtonClick = onVoiceClick,
                                onStopVoiceClick = orbitViewModel::onStopVoiceCapture,
                                onInputChanged = orbitViewModel::onInputTextChanged,
                                onClearClick = orbitViewModel::onClearInput,
                                onSubmitClick = orbitViewModel::onSubmitInput,
                                onOpenModelInfo = orbitViewModel::onOpenModelSetup,
                                onDismissModelInfo = orbitViewModel::onDismissModelInfo,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        OrbitScreen.TaskPreview -> {
                            TaskPreviewScreen(
                                response = uiState.lastTaskResponse,
                                proposals = uiState.proposedActions,
                                actionStatusMessage = uiState.actionStatusMessage,
                                engineName = uiState.activeEngineName,
                                onAddToCalendar = orbitViewModel::onLaunchCalendar,
                                onSetAlarm = orbitViewModel::onLaunchAlarm,
                                onRejectTask = orbitViewModel::onRejectProposal,
                                onBackHome = orbitViewModel::onNavigateHome,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        OrbitScreen.ModelSetup -> {
                            ModelSetupScreen(
                                installState = uiState.modelInstallState,
                                engineStatus = uiState.modelStatus,
                                activeEngineName = uiState.activeEngineName,
                                selectedCandidateId = uiState.selectedCandidateId,
                                benchmarkState = uiState.benchmarkState,
                                allowMeteredDownload = uiState.allowMeteredDownload,
                                showDeleteConfirm = uiState.showDeleteModelConfirm,
                                onSelectCandidate = orbitViewModel::onSelectBenchmarkCandidate,
                                onRunBenchmark = orbitViewModel::onRunBudgetPhoneBenchmark,
                                onToggleAllowMetered = orbitViewModel::onToggleAllowMetered,
                                onRequestDownload = orbitViewModel::onRequestModelDownload,
                                onConfirmDownload = orbitViewModel::onConfirmModelDownload,
                                onCancelDownload = orbitViewModel::onCancelModelDownload,
                                onRetryOrResume = orbitViewModel::onConfirmModelDownload,
                                onRefreshStatus = orbitViewModel::onRefreshModelState,
                                onRequestDeleteModel = orbitViewModel::onRequestDeleteModel,
                                onDismissDeleteModel = orbitViewModel::onDismissDeleteModel,
                                onConfirmDeleteModel = orbitViewModel::onConfirmDeleteModel,
                                onBackHome = orbitViewModel::onNavigateHome,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }
}
