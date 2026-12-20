package com.patchgraph.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.patchgraph.data.db.PanelEntity
import com.patchgraph.data.db.PortSearchHit
import com.patchgraph.data.db.PortWithDetails
import com.patchgraph.ui.components.EmptyStateView
import com.patchgraph.ui.components.StatusBadge
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.OnAccentPrimary
import com.patchgraph.ui.theme.PillShape
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.StatusFaultyRed
import com.patchgraph.ui.theme.StatusPendingAmber
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.TextTertiary
import com.patchgraph.ui.theme.livingPressScale

private val SurfaceCard = Color(0xFF141417)
private val HairlineCard = Color(0xFF26262A)
private val HairlineSearch = Color(0xFF27272A)
private val HairlineDivider = Color(0xFF1E1E22)
private val LedRecessBg = Color(0xFF09090B)
private val LedSlotBg = Color(0xFF121215)
private val LedUnlit = Color(0xFF27272A)

@Composable
internal fun RacksTab(
    panels: List<PanelEntity>,
    portsByPanel: Map<String, List<PortWithDetails>>,
    searchQuery: String,
    searchHits: List<PortSearchHit>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onAddPanel: () -> Unit,
    onOpenRack: (String) -> Unit,
    onInspectPort: (String, String) -> Unit,
    onLocatePort: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isQueryActive = searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Clean header: title left, single crisp "+ Add" pill right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PatchGraph",
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            AddPanelPillButton(onClick = onAddPanel)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Single sleek rounded search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                color = TextPrimary
            ),
            placeholder = {
                Text(
                    text = "Search ports, tags, notes…",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceCard,
                unfocusedContainerColor = SurfaceCard,
                disabledContainerColor = SurfaceCard,
                focusedBorderColor = Color(0xFF3F3F46),
                unfocusedBorderColor = HairlineSearch,
                cursorColor = AccentPrimary,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (isQueryActive) {
            if (!isSearching && searchHits.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.SearchOff,
                    title = "No matching ports",
                    message = "Try another port number, cable tag, destination, or note keyword."
                )
            } else {
                Text(
                    text = if (isSearching) "Searching…" else "${searchHits.size} result${if (searchHits.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        letterSpacing = 0.2.sp
                    ),
                    color = TextTertiary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(
                        items = searchHits,
                        key = { _, hit -> hit.portId }
                    ) { index, hit ->
                        FlatSearchHitRow(
                            hit = hit,
                            onInspect = { onInspectPort(hit.panelId, hit.portId) },
                            onLocate = { onLocatePort(hit.panelId, hit.portId) }
                        )
                        if (index < searchHits.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = HairlineDivider
                            )
                        }
                    }
                }
            }
        } else {
            if (panels.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Dns,
                    title = "No patch panels yet",
                    message = "Add a panel photo offline to map ports and track connections.",
                    actionLabel = "Add panel",
                    onAction = onAddPanel
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        items = panels,
                        key = { it.panelId }
                    ) { panel ->
                        RackHeroCard(
                            panel = panel,
                            ports = portsByPanel[panel.panelId].orEmpty(),
                            onClick = { onOpenRack(panel.panelId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPanelPillButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        color = AccentPrimary,
        shape = PillShape,
        modifier = Modifier
            .livingPressScale(interactionSource)
            .clip(PillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add panel",
                tint = OnAccentPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Add",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnAccentPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RackHeroCard(
    panel: PanelEntity,
    ports: List<PortWithDetails>,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)

    val activeCount = remember(ports) {
        ports.count { it.connection?.status == ConnectionStatus.ACTIVE }
    }
    val pendingCount = remember(ports) {
        ports.count { it.connection?.status == ConnectionStatus.MAINTENANCE_PENDING }
    }
    val faultyCount = remember(ports) {
        ports.count { it.connection?.status == ConnectionStatus.FAULTY }
    }

    Surface(
        color = SurfaceCard,
        shape = shape,
        border = BorderStroke(1.dp, HairlineCard),
        modifier = Modifier
            .fillMaxWidth()
            .livingPressScale(interactionSource)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Rack title, location, subtle port count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = panel.name,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = panel.location.ifBlank { "Location not set" },
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "${ports.size}P",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextTertiary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            // Refined 2×12 miniature hardware LED strip (matte recess, no loud glow)
            MiniHardwareLedStrip(ports = ports)

            // Clean monochrome status summary + subtle chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$activeCount Active · $pendingCount Pending · $faultyCount Faulty",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open rack",
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniHardwareLedStrip(
    ports: List<PortWithDetails>,
    modifier: Modifier = Modifier
) {
    val displayed = remember(ports) { ports.take(24) }
    val columns = 12
    val topRow = (0 until columns).map { idx -> displayed.getOrNull(idx) }
    val bottomRow = (columns until 24).map { idx -> displayed.getOrNull(idx) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(LedRecessBg)
            .border(1.dp, HairlineDivider, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        MiniHardwareLedRow(rowPorts = topRow)
        MiniHardwareLedRow(rowPorts = bottomRow)
    }
}

@Composable
private fun MiniHardwareLedRow(rowPorts: List<PortWithDetails?>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowPorts.forEachIndexed { colIndex, detail ->
            val status = detail?.connection?.status
            val ledColor = when (status) {
                ConnectionStatus.ACTIVE -> StatusActiveGreen
                ConnectionStatus.MAINTENANCE_PENDING -> StatusPendingAmber
                ConnectionStatus.FAULTY -> StatusFaultyRed
                else -> LedUnlit
            }

            if (colIndex > 0 && colIndex % 4 == 0) {
                Spacer(modifier = Modifier.width(3.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(LedSlotBg)
                    .border(
                        width = 0.5.dp,
                        color = Color(0x0DFFFFFF),
                        shape = RoundedCornerShape(2.5.dp)
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(ledColor)
                )
            }
        }
    }
}

@Composable
private fun FlatSearchHitRow(
    hit: PortSearchHit,
    onInspect: () -> Unit,
    onLocate: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onInspect
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, HairlineSearch)
        ) {
            Text(
                text = "P${hit.portLabel}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = hit.destination.ifBlank { hit.panelName },
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                append(hit.panelName)
                if (hit.cableTag.isNotBlank()) {
                    append(" · ")
                    append(hit.cableTag)
                }
            }
            Text(
                text = meta,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        StatusBadge(status = hit.status, compact = true)

        IconButton(
            onClick = onLocate,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CenterFocusStrong,
                contentDescription = "Locate port ${hit.portLabel} in AR",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
