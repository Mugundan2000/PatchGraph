package com.patchgraph.vision

import android.graphics.RectF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.opencv.core.CvType
import org.opencv.core.Mat

class PortProjectionTest {
    private val port = RectF(0.25f, 0.25f, 0.5f, 0.5f)

    @Test
    fun projectsVisibleSocket() {
        assertEquals(port, project())
    }

    @Test
    fun clipsBoxWhenItsCenterIsStillInFrame() {
        val expected = RectF(0.85f, 0.25f, 1f, 0.5f)
        assertEquals(expected, project(shiftX = 60.0))
    }

    @Test
    fun hidesBoxWhenItsCenterIsOutsideTheFrame() {
        assertNull(project(shiftX = 70.0))
    }

    @Test
    fun hidesCollapsedProjection() {
        assertNull(project(scaleY = 0.0))
    }

    private fun project(shiftX: Double = 0.0, scaleY: Double = 1.0): RectF? {
        assertTrue(OpenCvInitializer.ensureInitialized())
        val homography = Mat(3, 3, CvType.CV_64FC1)
        return try {
            homography.put(0, 0, 1.0, 0.0, shiftX, 0.0, scaleY, 0.0, 0.0, 0.0, 1.0)
            OrbHomographyTracker().projectNormalizedRect(homography, port, 100, 100, 100, 100)
        } finally {
            homography.release()
        }
    }
}
