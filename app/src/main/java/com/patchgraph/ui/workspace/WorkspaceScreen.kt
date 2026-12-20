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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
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
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.data.storage.OrbFeatureData
import com.patchgraph.ui.components.OverlayStatusPill
import com.patchgraph.ui.components.PatchGraphDefaults
import com.patchgraph.ui.components.SectionHeader
import com.patchgraph.ui.components.StatusBadge
import com.patchgraph.ui.components.TelemetryHudCard
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.CharcoalSurfaceHigh
import com.patchgraph.ui.theme.HardwareBezelDark
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.StatusPendingContainer
import com.patchgraph.ui.theme.StatusUnmappedGray
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.TextTertiary
import com.patchgraph.ui.theme.livingPressScale
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusDisplayLabel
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
                        Text(
                            text = "Live locate",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Column(modifier = Modifier.padding(end = 8.dp)) {
                            Text(
                                text = panel?.name ?: "Panel workspace",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = panel?.location?.ifBlank { panelId } ?: panelId,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(PatchGraphSpacing.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    val hudInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { container.toggleHud() },
                        shape = CircleShape,
                        color = if (hudEnabled) CharcoalSurfaceHigh else CharcoalSurfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (hudEnabled) AccentPrimary else Color(0xFF26262A)
                        ),
                        interactionSource = hudInteraction,
                        modifier = Modifier
                            .size(40.dp)
                            .livingPressScale(hudInteraction)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Toggle diagnostics HUD",
                                tint = if (hudEnabled) AccentPrimary else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (!targeted) {
                        Spacer(modifier = Modifier.width(PatchGraphSpacing.xs))
                        val arInteraction = remember { MutableInteractionSource() }
                        FilterChip(
                            selected = liveAlignmentEnabled,
                            onClick = toggleLiveAlignment,
                            enabled = cameraAvailable,
                            shape = PillShape,
                            interactionSource = arInteraction,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .livingPressScale(arInteraction),
                            label = {
                                Text(
                                    text = when {
                                        !cameraAvailable -> "AR off"
                                        isOrbLocked -> "Locked ($inlierCount)"
                                        else -> "AR live"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = PatchGraphDefaults.filterChipColors(),
                            border = PatchGraphDefaults.filterChipBorder(
                                selected = liveAlignmentEnabled && cameraAvailable
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalBackground)
            )
        }
    ) { innerPadding ->
        val configuration = LocalConfiguration.current
        val shortWindow = configuration.screenHeightDp < 480
        val expandedWindow = configuration.screenWidthDp >= 840
        val nonTargetPreviewHeight = (configuration.screenHeightDp * 0.34f).dp.coerceIn(240.dp, 320.dp)
        val currentPanel = panel

        val previewBorderColor = if (isOrbLocked && liveAlignmentEnabled && cameraAvailable) {
            AccentPrimary
        } else {
            Color(0xFF26262A)
        }

        val livePreviewContent: @Composable (Modifier) -> Unit = { containerModifier ->
            Surface(
                color = CharcoalSurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, previewBorderColor),
                modifier = containerModifier
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large),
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
                                VisionTelemetryState(
                                    orbKeypoints = ref.keypoints.size,
                                    inputMode = "Y_PLANE_HOMOGRAPHY"
                                )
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
                        OverlayStatusPill(
                            text = if (isOrbLocked) {
                                "ORB locked · $inlierCount inliers"
                            } else {
                                "Searching ORB features…"
                            },
                            isActive = isOrbLocked,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(PatchGraphSpacing.sm)
                        )
                    }
                }
            }
        }

        val referenceContent: @Composable () -> Unit = {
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

            Surface(
                color = CharcoalSurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, Color(0xFF26262A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large)
                ) {
                    val bmp = refBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Reference panel photo",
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
                    OverlayStatusPill(
                        text = if (bmp != null) "Reference photo" else "Panel blueprint",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(PatchGraphSpacing.sm)
                    )
                }
            }
        }

        val targetedHeaderContent: @Composable () -> Unit = {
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
                    .padding(vertical = PatchGraphSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.xs)
            ) {
                Text(
                    text = targetPort?.let { "Port ${it.label}" } ?: "Target port",
                    style = if (shortWindow) MaterialTheme.typography.titleLarge
                    else MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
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
                        color = TextPrimary
                    )
                    panel?.let {
                        Text(
                            text = listOf(it.name, it.location).filter(String::isNotBlank).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Text(
                    text = trackingMessage,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (targetLocked) AccentPrimary else TextSecondary
                )
            }
        }

        val referenceToggleButton: @Composable (String, Boolean, Modifier) -> Unit =
            { label, enabled, modifier ->
                val interactionSource = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = toggleLiveAlignment,
                    enabled = enabled,
                    shape = PillShape,
                    interactionSource = interactionSource,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CharcoalSurfaceElevated,
                        contentColor = TextPrimary,
                        disabledContainerColor = CharcoalSurface,
                        disabledContentColor = TextSecondary
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = Color(0xFF26262A)
                    ),
                    modifier = modifier
                        .fillMaxWidth()
                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                        .livingPressScale(interactionSource)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

        if (targeted && expandedWindow && targetLive) {
            // Expanded-window two-pane layout per design.md
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = PatchGraphSpacing.xl, vertical = PatchGraphSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.xl)
            ) {
                livePreviewContent(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("live-locate-preview")
                )

                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
                ) {
                    targetedHeaderContent()
                    if (hudEnabled) {
                        TelemetryHudCard(
                            slmState = slmState,
                            visionState = visionState,
                            panelCount = panels.size,
                            maxHeight = 128.dp
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    referenceToggleButton("Show reference", true, Modifier)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = if (expandedWindow) PatchGraphSpacing.xl else PatchGraphSpacing.lg)
            ) {
                if (!targeted && hudEnabled) {
                    Spacer(modifier = Modifier.height(PatchGraphSpacing.sm))
                    TelemetryHudCard(
                        slmState = slmState,
                        visionState = visionState,
                        panelCount = panels.size
                    )
                }

                if (targeted) {
                    targetedHeaderContent()
                    if (!targetLive) {
                        referenceToggleButton(
                            if (cameraAvailable) "Resume camera" else "Camera unavailable",
                            cameraAvailable,
                            Modifier
                        )
                        Spacer(Modifier.height(PatchGraphSpacing.sm))
                    }
                }

                if (targeted && !targetLive && hudEnabled) {
                    TelemetryHudCard(
                        slmState = slmState,
                        visionState = visionState,
                        panelCount = panels.size,
                        maxHeight = 128.dp
                    )
                    Spacer(Modifier.height(PatchGraphSpacing.sm))
                }

                if (!targetLive) {
                    StatusLegendRow()
                    Spacer(modifier = Modifier.height(PatchGraphSpacing.sm))
                }

                if (liveAlignmentEnabled && cameraAvailable) {
                    val previewModifier = if (targetLive) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("live-locate-preview")
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(nonTargetPreviewHeight)
                    }
                    livePreviewContent(previewModifier)
                } else {
                    referenceContent()
                }

                if (targetLive) {
                    if (hudEnabled) {
                        Spacer(Modifier.height(PatchGraphSpacing.sm))
                        TelemetryHudCard(
                            slmState = slmState,
                            visionState = visionState,
                            panelCount = panels.size,
                            maxHeight = 128.dp
                        )
                    }
                    Spacer(Modifier.height(PatchGraphSpacing.sm))
                    referenceToggleButton("Show reference", true, Modifier)
                    Spacer(Modifier.height(PatchGraphSpacing.sm))
                } else {
                    Spacer(modifier = Modifier.height(PatchGraphSpacing.md))
                    SectionHeader(
                        title = "Port matrix",
                        count = ports.orEmpty().size
                    )
                    Spacer(modifier = Modifier.height(PatchGraphSpacing.sm))

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm),
                        contentPadding = PaddingValues(bottom = PatchGraphSpacing.xl),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ports.orEmpty(), key = { it.port.portId }) { detail ->
                            val highlighted = isOrbLocked && (targetPortId == null ||
                                (cameraAvailable && liveAlignmentEnabled && detail.port.portId == targetPortId &&
                                    projectedOverlays.any { it.portId == targetPortId }))
                            PortTile(
                                detail = detail,
                                isHighlighted = highlighted,
                                onClick = { onPortClick(panelId, detail.port.portId) }
                            )
                        }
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
            val color = if (isLocked) AccentPrimary else statusColor(item.status)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusLegendRow() {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.xs)
    ) {
        LegendItem(
            color = AccentPrimary,
            label = "Lock",
            icon = Icons.Default.CenterFocusStrong,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        LegendItem(
            color = StatusActiveGreen,
            label = "Active",
            icon = Icons.Default.CheckCircle,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        LegendItem(
            color = StatusPendingAmber,
            label = "Pending",
            icon = Icons.Default.Build,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        LegendItem(
            color = StatusFaultyRed,
            label = "Faulty",
            icon = Icons.Default.ErrorOutline,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        LegendItem(
            color = StatusUnmappedGray,
            label = "Free",
            icon = null,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

private val tileParentheticalRegex = Regex("""\s*\([^)]*\)""")
private val tileTrailingInterfaceRegex = Regex(
    """\s+(?:Gi|Fa|Te|Eth|Et|Fo|Hu|Xe|ge-|xe-)\d+(?:/\d+)*\s*$""",
    RegexOption.IGNORE_CASE
)

private fun compactTileDestination(raw: String): String {
    var s = raw
        .replace(tileParentheticalRegex, "")
        .replace(tileTrailingInterfaceRegex, "")
        .replace(Regex("""\s+"""), " ")
        .trim()
    if (s.isEmpty()) return "Unassigned"

    s = s
        .replace(Regex("""\bManagement\s+Console\b""", RegexOption.IGNORE_CASE), "Console")
        .replace(Regex("""\bReplication\s+Trunk\b""", RegexOption.IGNORE_CASE), "Trunk")
        .replace(Regex("""\bTemp/Humidity\s+PDU\b""", RegexOption.IGNORE_CASE), "PDU")
        .replace(Regex("""\bCage\s+Access\s+Controller\b""", RegexOption.IGNORE_CASE), "Access")
        .replace(Regex("""\s+"""), " ")
        .trim()

    val words = s.split(' ')
    return if (words.size > 3) {
        words.take(3).joinToString(" ")
    } else {
        s
    }
}

@Composable
private fun PortTile(
    detail: PortWithDetails,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val status = detail.connection?.status
    val accent = statusColor(status)
    val ledColor = if (isHighlighted) AccentPrimary else accent
    val isLit = isHighlighted ||
        status == ConnectionStatus.ACTIVE ||
        status == ConnectionStatus.MAINTENANCE_PENDING ||
        status == ConnectionStatus.FAULTY
    val rawDestination = detail.connection?.destination.orEmpty()
    val hasDestination = rawDestination.isNotBlank()
    val displayDestination = if (hasDestination) compactTileDestination(rawDestination) else "Unassigned"
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        color = CharcoalSurfaceElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) AccentPrimary else Color(0xFF26262A)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .livingPressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top 3.dp semantic status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(if (isLit) ledColor else accent.copy(alpha = 0.28f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: monospace port stamp pill
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                        .background(HardwareBezelDark)
                        .border(
                            width = 1.dp,
                            color = if (isLit) ledColor.copy(alpha = 0.35f) else Color(0xFF26262A),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "P${detail.port.label}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isHighlighted) AccentPrimary else TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Middle: 1–2 line destination text
                Text(
                    text = displayDestination,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (hasDestination) TextPrimary else TextTertiary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )

                // Bottom: compact StatusBadge ("Pending" instead of "Maintenance pending")
                StatusBadge(status = detail.connection?.status, compact = true)
            }
        }
    }
}
