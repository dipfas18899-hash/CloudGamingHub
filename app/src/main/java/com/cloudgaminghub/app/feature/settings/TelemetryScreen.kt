package com.cloudgaminghub.app.feature.settings

import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.network.WifiStandardClassifier
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.components.SparklineChart
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

@Composable
fun TelemetryScreen(
    state: TelemetryUiState,
    primaryFocusRequester: FocusRequester,
    onRunProbe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val net = state.network
    val bandLabel = WifiStandardClassifier.frequencyBandLabel(net.frequencyMhz)

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primaryFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(colors = listOf(Color(0x2626B7E8), CghTokens.ObsidianDeep), radius = 1300f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HubTopBar(
                subtitle = "TELEMETRY & NETWORK DIAGNOSTICS",
                controllerState = state.controllerState,
                network = net,
                showFullName = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE LINK DIAGNOSTICS • CONTROLLER: ${state.controllerState.transportDetail.uppercase()}",
                    color = CghTokens.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                )
                Row(
                    modifier = Modifier
                        .focusRequester(primaryFocusRequester)
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onRunProbe)
                        .background(CghTokens.CyanGradient)
                        .clickable(enabled = !state.isProbing, onClick = onRunProbe)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.isProbing) {
                        CircularProgressIndicator(color = CghTokens.ObsidianDeep, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CghTokens.ObsidianDeep, modifier = Modifier.size(16.dp))
                    }
                    Text(if (state.isProbing) "PROBING..." else "RUN EDGE PROBE", color = CghTokens.ObsidianDeep, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DiagnosticKpiCard(Icons.Rounded.Wifi, "NETWORK STANDARD", net.wifiStandardLabel, if (net.ssid != null) "${net.ssid} • $bandLabel" else bandLabel, CghTokens.CyanStart, Modifier.weight(1f))
                DiagnosticKpiCard(Icons.Rounded.SignalCellularAlt, "SIGNAL & FREQUENCY", net.rssiDbm?.let { "$it dBm" } ?: "--", net.frequencyMhz?.let { "$it MHz channel" } ?: "Grant Location for SSID/Freq", CghTokens.HealthyGreen, Modifier.weight(1f))
                DiagnosticKpiCard(Icons.Rounded.Speed, "LINK SPEED", net.linkSpeedMbps?.let { "$it Mbps" } ?: "--", "Audio: ${net.audioCodecLabel}", CghTokens.CoralSoft, Modifier.weight(1f))
                DiagnosticKpiCard(Icons.Rounded.Router, "BEST EDGE PING", net.bestPingMs?.let { "$it ms" } ?: "--", net.estimatedJitterMs?.let { "Jitter: %.1f ms".format(it) } ?: "Tap Run Edge Probe", CghTokens.HealthyGreen, Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(CghTokens.PanelRadius), fillColor = CghTokens.GlassFillDark)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PING STABILITY HISTORY (INDIA & SE ASIA EDGE NODES)", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("${net.pingHistory.size} samples", color = CghTokens.TextMuted, fontSize = 11.sp)
                }
                SparklineChart(net.pingHistory, CghTokens.HealthyGreen, Modifier.fillMaxWidth().height(100.dp))
            }

            Text("REGIONAL CLOUD SERVICE NODES", color = CghTokens.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (net.nodeStatuses.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(16.dp), fillColor = CghTokens.GlassFillSubtle)
                            .padding(20.dp),
                    ) {
                        Text("No probe results yet. Press A or tap RUN EDGE PROBE to measure TCP/HTTP latency to Mumbai, Pune, and Singapore cloud gaming nodes.", color = CghTokens.TextSecondary, fontSize = 12.5.sp)
                    }
                } else {
                    net.nodeStatuses.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                            Text("${node.city} • ${node.regionName}", color = CghTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${node.providerHint} (${node.endpointHost})", color = CghTokens.TextMuted, fontSize = 11.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(node.pingMs?.let { "$it ms" } ?: "Unreachable", color = dotColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        Text(node.jitterMs?.let { "Jitter %.1f ms".format(it) } ?: "--", color = CghTokens.TextMuted, fontSize = 10.sp)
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
        Text(label, color = CghTokens.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Text(value, color = CghTokens.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(detail, color = CghTokens.TextSecondary, fontSize = 10.5.sp, maxLines = 1)
    }
}
