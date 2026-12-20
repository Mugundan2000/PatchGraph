package com.patchgraph.ui.workspace

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveAlignmentSessionTest {
    @Test
    fun stalledAnalysisClearsFromFrameTime() = runBlocking {
        val cleared = CompletableDeferred<Pair<Long?, String>>()
        val session = LiveAlignmentSession(this, ::nowMs) { frame, reason ->
            cleared.complete(frame to reason)
        }
        val frame = nowMs() - 350L
        var visible = false
        session.accept(frame) { visible = true }
        assertTrue(visible)
        assertEquals(frame to "expired", withTimeout(400L) { cleared.await() })
        println("Stalled frame to clear: ${nowMs() - frame} ms")
    }

    @Test
    fun rejectionAndSessionCloseRequireFreshAlignment() = runBlocking {
        var visible = false
        val session = LiveAlignmentSession(this, ::nowMs) { _, _ -> visible = false }
        session.accept(nowMs()) { visible = true }
        assertTrue(visible)
        session.reject()
        assertFalse(visible)
        session.accept(nowMs()) { visible = true }
        assertTrue(visible)
        session.close()
        session.accept(nowMs()) { visible = true }
        assertFalse(visible)

        val next = LiveAlignmentSession(this, ::nowMs) { _, _ -> visible = false }
        next.accept(nowMs() - 500L) { visible = true }
        assertFalse(visible)
        next.accept(nowMs()) { visible = true }
        assertTrue(visible)
        next.close()
    }

    private fun nowMs(): Long = System.nanoTime() / 1_000_000L
}
