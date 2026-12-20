package com.patchgraph.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PatchGraphDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = OnAccentPrimary,
    primaryContainer = LockCyanContainer,
    onPrimaryContainer = OnLockCyanContainer,
    secondary = StatusActiveGreen,
    onSecondary = OnStatusActiveGreen,
    secondaryContainer = StatusActiveContainer,
    onSecondaryContainer = StatusActiveGreen,
    tertiary = StatusPendingAmber,
    onTertiary = OnStatusPendingAmber,
    tertiaryContainer = StatusPendingContainer,
    onTertiaryContainer = StatusPendingAmber,
    error = StatusFaultyRed,
    onError = OnStatusFaultyRed,
    errorContainer = StatusFaultyContainer,
    onErrorContainer = StatusFaultyRed,
    background = CharcoalBackground,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceElevated,
    surfaceContainerHigh = CharcoalSurfaceHigh,
    surfaceContainerHighest = CharcoalSurfaceHighest,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutlineSubtle
)

@Composable
fun PatchGraphTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PatchGraphDarkColorScheme,
        typography = PatchGraphTypography,
        shapes = PatchGraphShapes,
        content = content
    )
}
