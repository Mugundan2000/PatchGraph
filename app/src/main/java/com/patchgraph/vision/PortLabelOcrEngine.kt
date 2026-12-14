package com.patchgraph.vision

import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RecognizedPortLabel(
    val label: String,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float
)

/**
 * Offline bundled ML Kit Text Recognition v2 Latin OCR engine for detecting
 * numbered patch panel port labels.
 */
class PortLabelOcrEngine(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun detectPortLabels(bitmap: Bitmap): List<RecognizedPortLabel> =
        withContext(defaultDispatcher) {
            val width = bitmap.width.coerceAtLeast(1).toFloat()
            val height = bitmap.height.coerceAtLeast(1).toFloat()
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            val result = suspendCancellableCoroutine { cont ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { text -> cont.resume(text) }
                    .addOnFailureListener { ex -> cont.resumeWithException(ex) }
            }

            val detected = mutableListOf<RecognizedPortLabel>()
            for (block in result.textBlocks) {
                for (line in block.lines) {
                    for (element in line.elements) {
                        val cleaned = normalizePortLabel(element.text) ?: continue
                        val box = element.boundingBox ?: continue
                        val rect = RectF(
                            (box.left / width).coerceIn(0f, 1f),
                            (box.top / height).coerceIn(0f, 1f),
                            (box.right / width).coerceIn(0f, 1f),
                            (box.bottom / height).coerceIn(0f, 1f)
                        )
                        detected.add(
                            RecognizedPortLabel(
                                label = cleaned,
                                normX = rect.left,
                                normY = rect.top,
                                normW = (rect.width()).coerceAtLeast(0.03f),
                                normH = (rect.height()).coerceAtLeast(0.03f)
                            )
                        )
                    }
                }
            }
            detected.distinctBy { it.label }
        }

    internal fun normalizePortLabel(rawText: String): String? {
        val trimmed = rawText.trim().uppercase()
        val match = PORT_NUMBER_REGEX.find(trimmed) ?: return null
        val number = match.groupValues[1].toIntOrNull() ?: return null
        if (number !in 1..96) return null
        return number.toString().padStart(2, '0')
    }

    fun close() {
        recognizer.close()
    }

    companion object {
        private val PORT_NUMBER_REGEX = Regex("^(?:P|PORT)?0?([1-9][0-9]?)$")
    }
}
