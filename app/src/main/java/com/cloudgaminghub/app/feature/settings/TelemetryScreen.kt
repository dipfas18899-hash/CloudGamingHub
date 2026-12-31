package com.cloudgaminghub.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.network.WifiStandardClassifier
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.components.SparklineChart
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun TelemetryScreen(
    state: TelemetryUiState,
    onRunProbe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val net = state.network
    val bandLabel = WifiStandardClassifier.frequencyBandLabel(net.frequencyMhz)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x2626B7E8), CghTokens.ObsidianDeep),
                    radius = 1300f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 18.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HubTopBar(
                subtitle = "TELEMETRY & NETWORK DIAGNOSTICS",
                controllerState = state.controllerState,
                network = net,
                showConnectedName = false,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE LINK DIAGNOSTICS (100% REAL HARDWARE SENSORS)",
                    color = CghTokens.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .background(CghTokens.CyanGradient)
                        .clickable(enabled = !state.isProbing, onClick = onRunProbe)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.isProbing) {
                        CircularProgressIndicator(
                            color = CghTokens.ObsidianDeep,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp),
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CghTokens.ObsidianDeep, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = if (state.isProbing) "PROBING..." else "RUN EDGE PROBE",
                        color = CghTokens.ObsidianDeep,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            // 4 KPI Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DiagnosticKpiCard(
                    icon = Icons.Rounded.Wifi,
                    label = "NETWORK STANDARD",
                    value = net.wifiStandardLabel,
                    detail = if (net.ssid != null) "${net.ssid} • $bandLabel" else bandLabel,
                    accent = CghTokens.CyanStart,
                    modifier = Modifier.weight(1f),
                )
                DiagnosticKpiCard(
                    icon = Icons.Rounded.SignalCellularAlt,
                    label = "SIGNAL & FREQUENCY",
                    value = net.rssiDbm?.let { "$it dBm" } ?: "--",
                    detail = net.frequencyMhz?.let { "$it MHz channel" } ?: "Grant Location for SSID/Freq",
                    accent = CghTokens.HealthyGreen,
                    modifier = Modifier.weight(1f),
                )
                DiagnosticKpiCard(
                    icon = Icons.Rounded.Speed,
                    label = "LINK SPEED",
                    value = net.linkSpeedMbps?.let { "$it Mbps" } ?: "--",
                    detail = "Audio: ${net.audioCodecLabel}",
                    accent = CghTokens.CoralSoft,
                    modifier = Modifier.weight(1f),
                )
                DiagnosticKpiCard(
                    icon = Icons.Rounded.Router,
                    label = "BEST EDGE PING",
                    value = net.bestPingMs?.let { "$it ms" } ?: "--",
                    detail = net.estimatedJitterMs?.let { "Jitter: %.1f ms".format(it) } ?: "Tap Run Edge Probe",
                    accent = CghTokens.HealthyGreen,
                    modifier = Modifier.weight(1f),
                )
            }

            // Ping History Sparkline Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(CghTokens.PanelRadius), fillColor = CghTokens.GlassFillDark)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "PING STABILITY HISTORY (INDIA & SE ASIA EDGE NODES)",
                        color = CghTokens.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "${net.pingHistory.size} samples",
                        color = CghTokens.TextMuted,
                        fontSize = 11.sp,
                    )
                }
                SparklineChart(
                    points = net.pingHistory,
                    lineColor = CghTokens.HealthyGreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                )
            }

            // Regional Cloud Edge Nodes Grid
            Text(
                text = "REGIONAL CLOUD SERVICE NODES",
                color = CghTokens.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (net.nodeStatuses.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(16.dp), fillColor = CghTokens.GlassFillSubtle)
                            .padding(20.dp),
                    ) {
                        Text(
                            text = "No probe results yet. Tap RUN EDGE PROBE to measure real TCP/HTTP latency to Mumbai, Pune, and Singapore cloud gaming nodes.",
                            color = CghTokens.TextSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                } else {
                    net.nodeStatuses.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { node ->
                                val dotColor = when {
                                    !node.reachable -> CghTokens.CriticalRed
                                    (node.pingMs ?: 999) < 45 -> CghTokens.HealthyGreen
                                    (node.pingMs ?: 999) < 85 -> CghTokens.WarningAmber
                                    else -> CghTokens.CriticalRed
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .liquidGlass(RoundedCornerShape(16.dp), fillColor = CghTokens.GlassFillDark)
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                            Text(
                                                text = "${node.city} • ${node.regionName}",
                                                color = CghTokens.TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Text(
                                            text = "${node.providerHint} (${node.endpointHost})",
                                            color = CghTokens.TextMuted,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = node.pingMs?.let { "$it ms" } ?: "Unreachable",
                                            color = dotColor,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                        Text(
                                            text = node.jitterMs?.let { "Jitter %.1f ms".format(it) } ?: "--",
                                            color = CghTokens.TextMuted,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticKpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .liquidGlass(RoundedCornerShape(18.dp), fillColor = CghTokens.GlassFillDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Text(text = label, color = CghTokens.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text(text = value, color = CghTokens.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(text = detail, color = CghTokens.TextSecondary, fontSize = 10.5.sp, maxLines = 1)
    }
}
