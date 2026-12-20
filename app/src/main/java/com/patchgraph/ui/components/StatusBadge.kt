package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusContainerColor
import com.patchgraph.ui.theme.statusDisplayLabel

/**
 * Tonal status pill pairing an icon/dot shape with readable sentence-case text.
 */
@Composable
fun StatusBadge(
    status: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = statusColor(status)
    val container = statusContainerColor(status)
    val label = if (compact && status == ConnectionStatus.MAINTENANCE_PENDING) {
        "Pending"
    } else {
        statusDisplayLabel(status)
    }

    Surface(
        modifier = modifier,
        color = container,
        shape = PillShape,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (status) {
                ConnectionStatus.ACTIVE -> Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
                ConnectionStatus.MAINTENANCE_PENDING -> Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
                ConnectionStatus.FAULTY -> Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
                else -> Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accent, CircleShape)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
