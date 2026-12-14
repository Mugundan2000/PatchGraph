package com.patchgraph.data.repo

import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.PortSearchHit
import com.patchgraph.data.db.SearchDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class MaintenanceFilter {
    ALL,
    MAINTENANCE_PENDING,
    FAULTY,
    OPEN_NOTES
}

class SearchRepository(
    private val searchDao: SearchDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /**
     * Performs an offline FTS4 search across port labels, destinations, cable tags,
     * status, and maintenance notes. Falls back to indexed LIKE queries for
     * short tokens or punctuation-heavy terms (e.g., "Gi1/0/1").
     */
    suspend fun search(
        rawQuery: String,
        filter: MaintenanceFilter = MaintenanceFilter.ALL
    ): List<PortSearchHit> = withContext(ioDispatcher) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return@withContext when (filter) {
                MaintenanceFilter.ALL -> emptyList()
                MaintenanceFilter.MAINTENANCE_PENDING ->
                    searchDao.filterByStatus(ConnectionStatus.MAINTENANCE_PENDING)
                MaintenanceFilter.FAULTY ->
                    searchDao.filterByStatus(ConnectionStatus.FAULTY)
                MaintenanceFilter.OPEN_NOTES ->
                    searchDao.filterOpenMaintenanceNotes()
            }
        }

        val ftsQuery = buildFtsPrefixQuery(trimmed)
        val ftsHits = if (ftsQuery != null) {
            runCatching { searchDao.searchFts(ftsQuery) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val rawHits = if (ftsHits.isNotEmpty()) {
            ftsHits.distinctBy { it.portId }
        } else {
            val likePattern = "%${trimmed.replace("%", "\\%").replace("_", "\\_")}%"
            searchDao.searchLike(likePattern).distinctBy { it.portId }
        }

        val openNotePortIds = if (filter == MaintenanceFilter.OPEN_NOTES) {
            searchDao.filterOpenMaintenanceNotes().mapTo(HashSet()) { it.portId }
        } else {
            null
        }
        applyFilter(rawHits, filter, openNotePortIds)
    }

    internal fun applyFilter(
        hits: List<PortSearchHit>,
        filter: MaintenanceFilter,
        openNotePortIds: Set<String>? = null
    ): List<PortSearchHit> = when (filter) {
        MaintenanceFilter.ALL -> hits
        MaintenanceFilter.MAINTENANCE_PENDING ->
            hits.filter { it.status == ConnectionStatus.MAINTENANCE_PENDING }
        MaintenanceFilter.FAULTY ->
            hits.filter { it.status == ConnectionStatus.FAULTY }
        MaintenanceFilter.OPEN_NOTES ->
            if (openNotePortIds != null) {
                hits.filter { it.portId in openNotePortIds }
            } else {
                hits.filter { it.maintenanceNotes.isNotBlank() }
            }
    }

    internal fun buildFtsPrefixQuery(rawQuery: String): String? {
        val tokens = rawQuery
            .split(Regex("\\s+"))
            .map { token -> token.replace(Regex("[^A-Za-z0-9_-]"), "") }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "$it*" }
    }
}
