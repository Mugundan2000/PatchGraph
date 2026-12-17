package com.patchgraph.data.storage

import android.content.Context
import com.patchgraph.vision.OpenCvInitializer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.core.CvType
import org.opencv.core.KeyPoint
import org.opencv.core.Mat
import org.opencv.core.Point
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class OrbFeatureData(
    val panelId: String,
    val keypoints: List<KeyPoint>,
    val descriptors: Mat
) {
    /**
     * Releases native OpenCV memory allocated for [descriptors].
     */
    fun release() {
        descriptors.release()
    }
}

/**
 * Binary serializer/deserializer for OpenCV ORB keypoints (x, y + keypoint attributes)
 * and descriptor [Mat] (rows, cols, type, raw bytes) stored under filesDir/orb/.
 */
class OrbFeatureStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val orbDir: File = File(context.filesDir, ORB_DIR_NAME).apply { mkdirs() }

    fun getOrbFile(panelId: String): File = File(orbDir, "$panelId.orb")

    suspend fun saveOrbFeatures(
        panelId: String,
        keypoints: List<KeyPoint>,
        descriptors: Mat
    ): String = withContext(ioDispatcher) {
        if (!orbDir.exists()) orbDir.mkdirs()
        val destFile = getOrbFile(panelId)
        val tmpFile = File(orbDir, "$panelId.orb.tmp")

        val contiguous = if (descriptors.isContinuous) descriptors else descriptors.clone()
        try {
            val rows = contiguous.rows()
            val cols = contiguous.cols()
            val type = contiguous.type()
            val byteCount = if (rows > 0 && cols > 0) {
                (contiguous.total() * contiguous.elemSize()).toInt()
            } else {
                0
            }
            val rawBytes = ByteArray(byteCount)
            if (byteCount > 0) {
                require(CvType.depth(type) == CvType.CV_8U || CvType.depth(type) == CvType.CV_8S) {
                    "Expected 8-bit descriptor Mat (e.g. ORB CV_8U), got CvType=$type"
                }
                contiguous.get(0, 0, rawBytes)
            }

            DataOutputStream(BufferedOutputStream(FileOutputStream(tmpFile))).use { out ->
                out.writeInt(MAGIC_HEADER)
                out.writeInt(FORMAT_VERSION)
                out.writeUTF(panelId)

                out.writeInt(keypoints.size)
                for (kp in keypoints) {
                    out.writeFloat(kp.pt.x.toFloat())
                    out.writeFloat(kp.pt.y.toFloat())
                    out.writeFloat(kp.size)
                    out.writeFloat(kp.angle)
                    out.writeFloat(kp.response)
                    out.writeInt(kp.octave)
                    out.writeInt(kp.class_id)
                }

                out.writeInt(rows)
                out.writeInt(cols)
                out.writeInt(type)
                out.writeInt(rawBytes.size)
                if (rawBytes.isNotEmpty()) {
                    out.write(rawBytes)
                }
                out.flush()
            }

            if (destFile.exists()) destFile.delete()
            check(tmpFile.renameTo(destFile)) {
                "Failed to finalize ORB feature file for $panelId"
            }
            destFile.absolutePath
        } finally {
            if (contiguous !== descriptors) {
                contiguous.release()
            }
        }
    }

    suspend fun loadOrbFeatures(orbDataPath: String): OrbFeatureData? = withContext(ioDispatcher) {
        if (orbDataPath.isBlank()) return@withContext null
        val file = File(orbDataPath)
        if (!file.exists()) return@withContext null
        if (!OpenCvInitializer.ensureInitialized()) return@withContext null

        DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
            val magic = input.readInt()
            require(magic == MAGIC_HEADER) { "Invalid ORB feature header: $magic" }
            val version = input.readInt()
            require(version == FORMAT_VERSION) { "Unsupported ORB format version: $version" }

            val panelId = input.readUTF()
            val keypointCount = input.readInt()
            val keypoints = ArrayList<KeyPoint>(keypointCount)
            repeat(keypointCount) {
                val x = input.readFloat()
                val y = input.readFloat()
                val size = input.readFloat()
                val angle = input.readFloat()
                val response = input.readFloat()
                val octave = input.readInt()
                val classId = input.readInt()
                val kp = KeyPoint(x, y, size, angle, response, octave, classId)
                kp.pt = Point(x.toDouble(), y.toDouble())
                keypoints.add(kp)
            }

            val rows = input.readInt()
            val cols = input.readInt()
            val type = input.readInt()
            val byteCount = input.readInt()
            val rawBytes = ByteArray(byteCount)
            if (byteCount > 0) {
                input.readFully(rawBytes)
            }

            val mat = if (rows > 0 && cols > 0) {
                Mat(rows, cols, type).apply {
                    if (rawBytes.isNotEmpty()) {
                        put(0, 0, rawBytes)
                    }
                }
            } else {
                Mat()
            }

            OrbFeatureData(
                panelId = panelId,
                keypoints = keypoints,
                descriptors = mat
            )
        }
    }

    suspend fun deleteOrbFeatures(panelId: String): Boolean = withContext(ioDispatcher) {
        val file = getOrbFile(panelId)
        !file.exists() || file.delete()
    }

    companion object {
        private const val ORB_DIR_NAME = "orb"
        private const val MAGIC_HEADER = 0x50474F52 // "PGOR"
        private const val FORMAT_VERSION = 1
    }
}
