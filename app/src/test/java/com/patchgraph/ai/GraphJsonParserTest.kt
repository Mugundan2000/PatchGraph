package com.patchgraph.ai

import com.patchgraph.data.db.ConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphJsonParserTest {
    @Test
    fun commandPortMustMatchTheOpenRecord() {
        val matching = "Port 2 goes to Bench Alpha tag B-02"
        val mismatched = "Port 12 goes to Bench Alpha tag B-12"
        val omitted = "Goes to Bench Alpha tag B-02"
        assertNull(GraphJsonParser.mismatchedPort("02", matching, GraphJsonParser.parse(matching).portLabel))
        assertEquals("12", GraphJsonParser.mismatchedPort("02", mismatched, "02"))
        assertNull(GraphJsonParser.mismatchedPort("02", omitted, GraphJsonParser.parse(omitted).portLabel))
        assertEquals("12", GraphJsonParser.mismatchedPort("02", omitted, GraphJsonParser.parse("""{"portLabel":"12"}""").portLabel))
        assertEquals("12", GraphJsonParser.mismatchedPort("02", "$matching and port 12", "02"))
        assertEquals("102", GraphJsonParser.mismatchedPort("10", "Port 102 goes to Bench Alpha", "10"))
        assertNull(GraphJsonParser.mismatchedPort("Rack 2", omitted, "Rack 2"))
        assertEquals("02", GraphJsonParser.mismatchedPort("Rack 2", omitted, "02"))
    }


    @Test
    fun parse_validJsonObject_extractsAllFields() {
        val raw = """
            {"portLabel":"12","destination":"Seminar Hall Projector","cableTag":"AV-CAT6A-012","status":"MAINTENANCE_PENDING","note":"Loose latch"}
        """.trimIndent()
        val parsed = GraphJsonParser.parse(raw)
        assertFalse(parsed.usedRegexFallback)
        assertEquals("12", parsed.portLabel)
        assertEquals("Seminar Hall Projector", parsed.destination)
        assertEquals("AV-CAT6A-012", parsed.cableTag)
        assertEquals(ConnectionStatus.MAINTENANCE_PENDING, parsed.status)
        assertEquals("Loose latch", parsed.maintenanceNote)
    }

    @Test
    fun parse_markdownFencedJsonWithAliases_normalizesPortAndStatus() {
        val raw = """
            ```json
            {"port":"4","dest":"Core Switch SW-B2","tag":"CAT6-004","status":"down","issue":"Link flapping"}
            ```
        """.trimIndent()
        val parsed = GraphJsonParser.parse(raw)
        assertFalse(parsed.usedRegexFallback)
        assertEquals("04", parsed.portLabel)
        assertEquals("Core Switch SW-B2", parsed.destination)
        assertEquals("CAT6-004", parsed.cableTag)
        assertEquals(ConnectionStatus.FAULTY, parsed.status)
        assertEquals("Link flapping", parsed.maintenanceNote)
    }

    @Test
    fun parse_naturalLanguageVoiceTranscript_usesRegexFallback() {
        val transcript = "Port 12 goes to Seminar Hall Projector tag AV-CAT6A-012 note loose patch cord"
        val parsed = GraphJsonParser.parse(transcript)
        assertTrue(parsed.usedRegexFallback)
        assertEquals("12", parsed.portLabel)
        assertEquals("Seminar Hall Projector", parsed.destination)
        assertEquals("AV-CAT6A-012", parsed.cableTag)
        assertEquals(ConnectionStatus.MAINTENANCE_PENDING, parsed.status)
        assertEquals("loose patch cord", parsed.maintenanceNote)
    }

    @Test
    fun parse_faultyVoiceTranscript_infersFaultyStatus() {
        val transcript = "P8 connects to Ceiling AP-204 cable POE-AP-08 faulty"
        val parsed = GraphJsonParser.parse(transcript)
        assertTrue(parsed.usedRegexFallback)
        assertEquals("08", parsed.portLabel)
        assertEquals("Ceiling AP-204", parsed.destination)
        assertEquals("POE-AP-08", parsed.cableTag)
        assertEquals(ConnectionStatus.FAULTY, parsed.status)
    }

    @Test
    fun parse_activeVoiceTranscript_infersActiveStatus() {
        val transcript = "Port 1 goes to Core Switch SW1 tag CAT6A-01 active"
        val parsed = GraphJsonParser.parse(transcript)
        assertTrue(parsed.usedRegexFallback)
        assertEquals("01", parsed.portLabel)
        assertEquals("Core Switch SW1", parsed.destination)
        assertEquals("CAT6A-01", parsed.cableTag)
        assertEquals(ConnectionStatus.ACTIVE, parsed.status)
    }

    @Test
    fun parse_looseCordObservationWithoutNotePrefix_capturesNote() {
        val transcript = "Port 12 has a loose patch cord"
        val parsed = GraphJsonParser.parse(transcript)
        assertTrue(parsed.usedRegexFallback)
        assertEquals("12", parsed.portLabel)
        assertEquals(ConnectionStatus.MAINTENANCE_PENDING, parsed.status)
        assertEquals("Port 12 has a loose patch cord", parsed.maintenanceNote)
    }

    @Test
    fun parse_emptyString_returnsEmptyFallback() {
        val parsed = GraphJsonParser.parse("   ")
        assertTrue(parsed.usedRegexFallback)
        assertNull(parsed.portLabel)
        assertNull(parsed.destination)
    }
}
