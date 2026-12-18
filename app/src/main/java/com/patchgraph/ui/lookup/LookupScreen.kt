package com.patchgraph.ui.lookup

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.ai.GraphJsonParser
import com.patchgraph.AppContainer
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.MaintenanceLogEntity
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusLabel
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
        }
    }

    val savedConnection = portDetail?.connection

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Port detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = portDetail?.port?.label?.let { "Port $it" } ?: "Port unavailable",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = savedConnection?.destination?.ifBlank { "Unassigned" } ?: "Unassigned",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = listOfNotNull(panel?.name, panel?.location?.takeIf { it.isNotBlank() })
                            .joinToString(" \u00b7 ").ifBlank { "Panel details loading" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onLocate,
                    enabled = portDetail != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Locate in camera")
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Connection details", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = statusLabel(savedConnection?.status).lowercase().replaceFirstChar { it.uppercase() } +
                            " \u00b7 " + (savedConnection?.cableTag?.takeIf { it.isNotBlank() } ?: "No cable tag"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DetailDisclosure("Edit connection", editExpanded) {
                    editExpanded = !editExpanded
                    if (!editExpanded && voiceState.isListening) voiceCapture.stopListening()
                }
                if (editExpanded) {
                    // Offline Voice + SLM / Regex Command Assistant
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Offline command",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium
                                )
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
                                    border = BorderStroke(
                                        1.dp,
                                        if (voiceState.isListening) StatusFaultyRed else LockCyan
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (voiceState.isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = if (voiceState.isListening) StatusFaultyRed else LockCyan
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            !hasAudioPermission -> "Enable mic"
                                            voiceState.isListening -> "Stop"
                                            else -> "Dictate"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (voiceState.isListening) StatusFaultyRed else LockCyan
                                    )
                                }
                            }

                            voiceState.errorMessage?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusPendingAmber
                                )
                            }

                            OutlinedTextField(
                                value = voiceCommandText,
                                onValueChange = { voiceCommandText = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Command") },
                                minLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LockCyan,
                                    unfocusedBorderColor = CharcoalOutline,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = LockCyan,
                                    unfocusedLabelColor = TextSecondary
                                )
                            )

                            OutlinedButton(
                                onClick = {
                                    if (voiceCommandText.isNotBlank()) {
                                        applyParsedCommand(voiceCommandText)
                                    }
                                },
                                enabled = voiceCommandText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, LockCyan)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LockCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Review command",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LockCyan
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
                        value = cableTag,
                        onValueChange = { cableTag = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cable tag") },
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

                    Text(
                        text = "Connection status",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ConnectionStatus.ACTIVE,
                            ConnectionStatus.MAINTENANCE_PENDING,
                            ConnectionStatus.FAULTY,
                            ConnectionStatus.UNMAPPED
                        ).forEach { candidate ->
                            val chipColor = statusColor(candidate)
                            FilterChip(
                                selected = status == candidate,
                                onClick = { status = candidate },
                                label = {
                                    Text(
                                        text = statusLabel(candidate).lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor.copy(alpha = 0.22f),
                                    selectedLabelColor = chipColor,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save connection",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                }

                DetailDisclosure(
                    "Maintenance notes (${portDetail?.maintenanceLogs?.size ?: 0})",
                    notesExpanded
                ) { notesExpanded = !notesExpanded }
                if (notesExpanded) {
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Maintenance note") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StatusPendingAmber,
                            unfocusedBorderColor = CharcoalOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = StatusPendingAmber,
                            unfocusedLabelColor = TextSecondary
                        )
                    )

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
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log note",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    portDetail?.maintenanceLogs.orEmpty().sortedByDescending { it.createdAt }.forEach { log ->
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

@Composable
private fun DetailDisclosure(title: String, expanded: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null
        )
    }
}

@Composable
private fun MaintenanceLogCard(
    log: MaintenanceLogEntity,
    onToggleResolved: (Boolean) -> Unit
) {
    val borderColor = if (log.isResolved) StatusActiveGreen else StatusPendingAmber
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurfaceElevated),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = log.isResolved,
                onCheckedChange = onToggleResolved,
                colors = CheckboxDefaults.colors(
                    checkedColor = StatusActiveGreen,
                    uncheckedColor = StatusPendingAmber
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (log.isResolved) "Resolved" else "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = borderColor
                )
            }
        }
    }
}
