package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patchgraph.ai.SlmEngineState
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary

data class VisionTelemetryState(
    val orbKeypoints: Int = 0,
    val goodMatches: Int = 0,
    val inliers: Int = 0,
    val isLocked: Boolean = false,
    val frameLatencyMs: Long = 0L,
    val emaAlpha: Double = 0.35,
    val inputMode: String = "REF_FALLBACK"
)

/**
 * Toggleable Judge Telemetry HUD displaying real-time offline CV, SLM, and DB diagnostics.
 */
@Composable
fun TelemetryHudCard(
    slmState: SlmEngineState,
    visionState: VisionTelemetryState,
    panelCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CharcoalBackground.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, LockCyan.copy(alpha = 0.8f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "TELEMETRY HUD • OFFLINE",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockCyan
                )
                Text(
                    text = "INTERNET: REMOVED",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusActiveGreen
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TelemetryRow(
                left = "CV MODE: ${visionState.inputMode}",
                right = "LOCK: ${if (visionState.isLocked) "LOCKED" else "SEARCH"} (EMA ${visionState.emaAlpha})"
            )
            TelemetryRow(
                left = "ORB KP: ${visionState.orbKeypoints} • INLIERS: ${visionState.inliers}/${visionState.goodMatches}",
                right = "CV LAT: ${visionState.frameLatencyMs} ms"
            )
            TelemetryRow(
                left = "SLM: ${slmState.activeBackend.name} (${slmState.modelName ?: "regex-fallback"})",
                right = "SLM LAT: ${slmState.lastInferenceMs} ms • PANELS: $panelCount"
            )
        }
    }
}

@Composable
private fun TelemetryRow(left: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = left,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
        Text(
            text = right,
            style = MaterialTheme.typography.labelSmall,
            color = StatusPendingAmber
        )
    }
}
