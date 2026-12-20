package com.patchgraph.ui.workspace

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.RectF
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.AppContainer
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.data.storage.OrbFeatureData
import com.patchgraph.ui.components.TelemetryHudCard
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.StatusUnmappedGray
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusLabel
import com.patchgraph.vision.HomographyEmaSmoother
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.opencv.core.CvType
import org.opencv.core.Mat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private data class ProjectedPortOverlay(
    val portId: String,
    val label: String,
    val status: String?,
    val rect: RectF,
    val otherPortCenters: List<Offset>? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    container: AppContainer,
    panelId: String,
    targetPortId: String?,
    onBack: () -> Unit,
    onPortClick: (String, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val textMeasurer: TextMeasurer = rememberTextMeasurer()

    val panels by container.panelRepository.observePanels()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val panel by container.panelRepository.observePanel(panelId)
        .collectAsStateWithLifecycle(initialValue = null)
    val ports by container.panelRepository.observePortsForPanel(panelId)
        .collectAsStateWithLifecycle(initialValue = null)
    val slmState by container.patchSlmEngine.state.collectAsStateWithLifecycle()
    val visionState by container.visionTelemetry.collectAsStateWithLifecycle()
    val hudEnabled by container.hudEnabled.collectAsStateWithLifecycle()

    var liveAlignmentEnabled by remember(targetPortId) { mutableStateOf(targetPortId != null) }
    var isOrbLocked by remember { mutableStateOf(false) }
    var inlierCount by remember { mutableIntStateOf(0) }
    var frameAspectRatio by remember { mutableFloatStateOf(4f / 3f) }
    var refOrbData by remember { mutableStateOf<OrbFeatureData?>(null) }
    var refBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var projectedOverlays by remember { mutableStateOf<List<ProjectedPortOverlay>>(emptyList()) }

    val emaSmoother = remember { HomographyEmaSmoother(HomographyEmaSmoother.DEFAULT_ALPHA) }

    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    val targetDetail = ports?.firstOrNull { it.port.portId == targetPortId }
    val targetPort = targetDetail?.port
    val targetReferenceAvailable = refBitmap != null && !refOrbData?.keypoints.isNullOrEmpty()
    val cameraAvailable = hasCameraPermission && refOrbData != null &&
        (targetPortId == null || (targetPort != null && targetReferenceAvailable))

    val targeted = targetPortId != null
    val targetLive = targeted && liveAlignmentEnabled && cameraAvailable
    val targetLocked = targetLive && isOrbLocked &&
        projectedOverlays.any { it.portId == targetPortId }
    var hasShownLock by remember(targetPortId, liveAlignmentEnabled, cameraAvailable) {
        mutableStateOf(false)
    }
    LaunchedEffect(targetLocked) {
        if (targetLocked) hasShownLock = true
    }
    val toggleLiveAlignment = {
        liveAlignmentEnabled = !liveAlignmentEnabled
        if (!liveAlignmentEnabled) {
            isOrbLocked = false
            projectedOverlays = emptyList()
            emaSmoother.reset()
        }
    }

    val analyzerBusy = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(panel?.imagePath) {
        val path = panel?.imagePath.orEmpty()
        refBitmap = if (path.isNotBlank()) container.imageFileStore.loadPanelBitmap(path) else null
    }

    LaunchedEffect(panel?.orbDataPath) {
        val path = panel?.orbDataPath.orEmpty()
        refOrbData?.release()
        refOrbData = null
        val loaded = try {
            container.orbFeatureStore.loadOrbFeatures(path)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("WorkspaceScreen", "Could not load saved ORB features", error)
            null
        }
        refOrbData = loaded
        emaSmoother.reset()
        container.updateVisionTelemetry(
            VisionTelemetryState(
                orbKeypoints = loaded?.keypoints?.size ?: 0,
                inputMode = if (liveAlignmentEnabled) "Y_PLANE_HOMOGRAPHY" else "REF_FALLBACK"
            )
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            refOrbData?.release()
            analysisExecutor.shutdown()
        }
    }

    Scaffold(
        containerColor = CharcoalBackground,
        topBar = {
            TopAppBar(
                title = {
                    if (targeted) {
                        Text("Live locate", color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Column {
                            Text(
                                text = panel?.name ?: "PANEL WORKSPACE",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = panel?.location ?: panelId,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    FilterChip(
                        selected = hudEnabled,
                        onClick = { container.toggleHud() },
                        label = { Text("HUD", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Toggle Telemetry HUD",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LockCyan.copy(alpha = 0.2f),
                            selectedLabelColor = LockCyan,
                            selectedLeadingIconColor = LockCyan,
                            labelColor = TextSecondary
                        )
                    )
                    if (!targeted) {
                        Spacer(modifier = Modifier.width(6.dp))
                        FilterChip(
                            selected = liveAlignmentEnabled,
                            onClick = toggleLiveAlignment,
                            enabled = cameraAvailable,
                            label = {
                                Text(
                                    text = when {
                                        !cameraAvailable -> "AR UNAVAILABLE"
                                        isOrbLocked -> "LOCKED ($inlierCount)"
                                        else -> "AR LOCK"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LockCyan.copy(alpha = 0.2f),
                                selectedLabelColor = LockCyan,
                                selectedLeadingIconColor = LockCyan,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
        }
    ) { innerPadding ->
        val configuration = LocalConfiguration.current
        val shortWindow = configuration.screenHeightDp < 480
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (!targeted && hudEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                TelemetryHudCard(
                    slmState = slmState,
                    visionState = visionState,
                    panelCount = panels.size
                )
            }

            if (targeted) {
                val availabilityMessage = when {
                    ports == null -> "Loading target port..."
                    targetPort == null -> "Target port unavailable"
                    !hasCameraPermission -> "Camera permission required"
                    !targetReferenceAvailable -> "Reference assets missing or unusable"
                    else -> null
                }
                val trackingMessage = when {
                    availabilityMessage != null -> availabilityMessage
                    !liveAlignmentEnabled -> "Reference view"
                    targetLocked -> "Locked"
                    hasShownLock -> "Tracking lost \u00b7 Point back at the panel"
                    else -> "Searching \u00b7 Aim at the panel"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = targetPort?.let { "Port ${it.label}" } ?: "Target port",
                        style = if (shortWindow) MaterialTheme.typography.titleLarge
                            else MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .heightIn(max = if (shortWindow) 48.dp else 96.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = targetDetail?.connection?.destination?.ifBlank { "Unassigned" }
                                ?: if (targetPort != null) "Unassigned" else "No destination available",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        panel?.let {
                            Text(
                                text = listOf(it.name, it.location).filter(String::isNotBlank).joinToString(" \u00b7 "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = trackingMessage,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (targetLocked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!targetLive) {
                    OutlinedButton(
                        onClick = toggleLiveAlignment,
                        enabled = cameraAvailable,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (cameraAvailable) "Resume camera" else "Camera unavailable")
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (targeted && !targetLive && hudEnabled) {
                TelemetryHudCard(
                    slmState = slmState,
                    visionState = visionState,
                    panelCount = panels.size,
                    modifier = Modifier.heightIn(max = 112.dp).verticalScroll(rememberScrollState())
                )
            }
            if (!targetLive) {
                StatusLegendRow()
                Spacer(modifier = Modifier.height(8.dp))
            }

            val currentPanel = panel
            if (liveAlignmentEnabled && cameraAvailable) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (targetLive) Modifier.weight(1f).testTag("live-locate-preview")
                            else Modifier.height(210.dp))
                        .background(CharcoalSurface, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else 1.5f
                    val previewView = remember(context) {
                        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FIT_CENTER }
                    }
                    AndroidView(modifier = Modifier.fillMaxSize(), factory = { previewView })
                    LifecycleResumeEffect(panelId, targetPortId, refOrbData) {
                        val ref = checkNotNull(refOrbData)
                        val session = LiveAlignmentSession(scope, SystemClock::elapsedRealtime) { frameAt, reason ->
                            if (frameAt != null) {
                                Log.d("PatchGraphAlignment", "$reason frame=$frameAt clear=${SystemClock.elapsedRealtime()}")
                            }
                            projectedOverlays = emptyList()
                            isOrbLocked = false
                            inlierCount = 0
                            emaSmoother.reset()
                            container.updateVisionTelemetry(
                                VisionTelemetryState(orbKeypoints = ref.keypoints.size, inputMode = "Y_PLANE_HOMOGRAPHY")
                            )
                        }
                        val providerFuture = ProcessCameraProvider.getInstance(context)
                        val preview = Preview.Builder().build().apply {
                            surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(analysisExecutor) { proxy ->
                            val frameAt = SystemClock.elapsedRealtime()
                            val p = currentPanel
                            if (p == null || !analyzerBusy.compareAndSet(false, true)) {
                                proxy.close()
                                return@setAnalyzer
                            }
                            val frameW = proxy.width
                            val frameH = proxy.height
                            val rotation = proxy.imageInfo.rotationDegrees
                            val yPlane = proxy.planes[0]
                            val rowStride = yPlane.rowStride
                            val yBytes = try {
                                val buffer = yPlane.buffer
                                buffer.rewind()
                                ByteArray(buffer.remaining()).also { buffer.get(it) }
                            } finally {
                                proxy.close()
                            }

                            scope.launch {
                                try {
                                    if (!liveAlignmentEnabled || !session.isActive) return@launch
                                    // Keep a native reference while matching can outlive the screen.
                                    val descriptors = ref.descriptors.rowRange(0, ref.descriptors.rows())
                                    val match = try {
                                        withContext(NonCancellable) {
                                            container.orbHomographyTracker.estimateHomographyFromYPlane(
                                                refKeypoints = ref.keypoints,
                                                refDescriptors = descriptors,
                                                yBytes = yBytes,
                                                width = frameW,
                                                height = frameH,
                                                rowStride = rowStride,
                                                rotationDegrees = rotation
                                            )
                                        }
                                    } finally {
                                        descriptors.release()
                                    }
                                    try {
                                        if (!liveAlignmentEnabled || !session.isActive) return@launch
                                        val rawHomography = match.homography
                                        val overlays = if (match.isLocked && rawHomography != null) {
                                            val rawArr = DoubleArray(9)
                                            rawHomography.get(0, 0, rawArr)
                                            val smoothedArr = emaSmoother.smoothMatrix(rawArr)
                                            val smoothedMat = Mat(3, 3, CvType.CV_64FC1).apply {
                                                put(0, 0, *smoothedArr)
                                            }
                                            val effW = if (rotation == 90 || rotation == 270) frameH else frameW
                                            val effH = if (rotation == 90 || rotation == 270) frameW else frameH
                                            if (effW > 0 && effH > 0) {
                                                frameAspectRatio = effW.toFloat() / effH.toFloat()
                                            }
                                            val nextOverlays = try {
                                                ports.orEmpty().mapNotNull { detail ->
                                                    if (targetPortId != null && detail.port.portId != targetPortId) {
                                                        return@mapNotNull null
                                                    }
                                                    val srcRect = RectF(
                                                        detail.port.normX,
                                                        detail.port.normY,
                                                        detail.port.normX + detail.port.normW,
                                                        detail.port.normY + detail.port.normH
                                                    )
                                                    val projected = container.orbHomographyTracker.projectNormalizedRect(
                                                        homography = smoothedMat,
                                                        normRect = srcRect,
                                                        refWidth = p.imageWidth,
                                                        refHeight = p.imageHeight,
                                                        frameWidth = effW,
                                                        frameHeight = effH
                                                    ) ?: return@mapNotNull null
                                                    ProjectedPortOverlay(
                                                        portId = detail.port.portId,
                                                        label = detail.port.label,
                                                        status = detail.connection?.status,
                                                        rect = projected,
                                                        otherPortCenters = targetPortId?.let { selected ->
                                                            runCatching {
                                                                projectOtherPortCenters(
                                                                    smoothedMat, ports.orEmpty(), selected,
                                                                    p.imageWidth, p.imageHeight, effW, effH
                                                                )
                                                            }.getOrNull()
                                                        }
                                                    )
                                                }
                                            } finally {
                                                smoothedMat.release()
                                            }
                                            nextOverlays
                                        } else {
                                            emptyList()
                                        }
                                        if (overlays.isEmpty()) {
                                            session.reject()
                                        } else {
                                            session.accept(frameAt) { firstLock ->
                                                if (firstLock) {
                                                    Log.d("PatchGraphAlignment", "lock frame=$frameAt publish=${SystemClock.elapsedRealtime()}")
                                                }
                                                projectedOverlays = overlays
                                                isOrbLocked = true
                                                inlierCount = match.inlierCount
                                                container.updateVisionTelemetry(
                                                    VisionTelemetryState(
                                                        orbKeypoints = ref.keypoints.size,
                                                        goodMatches = match.goodMatchCount,
                                                        inliers = match.inlierCount,
                                                        isLocked = true,
                                                        frameLatencyMs = match.processingTimeMs,
                                                        emaAlpha = emaSmoother.alpha,
                                                        inputMode = "Y_PLANE_HOMOGRAPHY"
                                                    )
                                                )
                                            }
                                        }
                                    } finally {
                                        match.release()
                                    }
                                } finally {
                                    analyzerBusy.set(false)
                                }
                            }
                        }
                        providerFuture.addListener({
                            if (session.isActive) {
                                providerFuture.get().bindToLifecycle(
                                    lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(context))
                        onPauseOrDispose {
                            session.close()
                            analysis.clearAnalyzer()
                            if (providerFuture.isDone) providerFuture.get().unbind(preview, analysis)
                        }
                    }

                    if (projectedOverlays.isNotEmpty() && (!targeted || targetLocked)) {
                        val overlayModifier = if (frameAspectRatio > containerAspect) {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(frameAspectRatio)
                        } else {
                            Modifier
                                .fillMaxHeight()
                                .aspectRatio(frameAspectRatio)
                        }
                        Box(modifier = overlayModifier) {
                            PortOverlayCanvas(
                                overlays = projectedOverlays,
                                isLocked = isOrbLocked,
                                textMeasurer = textMeasurer,
                                targetPortId = targetPortId,
                                onPortTap = { portId -> onPortClick(panelId, portId) }
                            )
                        }
                    }

                    if (!targeted) {
                        Surface(
                            color = CharcoalBackground.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isOrbLocked) LockCyan else CharcoalOutline),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (isOrbLocked) {
                                    "Y-PLANE ORB LOCKED • $inlierCount INLIERS (EMA 0.35)"
                                } else {
                                    "SEARCHING Y-PLANE ORB FEATURES…"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOrbLocked) LockCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                // Reference Photo Fallback (or Rack Blueprint if seeded without photo)
                val fallbackOverlays = remember(ports) {
                    ports.orEmpty().map { detail ->
                        ProjectedPortOverlay(
                            portId = detail.port.portId,
                            label = detail.port.label,
                            status = detail.connection?.status,
                            rect = RectF(
                                detail.port.normX,
                                detail.port.normY,
                                detail.port.normX + detail.port.normW,
                                detail.port.normY + detail.port.normH
                            )
                        )
                    }
                }
                val aspect = refBitmap?.let {
                    (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(1.2f, 2.2f)
                } ?: 1.85f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(CharcoalSurface, RoundedCornerShape(12.dp))
                ) {
                    val bmp = refBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Reference Panel Photo",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    PortOverlayCanvas(
                        overlays = fallbackOverlays,
                        isLocked = false,
                        textMeasurer = textMeasurer,
                        onPortTap = { portId -> onPortClick(panelId, portId) }
                    )
                    Surface(
                        color = CharcoalBackground.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CharcoalOutline),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (bmp != null) "Reference photo" else "Panel blueprint",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (targetLive) {
                if (hudEnabled) {
                    Spacer(Modifier.height(8.dp))
                    TelemetryHudCard(
                        slmState = slmState,
                        visionState = visionState,
                        panelCount = panels.size,
                        modifier = Modifier.heightIn(max = 128.dp).verticalScroll(rememberScrollState())
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = toggleLiveAlignment,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Show reference") }
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "PORT MATRIX (${ports.orEmpty().size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockCyan
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(ports.orEmpty(), key = { it.port.portId }) { detail ->
                        PortTile(
                            detail = detail,
                            isHighlighted = isOrbLocked && (targetPortId == null ||
                                (cameraAvailable && liveAlignmentEnabled && detail.port.portId == targetPortId &&
                                    projectedOverlays.any { it.portId == targetPortId })),
                            onClick = { onPortClick(panelId, detail.port.portId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortOverlayCanvas(
    overlays: List<ProjectedPortOverlay>,
    isLocked: Boolean,
    textMeasurer: TextMeasurer,
    targetPortId: String? = null,
    onPortTap: (String) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(overlays) {
                detectTapGestures { offset ->
                    val nx = offset.x / size.width
                    val ny = offset.y / size.height
                    val hit = overlays.firstOrNull { item ->
                        nx in item.rect.left..item.rect.right &&
                            ny in item.rect.top..item.rect.bottom
                    }
                    if (hit != null) {
                        onPortTap(hit.portId)
                    }
                }
            }
    ) {
        for (item in overlays) {
            val left = item.rect.left * size.width
            val top = item.rect.top * size.height
            if (targetPortId != null) {
                if (isLocked && item.portId == targetPortId) {
                    drawTargetPortIndicator(
                        rect = Rect(left, top, item.rect.right * size.width, item.rect.bottom * size.height),
                        label = item.label,
                        textMeasurer = textMeasurer,
                        otherCenters = item.otherPortCenters?.map {
                            Offset(it.x * size.width, it.y * size.height)
                        }
                    )
                }
                continue
            }
            val w = (item.rect.width() * size.width).coerceAtLeast(12f)
            val h = (item.rect.height() * size.height).coerceAtLeast(12f)
            val color = if (isLocked) LockCyan else statusColor(item.status)
            drawRect(
                color = color.copy(alpha = 0.22f),
                topLeft = Offset(left, top),
                size = Size(w, h)
            )
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawPortOverlayLabel(
                textMeasurer = textMeasurer,
                text = item.label,
                topLeft = Offset(left + 2.dp.toPx(), top + 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun StatusLegendRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(color = LockCyan, label = "LOCK")
        LegendDot(color = StatusActiveGreen, label = "ACTIVE")
        LegendDot(color = StatusPendingAmber, label = "MAINT")
        LegendDot(color = StatusFaultyRed, label = "FAULT")
        LegendDot(color = StatusUnmappedGray, label = "FREE")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun PortTile(
    detail: PortWithDetails,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val accent = statusColor(detail.connection?.status)
    val openLogs = detail.maintenanceLogs.count { !it.isResolved }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurfaceElevated),
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) LockCyan else accent.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "P${detail.port.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(accent, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = detail.connection?.destination?.ifBlank { "Unassigned" } ?: "Unassigned",
                style = MaterialTheme.typography.bodyMedium,
                color = if (detail.connection != null) TextPrimary else TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (openLogs > 0) "$openLogs OPEN NOTE" else statusLabel(detail.connection?.status),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
