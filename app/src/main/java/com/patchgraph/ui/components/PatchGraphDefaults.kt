package com.patchgraph.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.CharcoalSurfaceHigh
import com.patchgraph.ui.theme.LockCyanContainer
import com.patchgraph.ui.theme.LuminousBorderBottom
import com.patchgraph.ui.theme.LuminousBorderTop
import com.patchgraph.ui.theme.LuminousCardBottom
import com.patchgraph.ui.theme.LuminousCardTop
import com.patchgraph.ui.theme.LuminousCtaEnd
import com.patchgraph.ui.theme.LuminousCtaStart
import com.patchgraph.ui.theme.OnAccentPrimary
import com.patchgraph.ui.theme.OnLockCyanContainer
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.TextTertiary

/**
 * Centralized Material 3 defaults and Obsidian & Titanium matte graphite surface modifiers.
 */
object PatchGraphDefaults {
    fun specularBorderBrush(
        topColor: Color = LuminousBorderTop,
        bottomColor: Color = LuminousBorderBottom
    ): Brush = Brush.verticalGradient(
        colors = listOf(topColor, bottomColor)
    )

    fun luminousCtaBrush(): Brush = Brush.horizontalGradient(
        colors = listOf(LuminousCtaStart, LuminousCtaEnd)
    )

    @Composable
    fun textFieldColors(accent: Color = AccentPrimary): TextFieldColors =
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            unfocusedBorderColor = CharcoalOutlineSubtle,
            disabledBorderColor = CharcoalOutlineSubtle,
            focusedContainerColor = CharcoalSurfaceElevated,
            unfocusedContainerColor = CharcoalSurfaceElevated,
            disabledContainerColor = CharcoalSurfaceElevated,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedLabelColor = accent,
            unfocusedLabelColor = TextSecondary,
            focusedPlaceholderColor = TextTertiary,
            unfocusedPlaceholderColor = TextTertiary,
            cursorColor = accent
        )

    @Composable
    fun filterChipColors(
        selectedContainerColor: Color = LockCyanContainer,
        selectedContentColor: Color = OnLockCyanContainer
    ): SelectableChipColors = FilterChipDefaults.filterChipColors(
        containerColor = CharcoalSurfaceElevated,
        labelColor = TextSecondary,
        iconColor = TextSecondary,
        selectedContainerColor = selectedContainerColor,
        selectedLabelColor = selectedContentColor,
        selectedLeadingIconColor = selectedContentColor
    )

    @Composable
    fun filterChipBorder(
        selected: Boolean,
        selectedColor: Color = AccentPrimary.copy(alpha = 0.5f)
    ): BorderStroke = BorderStroke(
        width = 1.dp,
        color = if (selected) selectedColor else CharcoalOutlineSubtle
    )

    @Composable
    fun primaryButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = AccentPrimary,
        contentColor = OnAccentPrimary,
        disabledContainerColor = CharcoalSurfaceHigh,
        disabledContentColor = TextTertiary
    )

    @Composable
    fun secondaryButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = CharcoalSurfaceHigh,
        contentColor = TextPrimary,
        disabledContainerColor = CharcoalSurfaceElevated,
        disabledContentColor = TextTertiary
    )
}

/**
 * Flat, crisp matte graphite card surface with a subtle neutral 1.dp hairline.
 * Uses pure GPU gradient fills/strokes (zero real-time blur cost, zero cyan tint).
 */
fun Modifier.luminousCardSurface(
    shape: Shape,
    topColor: Color = LuminousCardTop,
    bottomColor: Color = LuminousCardBottom,
    borderWidth: Dp = 1.dp,
    accentBorderColor: Color? = null
): Modifier {
    val backgroundBrush = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
    val borderBrush = if (accentBorderColor != null) {
        Brush.verticalGradient(
            colors = listOf(accentBorderColor, accentBorderColor.copy(alpha = 0.65f))
        )
    } else {
        PatchGraphDefaults.specularBorderBrush()
    }
    return this
        .clip(shape)
        .background(brush = backgroundBrush, shape = shape)
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

/**
 * Pure OLED black neutral monochrome backdrop (zero cyan wash).
 * Never apply over live CameraX previews.
 */
fun Modifier.luminousAmbientBackdrop(
    baseColor: Color = CharcoalBackground,
    glowColor: Color = Color(0x06FFFFFF)
): Modifier = this
    .background(baseColor)
    .drawBehind {
        if (glowColor.alpha <= 0f) return@drawBehind
        val radius = size.width * 0.95f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = Offset(x = size.width * 0.25f, y = -radius * 0.12f),
                radius = radius
            )
        )
    }

/**
 * Precision industrial monochrome dot-matrix grid behind the top 220dp of non-camera screens.
 * Never apply over live CameraX previews.
 */
fun Modifier.blueprintDotGrid(
    dotColor: Color = Color(0x09FFFFFF),
    spacing: Dp = 18.dp,
    fadeHeight: Dp = 220.dp
): Modifier = this.drawBehind {
    val stepPx = spacing.toPx()
    val maxFadeY = fadeHeight.toPx().coerceAtMost(size.height)
    if (stepPx <= 0f || maxFadeY <= 0f) return@drawBehind
    val dotRadius = 0.9.dp.toPx()
    val startX = stepPx * 0.5f
    var y = stepPx * 0.5f
    while (y < maxFadeY) {
        val fadeFactor = (1f - y / maxFadeY).coerceIn(0f, 1f)
        val rowAlpha = dotColor.alpha * fadeFactor
        if (rowAlpha > 0.002f) {
            val rowColor = dotColor.copy(alpha = rowAlpha)
            var x = startX
            while (x < size.width) {
                drawCircle(
                    color = rowColor,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
                x += stepPx
            }
        }
        y += stepPx
    }
}
