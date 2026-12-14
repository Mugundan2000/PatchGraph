package com.patchgraph.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PortLabelOcrEngineTest {

    @Test
    fun normalizePortLabel_acceptsStandardRackPortNumbers() {
        val engine = PortLabelOcrEngine()
        assertEquals("01", engine.normalizePortLabel("1"))
        assertEquals("04", engine.normalizePortLabel("Port04"))
        assertEquals("12", engine.normalizePortLabel("P12"))
        assertEquals("24", engine.normalizePortLabel("24"))
    }

    @Test
    fun normalizePortLabel_rejectsInvalidLabels() {
        val engine = PortLabelOcrEngine()
        assertNull(engine.normalizePortLabel("00"))
        assertNull(engine.normalizePortLabel("105"))
        assertNull(engine.normalizePortLabel("SWITCH"))
    }
}
