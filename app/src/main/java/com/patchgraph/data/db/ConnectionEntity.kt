package com.patchgraph.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object ConnectionStatus {
    const val ACTIVE = "ACTIVE"
    const val MAINTENANCE_PENDING = "MAINTENANCE_PENDING"
    const val FAULTY = "FAULTY"
    const val UNMAPPED = "UNMAPPED"
}

@Entity(
    tableName = "connections",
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
        Index(value = ["status"]),
        Index(value = ["cableTag"])
    ]
)
data class ConnectionEntity(
    @PrimaryKey
    val connectionId: String,
    val portId: String,
    val destination: String,
    val cableTag: String,
    val status: String,
    val updatedAt: Long
)
