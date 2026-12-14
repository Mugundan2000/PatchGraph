package com.patchgraph.vision

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class HomographyEmaSmootherTest {

    @Test
    fun smoothMatrix_firstFrameReturnsInputUnchanged() {
        val smoother = HomographyEmaSmoother(alpha = 0.35)
        val first = doubleArrayOf(1.0, 0.0, 10.0, 0.0, 1.0, 20.0, 0.0, 0.0, 1.0)
        val out = smoother.smoothMatrix(first)
        assertArrayEquals(first, out, 1e-6)
    }

    @Test
    fun smoothMatrix_secondFrameAppliesEma035() {
        val smoother = HomographyEmaSmoother(alpha = 0.35)
        val first = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)
        val second = doubleArrayOf(1.0, 0.0, 100.0, 0.0, 1.0, 200.0, 0.0, 0.0, 1.0)
        smoother.smoothMatrix(first)
        val out = smoother.smoothMatrix(second)
        assertArrayEquals(
            doubleArrayOf(1.0, 0.0, 35.0, 0.0, 1.0, 70.0, 0.0, 0.0, 1.0),
            out,
            1e-6
        )
    }

    @Test
    fun reset_clearsHistory() {
        val smoother = HomographyEmaSmoother(alpha = 0.35)
        smoother.smoothMatrix(doubleArrayOf(1.0, 0.0, 100.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0))
        smoother.reset()
        val afterReset = doubleArrayOf(1.0, 0.0, 10.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)
        assertArrayEquals(afterReset, smoother.smoothMatrix(afterReset), 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsInvalidAlpha() {
        HomographyEmaSmoother(alpha = 0.0)
    }
}
