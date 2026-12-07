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

                BackHandler(enabled = uiState.currentScreen == OrbitScreen.TaskPreview) {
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
                                onOpenModelInfo = orbitViewModel::onOpenModelInfo,
                                onDismissModelInfo = orbitViewModel::onDismissModelInfo,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        OrbitScreen.TaskPreview -> {
                            TaskPreviewScreen(
                                response = uiState.lastTaskResponse,
                                engineName = uiState.activeEngineName,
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
