package com.patchgraph.ui.onboard

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.patchgraph.AppContainer
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.data.db.PortEntity
import com.patchgraph.ui.components.OverlayStatusPill
import com.patchgraph.ui.components.PatchGraphDefaults
import com.patchgraph.ui.components.SectionHeader
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.CharcoalSurfaceHigh
import com.patchgraph.ui.theme.GlassScrimHeavy
import com.patchgraph.ui.theme.PatchGraphMotion
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.StatusPendingContainer
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.livingPressScale
import com.patchgraph.vision.PortGridGenerator
import com.patchgraph.vision.QuickGridConfig
import com.patchgraph.vision.RecognizedPortLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.Executors

private data class CapturedDraft(
    val panelId: String,
    val bitmap: Bitmap,
    val imagePath: String,
    val orbPath: String,
    val ocrLabels: List<RecognizedPortLabel>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onPanelCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val textMeasurer: TextMeasurer = rememberTextMeasurer()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var panelName by remember { mutableStateOf("") }
    var panelLocation by remember { mutableStateOf("") }
    var metadataExpanded by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Align patch panel inside frame") }

    var draft by remember { mutableStateOf<CapturedDraft?>(null) }
    var gridConfig by remember { mutableStateOf(QuickGridConfig()) }
    var editablePorts by remember { mutableStateOf<List<PortEntity>>(emptyList()) }
    var customLabelsByIndex by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var editingPortIndex by remember { mutableStateOf<Int?>(null) }
    var renameText by remember { mutableStateOf("") }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    val regeneratePorts: (String, QuickGridConfig, Map<Int, String>) -> List<PortEntity> =
        { panelId, config, preserved ->
            PortGridGenerator.generatePorts(panelId, config).mapIndexed { index, port ->
                val custom = preserved[index]
                if (custom != null) port.copy(label = custom) else port
            }
        }

    val activeEditIndex = editingPortIndex
    val activeEditPort = activeEditIndex?.let { editablePorts.getOrNull(it) }
    if (activeEditIndex != null && activeEditPort != null) {
        AlertDialog(
            onDismissRequest = { editingPortIndex = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = CharcoalSurfaceHigh,
            title = {
                Text(
                    text = "Rename port ${activeEditPort.label}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Port label") },
                    shape = MaterialTheme.shapes.medium,
                    colors = PatchGraphDefaults.textFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                val applyInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        val updated = renameText.trim()
                        if (updated.isNotEmpty()) {
                            customLabelsByIndex = customLabelsByIndex + (activeEditIndex to updated)
                            editablePorts = editablePorts.mapIndexed { idx, port ->
                                if (idx == activeEditIndex) port.copy(label = updated) else port
                            }
                        }
                        editingPortIndex = null
                    },
                    shape = PillShape,
                    colors = PatchGraphDefaults.primaryButtonColors(),
                    interactionSource = applyInteraction,
                    modifier = Modifier
                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                        .livingPressScale(applyInteraction)
                ) {
                    Text("Apply", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingPortIndex = null },
                    shape = PillShape,
                    modifier = Modifier.heightIn(min = PatchGraphSpacing.minTouchTarget)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
            }
        )
    }

    Scaffold(
        containerColor = CharcoalBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (draft == null) "Onboard panel" else "Map ports",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalBackground)
            )
        }
    ) { innerPadding ->
        val currentDraft = draft
        if (currentDraft == null) {
            // Capture Phase
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PatchGraphSpacing.lg, vertical = PatchGraphSpacing.md),
                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
            ) {
                // Collapsible metadata card so typing never crushes the CameraX preview
                Surface(
                    color = CharcoalSurfaceElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Surface(
                            onClick = { metadataExpanded = !metadataExpanded },
                            color = Color.Transparent,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .semantics {
                                    stateDescription = if (metadataExpanded) "Expanded" else "Collapsed"
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PatchGraphSpacing.lg, vertical = PatchGraphSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = panelName.ifBlank { "Panel details" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = panelLocation.ifBlank { "Optional · Tap to set name & location" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (metadataExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = metadataExpanded,
                            enter = expandVertically(animationSpec = PatchGraphMotion.expandSpring()),
                            exit = shrinkVertically(animationSpec = PatchGraphMotion.expandSpring())
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = PatchGraphSpacing.lg,
                                        end = PatchGraphSpacing.lg,
                                        bottom = PatchGraphSpacing.lg
                                    ),
                                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                            ) {
                                OutlinedTextField(
                                    value = panelName,
                                    onValueChange = { panelName = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Panel name (e.g. Lab 3 Rack A)") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = PatchGraphDefaults.textFieldColors()
                                )

                                OutlinedTextField(
                                    value = panelLocation,
                                    onValueChange = { panelLocation = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Location / rack") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = PatchGraphDefaults.textFieldColors()
                                )
                            }
                        }
                    }
                }

                // Rounded CameraX Preview Container
                Surface(
                    color = CharcoalSurface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .heightIn(min = 320.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        if (hasCameraPermission) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                    providerFuture.addListener(
                                        {
                                            val cameraProvider = providerFuture.get()
                                            val preview = Preview.Builder().build().apply {
                                                surfaceProvider = previewView.surfaceProvider
                                            }
                                            val imageAnalysis = ImageAnalysis.Builder()
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()
                                                .apply {
                                                    setAnalyzer(analysisExecutor) { proxy ->
                                                        proxy.close()
                                                    }
                                                }

                                            cameraProvider.unbindAll()
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageCapture,
                                                imageAnalysis
                                            )
                                        },
                                        ContextCompat.getMainExecutor(ctx)
                                    )
                                    previewView
                                }
                            )

                            OverlayStatusPill(
                                text = if (isProcessing) "Processing…" else "Ready to capture",
                                isActive = !isProcessing,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(PatchGraphSpacing.md)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(PatchGraphSpacing.xl),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Camera permission is required to capture a reference patch panel.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusFaultyRed
                                )
                                Spacer(modifier = Modifier.height(PatchGraphSpacing.md))
                                val grantInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    shape = PillShape,
                                    colors = PatchGraphDefaults.primaryButtonColors(),
                                    interactionSource = grantInteraction,
                                    modifier = Modifier
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(grantInteraction)
                                ) {
                                    Text(
                                        text = "Grant camera permission",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        if (isProcessing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(GlassScrimHeavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
                                ) {
                                    CircularProgressIndicator(color = AccentPrimary)
                                    Text(
                                        text = statusMessage,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                val captureInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (!hasCameraPermission || isProcessing) return@Button
                        isProcessing = true
                        statusMessage = "Capturing panel image…"
                        imageCapture.takePicture(
                            analysisExecutor,
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val rotationDegrees = image.imageInfo.rotationDegrees
                                    val rawBitmap = runCatching { image.toBitmap() }.getOrNull()
                                    image.close()
                                    if (rawBitmap == null) {
                                        scope.launch {
                                            statusMessage = "Failed to decode captured frame"
                                            isProcessing = false
                                        }
                                        return
                                    }
                                    val bitmap = rotateAndDownscale(rawBitmap, rotationDegrees, maxEdgePx = 1024)
                                    scope.launch {
                                        runCatching {
                                            val panelId = UUID.randomUUID().toString()
                                            statusMessage = "Saving reference image…"
                                            val imagePath = container.imageFileStore.savePanelBitmap(panelId, bitmap)

                                            statusMessage = "Extracting ORB descriptors…"
                                            val orbFeatures = container.orbHomographyTracker.extractFeatures(bitmap)
                                            val kpCount = orbFeatures.keypoints.size
                                            val orbPath = try {
                                                container.orbFeatureStore.saveOrbFeatures(
                                                    panelId = panelId,
                                                    keypoints = orbFeatures.keypoints,
                                                    descriptors = orbFeatures.descriptors
                                                )
                                            } finally {
                                                orbFeatures.release()
                                            }
                                            container.updateVisionTelemetry(
                                                VisionTelemetryState(
                                                    orbKeypoints = kpCount,
                                                    inputMode = "ONBOARD_CAPTURE"
                                                )
                                            )

                                            statusMessage = "Detecting port labels (OCR)…"
                                            val ocrLabels = try {
                                                container.portLabelOcrEngine.detectPortLabels(bitmap)
                                            } catch (err: CancellationException) {
                                                throw err
                                            } catch (err: Exception) {
                                                emptyList()
                                            }

                                            customLabelsByIndex = emptyMap()
                                            draft = CapturedDraft(
                                                panelId = panelId,
                                                bitmap = bitmap,
                                                imagePath = imagePath,
                                                orbPath = orbPath,
                                                ocrLabels = ocrLabels
                                            )
                                            editablePorts = PortGridGenerator.generatePorts(panelId, gridConfig)
                                            statusMessage = "Captured ($kpCount ORB keypoints). Fit grid or tap ports to rename."
                                        }.onFailure { err ->
                                            statusMessage = "Capture failed: ${err.message}"
                                        }
                                        isProcessing = false
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    scope.launch {
                                        statusMessage = "Capture error: ${exception.message}"
                                        isProcessing = false
                                    }
                                }
                            }
                        )
                    },
                    enabled = hasCameraPermission && !isProcessing,
                    shape = PillShape,
                    colors = PatchGraphDefaults.primaryButtonColors(),
                    interactionSource = captureInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = PatchGraphSpacing.primaryCtaHeight)
                        .livingPressScale(captureInteraction)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                    Text(
                        text = "Capture & open grid",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else {
            // Quick-Grid Port Editor Phase
            var showOcrLabels by remember(currentDraft.panelId) { mutableStateOf(true) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PatchGraphSpacing.lg, vertical = PatchGraphSpacing.md),
                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
            ) {
                Text(
                    text = "Fit the grid to the sockets, then tap any box to rename it. Custom names are kept when resizing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                val aspect = (currentDraft.bitmap.width.toFloat() / currentDraft.bitmap.height.coerceAtLeast(1))
                    .coerceIn(0.6f, 2.2f)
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
                        Image(
                            bitmap = currentDraft.bitmap.asImageBitmap(),
                            contentDescription = "Captured panel",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .pointerInput(editablePorts) {
                                    detectTapGestures { offset ->
                                        val nx = offset.x / size.width
                                        val ny = offset.y / size.height
                                        val hitIndex = editablePorts.indexOfFirst { port ->
                                            nx in port.normX..(port.normX + port.normW) &&
                                                ny in port.normY..(port.normY + port.normH)
                                        }
                                        if (hitIndex >= 0) {
                                            editingPortIndex = hitIndex
                                            renameText = editablePorts[hitIndex].label
                                        }
                                    }
                                }
                        ) {
                            for (port in editablePorts) {
                                val left = port.normX * size.width
                                val top = port.normY * size.height
                                val w = port.normW * size.width
                                val h = port.normH * size.height
                                drawRect(
                                    color = AccentPrimary.copy(alpha = 0.14f),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h)
                                )
                                drawRect(
                                    color = AccentPrimary,
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                                drawBackedLabel(
                                    textMeasurer = textMeasurer,
                                    text = port.label,
                                    textColor = TextPrimary,
                                    origin = Offset(left + 2.dp.toPx(), top + 2.dp.toPx())
                                )
                            }
                            if (showOcrLabels) {
                                for (hint in currentDraft.ocrLabels) {
                                    drawBackedLabel(
                                        textMeasurer = textMeasurer,
                                        text = hint.label,
                                        textColor = StatusPendingAmber,
                                        origin = Offset(
                                            hint.normX * size.width,
                                            hint.normY * size.height
                                        )
                                    )
                                }
                            }
                        }

                        OverlayStatusPill(
                            text = "${editablePorts.size} ports",
                            isActive = true,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(PatchGraphSpacing.sm)
                        )
                    }
                }

                // Matte graphite controls card
                Surface(
                    color = CharcoalSurfaceElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(PatchGraphSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
                    ) {
                        SectionHeader(
                            title = "Grid layout",
                            count = editablePorts.size
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                        ) {
                            listOf(1, 2).forEach { rows ->
                                val selected = gridConfig.rows == rows
                                val chipInteraction = remember { MutableInteractionSource() }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = gridConfig.copy(rows = rows)
                                        gridConfig = next
                                        editablePorts = regeneratePorts(
                                            currentDraft.panelId,
                                            next,
                                            customLabelsByIndex
                                        )
                                    },
                                    shape = PillShape,
                                    interactionSource = chipInteraction,
                                    modifier = Modifier
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(chipInteraction),
                                    label = {
                                        Text(
                                            text = "$rows ${if (rows > 1) "rows" else "row"}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = PatchGraphDefaults.filterChipColors(),
                                    border = PatchGraphDefaults.filterChipBorder(selected = selected)
                                )
                            }
                            listOf(8, 12, 24).forEach { cols ->
                                val selected = gridConfig.colsPerRow == cols
                                val chipInteraction = remember { MutableInteractionSource() }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = gridConfig.copy(colsPerRow = cols)
                                        gridConfig = next
                                        editablePorts = regeneratePorts(
                                            currentDraft.panelId,
                                            next,
                                            customLabelsByIndex
                                        )
                                    },
                                    shape = PillShape,
                                    interactionSource = chipInteraction,
                                    modifier = Modifier
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(chipInteraction),
                                    label = {
                                        Text(
                                            text = "$cols/row",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = PatchGraphDefaults.filterChipColors(),
                                    border = PatchGraphDefaults.filterChipBorder(selected = selected)
                                )
                            }
                            if (currentDraft.ocrLabels.isNotEmpty()) {
                                val ocrInteraction = remember { MutableInteractionSource() }
                                FilterChip(
                                    selected = showOcrLabels,
                                    onClick = { showOcrLabels = !showOcrLabels },
                                    shape = PillShape,
                                    interactionSource = ocrInteraction,
                                    modifier = Modifier
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(ocrInteraction),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "OCR hints (${currentDraft.ocrLabels.size})",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    colors = PatchGraphDefaults.filterChipColors(
                                        selectedContainerColor = StatusPendingContainer,
                                        selectedContentColor = StatusPendingAmber
                                    ),
                                    border = PatchGraphDefaults.filterChipBorder(
                                        selected = showOcrLabels,
                                        selectedColor = StatusPendingAmber.copy(alpha = 0.55f)
                                    )
                                )
                            }
                        }

                        GridSlider("Vertical position (Y)", gridConfig.originY, 0.05f..0.75f) { value ->
                            val next = gridConfig.copy(originY = value)
                            gridConfig = next
                            editablePorts = regeneratePorts(
                                currentDraft.panelId,
                                next,
                                customLabelsByIndex
                            )
                        }
                        GridSlider("Grid height", gridConfig.gridHeight, 0.12f..0.75f) { value ->
                            val next = gridConfig.copy(gridHeight = value)
                            gridConfig = next
                            editablePorts = regeneratePorts(
                                currentDraft.panelId,
                                next,
                                customLabelsByIndex
                            )
                        }
                        GridSlider("Horizontal offset (X)", gridConfig.originX, 0.02f..0.40f) { value ->
                            val next = gridConfig.copy(originX = value)
                            gridConfig = next
                            editablePorts = regeneratePorts(
                                currentDraft.panelId,
                                next,
                                customLabelsByIndex
                            )
                        }
                        GridSlider("Grid width", gridConfig.gridWidth, 0.40f..0.96f) { value ->
                            val next = gridConfig.copy(gridWidth = value)
                            gridConfig = next
                            editablePorts = regeneratePorts(
                                currentDraft.panelId,
                                next,
                                customLabelsByIndex
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                        ) {
                            val resetInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    customLabelsByIndex = emptyMap()
                                    editablePorts = PortGridGenerator.generatePorts(
                                        currentDraft.panelId,
                                        gridConfig
                                    )
                                },
                                shape = PillShape,
                                interactionSource = resetInteraction,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CharcoalSurface,
                                    contentColor = TextPrimary
                                ),
                                border = BorderStroke(1.dp, CharcoalOutlineSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                    .livingPressScale(resetInteraction)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reset grid",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            val retakeInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    draft = null
                                    editablePorts = emptyList()
                                    customLabelsByIndex = emptyMap()
                                    editingPortIndex = null
                                    statusMessage = "Align patch panel inside frame"
                                },
                                shape = PillShape,
                                interactionSource = retakeInteraction,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CharcoalSurface,
                                    contentColor = TextSecondary
                                ),
                                border = BorderStroke(1.dp, CharcoalOutlineSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                    .livingPressScale(retakeInteraction)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Retake",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                val saveInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (isProcessing) return@Button
                        isProcessing = true
                        scope.launch {
                            val panel = PanelEntity(
                                panelId = currentDraft.panelId,
                                name = panelName.ifBlank { "Patch Panel ${System.currentTimeMillis() % 1000}" },
                                location = panelLocation.ifBlank { "Server Room" },
                                imagePath = currentDraft.imagePath,
                                orbDataPath = currentDraft.orbPath,
                                imageWidth = currentDraft.bitmap.width,
                                imageHeight = currentDraft.bitmap.height,
                                createdAt = System.currentTimeMillis()
                            )
                            container.panelRepository.savePanelWithPorts(panel, editablePorts)
                            isProcessing = false
                            onPanelCreated(panel.panelId)
                        }
                    },
                    enabled = !isProcessing && editablePorts.isNotEmpty(),
                    shape = PillShape,
                    colors = PatchGraphDefaults.primaryButtonColors(),
                    interactionSource = saveInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = PatchGraphSpacing.primaryCtaHeight)
                        .livingPressScale(saveInteraction)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                    Text(
                        text = "Save panel",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(PatchGraphSpacing.sm))
            }
        }
    }
}

private fun DrawScope.drawBackedLabel(
    textMeasurer: TextMeasurer,
    text: String,
    textColor: Color,
    origin: Offset
) {
    if (text.isBlank()) return
    val layout = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        ),
        softWrap = false
    )
    val padX = 4.dp.toPx()
    val padY = 2.dp.toPx()
    val pillW = layout.size.width + padX * 2f
    val pillH = layout.size.height + padY * 2f
    if (pillW > size.width || pillH > size.height) return

    val clampedX = origin.x.coerceIn(0f, size.width - pillW)
    val clampedY = origin.y.coerceIn(0f, size.height - pillH)
    drawRoundRect(
        color = GlassScrimHeavy,
        topLeft = Offset(clampedX, clampedY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(clampedX + padX, clampedY + padY)
    )
}

@Composable
private fun GridSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AccentPrimary,
                activeTrackColor = AccentPrimary,
                inactiveTrackColor = CharcoalOutline
            )
        )
    }
}

private fun rotateAndDownscale(
    source: Bitmap,
    rotationDegrees: Int,
    maxEdgePx: Int
): Bitmap {
    val normalizedRot = ((rotationDegrees % 360) + 360) % 360
    val rotated = if (normalizedRot != 0) {
        val matrix = Matrix().apply { postRotate(normalizedRot.toFloat()) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true).also {
            if (it !== source) source.recycle()
        }
    } else {
        source
    }

    val longest = maxOf(rotated.width, rotated.height)
    if (longest <= maxEdgePx) return rotated

    val scale = maxEdgePx.toFloat() / longest.toFloat()
    val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
    val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
        if (it !== rotated) rotated.recycle()
    }
}
