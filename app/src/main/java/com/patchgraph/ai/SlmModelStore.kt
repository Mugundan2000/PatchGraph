package com.patchgraph.ai

import android.content.Context
import java.io.File

/**
 * Discovers offline `.litertlm` model weights stored in [Context.getFilesDir]
 * (either directly in filesDir or inside filesDir/models/).
 */
class SlmModelStore(
    private val context: Context
) {
    private val modelsDir: File = File(context.filesDir, MODELS_DIR_NAME).apply { mkdirs() }

    fun findAvailableModel(): File? {
        val candidates = buildList {
            modelsDir.listFiles()?.let { addAll(it) }
            context.filesDir.listFiles()?.let { addAll(it) }
        }
        return candidates
            .filter { it.isFile && it.extension.equals(LITERTLM_EXT, ignoreCase = true) && it.length() > 0L }
            .maxByOrNull { it.lastModified() }
    }

    fun getModelsDirectory(): File = modelsDir

    companion object {
        private const val MODELS_DIR_NAME = "models"
        private const val LITERTLM_EXT = "litertlm"
    }
}
