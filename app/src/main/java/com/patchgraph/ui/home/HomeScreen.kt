package com.patchgraph.ui.home

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.AppContainer
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.data.db.PortSearchHit
import com.patchgraph.data.repo.MaintenanceFilter
import com.patchgraph.ui.components.TelemetryHudCard
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalSurface
import com.patchgraph.ui.theme.CharcoalSurfaceElevated
import com.patchgraph.ui.theme.LockCyan
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.statusColor
import com.patchgraph.ui.theme.statusLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onNavigateToOnboard: () -> Unit,
    onNavigateToWorkspace: (String) -> Unit,
    onNavigateToLookup: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val panels by container.panelRepository.observePanels()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val slmState by container.patchSlmEngine.state.collectAsStateWithLifecycle()
    val visionState by container.visionTelemetry.collectAsStateWithLifecycle()
    val hudEnabled by container.hudEnabled.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(MaintenanceFilter.ALL) }
    var searchHits by remember { mutableStateOf<List<PortSearchHit>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var exportMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery, activeFilter) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty() && activeFilter == MaintenanceFilter.ALL) {
            searchHits = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(100)
        searchHits = container.searchRepository.search(trimmed, activeFilter)
        isSearching = false
    }

    Scaffold(
        containerColor = CharcoalBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PATCHGRAPH",
                            style = MaterialTheme.typography.titleMedium,
                            color = LockCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "OFFLINE FIELD RACK INDEX • ${slmState.activeBackend.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                },
                actions = {
                    FilterChip(
                        selected = hudEnabled,
                        onClick = { container.toggleHud() },
                        label = {
                            Text(
                                text = "HUD",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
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

                    Box {
                        IconButton(onClick = { exportMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.FolderZip,
                                contentDescription = "Export Rack Data",
                                tint = LockCyan
                            )
                        }
                        DropdownMenu(
                            expanded = exportMenuExpanded,
                            onDismissRequest = { exportMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export JSON (FileProvider)") },
                                leadingIcon = {
                                    Icon(Icons.Default.DataObject, contentDescription = null)
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    scope.launch {
                                        runCatching {
                                            val file = container.panelExportManager.exportJson()
                                            val intent = container.panelExportManager.createShareIntent(
                                                file = file,
                                                mimeType = "application/json"
                                            )
                                            context.startActivity(
                                                Intent.createChooser(intent, "Share PatchGraph JSON")
                                            )
                                            file.name
                                        }.onSuccess { fileName ->
                                            snackbarHostState.showSnackbar("Exported $fileName")
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar("Export failed: ${err.message}")
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export ZIP Bundle (JSON + Assets)") },
                                leadingIcon = {
                                    Icon(Icons.Default.FolderZip, contentDescription = null)
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    scope.launch {
                                        runCatching {
                                            val file = container.panelExportManager.exportZip()
                                            val intent = container.panelExportManager.createShareIntent(
                                                file = file,
                                                mimeType = "application/zip"
                                            )
                                            context.startActivity(
                                                Intent.createChooser(intent, "Share PatchGraph ZIP")
                                            )
                                            file.name
                                        }.onSuccess { fileName ->
                                            snackbarHostState.showSnackbar("Exported $fileName")
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar("Export failed: ${err.message}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CharcoalSurface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToOnboard,
                containerColor = LockCyan,
                contentColor = CharcoalBackground,
                icon = {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Onboard Panel"
                    )
                },
                text = {
                    Text(
                        text = "ONBOARD PANEL",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (hudEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                TelemetryHudCard(
                    slmState = slmState,
                    visionState = visionState,
                    panelCount = panels.size
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search ports, destinations, tags, notes…",
                        color = TextSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = LockCyan
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LockCyan,
                    unfocusedBorderColor = CharcoalOutline,
                    focusedContainerColor = CharcoalSurface,
                    unfocusedContainerColor = CharcoalSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = LockCyan
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeFilter == MaintenanceFilter.ALL,
                    onClick = { activeFilter = MaintenanceFilter.ALL },
                    label = { Text("ALL RACKS", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LockCyan.copy(alpha = 0.2f),
                        selectedLabelColor = LockCyan,
                        labelColor = TextSecondary
                    )
                )
                FilterChip(
                    selected = activeFilter == MaintenanceFilter.MAINTENANCE_PENDING,
                    onClick = {
                        activeFilter = if (activeFilter == MaintenanceFilter.MAINTENANCE_PENDING) {
                            MaintenanceFilter.ALL
                        } else {
                            MaintenanceFilter.MAINTENANCE_PENDING
                        }
                    },
                    label = { Text("MAINT PENDING", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusPendingAmber.copy(alpha = 0.22f),
                        selectedLabelColor = StatusPendingAmber,
                        labelColor = TextSecondary
                    )
                )
                FilterChip(
                    selected = activeFilter == MaintenanceFilter.FAULTY,
                    onClick = {
                        activeFilter = if (activeFilter == MaintenanceFilter.FAULTY) {
                            MaintenanceFilter.ALL
                        } else {
                            MaintenanceFilter.FAULTY
                        }
                    },
                    label = { Text("FAULTY", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusFaultyRed.copy(alpha = 0.22f),
                        selectedLabelColor = StatusFaultyRed,
                        labelColor = TextSecondary
                    )
                )
                FilterChip(
                    selected = activeFilter == MaintenanceFilter.OPEN_NOTES,
                    onClick = {
                        activeFilter = if (activeFilter == MaintenanceFilter.OPEN_NOTES) {
                            MaintenanceFilter.ALL
                        } else {
                            MaintenanceFilter.OPEN_NOTES
                        }
                    },
                    label = { Text("OPEN NOTES", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusPendingAmber.copy(alpha = 0.22f),
                        selectedLabelColor = StatusPendingAmber,
                        labelColor = TextSecondary
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val showSearchOrFilter = searchQuery.isNotBlank() || activeFilter != MaintenanceFilter.ALL
            if (showSearchOrFilter) {
                Text(
                    text = if (isSearching) "SEARCHING FTS4 INDEX…" else "MATCHING PORTS (${searchHits.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockCyan
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (!isSearching && searchHits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching ports for current search/filter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(searchHits, key = { it.portId }) { hit ->
                            SearchHitCard(
                                hit = hit,
                                onClick = { onNavigateToLookup(hit.panelId, hit.portId) }
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "REGISTERED PATCH PANELS (${panels.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(panels, key = { it.panelId }) { panel ->
                        PanelCard(
                            panel = panel,
                            onClick = { onNavigateToWorkspace(panel.panelId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelCard(
    panel: PanelEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurfaceElevated),
        border = BorderStroke(1.dp, CharcoalOutline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LockCyan.copy(alpha = 0.45f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = null,
                        tint = LockCyan
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = panel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = panel.location.ifBlank { "Location not set" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "OPEN",
                style = MaterialTheme.typography.labelMedium,
                color = LockCyan
            )
        }
    }
}

@Composable
private fun SearchHitCard(
    hit: PortSearchHit,
    onClick: () -> Unit
) {
    val badgeColor = statusColor(hit.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurfaceElevated),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PORT ${hit.portLabel} • ${hit.panelName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeColor)
                ) {
                    Text(
                        text = statusLabel(hit.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (hit.destination.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = hit.destination,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            if (hit.cableTag.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tag: ${hit.cableTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (hit.maintenanceNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = hit.maintenanceNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = badgeColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
