package com.patchgraph.ui.workspace

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.patchgraph.MainActivity
import com.patchgraph.PatchGraphApplication
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.ui.theme.PatchGraphTheme
import com.patchgraph.vision.PortGridGenerator
import com.patchgraph.vision.QuickGridConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.util.UUID

class MissingTargetPortTest {
    @Test
    fun missingPortReportsUnavailableWithoutChoosingAnotherPort() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as PatchGraphApplication
        val panelId = UUID.randomUUID().toString()
        val panel = PanelEntity(panelId, "Missing target test", "", "", "", 0, 0, System.currentTimeMillis())
        val ports = PortGridGenerator.generatePorts(panelId, QuickGridConfig(rows = 1, colsPerRow = 1))

        try {
            runBlocking { app.container.panelRepository.savePanelWithPorts(panel, ports) }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.setContent {
                        PatchGraphTheme {
                            WorkspaceScreen(app.container, panelId, "$panelId-port-02", {}, { _, _ -> })
                        }
                    }
                }
                val deadline = SystemClock.uptimeMillis() + 5_000
                var nodes = emptyList<AccessibilityNodeInfo>()
                while (SystemClock.uptimeMillis() < deadline) {
                    nodes = instrumentation.uiAutomation.rootInActiveWindow?.descendants()?.toList().orEmpty()
                    if (nodes.any { it.text?.toString() == "Target port unavailable" }) break
                    SystemClock.sleep(100)
                }
                val unavailable = nodes.firstOrNull { it.text?.toString() == "Target port unavailable" }
                assertNotNull("Missing target is explicitly unavailable. Visible text: ${nodes.mapNotNull { it.text }}", unavailable)
                val ar = nodes.firstOrNull { it.text?.toString() == "AR UNAVAILABLE" }
                assertNotNull("AR control is present", ar)
                assertFalse("AR control is disabled", ar!!.isEnabled && ar.parent?.isEnabled != false)
                assertFalse("Existing port is not substituted", nodes.any { it.text?.toString() == "Target port 01" })
            }
        } finally {
            runBlocking { app.container.panelRepository.deletePanel(panelId) }
        }
    }

    private fun AccessibilityNodeInfo.descendants(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@descendants)
        for (index in 0 until childCount) {
            getChild(index)?.let { yieldAll(it.descendants()) }
        }
    }
}
