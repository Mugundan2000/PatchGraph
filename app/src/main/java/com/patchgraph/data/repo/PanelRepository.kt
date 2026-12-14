package com.patchgraph.data.repo

import androidx.room.withTransaction
import com.patchgraph.data.db.ConnectionEntity
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.MaintenanceLogEntity
import com.patchgraph.data.db.PanelDao
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.data.db.PatchGraphDatabase
import com.patchgraph.data.db.PortDao
import com.patchgraph.data.db.PortEntity
import com.patchgraph.data.db.PortSearchFtsEntity
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.data.db.SearchDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class PanelRepository(
    private val database: PatchGraphDatabase,
    private val panelDao: PanelDao,
    private val portDao: PortDao,
    private val searchDao: SearchDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun observePanels(): Flow<List<PanelEntity>> = panelDao.observePanels()

    fun observePanel(panelId: String): Flow<PanelEntity?> = panelDao.observePanel(panelId)

    fun observePortsForPanel(panelId: String): Flow<List<PortWithDetails>> =
        portDao.observePortDetailsForPanel(panelId)

    fun observePortDetail(portId: String): Flow<PortWithDetails?> =
        portDao.observePortDetail(portId)

    suspend fun getPanel(panelId: String): PanelEntity? = withContext(ioDispatcher) {
        panelDao.getPanel(panelId)
    }

    suspend fun getAllPanels(): List<PanelEntity> = withContext(ioDispatcher) {
        panelDao.getAllPanels()
    }

    suspend fun getPortDetail(portId: String): PortWithDetails? = withContext(ioDispatcher) {
        portDao.getPortDetail(portId)
    }

    suspend fun savePanelWithPorts(
        panel: PanelEntity,
        ports: List<PortEntity>
    ) = withContext(ioDispatcher) {
        database.withTransaction {
            panelDao.upsertPanel(panel)
            portDao.upsertPorts(ports)
            searchDao.deleteFtsForPanel(panel.panelId)
            val details = portDao.getPortDetailsForPanel(panel.panelId)
            searchDao.insertFtsEntries(details.map { it.toFtsEntity(panel.name) })
        }
    }

    suspend fun updateConnection(
        portId: String,
        destination: String,
        cableTag: String,
        status: String
    ) = withContext(ioDispatcher) {
        database.withTransaction {
            val port = portDao.getPort(portId) ?: return@withTransaction
            val existing = portDao.getPortDetail(portId)?.connection
            val connection = ConnectionEntity(
                connectionId = existing?.connectionId ?: UUID.randomUUID().toString(),
                portId = portId,
                destination = destination.trim(),
                cableTag = cableTag.trim(),
                status = status,
                updatedAt = System.currentTimeMillis()
            )
            portDao.upsertConnection(connection)
            syncPortFts(port.panelId, portId)
        }
    }

    suspend fun addMaintenanceLog(
        portId: String,
        note: String,
        markPendingIfActive: Boolean = true
    ) = withContext(ioDispatcher) {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return@withContext
        database.withTransaction {
            val port = portDao.getPort(portId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val log = MaintenanceLogEntity(
                logId = UUID.randomUUID().toString(),
                portId = portId,
                note = trimmed,
                isResolved = false,
                createdAt = now
            )
            portDao.upsertMaintenanceLog(log)
            if (markPendingIfActive) {
                val existing = portDao.getPortDetail(portId)?.connection
                if (existing != null && existing.status == ConnectionStatus.ACTIVE) {
                    portDao.upsertConnection(
                        existing.copy(
                            status = ConnectionStatus.MAINTENANCE_PENDING,
                            updatedAt = now
                        )
                    )
                }
            }
            syncPortFts(port.panelId, portId)
        }
    }

    suspend fun setMaintenanceLogResolved(
        logId: String,
        portId: String,
        resolved: Boolean
    ) = withContext(ioDispatcher) {
        database.withTransaction {
            val port = portDao.getPort(portId) ?: return@withTransaction
            portDao.setMaintenanceResolved(logId, resolved)
            syncPortFts(port.panelId, portId)
        }
    }

    suspend fun deletePanel(panelId: String) = withContext(ioDispatcher) {
        database.withTransaction {
            searchDao.deleteFtsForPanel(panelId)
            panelDao.deletePanel(panelId)
        }
    }

    private suspend fun syncPortFts(panelId: String, portId: String) {
        val panel = panelDao.getPanel(panelId) ?: return
        val detail = portDao.getPortDetail(portId) ?: return
        searchDao.deleteFtsForPort(portId)
        searchDao.insertFtsEntry(detail.toFtsEntity(panel.name))
    }

    private fun PortWithDetails.toFtsEntity(panelName: String): PortSearchFtsEntity {
        return PortSearchFtsEntity(
            panelId = port.panelId,
            portId = port.portId,
            panelName = panelName,
            portLabel = port.label,
            destination = connection?.destination.orEmpty(),
            cableTag = connection?.cableTag.orEmpty(),
            status = connection?.status ?: ConnectionStatus.UNMAPPED,
            maintenanceNotes = maintenanceLogs.joinToString(" | ") { it.note }
        )
    }
}
