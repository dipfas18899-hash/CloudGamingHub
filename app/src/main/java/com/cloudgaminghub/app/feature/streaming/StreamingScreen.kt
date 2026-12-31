package com.cloudgaminghub.app.feature.streaming

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.SportsEsports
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
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.LiveTelemetrySnapshot
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.ui.components.BrandAppIcon
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Pixel-faithful recreation of In-Game Full-Screen Stream (03-ingame-stream.png):
 * - 100% full-bleed WebRTC video stream with zero browser chrome and zero touch controls
 * - Top-left compact frosted pill with coral app icon + menu glyph (tap fallback for Quick Overlay)
 * - Top-center ultra-compact translucent telemetry pill (toggleable ON/OFF in Quick Overlay)
 */
@Composable
fun StreamingScreen(
    url: String,
    provider: CloudProvider,
    telemetry: LiveTelemetrySnapshot,
    network: NetworkDiagnostics,
    controllerState: ControllerLiveState,
    showTelemetryPill: Boolean,
    onStatsReceived: (ParsedWebRtcStats) -> Unit,
    onRumbleReceived: (strong: Float, weak: Float, durationMs: Int) -> Unit,
    onAuthCookieDetected: () -> Unit,
    onToggleOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isLoading by remember { mutableStateOf(true) }

    Box(modifier = modifier.fillMaxSize().background(CghTokens.ObsidianDeep)) {
        CloudStreamWebView(
            url = url,
            provider = provider,
            onStatsReceived = onStatsReceived,
            onRumbleReceived = onRumbleReceived,
            onLoadingChanged = { isLoading = it },
            onAuthCookieDetected = onAuthCookieDetected,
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
                    CircularProgressIndicator(
                        color = CghTokens.CoralStart,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Connecting to ${provider.displayName} WebRTC stream...",
                        color = CghTokens.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Top-left frosted Quick Overlay tap fallback pill (coral app icon + menu glyph)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.dp, top = 14.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(CghTokens.PillRadius),
                    fillColor = Color(0x88141822),
                    topHighlightAlpha = 0.22f,
                )
                .clickable(onClick = onToggleOverlay)
                .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrandAppIcon(size = 28.dp)
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Open Quick Overlay",
                tint = CghTokens.TextPrimary,
                modifier = Modifier.size(18.dp),
            )
        }

        // Top-center ultra-compact translucent telemetry pill
        if (showTelemetryPill) {
            val fpsVal = telemetry.fps
            val pingVal = telemetry.pingMs ?: network.bestPingMs
            val jitterVal = telemetry.jitterMs ?: network.estimatedJitterMs
            val statusColor = when {
                pingVal == null -> CghTokens.WarningAmber
                pingVal < 40 -> CghTokens.HealthyGreen
                pingVal < 80 -> CghTokens.WarningAmber
                else -> CghTokens.CriticalRed
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(CghTokens.PillRadius),
                        fillColor = Color(0x7A131720),
                        topHighlightAlpha = 0.24f,
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Text(
                    text = "${fpsVal ?: "--"} FPS",
                    color = CghTokens.TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                PillDot()
                Text(
                    text = pingVal?.let { "${it}ms" } ?: "-- ms",
                    color = CghTokens.TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                PillDot()
                Text(
                    text = jitterVal?.let { "Jitter %.1fms".format(it) } ?: "Jitter --",
                    color = CghTokens.TextSecondary,
                    fontSize = 11.sp,
                )
                PillDot()
                Text(
                    text = telemetry.resolutionBadge,
                    color = CghTokens.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                PillDot()
                Text(
                    text = network.wifiStandardLabel,
                    color = CghTokens.TextSecondary,
                    fontSize = 11.sp,
                )
                PillDot()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = CghTokens.TextPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = controllerState.batteryPercent?.let { "$it%" }
                            ?: if (controllerState.isConnected) "USB" else "--",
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
