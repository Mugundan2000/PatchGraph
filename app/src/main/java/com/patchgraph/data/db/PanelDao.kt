package com.patchgraph.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PanelDao {

    @Query("SELECT * FROM panels ORDER BY createdAt DESC")
    fun observePanels(): Flow<List<PanelEntity>>

    @Query("SELECT * FROM panels WHERE panelId = :panelId LIMIT 1")
    fun observePanel(panelId: String): Flow<PanelEntity?>

    @Query("SELECT * FROM panels WHERE panelId = :panelId LIMIT 1")
    suspend fun getPanel(panelId: String): PanelEntity?

    @Query("SELECT * FROM panels ORDER BY createdAt DESC")
    suspend fun getAllPanels(): List<PanelEntity>

    @Query("SELECT COUNT(*) FROM panels")
    suspend fun getPanelCount(): Int

    @Upsert
    suspend fun upsertPanel(panel: PanelEntity)

    @Query("DELETE FROM panels WHERE panelId = :panelId")
    suspend fun deletePanel(panelId: String)
}
