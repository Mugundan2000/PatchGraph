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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.patchgraph.AppContainer
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.data.db.PortEntity
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Align patch panel inside frame") }
    var analyzedFrames by remember { mutableIntStateOf(0) }

    var draft by remember { mutableStateOf<CapturedDraft?>(null) }
    var gridConfig by remember { mutableStateOf(QuickGridConfig()) }
    var editablePorts by remember { mutableStateOf<List<PortEntity>>(emptyList()) }
    var editingPort by remember { mutableStateOf<PortEntity?>(null) }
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

    editingPort?.let { target ->
        AlertDialog(
            onDismissRequest = { editingPort = null },
            containerColor = CharcoalSurface,
            title = { Text("Rename Port ${target.label}", color = LockCyan) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Port Label") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LockCyan,
                        unfocusedBorderColor = CharcoalOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = renameText.trim()
                        if (updated.isNotEmpty()) {
                            editablePorts = editablePorts.map {
                                if (it.portId == target.portId) it.copy(label = updated) else it
                            }
                        }
                        editingPort = null
                    }
                ) {
                    Text("APPLY", color = LockCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPort = null }) {
                    Text("CANCEL", color = TextSecondary)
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
                        text = if (draft == null) "ONBOARD PANEL" else "QUICK-GRID PORT EDITOR",
                        style = MaterialTheme.typography.titleMedium,
                        color = LockCyan
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = panelName,
                    onValueChange = { panelName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Panel Name (e.g. Lab 3 Rack A)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LockCyan,
                        unfocusedBorderColor = CharcoalOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = LockCyan,
                        unfocusedLabelColor = TextSecondary
                    )
                )

                OutlinedTextField(
                    value = panelLocation,
                    onValueChange = { panelLocation = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Location / Rack") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LockCyan,
                        unfocusedBorderColor = CharcoalOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = LockCyan,
                        unfocusedLabelColor = TextSecondary
                    )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(CharcoalSurface, RoundedCornerShape(12.dp))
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
                                                    previewView.post { analyzedFrames++ }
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

                        Surface(
                            color = CharcoalBackground.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, LockCyan),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "LIVE CAMERAX • FRAMES $analyzedFrames",
                                style = MaterialTheme.typography.labelSmall,
                                color = LockCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Camera permission is required to capture a reference patch panel.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusFaultyRed
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LockCyan,
                                    contentColor = CharcoalBackground
                                )
                            ) {
                                Text("GRANT CAMERA PERMISSION")
                            }
                        }
                    }

                    if (isProcessing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CharcoalBackground.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = LockCyan)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusActiveGreen
                )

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

                                            draft = CapturedDraft(
                                                panelId = panelId,
                                                bitmap = bitmap,
                                                imagePath = imagePath,
                                                orbPath = orbPath,
                                                ocrLabels = ocrLabels
                                            )
                                            editablePorts = PortGridGenerator.generatePorts(panelId, gridConfig)
                                            statusMessage = "Captured ($kpCount ORB keypoints). Adjust Quick-Grid or tap ports to rename."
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LockCyan,
                        contentColor = CharcoalBackground
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CAPTURE & OPEN QUICK-GRID",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        } else {
            var showOcrLabels by remember(currentDraft.panelId) { mutableStateOf(true) }
            // Quick-Grid Port Editor Phase
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LockCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Ports: ${editablePorts.size} • Fit the grid to the sockets, then tap a box to rename it.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LockCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }

                if (currentDraft.ocrLabels.isNotEmpty()) {
                    FilterChip(
                        selected = showOcrLabels,
                        onClick = { showOcrLabels = !showOcrLabels },
                        label = { Text("OCR numbering hints (${currentDraft.ocrLabels.size})") }
                    )
                }

                val aspect = (currentDraft.bitmap.width.toFloat() / currentDraft.bitmap.height.coerceAtLeast(1))
                    .coerceIn(0.6f, 2.2f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(CharcoalSurface, RoundedCornerShape(12.dp))
                ) {
                    Image(
                        bitmap = currentDraft.bitmap.asImageBitmap(),
                        contentDescription = "Captured Panel",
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
                                    val hit = editablePorts.firstOrNull { port ->
                                        nx in port.normX..(port.normX + port.normW) &&
                                            ny in port.normY..(port.normY + port.normH)
                                    }
                                    if (hit != null) {
                                        editingPort = hit
                                        renameText = hit.label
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
                                color = LockCyan.copy(alpha = 0.2f),
                                topLeft = Offset(left, top),
                                size = Size(w, h)
                            )
                            drawRect(
                                color = LockCyan,
                                topLeft = Offset(left, top),
                                size = Size(w, h),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawText(
                                textLayoutResult = textMeasurer.measure(port.label, TextStyle(color = TextPrimary, fontSize = 10.sp)),
                                topLeft = Offset(left + 2.dp.toPx(), top + 2.dp.toPx())
                            )
                        }
                        if (showOcrLabels) {
                            for (hint in currentDraft.ocrLabels) {
                                drawText(
                                    textLayoutResult = textMeasurer.measure(hint.label, TextStyle(color = StatusPendingAmber, fontSize = 10.sp)),
                                    topLeft = Offset(hint.normX * size.width, hint.normY * size.height)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "QUICK-GRID LAYOUT",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2).forEach { rows ->
                        FilterChip(
                            selected = gridConfig.rows == rows,
                            onClick = {
                                val next = gridConfig.copy(rows = rows)
                                gridConfig = next
                                editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                            },
                            label = { Text("$rows ROW${if (rows > 1) "S" else ""}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LockCyan.copy(alpha = 0.2f),
                                selectedLabelColor = LockCyan
                            )
                        )
                    }
                    listOf(8, 12, 24).forEach { cols ->
                        FilterChip(
                            selected = gridConfig.colsPerRow == cols,
                            onClick = {
                                val next = gridConfig.copy(colsPerRow = cols)
                                gridConfig = next
                                editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                            },
                            label = { Text("$cols/ROW") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LockCyan.copy(alpha = 0.2f),
                                selectedLabelColor = LockCyan
                            )
                        )
                    }
                }

                GridSlider("Vertical Position (Y)", gridConfig.originY, 0.05f..0.75f) { value ->
                    val next = gridConfig.copy(originY = value)
                    gridConfig = next
                    editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                }
                GridSlider("Grid Height", gridConfig.gridHeight, 0.12f..0.75f) { value ->
                    val next = gridConfig.copy(gridHeight = value)
                    gridConfig = next
                    editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                }
                GridSlider("Horizontal Offset (X)", gridConfig.originX, 0.02f..0.40f) { value ->
                    val next = gridConfig.copy(originX = value)
                    gridConfig = next
                    editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                }
                GridSlider("Grid Width", gridConfig.gridWidth, 0.40f..0.96f) { value ->
                    val next = gridConfig.copy(gridWidth = value)
                    gridConfig = next
                    editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, next)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            editablePorts = PortGridGenerator.generatePorts(currentDraft.panelId, gridConfig)
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CharcoalOutline)
                    ) {
                        Icon(Icons.Default.GridOn, contentDescription = null, tint = LockCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RESET GRID", style = MaterialTheme.typography.labelSmall, color = LockCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            draft = null
                            editablePorts = emptyList()
                            statusMessage = "Align patch panel inside frame"
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CharcoalOutline)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RETAKE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusActiveGreen,
                        contentColor = CharcoalBackground
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAVE PANEL & ${editablePorts.size} PORTS",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = LockCyan
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LockCyan,
                activeTrackColor = LockCyan,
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
