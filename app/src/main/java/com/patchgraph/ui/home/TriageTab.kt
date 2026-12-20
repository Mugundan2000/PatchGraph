package com.patchgraph.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patchgraph.data.db.ConnectionStatus
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.ui.components.EmptyStateView
import com.patchgraph.ui.components.StatusBadge
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.OnAccentPrimary
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.TextTertiary
import com.patchgraph.ui.theme.livingPressScale

private val TriageCardBg = Color(0xFF141417)
private val TriageCardHairline = Color(0xFF26262A)
private val TriagePillHairline = Color(0xFF27272A)
private val TriageNoteRecess = Color(0xFF0C0C0E)
private val TriageSecondaryBtnBg = Color(0xFF1C1C20)
private val TriageSecondaryBtnBorder = Color(0xFF2E2E34)

private enum class TriageFilter {
    ALL,
    FAULTY,
    PENDING,
    NOTES
}

private data class TriageItem(
    val panelId: String,
    val panelName: String,
    val portId: String,
    val portLabel: String,
    val destination: String,
    val status: String?,
    val latestNote: String?,
    val hasOpenNote: Boolean,
    val severityRank: Int
)

@Composable
internal fun TriageTab(
    panelNamesById: Map<String, String>,
    allPorts: List<PortWithDetails>,
    onInspectPort: (String, String) -> Unit,
    onLocatePort: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(TriageFilter.ALL) }

    val triageItems = remember(allPorts, panelNamesById) {
        allPorts.mapNotNull { detail ->
            val status = detail.connection?.status
            val openLogs = detail.maintenanceLogs.filter { !it.isResolved }
            val hasOpenNote = openLogs.isNotEmpty()
            val isFaulty = status == ConnectionStatus.FAULTY
            val isPending = status == ConnectionStatus.MAINTENANCE_PENDING
            if (!isFaulty && !isPending && !hasOpenNote) return@mapNotNull null

            val latestNote = (openLogs.maxByOrNull { it.createdAt }
                ?: detail.maintenanceLogs.maxByOrNull { it.createdAt })
                ?.note
                ?.takeIf { it.isNotBlank() }

            val rank = when {
                isFaulty -> 0
                isPending -> 1
                else -> 2
            }

            TriageItem(
                panelId = detail.port.panelId,
                panelName = panelNamesById[detail.port.panelId].orEmpty().ifBlank { "Panel" },
                portId = detail.port.portId,
                portLabel = detail.port.label,
                destination = detail.connection?.destination.orEmpty(),
                status = status,
                latestNote = latestNote,
                hasOpenNote = hasOpenNote,
                severityRank = rank
            )
        }.sortedWith(
            compareBy<TriageItem>({ it.severityRank }, { it.panelName }, { it.portLabel })
        )
    }

    val faultyCount = remember(triageItems) {
        triageItems.count { it.status == ConnectionStatus.FAULTY }
    }
    val pendingCount = remember(triageItems) {
        triageItems.count { it.status == ConnectionStatus.MAINTENANCE_PENDING }
    }
    val notesCount = remember(triageItems) {
        triageItems.count { it.hasOpenNote }
    }

    val filteredItems = remember(triageItems, selectedFilter) {
        when (selectedFilter) {
            TriageFilter.ALL -> triageItems
            TriageFilter.FAULTY -> triageItems.filter { it.status == ConnectionStatus.FAULTY }
            TriageFilter.PENDING -> triageItems.filter { it.status == ConnectionStatus.MAINTENANCE_PENDING }
            TriageFilter.NOTES -> triageItems.filter { it.hasOpenNote }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header
        Text(
            text = "Triage",
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Faults, pending work, and open notes",
            fontSize = 13.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Minimalist monochrome segmented filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TriageFilterPill(
                label = "All",
                selected = selectedFilter == TriageFilter.ALL,
                onClick = { selectedFilter = TriageFilter.ALL }
            )
            TriageFilterPill(
                label = "Faulty ($faultyCount)",
                selected = selectedFilter == TriageFilter.FAULTY,
                onClick = { selectedFilter = TriageFilter.FAULTY }
            )
            TriageFilterPill(
                label = "Pending ($pendingCount)",
                selected = selectedFilter == TriageFilter.PENDING,
                onClick = { selectedFilter = TriageFilter.PENDING }
            )
            TriageFilterPill(
                label = "Notes ($notesCount)",
                selected = selectedFilter == TriageFilter.NOTES,
                onClick = { selectedFilter = TriageFilter.NOTES }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (filteredItems.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.CheckCircleOutline,
                title = "All clear",
                message = when (selectedFilter) {
                    TriageFilter.ALL -> "No faulty ports, pending maintenance, or open notes right now."
                    TriageFilter.FAULTY -> "No faulty ports reported across your racks."
                    TriageFilter.PENDING -> "No pending maintenance tasks."
                    TriageFilter.NOTES -> "No unresolved maintenance notes."
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = filteredItems,
                    key = { it.portId }
                ) { item ->
                    TriageIssueCard(
                        item = item,
                        onInspect = { onInspectPort(item.panelId, item.portId) },
                        onLocate = { onLocatePort(item.panelId, item.portId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TriageFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        color = if (selected) AccentPrimary else TriageCardBg,
        shape = PillShape,
        border = if (selected) null else BorderStroke(1.dp, TriagePillHairline),
        modifier = Modifier
            .livingPressScale(interactionSource)
            .clip(PillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) OnAccentPrimary else TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TriageIssueCard(
    item: TriageItem,
    onInspect: () -> Unit,
    onLocate: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val inspectInteraction = remember { MutableInteractionSource() }
    val locateInteraction = remember { MutableInteractionSource() }

    Surface(
        color = TriageCardBg,
        shape = shape,
        border = BorderStroke(1.dp, TriageCardHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top row: Port badge + rack name | StatusBadge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = TriageSecondaryBtnBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TriageSecondaryBtnBorder)
                    ) {
                        Text(
                            text = "P${item.portLabel}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = item.panelName,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StatusBadge(status = item.status, compact = true)
            }

            if (item.destination.isNotBlank()) {
                Text(
                    text = item.destination,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!item.latestNote.isNullOrBlank()) {
                Surface(
                    color = TriageNoteRecess,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF222226)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.latestNote,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Two crisp actions: Inspect & Locate AR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = TriageSecondaryBtnBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TriageSecondaryBtnBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .livingPressScale(inspectInteraction)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = inspectInteraction,
                            indication = LocalIndication.current,
                            onClick = onInspect
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Inspect",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                Surface(
                    color = AccentPrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .livingPressScale(locateInteraction)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = locateInteraction,
                            indication = LocalIndication.current,
                            onClick = onLocate
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Locate port ${item.portLabel} in AR",
                            tint = OnAccentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Locate AR",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnAccentPrimary
                        )
                    }
                }
            }
        }
    }
}
