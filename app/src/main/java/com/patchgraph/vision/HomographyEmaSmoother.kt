package com.patchgraph.vision

/**
 * Exponential Moving Average (EMA) smoother for 2D planar homography matrices
 * (row-major 3x3 = 9 doubles) and normalized overlay coordinates.
 * Default alpha = 0.35 balances responsiveness and jitter suppression in dim racks.
 */
class HomographyEmaSmoother(
    val alpha: Double = DEFAULT_ALPHA
) {
    private var previousMatrix: DoubleArray? = null

    init {
        require(alpha > 0.0 && alpha <= 1.0) { "EMA alpha must be in (0.0, 1.0], got $alpha" }
    }

    fun smoothMatrix(current: DoubleArray): DoubleArray {
        require(current.size == MATRIX_SIZE) { "Expected 9-element 3x3 matrix, got ${current.size}" }
        val prev = previousMatrix
        if (prev == null) {
            val copy = current.copyOf()
            previousMatrix = copy
            return copy.copyOf()
        }
        val smoothed = DoubleArray(MATRIX_SIZE) { idx ->
            alpha * current[idx] + (1.0 - alpha) * prev[idx]
        }
        // Keep bottom-right projective scale normalized at 1.0 when non-zero
        val scale = smoothed[8]
        if (kotlin.math.abs(scale) > 1e-6) {
            for (i in 0 until MATRIX_SIZE) {
                smoothed[i] /= scale
            }
        }
        previousMatrix = smoothed
        return smoothed.copyOf()
    }

    fun reset() {
        previousMatrix = null
    }

    companion object {
        const val DEFAULT_ALPHA = 0.35
        private const val MATRIX_SIZE = 9
    }
}
