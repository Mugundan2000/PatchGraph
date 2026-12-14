package com.patchgraph

import android.content.Context
import com.patchgraph.ai.OfflineVoiceCapture
import com.patchgraph.ai.PatchSlmEngine
import com.patchgraph.ai.SlmModelStore
import com.patchgraph.data.db.DebugDatabaseSeeder
import com.patchgraph.data.db.PatchGraphDatabase
import com.patchgraph.data.export.PanelExportManager
import com.patchgraph.data.repo.PanelRepository
import com.patchgraph.data.repo.SearchRepository
import com.patchgraph.data.storage.ImageFileStore
import com.patchgraph.data.storage.OrbFeatureStore
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.vision.OrbHomographyTracker
import com.patchgraph.vision.PortLabelOcrEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manual dependency injection container shared across screens.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: PatchGraphDatabase by lazy {
        PatchGraphDatabase.create(appContext)
    }

    val imageFileStore: ImageFileStore by lazy {
        ImageFileStore(appContext)
    }

    val orbFeatureStore: OrbFeatureStore by lazy {
        OrbFeatureStore(appContext)
    }

    val panelRepository: PanelRepository by lazy {
        PanelRepository(
            database = database,
            panelDao = database.panelDao(),
            portDao = database.portDao(),
            searchDao = database.searchDao()
        )
    }

    val searchRepository: SearchRepository by lazy {
        SearchRepository(searchDao = database.searchDao())
    }

    val panelExportManager: PanelExportManager by lazy {
        PanelExportManager(
            context = appContext,
            panelDao = database.panelDao(),
            portDao = database.portDao()
        )
    }

    val debugDatabaseSeeder: DebugDatabaseSeeder by lazy {
        DebugDatabaseSeeder(database = database)
    }

    val orbHomographyTracker: OrbHomographyTracker by lazy {
        OrbHomographyTracker()
    }

    val portLabelOcrEngine: PortLabelOcrEngine by lazy {
        PortLabelOcrEngine()
    }

    val slmModelStore: SlmModelStore by lazy {
        SlmModelStore(appContext)
    }

    val patchSlmEngine: PatchSlmEngine by lazy {
        PatchSlmEngine(
            context = appContext,
            modelStore = slmModelStore
        )
    }

    fun createOfflineVoiceCapture(): OfflineVoiceCapture = OfflineVoiceCapture(appContext)

    private val _hudEnabled = MutableStateFlow(false)
    val hudEnabled: StateFlow<Boolean> = _hudEnabled.asStateFlow()

    private val _visionTelemetry = MutableStateFlow(VisionTelemetryState())
    val visionTelemetry: StateFlow<VisionTelemetryState> = _visionTelemetry.asStateFlow()

    fun toggleHud() {
        _hudEnabled.value = !_hudEnabled.value
    }

    fun updateVisionTelemetry(state: VisionTelemetryState) {
        _visionTelemetry.value = state
    }
}
