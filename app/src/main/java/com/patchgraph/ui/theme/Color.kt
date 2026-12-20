package com.patchgraph.ui.theme

import androidx.compose.ui.graphics.Color
import com.patchgraph.data.db.ConnectionStatus

// Pure OLED black & neutral zinc/graphite Obsidian & Titanium surfaces
val CharcoalBackground = Color(0xFF000000)
val CharcoalSurface = Color(0xFF0C0C0E)
val CharcoalSurfaceElevated = Color(0xFF141417)
val CharcoalSurfaceHigh = Color(0xFF1C1C20)
val CharcoalSurfaceHighest = Color(0xFF26262B)
val CharcoalOutline = Color(0xFF2E2E34)
val CharcoalOutlineSubtle = Color(0x1AFFFFFF) // crisp 10% white hairline

// Matte graphite card & monochrome hairline tokens (zero blue/cyan tint)
val LuminousCardTop = Color(0xFF141417)
val LuminousCardBottom = Color(0xFF111114)
val LuminousTileTop = Color(0xFF18181B)
val LuminousTileBottom = Color(0xFF121215)
val LuminousBorderTop = Color(0xFF26262A)     // subtle neutral hairline
val LuminousBorderBottom = Color(0xFF26262A)
val LuminousAmbientCyan = Color(0x06FFFFFF)   // ultra-subtle neutral studio falloff (no cyan wash)
val LuminousCtaStart = Color(0xFFFAFAFA)
val LuminousCtaEnd = Color(0xFFE4E4E7)

// Precision hardware tokens (neutral OLED rack & bento tints)
val HardwareBezelDark = Color(0xFF09090B)
val HardwareBezelBorder = Color(0x1AFFFFFF)
val BentoFaultyAmbientTop = Color(0xFF2A1215)
val BentoFaultyAmbientBottom = Color(0xFF14090B)
val BentoPendingAmbientTop = Color(0xFF261C0A)
val BentoPendingAmbientBottom = Color(0xFF120D06)
val BentoNotesAmbientTop = Color(0xFF18181B)
val BentoNotesAmbientBottom = Color(0xFF111114)
val StatusNotesContainer = Color(0xFF1C1C20)

// Translucent pure-black scrims safe over live CameraX previews
val GlassScrimDark = Color(0xD6000000)
val GlassScrimHeavy = Color(0xEB000000)

// High-contrast neutral text ladder
val TextPrimary = Color(0xFFFAFAFA)
val TextSecondary = Color(0xFFA1A1AA)
val TextTertiary = Color(0xFF71717A)

// Monochrome Pro primary accent & warm industrial signal accent
val AccentPrimary = Color(0xFFFAFAFA)
val OnAccentPrimary = Color(0xFF09090B)
val AccentSignal = Color(0xFFF59E0B)

// Legacy symbol names retained for import compatibility (remapped to Monochrome Pro)
val LockCyan = Color(0xFFFAFAFA)
val OnLockCyan = Color(0xFF09090B)
val LockCyanContainer = Color(0xFF27272A)
val OnLockCyanContainer = Color(0xFFFAFAFA)

// Refined semantic colors (muted & professional)
val StatusActiveGreen = Color(0xFF22C55E)
val OnStatusActiveGreen = Color(0xFF052E16)
val StatusActiveContainer = Color(0xFF0D2316)

val StatusPendingAmber = Color(0xFFF59E0B)
val OnStatusPendingAmber = Color(0xFF261C0A)
val StatusPendingContainer = Color(0xFF261C0A)

val StatusFaultyRed = Color(0xFFEF4444)
val OnStatusFaultyRed = Color(0xFF2A1215)
val StatusFaultyContainer = Color(0xFF2A1215)

val StatusUnmappedGray = Color(0xFF52525B)
val StatusUnmappedContainer = Color(0xFF18181B)

fun statusColor(status: String?): Color = when (status) {
    ConnectionStatus.ACTIVE -> StatusActiveGreen
    ConnectionStatus.MAINTENANCE_PENDING -> StatusPendingAmber
    ConnectionStatus.FAULTY -> StatusFaultyRed
    else -> StatusUnmappedGray
}

fun statusContainerColor(status: String?): Color = when (status) {
    ConnectionStatus.ACTIVE -> StatusActiveContainer
    ConnectionStatus.MAINTENANCE_PENDING -> StatusPendingContainer
    ConnectionStatus.FAULTY -> StatusFaultyContainer
    else -> StatusUnmappedContainer
}

fun statusLabel(status: String?): String = when (status) {
    ConnectionStatus.ACTIVE -> "ACTIVE"
    ConnectionStatus.MAINTENANCE_PENDING -> "MAINT PENDING"
    ConnectionStatus.FAULTY -> "FAULTY"
    else -> "UNMAPPED"
}

fun statusDisplayLabel(status: String?): String = when (status) {
    ConnectionStatus.ACTIVE -> "Active"
    ConnectionStatus.MAINTENANCE_PENDING -> "Maintenance pending"
    ConnectionStatus.FAULTY -> "Faulty"
    else -> "Unmapped"
}
