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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.TaskResponse
import com.praxis.orbit.orchestrator.ProposalStatus
import com.praxis.orbit.orchestrator.ProposedTaskAction

@Composable
fun TaskPreviewScreen(
    response: TaskResponse?,
    proposals: List<ProposedTaskAction>,
    actionStatusMessage: String?,
    engineName: String,
    onAddToCalendar: (Int) -> Unit,
    onSetAlarm: (Int) -> Unit,
    onRejectTask: (Int) -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Task Proposal",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Engine: $engineName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (actionStatusMessage != null) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    text = actionStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (response == null) {
            Text(
                text = "No task response available yet.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Input",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = response.rawInput,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Intent: ${response.intent.name} • Schema v${response.schemaVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (proposals.isEmpty()) {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No structured tasks could be extracted from this input.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Text(
                    text = "Proposed Actions (${proposals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                proposals.forEach { proposal ->
                    ProposedActionCard(
                        proposal = proposal,
                        onAddToCalendar = { onAddToCalendar(proposal.index) },
                        onSetAlarm = { onSetAlarm(proposal.index) },
                        onReject = { onRejectTask(proposal.index) }
                    )
                }
            }

            if (response.missingInformation.isNotEmpty()) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Clarification Needed (Not Invented)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        response.missingInformation.forEach { item ->
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onBackHome,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Back to Home")
        }
    }
}

@Composable
private fun ProposedActionCard(
    proposal: ProposedTaskAction,
    onAddToCalendar: () -> Unit,
    onSetAlarm: () -> Unit,
    onReject: () -> Unit
) {
    val task = proposal.task
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = proposal.status.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Date: ${proposal.resolvedDate ?: task.rawDateText ?: "Missing"} • " +
                    "Start: ${proposal.resolvedStartTime ?: "Missing"} • " +
                    "Duration: ${task.durationMinutes?.let { "${it}m" } ?: "Missing"}",
                style = MaterialTheme.typography.bodySmall
            )
            if (proposal.conflicts.isNotEmpty()) {
                Text(
                    text = "Conflict: ${proposal.conflicts.joinToString("; ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (proposal.status == ProposalStatus.PENDING || proposal.status == ProposalStatus.APPROVED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAddToCalendar,
                        enabled = proposal.resolvedDate != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Calendar")
                    }
                    Button(
                        onClick = onSetAlarm,
                        enabled = proposal.resolvedStartTime != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Alarm")
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reject")
                    }
                }
            }
        }
    }
}
