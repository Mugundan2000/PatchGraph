package com.patchgraph.ui.home

import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patchgraph.AppContainer
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.PortSearchHit
import com.patchgraph.data.repo.MaintenanceFilter
import com.patchgraph.ui.theme.CharcoalBackground
import com.patchgraph.ui.theme.CharcoalSurfaceHighest
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val NavBarBg = Color(0xFF0A0A0C)
private val NavBarTopHairline = Color(0xFF222226)
private val NavBarActiveIndicator = Color(0xFF27272A)

private enum class HomeTab(
    val label: String,
    val icon: ImageVector
) {
    RACKS("Racks", Icons.Rounded.Dns),
    TRIAGE("Triage", Icons.Rounded.WarningAmber),
    SYSTEM("System", Icons.Rounded.Memory)
}

@Composable
fun HomeScreen(
    container: AppContainer,
    onNavigateToOnboard: () -> Unit,
    onNavigateToWorkspace: (String) -> Unit,
    onNavigateToLookup: (String, String) -> Unit,
    onLocatePort: (String, String) -> Unit = { panelId, portId ->
        onNavigateToLookup(panelId, portId)
    }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val panels by container.panelRepository.observePanels()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val slmState by container.patchSlmEngine.state.collectAsStateWithLifecycle()
    val visionState by container.visionTelemetry.collectAsStateWithLifecycle()
    val hudEnabled by container.hudEnabled.collectAsStateWithLifecycle()

    val panelIds = remember(panels) { panels.map { it.panelId } }
    val panelNamesById = remember(panels) { panels.associate { it.panelId to it.name } }
    val portsByPanel by remember(panelIds) {
        if (panelIds.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(
                panelIds.map { id ->
                    container.panelRepository.observePortsForPanel(id).map { id to it }
                }
            ) { pairs -> pairs.toMap() }
        }
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    val allPorts = remember(portsByPanel) { portsByPanel.values.flatten() }
    val faultyCount = remember(allPorts) {
        allPorts.count { it.connection?.status == ConnectionStatus.FAULTY }
    }
    val pendingCount = remember(allPorts) {
        allPorts.count { it.connection?.status == ConnectionStatus.MAINTENANCE_PENDING }
    }
    val triageBadgeCount = faultyCount + pendingCount

    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.RACKS) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<PortSearchHit>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            searchHits = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(100)
        searchHits = container.searchRepository.search(trimmed, MaintenanceFilter.ALL)
        isSearching = false
    }

    val exportJson: () -> Unit = {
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

    val exportZip: () -> Unit = {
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

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBackground),
        containerColor = CharcoalBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = NavBarTopHairline
                )
                NavigationBar(
                    containerColor = NavBarBg,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp
                ) {
                    HomeTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                if (tab == HomeTab.TRIAGE && triageBadgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = if (faultyCount > 0) {
                                                    StatusFaultyRed
                                                } else {
                                                    CharcoalSurfaceHighest
                                                },
                                                contentColor = TextPrimary
                                            ) {
                                                Text(
                                                    text = if (triageBadgeCount > 99) "99+" else triageBadgeCount.toString(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TextPrimary,
                                selectedTextColor = TextPrimary,
                                indicatorColor = NavBarActiveIndicator,
                                unselectedIconColor = TextTertiary,
                                unselectedTextColor = TextTertiary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 160),
                label = "homeTabCrossfade"
            ) { tab ->
                when (tab) {
                    HomeTab.RACKS -> RacksTab(
                        panels = panels,
                        portsByPanel = portsByPanel,
                        searchQuery = searchQuery,
                        searchHits = searchHits,
                        isSearching = isSearching,
                        onSearchQueryChange = { searchQuery = it },
                        onAddPanel = onNavigateToOnboard,
                        onOpenRack = onNavigateToWorkspace,
                        onInspectPort = onNavigateToLookup,
                        onLocatePort = onLocatePort
                    )

                    HomeTab.TRIAGE -> TriageTab(
                        panelNamesById = panelNamesById,
                        allPorts = allPorts,
                        onInspectPort = onNavigateToLookup,
                        onLocatePort = onLocatePort
                    )

                    HomeTab.SYSTEM -> SystemTab(
                        slmState = slmState,
                        visionState = visionState,
                        panelCount = panels.size,
                        hudEnabled = hudEnabled,
                        onToggleHud = { container.toggleHud() },
                        onExportJson = exportJson,
                        onExportZip = exportZip
                    )
                }
            }
        }
    }
}
