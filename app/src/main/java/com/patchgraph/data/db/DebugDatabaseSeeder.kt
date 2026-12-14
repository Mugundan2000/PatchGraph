package com.patchgraph.data.db

import androidx.room.withTransaction

/**
 * One-time debug/demo seed helper populating a realistic server-room patch panel
 * ("CSE Lab 2 — Main Rack") so search and workspace inspection work immediately
 * on a fresh install.
 */
class DebugDatabaseSeeder(
    private val database: PatchGraphDatabase
) {
    suspend fun seedIfEmpty() {
        val panelDao = database.panelDao()
        if (panelDao.getPanelCount() > 0) return

        val now = System.currentTimeMillis()
        val panelId = SEED_PANEL_ID
        val panel = PanelEntity(
            panelId = panelId,
            name = "CSE Lab 2 — Main Rack",
            location = "Academic Block B, Room 204",
            imagePath = "",
            orbDataPath = "",
            imageWidth = 1920,
            imageHeight = 1080,
            createdAt = now
        )

        val ports = (1..24).map { index ->
            val col = (index - 1) % 12
            val row = (index - 1) / 12
            val label = index.toString().padStart(2, '0')
            PortEntity(
                portId = "$panelId-port-$label",
                panelId = panelId,
                label = label,
                normX = 0.06f + col * 0.075f,
                normY = if (row == 0) 0.34f else 0.56f,
                normW = 0.062f,
                normH = 0.14f
            )
        }

        val connections = listOf(
            ConnectionEntity(
                connectionId = "conn-01",
                portId = "$panelId-port-01",
                destination = "Core Switch SW-B2 Gi1/0/1",
                cableTag = "CAT6A-B2-001",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "conn-04",
                portId = "$panelId-port-04",
                destination = "Lab Workbench Pod A",
                cableTag = "CAT6-B2-004",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "conn-08",
                portId = "$panelId-port-08",
                destination = "Ceiling AP-204-East",
                cableTag = "POE-AP-08",
                status = ConnectionStatus.FAULTY,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "conn-12",
                portId = "$panelId-port-12",
                destination = "Seminar Hall Projector",
                cableTag = "AV-CAT6A-012",
                status = ConnectionStatus.MAINTENANCE_PENDING,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "conn-16",
                portId = "$panelId-port-16",
                destination = "Biometric Door Controller",
                cableTag = "SEC-B2-016",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            )
        )

        val logs = listOf(
            MaintenanceLogEntity(
                logId = "log-12-1",
                portId = "$panelId-port-12",
                note = "Loose patch cord latch — intermittent HDMI-over-Cat6 signal drop during lectures",
                isResolved = false,
                createdAt = now
            ),
            MaintenanceLogEntity(
                logId = "log-08-1",
                portId = "$panelId-port-08",
                note = "PoE link flapping; re-terminate keystone jack on next maintenance window",
                isResolved = false,
                createdAt = now - 86_400_000L
            )
        )

        val connByPort = connections.associateBy { it.portId }
        val logsByPort = logs.groupBy { it.portId }

        val ftsEntries = ports.map { port ->
            val conn = connByPort[port.portId]
            val portLogs = logsByPort[port.portId].orEmpty()
            PortSearchFtsEntity(
                panelId = panel.panelId,
                portId = port.portId,
                panelName = panel.name,
                portLabel = port.label,
                destination = conn?.destination.orEmpty(),
                cableTag = conn?.cableTag.orEmpty(),
                status = conn?.status ?: ConnectionStatus.UNMAPPED,
                maintenanceNotes = portLogs.joinToString(" | ") { it.note }
            )
        }

        database.withTransaction {
            val portDao = database.portDao()
            val searchDao = database.searchDao()
            panelDao.upsertPanel(panel)
            portDao.upsertPorts(ports)
            portDao.upsertConnections(connections)
            portDao.upsertMaintenanceLogs(logs)
            searchDao.insertFtsEntries(ftsEntries)
        }
    }

    companion object {
        const val SEED_PANEL_ID = "seed-cse-lab2-main-rack"
    }
}
