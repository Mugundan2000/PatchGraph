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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.ai.GraphJsonParser
import com.patchgraph.AppContainer
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.MaintenanceLogEntity
import com.patchgraph.ui.theme.CharcoalBackground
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
            parsed.maintenanceNote?.let { newNote = it }
            val mode = if (parsed.usedRegexFallback) "regex fallback" else "LiteRT-LM JSON"
            snackbarHostState.showSnackbar("Parsed command via $mode")
        }
    }

    val activeColor = statusColor(status)

    Scaffold(
        containerColor = CharcoalBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PORT ${portDetail?.port?.label ?: "—"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = LockCyan
                        )
                        Text(
                            text = panel?.name ?: panelId,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = activeColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, activeColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURRENT STATUS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = statusLabel(status),
                        style = MaterialTheme.typography.labelMedium,
                        color = activeColor
                    )
                }
            }

            OutlinedButton(onClick = onLocate, modifier = Modifier.fillMaxWidth()) {
                Text("Locate in camera")
            }

            // Offline Voice + SLM / Regex Command Assistant
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LockCyan.copy(alpha = 0.45f))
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
                            text = "OFFLINE VOICE / SLM PARSER",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockCyan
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
                                    !hasAudioPermission -> "GRANT MIC"
                                    voiceState.isListening -> "STOP MIC"
                                    else -> "DICTATE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (voiceState.isListening) StatusFaultyRed else LockCyan
                            )
                        }
                    }

                    voiceState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPendingAmber
                        )
                    }

                    OutlinedTextField(
                        value = voiceCommandText,
                        onValueChange = { voiceCommandText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Command (e.g. \"Port 12 goes to Projector tag AV-12 note loose cord\")") },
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
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LockCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PARSE INTO PORT FIELDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockCyan
                        )
                    }
                }
            }

            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Destination (e.g. Seminar Hall Projector)") },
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
                label = { Text("Cable Tag") },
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
                text = "SET CONNECTION STATE",
                style = MaterialTheme.typography.labelMedium,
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
                                text = statusLabel(candidate),
                                style = MaterialTheme.typography.labelSmall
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
                    containerColor = LockCyan,
                    contentColor = CharcoalBackground
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SAVE CONNECTION",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "MAINTENANCE LOGS (${portDetail?.maintenanceLogs?.size ?: 0})",
                style = MaterialTheme.typography.labelMedium,
                color = StatusPendingAmber
            )

            OutlinedTextField(
                value = newNote,
                onValueChange = { newNote = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Add maintenance observation (e.g. loose patch cord)") },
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
                    containerColor = StatusPendingAmber,
                    contentColor = CharcoalBackground
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LOG MAINTENANCE NOTE",
                    style = MaterialTheme.typography.labelMedium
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
                    text = if (log.isResolved) "RESOLVED" else "OPEN",
                    style = MaterialTheme.typography.labelSmall,
                    color = borderColor
                )
            }
        }
    }
}
