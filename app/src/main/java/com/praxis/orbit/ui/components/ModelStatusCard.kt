package com.praxis.orbit.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.praxis.orbit.models.ModelStatus

@Composable
fun ModelStatusCard(
    status: ModelStatus,
    engineName: String,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (headline, subtitle, containerColor) = when (status) {
        ModelStatus.MOCK_READY -> Triple(
            "Weights: Not Downloaded (Mock Preview Active)",
            "$engineName • Tap Setup for Option B model management.",
            MaterialTheme.colorScheme.secondaryContainer
        )
        ModelStatus.READY -> Triple(
            "On-Device Model Ready",
            engineName,
            MaterialTheme.colorScheme.primaryContainer
        )
        ModelStatus.INITIALIZING -> Triple(
            "Initializing Local Engine...",
            engineName,
            MaterialTheme.colorScheme.surfaceVariant
        )
        ModelStatus.ERROR -> Triple(
            "Engine Unavailable",
            "Failed to initialize local engine.",
            MaterialTheme.colorScheme.errorContainer
        )
        ModelStatus.NOT_INSTALLED -> Triple(
            "No Local Model Installed",
            "Option B setup downloads verified weights separately.",
            MaterialTheme.colorScheme.surfaceVariant
        )
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onDetailsClick) {
                Text("Setup")
            }
        }
    }
}
