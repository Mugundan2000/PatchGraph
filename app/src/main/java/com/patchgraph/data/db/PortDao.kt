package com.patchgraph.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PortDao {

    @Query("SELECT * FROM ports WHERE panelId = :panelId ORDER BY label ASC")
    fun observePortsForPanel(panelId: String): Flow<List<PortEntity>>

    @Transaction
    @Query("SELECT * FROM ports WHERE panelId = :panelId ORDER BY label ASC")
    fun observePortDetailsForPanel(panelId: String): Flow<List<PortWithDetails>>

    @Transaction
    @Query("SELECT * FROM ports WHERE portId = :portId LIMIT 1")
    fun observePortDetail(portId: String): Flow<PortWithDetails?>

    @Transaction
    @Query("SELECT * FROM ports WHERE portId = :portId LIMIT 1")
    suspend fun getPortDetail(portId: String): PortWithDetails?

    @Transaction
    @Query("SELECT * FROM ports WHERE panelId = :panelId ORDER BY label ASC")
    suspend fun getPortDetailsForPanel(panelId: String): List<PortWithDetails>

    @Query("SELECT * FROM ports WHERE panelId = :panelId ORDER BY label ASC")
    suspend fun getPortsForPanel(panelId: String): List<PortEntity>

    @Query("SELECT * FROM ports WHERE portId = :portId LIMIT 1")
    suspend fun getPort(portId: String): PortEntity?

    @Upsert
    suspend fun upsertPort(port: PortEntity)

    @Upsert
    suspend fun upsertPorts(ports: List<PortEntity>)

    @Upsert
    suspend fun upsertConnection(connection: ConnectionEntity)

    @Upsert
    suspend fun upsertConnections(connections: List<ConnectionEntity>)

    @Upsert
    suspend fun upsertMaintenanceLog(log: MaintenanceLogEntity)

    @Upsert
    suspend fun upsertMaintenanceLogs(logs: List<MaintenanceLogEntity>)

    @Query("UPDATE maintenance_logs SET isResolved = :isResolved WHERE logId = :logId")
    suspend fun setMaintenanceResolved(logId: String, isResolved: Boolean)
}
