package com.patchgraph.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patchgraph.ai.SlmEngineState
import com.patchgraph.ui.components.TelemetryHudCard
import com.patchgraph.ui.components.VisionTelemetryState
import com.patchgraph.ui.theme.AccentPrimary
import com.patchgraph.ui.theme.CharcoalOutline
import com.patchgraph.ui.theme.CharcoalSurfaceHigh
import com.patchgraph.ui.theme.OnAccentPrimary
import com.patchgraph.ui.theme.StatusActiveGreen
import com.patchgraph.ui.theme.TextPrimary
import com.patchgraph.ui.theme.TextSecondary
import com.patchgraph.ui.theme.TextTertiary

private val SystemCardBg = Color(0xFF141417)
private val SystemCardHairline = Color(0xFF26262A)
private val SystemDivider = Color(0xFF222226)

@Composable
internal fun SystemTab(
    slmState: SlmEngineState,
    visionState: VisionTelemetryState,
    panelCount: Int,
    hudEnabled: Boolean,
    onToggleHud: () -> Unit,
    onExportJson: () -> Unit,
    onExportZip: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
    ) {
        item {
            Column {
                Text(
                    text = "System",
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(StatusActiveGreen, CircleShape)
                    )
                    Text(
                        text = "Air-gapped · Zero network",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Card 1 — Air-Gapped Security Status
        item {
            Surface(
                color = SystemCardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SystemCardHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "AIR-GAPPED VERIFICATION",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = TextTertiary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SpecCell(
                            label = "Network Permission",
                            value = "Stripped",
                            modifier = Modifier.weight(1f)
                        )
                        SpecCell(
                            label = "Storage",
                            value = "Local Room + FTS4",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = SystemDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SpecCell(
                            label = "CV Engine",
                            value = "OpenCV ORB",
                            modifier = Modifier.weight(1f)
                        )
                        SpecCell(
                            label = "AI Engine",
                            value = "LiteRT-LM / Regex",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Card 2 — Live Diagnostics & Telemetry + HUD Switch
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryHudCard(
                    slmState = slmState,
                    visionState = visionState,
                    panelCount = panelCount
                )

                Surface(
                    color = SystemCardBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SystemCardHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleHud)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Show HUD in AR Workspace",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Live CV & SLM overlay in Workspace",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = hudEnabled,
                            onCheckedChange = { onToggleHud() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnAccentPrimary,
                                checkedTrackColor = AccentPrimary,
                                checkedBorderColor = AccentPrimary,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = CharcoalSurfaceHigh,
                                uncheckedBorderColor = CharcoalOutline
                            )
                        )
                    }
                }
            }
        }

        // Card 3 — Offline Export Center
        item {
            Surface(
                color = SystemCardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SystemCardHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "OFFLINE EXPORT CENTER",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = TextTertiary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                    )

                    ExportActionRow(
                        icon = Icons.Rounded.DataObject,
                        title = "Export JSON Snapshot",
                        subtitle = "Share rack graph as JSON",
                        onClick = onExportJson
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = SystemDivider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    ExportActionRow(
                        icon = Icons.Rounded.FolderZip,
                        title = "Export Full ZIP Bundle",
                        subtitle = "Share photos, ORB & DB bundle",
                        onClick = onExportZip
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExportActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = CharcoalSurfaceHigh,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SystemDivider),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}
