package com.patchgraph.ui.lookup

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.AppContainer
import com.patchgraph.ai.GraphJsonParser
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.MaintenanceLogEntity
import com.patchgraph.ui.components.PatchGraphDefaults
import com.patchgraph.ui.components.StatusBadge
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalOutlineSubtle
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.CharcoalSurfaceHigh
import com.patchgraph.ui.theme.OnAccentPrimary
import com.patchgraph.ui.theme.PatchGraphMotion
import com.patchgraph.ui.theme.PatchGraphSpacing
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyContainer
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.StatusPendingContainer
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.livingPressScale
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusContainerColor
import com.patchgraph.ui.theme.statusDisplayLabel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LookupScreen(
    container: AppContainer,
    panelId: String,
    portId: String,
    onBack: () -> Unit,
    onLocate: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val panel by container.panelRepository.observePanel(panelId)
        .collectAsStateWithLifecycle(initialValue = null)
    val portDetail by container.panelRepository.observePortDetail(portId)
        .collectAsStateWithLifecycle(initialValue = null)

    val voiceCapture = remember { container.createOfflineVoiceCapture() }
    val voiceState by voiceCapture.state.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf("") }
    var cableTag by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(ConnectionStatus.UNMAPPED) }
    var newNote by remember { mutableStateOf("") }
    var voiceCommandText by remember { mutableStateOf("") }
    var isParsingCommand by remember { mutableStateOf(false) }
    var editExpanded by rememberSaveable(portId) { mutableStateOf(false) }
    var notesExpanded by rememberSaveable(portId) { mutableStateOf(false) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceCapture.stopListening()
        }
    }

    LaunchedEffect(portDetail?.port?.portId, portDetail?.connection?.updatedAt) {
        val conn = portDetail?.connection
        if (conn != null) {
            destination = conn.destination
            cableTag = conn.cableTag
            status = conn.status
        }
    }

    LaunchedEffect(voiceState.partialTranscript) {
        if (voiceState.partialTranscript.isNotBlank()) {
            voiceCommandText = voiceState.partialTranscript
        }
    }

    val applyParsedCommand: (String) -> Unit = { transcript ->
        scope.launch {
            val openPort = portDetail?.port?.label ?: return@launch
            isParsingCommand = true
            try {
                val parsed = container.patchSlmEngine.parsePortCommand(
                    transcript = transcript,
                    defaultPortLabel = openPort
                )
                val mismatch = GraphJsonParser.mismatchedPort(openPort, transcript, parsed.portLabel)
                if (mismatch != null) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Command names port $mismatch. Port $openPort is open.")
                    return@launch
                }
                parsed.destination?.let { destination = it }
                parsed.cableTag?.let { cableTag = it }
                parsed.status?.let { status = it }
                parsed.maintenanceNote?.let {
                    newNote = it
                    notesExpanded = true
                }
                val mode = if (parsed.usedRegexFallback) "regex fallback" else "LiteRT-LM JSON"
                snackbarHostState.showSnackbar("Parsed command via $mode")
            } finally {
                isParsingCommand = false
            }
        }
    }

    val savedConnection = portDetail?.connection
    val savedDestination = savedConnection?.destination.orEmpty()
    val savedCableTag = savedConnection?.cableTag.orEmpty()
    val savedStatus = savedConnection?.status ?: ConnectionStatus.UNMAPPED
    val hasUnsavedChanges = portDetail != null && (
        destination != savedDestination ||
            cableTag != savedCableTag ||
            status != savedStatus
        )

    Scaffold(
        containerColor = CharcoalBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Port detail",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PatchGraphSpacing.lg, vertical = PatchGraphSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = PatchGraphSpacing.maxReadableWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.lg)
            ) {
                // Hero Port Identity
                Column(verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.xs)) {
                    Text(
                        text = portDetail?.port?.label?.let { "Port $it" } ?: "Port unavailable",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = savedConnection?.destination?.ifBlank { "Unassigned" } ?: "Unassigned",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = listOfNotNull(panel?.name, panel?.location?.takeIf { it.isNotBlank() })
                            .joinToString(" · ")
                            .ifBlank { "Panel details loading" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                // Primary Locate CTA (crisp monochrome pill)
                val locateInteraction = remember { MutableInteractionSource() }
                val locateEnabled = portDetail != null
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = PatchGraphSpacing.primaryCtaHeight)
                        .then(
                            if (locateEnabled) {
                                Modifier
                                    .livingPressScale(locateInteraction)
                                    .clip(PillShape)
                                    .background(AccentPrimary)
                                    .clickable(
                                        interactionSource = locateInteraction,
                                        indication = LocalIndication.current,
                                        onClick = onLocate
                                    )
                            } else {
                                Modifier
                                    .clip(PillShape)
                                    .background(CharcoalSurfaceHigh)
                            }
                        )
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            tint = if (locateEnabled) OnAccentPrimary else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(PatchGraphSpacing.sm))
                        Text(
                            text = "Locate in camera",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (locateEnabled) OnAccentPrimary else TextSecondary
                        )
                    }
                }

                // Glanceable Connection Summary
                Surface(
                    color = CharcoalSurfaceElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(PatchGraphSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                    ) {
                        Text(
                            text = "Connection details",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                        ) {
                            StatusBadge(
                                status = savedConnection?.status,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Text(
                                text = savedConnection?.cableTag?.takeIf { it.isNotBlank() }
                                    ?.let { "Tag: $it" } ?: "No cable tag",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }

                // Edit Connection Disclosure
                Surface(
                    color = CharcoalSurfaceElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        DetailDisclosureHeader(
                            title = "Edit connection",
                            expanded = editExpanded,
                            trailingBadge = if (hasUnsavedChanges) {
                                {
                                    Surface(
                                        color = StatusPendingContainer,
                                        shape = PillShape,
                                        border = BorderStroke(1.dp, StatusPendingAmber.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "Unsaved",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusPendingAmber,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            } else null,
                            onClick = {
                                editExpanded = !editExpanded
                                if (!editExpanded && voiceState.isListening) {
                                    voiceCapture.stopListening()
                                }
                            }
                        )

                        AnimatedVisibility(
                            visible = editExpanded,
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
                                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
                            ) {
                                // Offline Voice + SLM / Regex Command Assistant
                                Surface(
                                    color = CharcoalSurface,
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(1.dp, CharcoalOutlineSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(PatchGraphSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Offline command",
                                                modifier = Modifier.weight(1f),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                                            val micInteraction = remember { MutableInteractionSource() }
                                            val micActive = voiceState.isListening
                                            OutlinedButton(
                                                onClick = {
                                                    if (!hasAudioPermission) {
                                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    } else if (voiceState.isListening) {
                                                        voiceCapture.stopListening()
                                                    } else {
                                                        voiceCapture.startListening { finalText ->
                                                            voiceCommandText = finalText
                                                            applyParsedCommand(finalText)
                                                        }
                                                    }
                                                },
                                                shape = PillShape,
                                                interactionSource = micInteraction,
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = if (micActive) StatusFaultyContainer else CharcoalSurfaceElevated,
                                                    contentColor = if (micActive) StatusFaultyRed else TextPrimary
                                                ),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (micActive) StatusFaultyRed.copy(alpha = 0.65f) else CharcoalOutlineSubtle
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                                    .livingPressScale(micInteraction)
                                            ) {
                                                Icon(
                                                    imageVector = if (micActive) Icons.Default.MicOff else Icons.Default.Mic,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = when {
                                                        !hasAudioPermission -> "Enable mic"
                                                        micActive -> "Stop"
                                                        else -> "Dictate"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = voiceState.isListening) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                                            ) {
                                                Surface(
                                                    color = CharcoalSurfaceHigh,
                                                    shape = PillShape,
                                                    border = BorderStroke(1.dp, CharcoalOutline)
                                                ) {
                                                    Text(
                                                        text = "Listening offline…",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                OfflineVoiceWaveform()
                                            }
                                        }

                                        if (isParsingCommand) {
                                            LinearProgressIndicator(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(PillShape),
                                                color = AccentPrimary,
                                                trackColor = CharcoalSurfaceHigh
                                            )
                                        }

                                        voiceState.errorMessage?.let { err ->
                                            Text(
                                                text = err,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusPendingAmber
                                            )
                                        }

                                        OutlinedTextField(
                                            value = voiceCommandText,
                                            onValueChange = { voiceCommandText = it },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("Command") },
                                            minLines = 2,
                                            shape = MaterialTheme.shapes.medium,
                                            colors = PatchGraphDefaults.textFieldColors()
                                        )

                                        val reviewInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                if (voiceCommandText.isNotBlank()) {
                                                    applyParsedCommand(voiceCommandText)
                                                }
                                            },
                                            enabled = voiceCommandText.isNotBlank() && !isParsingCommand,
                                            shape = PillShape,
                                            colors = PatchGraphDefaults.secondaryButtonColors(),
                                            interactionSource = reviewInteraction,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                                .livingPressScale(reviewInteraction)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isParsingCommand) "Parsing…" else "Review command",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = destination,
                                    onValueChange = { destination = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Destination") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = PatchGraphDefaults.textFieldColors()
                                )

                                OutlinedTextField(
                                    value = cableTag,
                                    onValueChange = { cableTag = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Cable tag") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = PatchGraphDefaults.textFieldColors()
                                )

                                Text(
                                    text = "Connection status",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
                                ) {
                                    listOf(
                                        ConnectionStatus.ACTIVE,
                                        ConnectionStatus.MAINTENANCE_PENDING,
                                        ConnectionStatus.FAULTY,
                                        ConnectionStatus.UNMAPPED
                                    ).forEach { candidate ->
                                        val chipColor = statusColor(candidate)
                                        val chipContainer = statusContainerColor(candidate)
                                        val chipSelected = status == candidate
                                        val chipInteraction = remember { MutableInteractionSource() }
                                        FilterChip(
                                            selected = chipSelected,
                                            onClick = { status = candidate },
                                            shape = PillShape,
                                            interactionSource = chipInteraction,
                                            modifier = Modifier
                                                .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                                .livingPressScale(chipInteraction),
                                            label = {
                                                Text(
                                                    text = statusDisplayLabel(candidate),
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            },
                                            colors = PatchGraphDefaults.filterChipColors(
                                                selectedContainerColor = chipContainer,
                                                selectedContentColor = chipColor
                                            ),
                                            border = PatchGraphDefaults.filterChipBorder(
                                                selected = chipSelected,
                                                selectedColor = chipColor.copy(alpha = 0.55f)
                                            )
                                        )
                                    }
                                }

                                val saveInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            container.panelRepository.updateConnection(
                                                portId = portId,
                                                destination = destination,
                                                cableTag = cableTag,
                                                status = status
                                            )
                                            snackbarHostState.showSnackbar("Saved port connection offline")
                                        }
                                    },
                                    shape = PillShape,
                                    colors = PatchGraphDefaults.secondaryButtonColors(),
                                    interactionSource = saveInteraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(saveInteraction)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                                    Text(
                                        text = "Save connection",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Maintenance Notes Disclosure
                val logsCount = portDetail?.maintenanceLogs?.size ?: 0
                Surface(
                    color = CharcoalSurfaceElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Color(0xFF26262A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        DetailDisclosureHeader(
                            title = "Maintenance notes ($logsCount)",
                            expanded = notesExpanded,
                            onClick = { notesExpanded = !notesExpanded }
                        )

                        AnimatedVisibility(
                            visible = notesExpanded,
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
                                verticalArrangement = Arrangement.spacedBy(PatchGraphSpacing.md)
                            ) {
                                OutlinedTextField(
                                    value = newNote,
                                    onValueChange = { newNote = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Maintenance note") },
                                    minLines = 2,
                                    shape = MaterialTheme.shapes.medium,
                                    colors = PatchGraphDefaults.textFieldColors(accent = StatusPendingAmber)
                                )

                                val logInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        val trimmed = newNote.trim()
                                        if (trimmed.isEmpty()) return@Button
                                        scope.launch {
                                            container.panelRepository.addMaintenanceLog(
                                                portId = portId,
                                                note = trimmed
                                            )
                                            newNote = ""
                                            snackbarHostState.showSnackbar("Logged maintenance issue")
                                        }
                                    },
                                    enabled = newNote.isNotBlank(),
                                    shape = PillShape,
                                    colors = PatchGraphDefaults.secondaryButtonColors(),
                                    interactionSource = logInteraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = PatchGraphSpacing.minTouchTarget)
                                        .livingPressScale(logInteraction)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(PatchGraphSpacing.sm))
                                    Text(
                                        text = "Log note",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                portDetail?.maintenanceLogs.orEmpty()
                                    .sortedByDescending { it.createdAt }
                                    .forEach { log ->
                                        MaintenanceLogCard(
                                            log = log,
                                            onToggleResolved = { resolved ->
                                                scope.launch {
                                                    container.panelRepository.setMaintenanceLogResolved(
                                                        logId = log.logId,
                                                        portId = portId,
                                                        resolved = resolved
                                                    )
                                                }
                                            }
                                        )
                                    }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineVoiceWaveform(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "offlineVoiceWaveform")
    val bars = listOf(
        Triple(0.32f, 0.95f, 460),
        Triple(0.45f, 1.00f, 380),
        Triple(0.28f, 0.88f, 520),
        Triple(0.50f, 0.96f, 410),
        Triple(0.30f, 0.82f, 490)
    )
    Row(
        modifier = modifier.height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        bars.forEachIndexed { index, (minFrac, maxFrac, durationMs) ->
            val fraction by transition.animateFloat(
                initialValue = minFrac,
                targetValue = maxFrac,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "voiceBar$index"
            )
            val barHeight = (5f + fraction * 13f).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .clip(PillShape)
                    .background(AccentPrimary.copy(alpha = 0.55f + fraction * 0.45f))
            )
        }
    }
}

@Composable
private fun DetailDisclosureHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
    trailingBadge: @Composable (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PatchGraphSpacing.lg, vertical = PatchGraphSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PatchGraphSpacing.sm)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            trailingBadge?.invoke()
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}

@Composable
private fun MaintenanceLogCard(
    log: MaintenanceLogEntity,
    onToggleResolved: (Boolean) -> Unit
) {
    val statusAccent = if (log.isResolved) StatusActiveGreen else StatusPendingAmber
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        border = BorderStroke(1.dp, CharcoalOutlineSubtle),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PatchGraphSpacing.sm, vertical = PatchGraphSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(PatchGraphSpacing.minTouchTarget),
                contentAlignment = Alignment.Center
            ) {
                Checkbox(
                    checked = log.isResolved,
                    onCheckedChange = onToggleResolved,
                    colors = CheckboxDefaults.colors(
                        checkedColor = StatusActiveGreen,
                        uncheckedColor = StatusPendingAmber
                    )
                )
            }
            Spacer(modifier = Modifier.width(PatchGraphSpacing.xs))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = PatchGraphSpacing.sm)
            ) {
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (log.isResolved) "Resolved" else "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusAccent
                )
            }
        }
    }
}
