package com.patchgraph.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Relation

/**
 * Full-text search virtual table indexing panel metadata, port labels,
 * connection fields, and maintenance notes for fast offline lookup.
 */
@Fts4
@Entity(tableName = "port_search_fts")
data class PortSearchFtsEntity(
    val panelId: String,
    val portId: String,
    val panelName: String,
    val portLabel: String,
    val destination: String,
    val cableTag: String,
    val status: String,
    val maintenanceNotes: String
)

data class PortWithDetails(
    @Embedded val port: PortEntity,
    @Relation(
        parentColumn = "portId",
        entityColumn = "portId"
    )
    val connection: ConnectionEntity?,
    @Relation(
        parentColumn = "portId",
        entityColumn = "portId"
    )
    val maintenanceLogs: List<MaintenanceLogEntity>
)

data class PortSearchHit(
    val panelId: String,
    val portId: String,
    val panelName: String,
    val portLabel: String,
    val destination: String,
    val cableTag: String,
    val status: String,
    val maintenanceNotes: String
)
