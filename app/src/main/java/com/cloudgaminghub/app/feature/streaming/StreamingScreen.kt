package com.cloudgaminghub.app.feature.streaming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.ControllerTransport
import com.cloudgaminghub.app.core.data.model.LiveTelemetrySnapshot
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.ui.components.BrandAppIcon
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun StreamingScreen(
    url: String,
    provider: CloudProvider,
    isStoreOrLoginMode: Boolean,
    guidePulseCounter: Int,
    telemetry: LiveTelemetrySnapshot,
    network: NetworkDiagnostics,
    controllerState: ActiveControllerState,
    showTelemetryPill: Boolean,
    onStatsReceived: (ParsedWebRtcStats) -> Unit,
    onRumbleReceived: (strong: Float, weak: Float, durationMs: Int) -> Unit,
    onAuthStateDetected: (CloudProvider, Boolean) -> Unit,
    onToggleOverlay: () -> Unit,
    onReturnToHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isLoading by remember { mutableStateOf(true) }

    Box(modifier = modifier.fillMaxSize().background(CghTokens.ObsidianDeep)) {
        CloudStreamWebView(
            url = url,
            provider = provider,
            isStoreOrLoginMode = isStoreOrLoginMode,
            guidePulseCounter = guidePulseCounter,
            onStatsReceived = onStatsReceived,
            onRumbleReceived = onRumbleReceived,
            onAuthStateDetected = onAuthStateDetected,
            onLoadingChanged = { isLoading = it },
            modifier = Modifier.fillMaxSize(),
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
                    .liquidGlass(RoundedCornerShape(CghTokens.PillRadius), fillColor = Color(0xCC12151E))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = CghTokens.CoralStart, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isStoreOrLoginMode) {
                            "Loading ${provider.displayName}..."
                        } else {
                            "Connecting to ${provider.displayName} WebRTC stream..."
                        },
                        color = CghTokens.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Top-left frosted Quick Overlay button (plus clean Return to Hub in login/store mode)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.dp, top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .liquidGlass(RoundedCornerShape(CghTokens.PillRadius), fillColor = Color(0x99141822), topHighlightAlpha = 0.22f)
                    .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onToggleOverlay)
                    .clickable(onClick = onToggleOverlay)
                    .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrandAppIcon(size = 28.dp)
                Icon(Icons.Rounded.Menu, contentDescription = "Open Quick Overlay", tint = CghTokens.TextPrimary, modifier = Modifier.size(18.dp))
            }

            if (isStoreOrLoginMode) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onReturnToHub)
                        .background(CghTokens.BrandGradient)
                        .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                        .clickable(onClick = onReturnToHub)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FaceButtonGlyph("B", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                    Text(
                        text = "DONE — RETURN TO HUB",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        // Top-center ultra-compact telemetry pill (using real Bluetooth vs USB controller state!)
        if (showTelemetryPill && !isStoreOrLoginMode) {
            val pingVal = telemetry.pingMs ?: network.bestPingMs
            val jitterVal = telemetry.jitterMs ?: network.estimatedJitterMs
            val statusColor = when {
                pingVal == null -> CghTokens.WarningAmber
                pingVal < 40 -> CghTokens.HealthyGreen
                pingVal < 80 -> CghTokens.WarningAmber
                else -> CghTokens.CriticalRed
            }
            val transportIcon = when (controllerState.transport) {
                ControllerTransport.BLUETOOTH, ControllerTransport.WIRELESS_2_4GHZ -> Icons.Rounded.Bluetooth
                ControllerTransport.USB -> Icons.Rounded.Usb
                else -> Icons.Rounded.SportsEsports
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .liquidGlass(RoundedCornerShape(CghTokens.PillRadius), fillColor = Color(0x7A131720), topHighlightAlpha = 0.24f)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Text("${telemetry.fps ?: "--"} FPS", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                PillDot()
                Text(pingVal?.let { "${it}ms" } ?: "-- ms", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                PillDot()
                Text(jitterVal?.let { "Jitter %.1fms".format(it) } ?: "Jitter --", color = CghTokens.TextSecondary, fontSize = 11.sp)
                PillDot()
                Text(telemetry.resolutionBadge, color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                PillDot()
                Text(network.wifiStandardLabel, color = CghTokens.TextSecondary, fontSize = 11.sp)
                PillDot()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(transportIcon, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(13.dp))
                    Text(
                        text = controllerState.batteryPercent?.let { "$it%" } ?: controllerState.transport.label,
                        color = CghTokens.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PillDot() {
    Text("•", color = Color(0x80FFFFFF), fontSize = 9.sp)
}
