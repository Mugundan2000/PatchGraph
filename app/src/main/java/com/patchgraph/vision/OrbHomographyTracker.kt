package com.patchgraph.vision

import android.graphics.Bitmap
import android.graphics.RectF
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.Utils
import org.opencv.calib3d.Calib3d
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.DMatch
import org.opencv.core.KeyPoint
import org.opencv.core.Mat
import org.opencv.core.MatOfDMatch
import org.opencv.core.MatOfKeyPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.features2d.DescriptorMatcher
import org.opencv.features2d.ORB
import org.opencv.imgproc.Imgproc
import java.nio.ByteBuffer

data class ExtractedOrbFeatures(
    val keypoints: List<KeyPoint>,
    val descriptors: Mat
) {
    fun release() {
        descriptors.release()
    }
}

data class HomographyMatchResult(
    val isLocked: Boolean,
    val goodMatchCount: Int,
    val inlierCount: Int,
    val homography: Mat?,
    val processingTimeMs: Long = 0L
) {
    fun release() {
        homography?.release()
    }
}

/**
 * Extracts ORB descriptors and estimates 2D planar homography between a live camera
 * Y-plane grayscale frame (or Bitmap) and a stored reference panel using RANSAC.
 * Runs strictly off Dispatchers.Main.
 */
