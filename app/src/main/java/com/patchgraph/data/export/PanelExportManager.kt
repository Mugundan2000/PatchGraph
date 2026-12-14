package com.patchgraph.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.patchgraph.data.db.PanelDao
import com.patchgraph.data.db.PortDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Serializable
data class ExportBundleDto(
    val exportedAt: Long,
    val appVersion: String = "1.0.0",
    val panels: List<ExportPanelDto>
)

@Serializable
data class ExportPanelDto(
    val panelId: String,
    val name: String,
    val location: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val createdAt: Long,
    val ports: List<ExportPortDto>
)

@Serializable
data class ExportPortDto(
    val portId: String,
    val label: String,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float,
    val destination: String,
    val cableTag: String,
    val status: String,
    val maintenanceLogs: List<ExportMaintenanceLogDto>
)

@Serializable
data class ExportMaintenanceLogDto(
    val logId: String,
    val note: String,
    val isResolved: Boolean,
    val createdAt: Long
)

/**
 * Offline JSON and ZIP export builder using Android [FileProvider] for sharing
 * rack maps, connection logs, reference images, and ORB descriptors without network access.
 */
class PanelExportManager(
    private val context: Context,
    private val panelDao: PanelDao,
    private val portDao: PortDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val json = Json { prettyPrint = true }
    private val exportsDir: File = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }

    suspend fun exportJson(panelId: String? = null): File = withContext(ioDispatcher) {
        if (!exportsDir.exists()) exportsDir.mkdirs()
        val bundle = buildBundle(panelId)
        val outFile = File(exportsDir, "patchgraph_export_${System.currentTimeMillis()}.json")
        outFile.writeText(json.encodeToString(bundle))
        outFile
    }

    suspend fun exportZip(panelId: String? = null): File = withContext(ioDispatcher) {
        if (!exportsDir.exists()) exportsDir.mkdirs()
        val panels = if (panelId != null) {
            listOfNotNull(panelDao.getPanel(panelId))
        } else {
            panelDao.getAllPanels()
        }
        val bundle = buildBundle(panelId)
        val zipFile = File(exportsDir, "patchgraph_bundle_${System.currentTimeMillis()}.zip")

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            zos.putNextEntry(ZipEntry("patchgraph.json"))
            zos.write(json.encodeToString(bundle).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            for (panel in panels) {
                addFileEntryIfExists(zos, panel.imagePath, "assets/${panel.panelId}.jpg")
                addFileEntryIfExists(zos, panel.orbDataPath, "assets/${panel.panelId}.orb")
            }
        }
        zipFile
    }

    fun getShareUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createShareIntent(file: File, mimeType: String): Intent {
        val uri = getShareUri(file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private suspend fun buildBundle(panelId: String?): ExportBundleDto {
        val panels = if (panelId != null) {
            listOfNotNull(panelDao.getPanel(panelId))
        } else {
            panelDao.getAllPanels()
        }
        val panelDtos = panels.map { panel ->
            val portDetails = portDao.getPortDetailsForPanel(panel.panelId)
            ExportPanelDto(
                panelId = panel.panelId,
                name = panel.name,
                location = panel.location,
                imageWidth = panel.imageWidth,
                imageHeight = panel.imageHeight,
                createdAt = panel.createdAt,
                ports = portDetails.map { detail ->
                    ExportPortDto(
                        portId = detail.port.portId,
                        label = detail.port.label,
                        normX = detail.port.normX,
                        normY = detail.port.normY,
                        normW = detail.port.normW,
                        normH = detail.port.normH,
                        destination = detail.connection?.destination.orEmpty(),
                        cableTag = detail.connection?.cableTag.orEmpty(),
                        status = detail.connection?.status ?: "UNMAPPED",
                        maintenanceLogs = detail.maintenanceLogs.map { log ->
                            ExportMaintenanceLogDto(
                                logId = log.logId,
                                note = log.note,
                                isResolved = log.isResolved,
                                createdAt = log.createdAt
                            )
                        }
                    )
                }
            )
        }
        return ExportBundleDto(
            exportedAt = System.currentTimeMillis(),
            panels = panelDtos
        )
    }

    private fun addFileEntryIfExists(zos: ZipOutputStream, path: String, entryName: String) {
        if (path.isBlank()) return
        val file = File(path)
        if (!file.exists() || !file.isFile) return
        zos.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zos)
        }
        zos.closeEntry()
    }

    companion object {
        private const val EXPORTS_DIR = "exports"
    }
}
