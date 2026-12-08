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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.praxis.orbit.benchmark.BenchmarkCandidates
import com.praxis.orbit.benchmark.BenchmarkRunState
import com.praxis.orbit.benchmark.BudgetPhoneProfile
import com.praxis.orbit.modelmanager.ModelInstallState
import com.praxis.orbit.modelmanager.ModelManifest
import com.praxis.orbit.modelmanager.NetworkType
import com.praxis.orbit.models.ModelStatus
import java.util.Locale

@Composable
fun ModelSetupScreen(
    installState: ModelInstallState?,
    engineStatus: ModelStatus,
    activeEngineName: String,
    selectedCandidateId: String?,
    benchmarkState: BenchmarkRunState,
    allowMeteredDownload: Boolean,
    showDeleteConfirm: Boolean,
    onSelectCandidate: (String) -> Unit,
    onRunBenchmark: () -> Unit,
    onToggleAllowMetered: (Boolean) -> Unit,
    onRequestDownload: () -> Unit,
    onConfirmDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryOrResume: () -> Unit,
    onRefreshStatus: () -> Unit,
    onRequestDeleteModel: () -> Unit,
    onDismissDeleteModel: () -> Unit,
    onConfirmDeleteModel: () -> Unit,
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
                text = "Model Setup",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Option B packaging keeps Orbit's APK small and stores verified weights privately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Inference Engine Status",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Active engine: $activeEngineName (${engineStatus.name})",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Private storage path: files/models/active/",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (installState) {
            null, is ModelInstallState.NoManifestConfigured -> {
                val net = (installState as? ModelInstallState.NoManifestConfigured)?.networkType
                val freeBytes = (installState as? ModelInstallState.NoManifestConfigured)?.availableStorageBytes ?: 0L
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Final SLM Selection Pending M3",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Orbit's download, resume, SHA-256 verification, and atomic storage pipeline is ready. " +
                                "No model weights are auto-downloaded until Milestone M3 completes physical-device benchmarks.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (net != null) {
                            NetworkAndStorageRows(networkType = net, freeBytes = freeBytes)
                        }
                    }
                }
            }

            is ModelInstallState.NotInstalled -> {
                ManifestSummaryCard(installState.manifest)
                NetworkAndStorageCard(installState.networkType, installState.availableStorageBytes)
                val buttonLabel = if (installState.existingPartialBytes > 0L) {
                    "Resume Setup (${formatMb(installState.existingPartialBytes)} saved)"
                } else {
                    "Download Model"
                }
                Button(
                    onClick = onRequestDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(buttonLabel)
                }
            }

            is ModelInstallState.AwaitingUserConfirmation -> {
                ManifestSummaryCard(installState.manifest)
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val title = if (installState.isUpdate) {
                            "Confirm Model Update (${installState.installedVersion} → ${installState.manifest.version})"
                        } else {
                            "Confirm Model Download"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Estimated size: ${formatMb(installState.manifest.sizeBytes)} • " +
                                "Network: ${formatNetwork(installState.networkType)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (installState.networkType == NetworkType.METERED_OR_CELLULAR) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = allowMeteredDownload,
                                    onCheckedChange = onToggleAllowMetered
                                )
                                Text(
                                    text = "Allow download over metered / cellular connection",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        val confirmEnabled = installState.networkType == NetworkType.WIFI_UNMETERED ||
                            (installState.networkType == NetworkType.METERED_OR_CELLULAR && allowMeteredDownload)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshStatus,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = onConfirmDownload,
                                enabled = confirmEnabled,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Confirm & Download")
                            }
                        }
                    }
                }
            }

            is ModelInstallState.Downloading -> {
                ManifestSummaryCard(installState.manifest)
                val progress = if (installState.totalBytes > 0L) {
                    (installState.downloadedBytes.toFloat() / installState.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Downloading (${(progress * 100).toInt()}%) • Attempt ${installState.attempt}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${formatMb(installState.downloadedBytes)} / ${formatMb(installState.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pause / Cancel Download")
                        }
                    }
                }
            }

            is ModelInstallState.Verifying -> {
                ManifestSummaryCard(installState.manifest)
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Verifying SHA-256 Checksum...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            is ModelInstallState.Paused -> {
                ManifestSummaryCard(installState.manifest)
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = installState.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Saved partial bytes: ${formatMb(installState.downloadedBytes)} / ${formatMb(installState.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onRetryOrResume,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resume Download")
                        }
                    }
                }
            }

            is ModelInstallState.Installed -> {
                ManifestSummaryCard(installState.manifest)
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SHA-256 Verified & Stored Privately",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (installState.isOffline) {
                                "Offline ready: verified weights available without internet."
                            } else {
                                "Verified weights installed in private app storage."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (installState.updateAvailable != null) {
                    FilledTonalButton(
                        onClick = onRequestDownload,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update Available: v${installState.updateAvailable.version}")
                    }
                }
                OutlinedButton(
                    onClick = onRequestDeleteModel,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Downloaded Model")
                }

                BudgetPhoneBenchmarkCard(
                    benchmarkState = benchmarkState,
                    onRunBenchmark = onRunBenchmark
                )
            }

            is ModelInstallState.Error -> {
                installState.manifest?.let { ManifestSummaryCard(it) }
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Setup Error (${installState.errorType.name})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = installState.message,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (installState.resumableBytes > 0L) {
                            Text(
                                text = "Resumable progress preserved: ${formatMb(installState.resumableBytes)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (installState.retryable) {
                            Button(
                                onClick = onRetryOrResume,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (installState.resumableBytes > 0L) "Resume / Retry" else "Retry")
                            }
                        }
                    }
                }
            }
        }

        M3CandidateShortlistCard(
            selectedCandidateId = selectedCandidateId,
            isBusy = installState is ModelInstallState.Downloading ||
                installState is ModelInstallState.Verifying ||
                benchmarkState is BenchmarkRunState.Running,
            onSelectCandidate = onSelectCandidate
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRefreshStatus,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Refresh Status")
            }
            Button(
                onClick = onBackHome,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Back to Home")
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDeleteModel,
            title = { Text("Delete Local Model?") },
            text = {
                Text("This removes downloaded model weights from private Orbit storage. You can re-download later.")
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteModel) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteModel) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ManifestSummaryCard(manifest: ModelManifest) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = manifest.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Version: ${manifest.version} • Format: ${manifest.format} (${manifest.runtime})",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Estimated size: ${formatMb(manifest.sizeBytes)} • Min app: ${manifest.minimumAppVersion}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NetworkAndStorageCard(networkType: NetworkType, freeBytes: Long) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            NetworkAndStorageRows(networkType = networkType, freeBytes = freeBytes)
        }
    }
}

