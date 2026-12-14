package com.patchgraph.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "panels")
data class PanelEntity(
    @PrimaryKey
    val panelId: String,
    val name: String,
    val location: String,
    val imagePath: String,
    val orbDataPath: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val createdAt: Long
)
