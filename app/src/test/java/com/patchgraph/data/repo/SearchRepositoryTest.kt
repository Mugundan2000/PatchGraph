package com.patchgraph.data.repo

import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.PortSearchHit
import com.patchgraph.data.db.SearchDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchRepositoryTest {

    private val emptySearchDao = object : SearchDao {
        override suspend fun insertFtsEntries(entries: List<com.patchgraph.data.db.PortSearchFtsEntity>) {}
        override suspend fun insertFtsEntry(entry: com.patchgraph.data.db.PortSearchFtsEntity) {}
        override suspend fun deleteFtsForPort(portId: String) {}
        override suspend fun deleteFtsForPanel(panelId: String) {}
        override suspend fun clearFts() {}
        override suspend fun searchFts(ftsQuery: String): List<PortSearchHit> = emptyList()
        override suspend fun searchLike(likePattern: String): List<PortSearchHit> = emptyList()
        override suspend fun filterByStatus(status: String): List<PortSearchHit> = emptyList()
        override suspend fun filterOpenMaintenanceNotes(): List<PortSearchHit> = emptyList()
    }

    @Test
    fun buildFtsPrefixQuery_formatsMultiWordQueries() {
        val repo = SearchRepository(emptySearchDao)
        assertEquals("seminar* hall* projector*", repo.buildFtsPrefixQuery("seminar hall projector"))
        assertEquals("loose* cord*", repo.buildFtsPrefixQuery("loose cord!"))
        assertNull(repo.buildFtsPrefixQuery("   "))
    }

    @Test
    fun search_blankQueryReturnsEmptyList() = runBlocking {
        val repo = SearchRepository(emptySearchDao)
        assertEquals(emptyList<PortSearchHit>(), repo.search("   "))
    }

    @Test
    fun applyFilter_filtersByMaintenancePendingFaultyAndOpenNotes() {
        val repo = SearchRepository(emptySearchDao)
        val hits = listOf(
            PortSearchHit("p1", "1", "Rack", "01", "Switch", "T1", ConnectionStatus.ACTIVE, ""),
            PortSearchHit("p1", "2", "Rack", "02", "Projector", "T2", ConnectionStatus.MAINTENANCE_PENDING, "loose cord"),
            PortSearchHit("p1", "3", "Rack", "03", "AP", "T3", ConnectionStatus.FAULTY, "")
        )
        assertEquals(1, repo.applyFilter(hits, MaintenanceFilter.MAINTENANCE_PENDING).size)
        assertEquals(1, repo.applyFilter(hits, MaintenanceFilter.FAULTY).size)
        assertEquals(1, repo.applyFilter(hits, MaintenanceFilter.OPEN_NOTES).size)
        assertEquals(3, repo.applyFilter(hits, MaintenanceFilter.ALL).size)
    }
}
