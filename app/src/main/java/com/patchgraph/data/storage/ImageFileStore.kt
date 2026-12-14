package com.patchgraph.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Persists reference panel photos under [Context.getFilesDir]/panels/.
 */
class ImageFileStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val panelsDir: File = File(context.filesDir, PANELS_DIR_NAME).apply { mkdirs() }

    fun getPanelImageFile(panelId: String): File = File(panelsDir, "$panelId.jpg")

    suspend fun savePanelBitmap(
        panelId: String,
        bitmap: Bitmap,
        quality: Int = 92
    ): String = withContext(ioDispatcher) {
        if (!panelsDir.exists()) panelsDir.mkdirs()
        val destFile = getPanelImageFile(panelId)
        val tmpFile = File(panelsDir, "$panelId.jpg.tmp")
        FileOutputStream(tmpFile).use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                "Failed to compress panel image for $panelId"
            }
            out.flush()
        }
        if (destFile.exists()) destFile.delete()
        check(tmpFile.renameTo(destFile)) {
            "Failed to finalize panel image file for $panelId"
        }
        destFile.absolutePath
    }

    suspend fun copyPanelImage(
        panelId: String,
        sourceFile: File
    ): String = withContext(ioDispatcher) {
        if (!panelsDir.exists()) panelsDir.mkdirs()
        val destFile = getPanelImageFile(panelId)
        sourceFile.copyTo(destFile, overwrite = true)
        destFile.absolutePath
    }

    suspend fun loadPanelBitmap(imagePath: String): Bitmap? = withContext(ioDispatcher) {
        if (imagePath.isBlank()) return@withContext null
        val file = File(imagePath)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun deletePanelImage(panelId: String): Boolean = withContext(ioDispatcher) {
        val file = getPanelImageFile(panelId)
        !file.exists() || file.delete()
    }

    companion object {
        private const val PANELS_DIR_NAME = "panels"
    }
}
