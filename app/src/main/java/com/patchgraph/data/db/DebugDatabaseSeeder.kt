package com.patchgraph.data.db

import androidx.room.withTransaction

/**
 * Idempotent debug/demo seed helper populating two realistic patch panels:
 * - "CSE Lab 2 — Main Rack" (campus server room)
 * - "Hall 2DC · Cabinet C04-42" (Tier-3 air-gapped colocation rack, TIA-606-C/D)
 *
 * Each panel is inserted only if its panelId is absent so existing installs
 * cleanly pick up newly added demo racks without disturbing existing data.
 */
class DebugDatabaseSeeder(
    private val database: PatchGraphDatabase
) {
    suspend fun seedIfEmpty() {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val panelDao = database.panelDao()
            if (panelDao.getPanel(SEED_PANEL_ID) == null) {
                insertPanelBundle(buildCampusLabRack(now))
            }
            if (panelDao.getPanel(DEMO_DC_PANEL_ID) == null) {
                insertPanelBundle(buildEnterpriseDcRack(now + 1L))
            }
        }
    }

    private suspend fun insertPanelBundle(bundle: SeedBundle) {
        val panelDao = database.panelDao()
        val portDao = database.portDao()
        val searchDao = database.searchDao()

        val connByPort = bundle.connections.associateBy { it.portId }
        val logsByPort = bundle.logs.groupBy { it.portId }
        val ftsEntries = bundle.ports.map { port ->
            val conn = connByPort[port.portId]
            val portLogs = logsByPort[port.portId].orEmpty()
            PortSearchFtsEntity(
                panelId = bundle.panel.panelId,
                portId = port.portId,
                panelName = bundle.panel.name,
                portLabel = port.label,
                destination = conn?.destination.orEmpty(),
                cableTag = conn?.cableTag.orEmpty(),
                status = conn?.status ?: ConnectionStatus.UNMAPPED,
                maintenanceNotes = portLogs.joinToString(" | ") { it.note }
            )
        }

        panelDao.upsertPanel(bundle.panel)
        portDao.upsertPorts(bundle.ports)
        portDao.upsertConnections(bundle.connections)
        portDao.upsertMaintenanceLogs(bundle.logs)
        searchDao.insertFtsEntries(ftsEntries)
    }

    private fun buildCampusLabRack(now: Long): SeedBundle {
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

        val ports = build24PortGrid(panelId)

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

        return SeedBundle(panel, ports, connections, logs)
    }

    private fun buildEnterpriseDcRack(now: Long): SeedBundle {
        val panelId = DEMO_DC_PANEL_ID
        val panel = PanelEntity(
            panelId = panelId,
            name = "Hall 2DC · Cabinet C04-42",
            location = "Tier-3 Colocation Cage, Row C · Air-Gapped",
            imagePath = "",
            orbDataPath = "",
            imageWidth = 1920,
            imageHeight = 1080,
            createdAt = now
        )

        val ports = build24PortGrid(panelId)

        val connections = listOf(
            ConnectionEntity(
                connectionId = "dc-conn-01",
                portId = "$panelId-port-01",
                destination = "Spine-SW01 Eth1/1 (100G Uplink)",
                cableTag = "2DC.C04-42:01",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-02",
                portId = "$panelId-port-02",
                destination = "Spine-SW02 Eth1/1 (Redundant)",
                cableTag = "2DC.C04-42:02",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-05",
                portId = "$panelId-port-05",
                destination = "OOB Management Console",
                cableTag = "2DC.C04-42:05",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-06",
                portId = "$panelId-port-06",
                destination = "Firewall HA-Primary",
                cableTag = "2DC.C04-42:06",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-09",
                portId = "$panelId-port-09",
                destination = "Storage SAN Fabric-A",
                cableTag = "2DC.C04-42:09",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-10",
                portId = "$panelId-port-10",
                destination = "Storage SAN Fabric-B",
                cableTag = "2DC.C04-42:10",
                status = ConnectionStatus.MAINTENANCE_PENDING,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-14",
                portId = "$panelId-port-14",
                destination = "DR Backup Replication Trunk",
                cableTag = "2DC.C04-42:14",
                status = ConnectionStatus.FAULTY,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-19",
                portId = "$panelId-port-19",
                destination = "Cold-Aisle Temp/Humidity PDU",
                cableTag = "2DC.C04-42:19",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            ),
            ConnectionEntity(
                connectionId = "dc-conn-22",
                portId = "$panelId-port-22",
                destination = "Biometric Cage Access Controller",
                cableTag = "2DC.C04-42:22",
                status = ConnectionStatus.ACTIVE,
                updatedAt = now
            )
        )

        val logs = listOf(
            MaintenanceLogEntity(
                logId = "dc-log-10-1",
                portId = "$panelId-port-10",
                note = "Scheduled SFP+ optic swap during 02:00 UTC maintenance window",
                isResolved = false,
                createdAt = now
            ),
            MaintenanceLogEntity(
                logId = "dc-log-14-1",
                portId = "$panelId-port-14",
                note = "CRC packet errors > 2% — re-terminate Cat6A keystone and re-certify",
                isResolved = false,
                createdAt = now - 3_600_000L
            )
        )

        return SeedBundle(panel, ports, connections, logs)
    }

    private fun build24PortGrid(panelId: String): List<PortEntity> =
        (1..24).map { index ->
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

    private data class SeedBundle(
        val panel: PanelEntity,
        val ports: List<PortEntity>,
        val connections: List<ConnectionEntity>,
        val logs: List<MaintenanceLogEntity>
    )

    companion object {
        const val SEED_PANEL_ID = "seed-cse-lab2-main-rack"
        const val DEMO_DC_PANEL_ID = "demo-dc-core-01"
    }
}
