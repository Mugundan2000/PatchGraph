package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.livingPressScale

/**
 * Calm empty-state block with an optional pill primary action.
 */
@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PatchGraphSpacing.xl, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = CharcoalSurfaceElevated,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CharcoalOutlineSubtle),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(PatchGraphSpacing.lg))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(PatchGraphSpacing.xs))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(PatchGraphSpacing.lg))
            val interactionSource = remember { MutableInteractionSource() }
            Button(
                onClick = onAction,
                shape = PillShape,
                colors = PatchGraphDefaults.primaryButtonColors(),
                interactionSource = interactionSource,
                modifier = Modifier
                    .heightIn(min = PatchGraphSpacing.minTouchTarget)
                    .livingPressScale(interactionSource)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
