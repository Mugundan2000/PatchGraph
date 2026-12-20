package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patchgraph.ai.SlmBackendKind
import com.patchgraph.ai.SlmEngineState
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.GlassScrimHeavy
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.StatusActiveContainer
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.StatusUnmappedContainer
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
 * Toggleable diagnostics HUD displaying real-time offline CV, SLM, and DB telemetry.
 * Designed with an OLED-safe heavy scrim and wrapping grid to remain readable at 1.3x font scale.
 */
@Composable
fun TelemetryHudCard(
    slmState: SlmEngineState,
    visionState: VisionTelemetryState,
    panelCount: Int,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified
) {
    val borderBrush = if (visionState.isLocked) {
        PatchGraphDefaults.specularBorderBrush(
            topColor = AccentPrimary.copy(alpha = 0.45f),
            bottomColor = CharcoalOutline
        )
    } else {
        PatchGraphDefaults.specularBorderBrush()
    }
    val slmIsFallback = slmState.activeBackend == SlmBackendKind.UNAVAILABLE || slmState.modelName == null
    val contentModifier = if (maxHeight != Dp.Unspecified) {
        Modifier
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = GlassScrimHeavy,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Column(
            modifier = contentModifier.padding(PatchGraphSpacing.md),
            verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Diagnostics",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = if (visionState.isLocked) StatusActiveContainer else StatusUnmappedContainer,
                    shape = PillShape,
                    border = BorderStroke(
                        1.dp,
                        if (visionState.isLocked) StatusActiveGreen.copy(alpha = 0.3f)
                        else CharcoalOutlineSubtle
                    )
                ) {
                    Text(
                        text = if (visionState.isLocked) "Offline · Locked" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (visionState.isLocked) StatusActiveGreen else TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
            ) {
                TelemetryMetric(
                    label = "CV mode",
                    value = visionState.inputMode,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetric(
                    label = "Lock · EMA",
                    value = "${if (visionState.isLocked) "Locked" else "Search"} · ${visionState.emaAlpha}",
                    valueColor = if (visionState.isLocked) StatusActiveGreen else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
            ) {
                TelemetryMetric(
                    label = "ORB KP · Inliers",
                    value = "${visionState.orbKeypoints} · ${visionState.inliers}/${visionState.goodMatches}",
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetric(
                    label = "CV latency",
                    value = "${visionState.frameLatencyMs} ms",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
            ) {
                TelemetryMetric(
                    label = "SLM backend",
                    value = if (slmIsFallback) "Regex fallback" else "${slmState.activeBackend.name} (${slmState.modelName})",
                    valueColor = if (slmIsFallback) StatusPendingAmber else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetric(
                    label = "SLM · Panels",
                    value = "${slmState.lastInferenceMs} ms · $panelCount",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
