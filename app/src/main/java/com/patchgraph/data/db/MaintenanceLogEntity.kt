package com.patchgraph.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "maintenance_logs",
    foreignKeys = [
        ForeignKey(
            entity = PortEntity::class,
            parentColumns = ["portId"],
            childColumns = ["portId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["portId"]),
        Index(value = ["isResolved"])
    ]
)
data class MaintenanceLogEntity(
    @PrimaryKey
    val logId: String,
    val portId: String,
    val note: String,
    val isResolved: Boolean,
    val createdAt: Long
)
