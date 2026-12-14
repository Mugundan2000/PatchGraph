package com.patchgraph.ui.theme

import androidx.compose.ui.graphics.Color
import com.patchgraph.data.db.ConnectionStatus

// Deep charcoal field surfaces for dim server rooms
val CharcoalBackground = Color(0xFF0B0E11)
val CharcoalSurface = Color(0xFF13181E)
val CharcoalSurfaceElevated = Color(0xFF1B222A)
val CharcoalSurfaceHigh = Color(0xFF232C36)
val CharcoalOutline = Color(0xFF334155)

// High-contrast text
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

// Semantic field status & lock highlights
val LockCyan = Color(0xFF00E5FF)
val StatusActiveGreen = Color(0xFF00E676)
val StatusPendingAmber = Color(0xFFFFB300)
val StatusFaultyRed = Color(0xFFFF5252)
val StatusUnmappedGray = Color(0xFF6E7B8B)

fun statusColor(status: String?): Color = when (status) {
    ConnectionStatus.ACTIVE -> StatusActiveGreen
    ConnectionStatus.MAINTENANCE_PENDING -> StatusPendingAmber
    ConnectionStatus.FAULTY -> StatusFaultyRed
    else -> StatusUnmappedGray
}

fun statusLabel(status: String?): String = when (status) {
    ConnectionStatus.ACTIVE -> "ACTIVE"
    ConnectionStatus.MAINTENANCE_PENDING -> "MAINT PENDING"
    ConnectionStatus.FAULTY -> "FAULTY"
    else -> "UNMAPPED"
}
