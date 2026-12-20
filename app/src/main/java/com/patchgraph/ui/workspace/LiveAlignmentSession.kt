package com.patchgraph.ui.workspace

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class LiveAlignmentSession(
    private val scope: CoroutineScope,
    private val nowMs: () -> Long,
    private val onClear: (lastFrameAt: Long?, reason: String) -> Unit
) {
    var isActive = true
        private set

    private var expiry: Job? = null
    private var lastFrameAt: Long? = null

    fun accept(frameAt: Long, publish: (firstLock: Boolean) -> Unit) {
        if (!isActive) return
        // Leave a frame of rendering time before the 500 ms visibility limit.
        val deadline = frameAt + 475L
        if (nowMs() >= deadline) {
            reject()
            return
        }
        expiry?.cancel()
        val firstLock = lastFrameAt == null
        lastFrameAt = frameAt
        publish(firstLock)
        expiry = scope.launch {
            delay((deadline - nowMs()).coerceAtLeast(0L))
            clear("expired")
        }
    }

    fun reject() {
        if (isActive) clear("rejected")
    }

    fun close() {
        isActive = false
        clear("closed")
    }

    private fun clear(reason: String) {
        expiry?.cancel()
        expiry = null
        val frameAt = lastFrameAt
        lastFrameAt = null
        onClear(frameAt, reason)
    }
}
