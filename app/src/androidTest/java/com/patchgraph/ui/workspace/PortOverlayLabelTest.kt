package com.patchgraph.ui.workspace

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortOverlayLabelTest {
    @Test
    fun skipsLabelsAtAndBeyondViewportEdges() {
        assertFalse(drawLabels(listOf(
            Offset(50f, 137f), Offset(100f, 50f), Offset(137f, 50f), Offset(-1f, 50f), Offset(50f, -1f)
        )))
    }

    @Test
    fun stillDrawsInFrameLabelAfterAnOffscreenLabel() {
        assertTrue(drawLabels(listOf(Offset(137f, 50f), Offset(50f, 50f))))
    }

    private fun drawLabels(positions: List<Offset>): Boolean {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val density = Density(1f)
        val textMeasurer = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), Size(100f, 100f)) {
            for (position in positions) {
                drawPortOverlayLabel(textMeasurer, "12", position)
            }
        }
        val pixels = IntArray(100 * 100)
        bitmap.getPixels(pixels, 0, 100, 0, 0, 100, 100)
        return pixels.any { it != 0 }
    }
}