@Composable
private fun NetworkAndStorageRows(networkType: NetworkType, freeBytes: Long) {
    Text(
        text = "Connection: ${formatNetwork(networkType)}",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        text = "Free private storage: ${formatMb(freeBytes)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun formatNetwork(type: NetworkType): String = when (type) {
    NetworkType.WIFI_UNMETERED -> "Unmetered Wi-Fi"
    NetworkType.METERED_OR_CELLULAR -> "Metered / Cellular"
    NetworkType.OFFLINE -> "Offline"
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.ROOT, "%.1f MB", mb)
    } else {
        val kb = bytes / 1024.0
        String.format(Locale.ROOT, "%.0f KB", kb)
    }
}

@Composable
private fun M3CandidateShortlistCard(
    selectedCandidateId: String?,
    isBusy: Boolean,
    onSelectCandidate: (String) -> Unit
) {
    val profile = BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "M3 Benchmark Candidates (4 GB Phone Tier, ≤400 MB)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${profile.profileName}: CPU-only (${profile.threads} threads, gpuLayers=${profile.gpuLayers}, ctx=${profile.contextSize}). Selecting only inspects metadata — nothing downloads without your confirmation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BenchmarkCandidates.budgetTierCandidates.forEach { candidate ->
                val isSelected = selectedCandidateId == candidate.manifest.modelId
                val label = "${candidate.manifest.displayName} • ${formatMb(candidate.manifest.sizeBytes)} (${candidate.licenseName})"
                if (isSelected) {
                    Button(
                        onClick = { onSelectCandidate(candidate.manifest.modelId) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onSelectCandidate(candidate.manifest.modelId) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetPhoneBenchmarkCard(
    benchmarkState: BenchmarkRunState,
    onRunBenchmark: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "4 GB Budget-Phone Benchmark (55 Prompts)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            when (benchmarkState) {
                is BenchmarkRunState.Idle -> {
                    Button(
                        onClick = onRunBenchmark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Run 55-Prompt Benchmark")
                    }
                }

                is BenchmarkRunState.Running -> {
                    val progress = (benchmarkState.completedPrompts.toFloat() / benchmarkState.totalPrompts.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Text(
                        text = "Prompt ${benchmarkState.completedPrompts} / ${benchmarkState.totalPrompts} • Current PSS: ${String.format(Locale.ROOT, "%.1f", benchmarkState.currentPssMb)} MB",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is BenchmarkRunState.Completed -> {
                    val s = benchmarkState.summary
                    Text(
                        text = "Done: JSON valid ${s.validJsonCount}/${s.totalPrompts} • Cold start ${s.coldStartMs} ms • Median TTFT ${s.medianTtftMs} ms • ${s.medianTokensPerSec} tok/s",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Memory: Peak PSS ${s.peakPssMb} MB (VmHWM ${s.vmHwmMb} MB) • Temp Δ ${s.batteryTempDeltaC}°C • Failures ${s.inferenceFailures}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = onRunBenchmark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Re-run Benchmark")
                    }
                }

                is BenchmarkRunState.Failed -> {
                    Text(
                        text = "Benchmark failed: ${benchmarkState.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = onRunBenchmark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Retry Benchmark")
                    }
                }
            }
        }
    }
}
