package com.praxis.orbit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.praxis.orbit.input.TextInputManager
import com.praxis.orbit.models.AppState
import com.praxis.orbit.models.InputMode
import com.praxis.orbit.models.VoiceRecognitionState
import com.praxis.orbit.ui.components.ModelStatusCard

@Composable
fun HomeScreen(
    state: AppState,
    onSelectTextMode: () -> Unit,
    onVoiceButtonClick: () -> Unit,
    onStopVoiceClick: () -> Unit,
    onInputChanged: (String) -> Unit,
    onClearClick: () -> Unit,
    onSubmitClick: () -> Unit,
    onOpenModelInfo: () -> Unit,
    onDismissModelInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = state.voiceState == VoiceRecognitionState.LISTENING
    val preview = state.previewText

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Orbit",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tell me what you want to plan — on-device and user-approved.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ModelStatusCard(
            status = state.modelStatus,
            engineName = state.activeEngineName,
            onDetailsClick = onOpenModelInfo
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isListening) {
                Button(
                    onClick = onStopVoiceClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Stop Voice")
                }
            } else {
                FilledTonalButton(
                    onClick = onVoiceButtonClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Voice Input")
                }
            }

            if (state.inputMode == InputMode.TEXT && !isListening) {
                Button(
                    onClick = onSelectTextMode,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Text Input")
                }
            } else {
                OutlinedButton(
                    onClick = onSelectTextMode,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Text Input")
                }
            }
        }

        if (state.voiceStatusMessage != null) {
            val isWarning = state.voiceState == VoiceRecognitionState.UNAVAILABLE_OFFLINE ||
                state.voiceState == VoiceRecognitionState.PERMISSION_DENIED ||
                state.voiceState == VoiceRecognitionState.ERROR
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = if (isWarning) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    }
                )
            ) {
                Text(
                    text = state.voiceStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        OutlinedTextField(
            value = state.inputText,
            onValueChange = onInputChanged,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Describe your plan or reminder") },
            placeholder = {
                Text("e.g. Practise AI engineering for two hours and then meeting at 12")
            },
            minLines = 3,
            maxLines = 6,
            supportingText = {
                Text("${state.inputText.length} / ${TextInputManager.MAX_PROMPT_CHARS}")
            }
        )

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Input Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (preview.isNotEmpty()) {
                        TextButton(onClick = onClearClick) {
                            Text("Clear")
                        }
                    }
                }
                Text(
                    text = preview.ifBlank { "Your typed or spoken request will appear here before Orbit analyzes it." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (preview.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        if (state.errorMessage != null) {
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = onSubmitClick,
            enabled = preview.isNotBlank() && !state.isUnderstanding,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            if (state.isUnderstanding) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text("Analyzing...")
            } else {
                Text("Understand Plan")
            }
        }
    }

    if (state.showModelInfoDialog) {
        AlertDialog(
            onDismissRequest = onDismissModelInfo,
            title = { Text("Orbit Local AI Status") },
            text = {
                Text(
                    "Orbit uses Option B packaging: model weights are not bundled inside the APK. " +
                        "In Milestone M1, a deterministic MockSLMEngine validates UI, voice/text input, " +
                        "and structured output wiring.\n\n" +
                        "Milestone M2 adds user-approved HTTPS model download, SHA-256 verification, " +
                        "and private internal storage."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissModelInfo) {
                    Text("Close")
                }
            }
        )
    }
}