class OrbHomographyTracker(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun extractFeatures(
        bitmap: Bitmap,
        maxFeatures: Int = 1000
    ): ExtractedOrbFeatures = withContext(defaultDispatcher) {
        check(OpenCvInitializer.ensureInitialized()) { "OpenCV native initialization failed" }

        val rgba = Mat()
        val gray = Mat()
        try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            extractFeaturesFromGray(gray, maxFeatures)
        } finally {
            rgba.release()
            gray.release()
        }
    }

    /**
     * Copies CameraX ImageProxy Y-plane bytes directly into a grayscale OpenCV Mat,
     * respecting rowStride padding and optional sensor rotation degrees (0, 90, 180, 270).
     */
    fun extractGrayMatFromYPlane(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        rotationDegrees: Int = 0
    ): Mat {
        check(OpenCvInitializer.ensureInitialized()) { "OpenCV native initialization failed" }
        yBuffer.rewind()
        val gray = Mat(height, width, CvType.CV_8UC1)
        if (rowStride == width) {
            val bytes = ByteArray(width * height)
            yBuffer.get(bytes)
            gray.put(0, 0, bytes)
        } else {
            val rowBytes = ByteArray(rowStride)
            val dest = ByteArray(width * height)
            for (row in 0 until height) {
                val remaining = yBuffer.remaining()
                if (remaining <= 0) break
                val toRead = minOf(rowStride, remaining)
                yBuffer.get(rowBytes, 0, toRead)
                System.arraycopy(rowBytes, 0, dest, row * width, minOf(width, toRead))
            }
            gray.put(0, 0, dest)
        }

        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        if (normalizedRot == 0) return gray

        val rotated = Mat()
        val rotateCode = when (normalizedRot) {
            90 -> Core.ROTATE_90_CLOCKWISE
            180 -> Core.ROTATE_180
            270 -> Core.ROTATE_90_COUNTERCLOCKWISE
            else -> {
                rotated.release()
                return gray
            }
        }
        Core.rotate(gray, rotated, rotateCode)
        gray.release()
        return rotated
    }

    suspend fun estimateHomographyFromYPlane(
        refKeypoints: List<KeyPoint>,
        refDescriptors: Mat,
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        rotationDegrees: Int,
        ratioThreshold: Float = 0.75f,
        minInliers: Int = 12
    ): HomographyMatchResult = withContext(defaultDispatcher) {
        val gray = extractGrayMatFromYPlane(
            yBuffer = ByteBuffer.wrap(yBytes),
            width = width,
            height = height,
            rowStride = rowStride,
            rotationDegrees = rotationDegrees
        )
        try {
            estimateHomographyFromGray(
                refKeypoints = refKeypoints,
                refDescriptors = refDescriptors,
                grayFrame = gray,
                ratioThreshold = ratioThreshold,
                minInliers = minInliers
            )
        } finally {
            gray.release()
        }
    }

    suspend fun estimateHomography(
        refKeypoints: List<KeyPoint>,
        refDescriptors: Mat,
        frameBitmap: Bitmap,
        ratioThreshold: Float = 0.75f,
        minInliers: Int = 12
    ): HomographyMatchResult = withContext(defaultDispatcher) {
        check(OpenCvInitializer.ensureInitialized()) { "OpenCV native initialization failed" }
        val rgba = Mat()
        val gray = Mat()
        try {
            Utils.bitmapToMat(frameBitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            estimateHomographyFromGray(
                refKeypoints = refKeypoints,
                refDescriptors = refDescriptors,
                grayFrame = gray,
                ratioThreshold = ratioThreshold,
                minInliers = minInliers
            )
        } finally {
            rgba.release()
            gray.release()
        }
    }

    private fun extractFeaturesFromGray(
        gray: Mat,
        maxFeatures: Int
    ): ExtractedOrbFeatures {
        val keypointsMat = MatOfKeyPoint()
        val descriptors = Mat()
        val mask = Mat()
        val orb = ORB.create(maxFeatures)
        return try {
            orb.detectAndCompute(gray, mask, keypointsMat, descriptors)
            ExtractedOrbFeatures(
                keypoints = keypointsMat.toList(),
                descriptors = descriptors
            )
        } finally {
            keypointsMat.release()
            mask.release()
        }
    }

    private fun estimateHomographyFromGray(
        refKeypoints: List<KeyPoint>,
        refDescriptors: Mat,
        grayFrame: Mat,
        ratioThreshold: Float,
        minInliers: Int
    ): HomographyMatchResult {
        val startNs = System.nanoTime()
        if (refKeypoints.isEmpty() || refDescriptors.empty() || grayFrame.empty()) {
            return HomographyMatchResult(false, 0, 0, null, 0L)
        }

        val frameFeatures = extractFeaturesFromGray(grayFrame, maxFeatures = 800)
        val matcher = DescriptorMatcher.create(DescriptorMatcher.BRUTEFORCE_HAMMING)
        val knnMatches = ArrayList<MatOfDMatch>()
        try {
            if (frameFeatures.keypoints.size < 4 || frameFeatures.descriptors.empty()) {
                val elapsed = (System.nanoTime() - startNs) / 1_000_000L
                return HomographyMatchResult(false, 0, 0, null, elapsed)
            }
            matcher.knnMatch(refDescriptors, frameFeatures.descriptors, knnMatches, 2)

            val goodMatches = ArrayList<DMatch>()
            for (matchPair in knnMatches) {
                val array = matchPair.toArray()
                if (array.size >= 2 && array[0].distance < ratioThreshold * array[1].distance) {
                    goodMatches.add(array[0])
                }
                matchPair.release()
            }

            if (goodMatches.size < minInliers) {
                val elapsed = (System.nanoTime() - startNs) / 1_000_000L
                return HomographyMatchResult(false, goodMatches.size, 0, null, elapsed)
            }

            val refPoints = goodMatches.map { refKeypoints[it.queryIdx].pt }
            val framePoints = goodMatches.map { frameFeatures.keypoints[it.trainIdx].pt }

            val srcMat = MatOfPoint2f(*refPoints.toTypedArray())
            val dstMat = MatOfPoint2f(*framePoints.toTypedArray())
            val inlierMask = Mat()
            try {
                val homography = Calib3d.findHomography(
                    srcMat,
                    dstMat,
                    Calib3d.RANSAC,
                    5.0,
                    inlierMask
                )
                if (homography.empty()) {
                    homography.release()
                    val elapsed = (System.nanoTime() - startNs) / 1_000_000L
                    return HomographyMatchResult(false, goodMatches.size, 0, null, elapsed)
                }

                var inliers = 0
                val maskBytes = ByteArray(inlierMask.rows())
                if (maskBytes.isNotEmpty()) {
                    inlierMask.get(0, 0, maskBytes)
                    inliers = maskBytes.count { it.toInt() != 0 }
                }

                val elapsed = (System.nanoTime() - startNs) / 1_000_000L
                val locked = inliers >= minInliers
                if (!locked) {
                    homography.release()
                    return HomographyMatchResult(false, goodMatches.size, inliers, null, elapsed)
                }

                return HomographyMatchResult(
                    isLocked = true,
                    goodMatchCount = goodMatches.size,
                    inlierCount = inliers,
                    homography = homography,
                    processingTimeMs = elapsed
                )
            } finally {
                srcMat.release()
                dstMat.release()
                inlierMask.release()
            }
        } finally {
            frameFeatures.release()
        }
    }

    /**
     * Projects a reference port box into the live frame and clips it if its center is visible.
     */
    fun projectNormalizedRect(
        homography: Mat,
        normRect: RectF,
        refWidth: Int,
        refHeight: Int,
        frameWidth: Int,
        frameHeight: Int
    ): RectF? {
        if (homography.empty() || refWidth <= 0 || refHeight <= 0 || frameWidth <= 0 || frameHeight <= 0) {
            return null
        }
        val corners = MatOfPoint2f(
            Point((normRect.left * refWidth).toDouble(), (normRect.top * refHeight).toDouble()),
            Point((normRect.right * refWidth).toDouble(), (normRect.top * refHeight).toDouble()),
            Point((normRect.right * refWidth).toDouble(), (normRect.bottom * refHeight).toDouble()),
            Point((normRect.left * refWidth).toDouble(), (normRect.bottom * refHeight).toDouble())
        )
        val projected = MatOfPoint2f()
        return try {
            Core.perspectiveTransform(corners, projected, homography)
            val pts = projected.toArray()
            if (pts.size < 4) return null
            val minX = pts.minOf { it.x }.toFloat() / frameWidth
            val maxX = pts.maxOf { it.x }.toFloat() / frameWidth
            val minY = pts.minOf { it.y }.toFloat() / frameHeight
            val maxY = pts.maxOf { it.y }.toFloat() / frameHeight
            val rect = RectF(minX, minY, maxX, maxY)
            if (rect.isEmpty || rect.centerX() !in 0f..1f || rect.centerY() !in 0f..1f) return null
            if (rect.intersect(0f, 0f, 1f, 1f)) rect else null
        } finally {
            corners.release()
            projected.release()
        }
    }
}
