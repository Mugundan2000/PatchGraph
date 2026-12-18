package com.patchgraph.ui.workspace

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.patchgraph.data.db.PortEntity
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.vision.OpenCvInitializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.opencv.core.CvType
import org.opencv.core.Mat

class TargetPortIndicatorTest {
    private val rect = Rect(30f, 40f, 70f, 64f)
    private val canvas = Size(100f, 100f)
    private val label = Size(20f, 14f)

    @Test
    fun fourCornersLeaveSocketCenterAndNeighborUntouched() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val density = Density(1f)
        val measurer = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), canvas) {
            drawTargetPortIndicator(rect, "02", measurer, listOf(Offset(10f, 52f), Offset(90f, 52f)))
        }
        for (corner in listOf(33 to 42, 66 to 42, 33 to 61, 66 to 61)) {
            assertEquals(LockCyan.toArgb(), bitmap.getPixel(corner.first, corner.second))
        }
        assertEquals(0, bitmap.getPixel(50, 52)) // Socket center
        assertEquals(0, bitmap.getPixel(50, 42)) // No full-width top edge
        assertEquals(0, bitmap.getPixel(10, 52))
        assertEquals(0, bitmap.getPixel(90, 52))
        assertTrue(bitmap.getPixel(50, 20) != 0) // Label is above the socket
    }

    @Test
    fun labelChoosesAnAlternateSideAndNeverCoversAnotherCenter() {
        assertEquals(Offset(40f, 22f), targetLabelAnchor(rect, label, canvas, 4f, emptyList()))
        assertEquals(
            Offset(40f, 68f),
            targetLabelAnchor(rect, label, canvas, 4f, listOf(Offset(50f, 28f)))
        )
        assertEquals(
            Offset(40f, 26f),
            targetLabelAnchor(Rect(30f, 2f, 70f, 22f), label, canvas, 4f, emptyList())
        )
        assertNull(
            targetLabelAnchor(rect, label, canvas, 4f, listOf(
                Offset(50f, 28f), Offset(50f, 74f), Offset(80f, 52f), Offset(20f, 52f)
            ))
        )
    }

    @Test
    fun neighboringCentersUseTheSameHomographyAndExcludeTheTarget() {
        assertTrue(OpenCvInitializer.ensureInitialized())
        val ports = listOf(
            PortWithDetails(PortEntity("02", "panel", "02", 0.1f, 0.2f, 0.1f, 0.1f), null, emptyList()),
            PortWithDetails(PortEntity("03", "panel", "03", 0.5f, 0.2f, 0.1f, 0.1f), null, emptyList())
        )
        val homography = Mat(3, 3, CvType.CV_64FC1)
        try {
            homography.put(0, 0, 1.0, 0.0, 10.0, 0.0, 1.0, 5.0, 0.0, 0.0, 1.0)
            val centers = projectOtherPortCenters(homography, ports, "02", 100, 100, 100, 100)
            assertEquals(1, centers.size)
            assertEquals(0.65f, centers.single().x, 0.001f)
            assertEquals(0.30f, centers.single().y, 0.001f)
        } finally {
            homography.release()
        }
    }
}
