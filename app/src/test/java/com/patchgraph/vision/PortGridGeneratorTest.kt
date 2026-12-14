package com.patchgraph.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortGridGeneratorTest {

    @Test
    fun generatePorts_twoRowsByTwelve_produces24NormalizedBoxes() {
        val ports = PortGridGenerator.generatePorts(
            panelId = "panel-1",
            config = QuickGridConfig(rows = 2, colsPerRow = 12, startPortNumber = 1)
        )
        assertEquals(24, ports.size)
        assertEquals("01", ports.first().label)
        assertEquals("24", ports.last().label)
        assertTrue(ports.all { it.normX in 0f..1f && it.normY in 0f..1f })
        assertTrue(ports.all { it.normX + it.normW <= 1.001f && it.normY + it.normH <= 1.001f })
    }

    @Test
    fun generatePorts_customStartNumber_incrementsSequentially() {
        val ports = PortGridGenerator.generatePorts(
            panelId = "panel-2",
            config = QuickGridConfig(rows = 1, colsPerRow = 8, startPortNumber = 25)
        )
        assertEquals(8, ports.size)
        assertEquals("25", ports.first().label)
        assertEquals("32", ports.last().label)
    }
}
