package com.patchgraph.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SearchDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFtsEntries(entries: List<PortSearchFtsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFtsEntry(entry: PortSearchFtsEntity)

    @Query("DELETE FROM port_search_fts WHERE portId = :portId")
    suspend fun deleteFtsForPort(portId: String)

    @Query("DELETE FROM port_search_fts WHERE panelId = :panelId")
    suspend fun deleteFtsForPanel(panelId: String)

    @Query("DELETE FROM port_search_fts")
    suspend fun clearFts()

    @Query(
        """
        SELECT panelId, portId, panelName, portLabel, destination, cableTag, status, maintenanceNotes
        FROM port_search_fts
        WHERE port_search_fts MATCH :ftsQuery
        """
    )
    suspend fun searchFts(ftsQuery: String): List<PortSearchHit>

    @Query(
        """
        SELECT
            p.panelId AS panelId,
            p.portId AS portId,
            pn.name AS panelName,
            p.label AS portLabel,
            COALESCE(c.destination, '') AS destination,
            COALESCE(c.cableTag, '') AS cableTag,
            COALESCE(c.status, 'UNMAPPED') AS status,
            COALESCE(GROUP_CONCAT(m.note, ' | '), '') AS maintenanceNotes
        FROM ports p
        INNER JOIN panels pn ON pn.panelId = p.panelId
        LEFT JOIN connections c ON c.portId = p.portId
        LEFT JOIN maintenance_logs m ON m.portId = p.portId
        WHERE p.label LIKE :likePattern
           OR pn.name LIKE :likePattern
           OR pn.location LIKE :likePattern
           OR COALESCE(c.destination, '') LIKE :likePattern
           OR COALESCE(c.cableTag, '') LIKE :likePattern
           OR COALESCE(c.status, '') LIKE :likePattern
           OR COALESCE(m.note, '') LIKE :likePattern
        GROUP BY p.portId
        ORDER BY p.label ASC
        """
    )
    suspend fun searchLike(likePattern: String): List<PortSearchHit>

    @Query(
        """
        SELECT
            p.panelId AS panelId,
            p.portId AS portId,
            pn.name AS panelName,
            p.label AS portLabel,
            COALESCE(c.destination, '') AS destination,
            COALESCE(c.cableTag, '') AS cableTag,
            COALESCE(c.status, 'UNMAPPED') AS status,
            COALESCE(GROUP_CONCAT(m.note, ' | '), '') AS maintenanceNotes
        FROM ports p
        INNER JOIN panels pn ON pn.panelId = p.panelId
        LEFT JOIN connections c ON c.portId = p.portId
        LEFT JOIN maintenance_logs m ON m.portId = p.portId
        WHERE COALESCE(c.status, 'UNMAPPED') = :status
        GROUP BY p.portId
        ORDER BY pn.name ASC, p.label ASC
        """
    )
    suspend fun filterByStatus(status: String): List<PortSearchHit>

    @Query(
        """
        SELECT
            p.panelId AS panelId,
            p.portId AS portId,
            pn.name AS panelName,
            p.label AS portLabel,
            COALESCE(c.destination, '') AS destination,
            COALESCE(c.cableTag, '') AS cableTag,
            COALESCE(c.status, 'UNMAPPED') AS status,
            COALESCE(GROUP_CONCAT(m.note, ' | '), '') AS maintenanceNotes
        FROM ports p
        INNER JOIN panels pn ON pn.panelId = p.panelId
        LEFT JOIN connections c ON c.portId = p.portId
        INNER JOIN maintenance_logs m ON m.portId = p.portId
        WHERE m.isResolved = 0
        GROUP BY p.portId
        ORDER BY pn.name ASC, p.label ASC
        """
    )
    suspend fun filterOpenMaintenanceNotes(): List<PortSearchHit>
}
