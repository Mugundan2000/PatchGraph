package com.patchgraph.ui.workspace

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.TextPrimary
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point

internal fun projectOtherPortCenters(
    homography: Mat,
    ports: List<PortWithDetails>,
    targetPortId: String,
    refWidth: Int,
    refHeight: Int,
    frameWidth: Int,
    frameHeight: Int
): List<Offset> {
    val centers = ports.filter { it.port.portId != targetPortId }.map { detail ->
        val port = detail.port
        Point(
            ((port.normX + port.normW / 2f) * refWidth).toDouble(),
            ((port.normY + port.normH / 2f) * refHeight).toDouble()
        )
    }
    if (centers.isEmpty()) return emptyList()
    val source = MatOfPoint2f(*centers.toTypedArray())
    val projected = MatOfPoint2f()
    return try {
        Core.perspectiveTransform(source, projected, homography)
        projected.toArray().map { Offset(it.x.toFloat() / frameWidth, it.y.toFloat() / frameHeight) }
    } finally {
        source.release()
        projected.release()
    }
}

internal fun DrawScope.drawTargetPortIndicator(
    rect: Rect,
    label: String,
    textMeasurer: TextMeasurer,
    otherCenters: List<Offset>?
) {
    val shortSide = minOf(rect.width, rect.height)
    if (!shortSide.isFinite() || shortSide <= 0f) return

    val stroke = minOf(2.dp.toPx(), shortSide / 8f)
    val keyline = minOf(1.dp.toPx(), stroke / 2f)
    val outline = stroke + 2f * keyline
    val inset = outline / 2f
    val arm = (minOf(8.dp.toPx(), shortSide / 4f) - inset).coerceAtLeast(0f)
    val left = rect.left + inset
    val top = rect.top + inset
    val right = rect.right - inset
    val bottom = rect.bottom - inset
    val corners = Path().apply {
        moveTo(left, top + arm)
        lineTo(left, top)
        lineTo(left + arm, top)
        moveTo(right - arm, top)
        lineTo(right, top)
        lineTo(right, top + arm)
        moveTo(right, bottom - arm)
        lineTo(right, bottom)
        lineTo(right - arm, bottom)
        moveTo(left + arm, bottom)
        lineTo(left, bottom)
        lineTo(left, bottom - arm)
    }
    drawPath(corners, CharcoalBackground, style = Stroke(outline))
    drawPath(corners, LockCyan, style = Stroke(stroke))

    if (otherCenters == null || otherCenters.any { !it.x.isFinite() || !it.y.isFinite() }) return
    val text = textMeasurer.measure(
        label,
        style = TextStyle(color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
        softWrap = false
    )
    val padding = Offset(4.dp.toPx(), 2.dp.toPx())
    val labelSize = Size(text.size.width + padding.x * 2, text.size.height + padding.y * 2)
    val anchor = targetLabelAnchor(rect, labelSize, size, 4.dp.toPx(), otherCenters) ?: return
    drawRect(CharcoalBackground, topLeft = anchor, size = labelSize)
    drawText(text, topLeft = anchor + padding)
}

internal fun targetLabelAnchor(
    rect: Rect,
    labelSize: Size,
    canvas: Size,
    gap: Float,
    otherCenters: List<Offset>
): Offset? {
    if (labelSize.width > canvas.width || labelSize.height > canvas.height) return null
    val x = (rect.center.x - labelSize.width / 2f).coerceIn(0f, canvas.width - labelSize.width)
    val y = (rect.center.y - labelSize.height / 2f).coerceIn(0f, canvas.height - labelSize.height)
    return listOf(
        Offset(x, rect.top - gap - labelSize.height),
        Offset(x, rect.bottom + gap),
        Offset(rect.right + gap, y),
        Offset(rect.left - gap - labelSize.width, y)
    ).firstOrNull { anchor ->
        val label = Rect(anchor, labelSize)
        label.left >= 0f && label.top >= 0f &&
            label.right <= canvas.width && label.bottom <= canvas.height &&
            otherCenters.none { it.x in label.left..label.right && it.y in label.top..label.bottom }
    }
}
