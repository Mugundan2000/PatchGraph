package com.patchgraph.ui.workspace

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import com.patchgraph.ui.theme.TextPrimary

internal fun DrawScope.drawPortOverlayLabel(textMeasurer: TextMeasurer, text: String, topLeft: Offset) {
    // Compose measures text against the canvas area remaining after this origin.
    if (topLeft.x !in 0f..<size.width || topLeft.y !in 0f..<size.height) return
    drawText(textMeasurer, text = text, topLeft = topLeft, style = TextStyle(color = TextPrimary, fontSize = 9.sp))
}
