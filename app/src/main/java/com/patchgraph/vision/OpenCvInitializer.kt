package com.patchgraph.vision

import org.opencv.android.OpenCVLoader
import java.util.concurrent.atomic.AtomicBoolean

object OpenCvInitializer {
    private val initialized = AtomicBoolean(false)

    fun ensureInitialized(): Boolean {
        if (initialized.get()) return true
        val ok = OpenCVLoader.initLocal()
        if (ok) {
            initialized.set(true)
        }
        return ok
    }
}
