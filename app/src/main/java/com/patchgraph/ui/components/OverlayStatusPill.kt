package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patchgraph.ui.theme.AccentSignal
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.GlassScrimDark
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary

/**
 * Translucent pill status label safe for floating over live CameraX previews without blur cost.
 */
@Composable
fun OverlayStatusPill(
    text: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = GlassScrimDark,
        shape = PillShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) AccentSignal.copy(alpha = 0.7f) else CharcoalOutlineSubtle
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) TextPrimary else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
