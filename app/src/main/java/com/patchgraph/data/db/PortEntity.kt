package com.patchgraph.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ports",
    foreignKeys = [
        ForeignKey(
            entity = PanelEntity::class,
            parentColumns = ["panelId"],
            childColumns = ["panelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["panelId"])]
)
data class PortEntity(
    @PrimaryKey
    val portId: String,
    val panelId: String,
    val label: String,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float
)
