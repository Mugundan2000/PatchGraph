package com.patchgraph.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.livingPressScale

/**
 * Shared diagnostics HUD toggle pill used by HomeScreen and WorkspaceScreen.
 */
@Composable
fun HudToggleChip(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    FilterChip(
        selected = enabled,
        onClick = onToggle,
        modifier = modifier
            .heightIn(min = PatchGraphSpacing.minTouchTarget)
            .livingPressScale(interactionSource),
        interactionSource = interactionSource,
        shape = PillShape,
        label = {
            Text(
                text = "HUD",
                style = MaterialTheme.typography.labelMedium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = "Toggle diagnostics HUD",
                modifier = Modifier.size(16.dp)
            )
        },
        colors = PatchGraphDefaults.filterChipColors(),
        border = PatchGraphDefaults.filterChipBorder(
            selected = enabled,
            selectedColor = AccentPrimary.copy(alpha = 0.5f)
        )
    )
}
