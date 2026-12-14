package com.patchgraph.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PatchGraphDarkColorScheme = darkColorScheme(
    primary = LockCyan,
    onPrimary = Color(0xFF002026),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = LockCyan,
    secondary = StatusActiveGreen,
    onSecondary = Color(0xFF00210E),
    tertiary = StatusPendingAmber,
    onTertiary = Color(0xFF261900),
    error = StatusFaultyRed,
    onError = Color(0xFF2E0000),
    background = CharcoalBackground,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = CharcoalSurfaceElevated,
    surfaceContainerHigh = CharcoalSurfaceHigh,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutline
)

@Composable
fun PatchGraphTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PatchGraphDarkColorScheme,
        typography = PatchGraphTypography,
        content = content
    )
}
