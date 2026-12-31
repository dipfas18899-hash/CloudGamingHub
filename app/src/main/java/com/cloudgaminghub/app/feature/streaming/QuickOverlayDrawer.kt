package com.cloudgaminghub.app.feature.streaming

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.data.model.LiveTelemetrySnapshot
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.model.PerformanceMode
import com.cloudgaminghub.app.core.data.prefs.UserPrefs
import com.cloudgaminghub.app.core.ui.components.BrandAppIcon
import com.cloudgaminghub.app.core.ui.components.ControllerHintLegendBar
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.GlassSwitch
import com.cloudgaminghub.app.core.ui.components.HapticWaveformVisualizer
import com.cloudgaminghub.app.core.ui.components.HintItem
import com.cloudgaminghub.app.core.ui.components.HintKind
import com.cloudgaminghub.app.core.ui.components.SegmentedGlassSlider
import com.cloudgaminghub.app.core.ui.components.SparklineChart
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Pixel-faithful slide-in Liquid Glass Quick Overlay matching 04-quick-overlay-hub.png
 * and 05-quick-overlay-ingame.png. Slides cleanly over either the Hub or live full-screen
 * gameplay WITHOUT pausing or disconnecting the WebRTC stream.
 */
@Composable
fun QuickOverlayDrawer(
    visible: Boolean,
    isSessionActive: Boolean,
    activeGame: Game?,
    telemetry: LiveTelemetrySnapshot,
    network: NetworkDiagnostics,
    controllerState: ControllerLiveState,
    profile: ControllerProfile,
    prefs: UserPrefs,
    systemVolume: Float,
    brightness: Float,
    onHapticStrengthChange: (Float) -> Unit,
    onTriggerImpulseToggle: (Boolean) -> Unit,
    onTestRumble: () -> Unit,
    onPresetSelected: (HapticPreset) -> Unit,
    onCustomRemapToggle: (Boolean) -> Unit,
    onDndToggle: (Boolean) -> Unit,
    onPerformanceModeSelected: (PerformanceMode) -> Unit,
    onDisplayOverlayToggle: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDisconnectSession: () -> Unit,
    onResumeOrClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var presetMenuOpen by remember { mutableStateOf(false) }
    var perfMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Light scrim dismiss background (does NOT dim game completely or stop rendering)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x3D05060A))
                    .clickable(onClick = onResumeOrClose),
            ) {
                ControllerHintLegendBar(
                    items = listOf(
                        HintItem("B", "Close Overlay", color = CghTokens.ButtonB),
                        HintItem("+", "Navigate", kind = HintKind.DPAD),
                        HintItem("A", "Select", color = CghTokens.ButtonA),
                        HintItem("X", "Test Rumble", color = CghTokens.ButtonX),
                        HintItem("Y", if (isSessionActive) "Disconnect" else "Session Actions", color = CghTokens.ButtonY),
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, bottom = 14.dp),
                )
            }
        }

        // Right-side translucent Liquid Glass drawer
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it + 48 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it + 48 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 12.dp, bottom = 12.dp, end = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(CghTokens.OverlayWidth)
                    .fillMaxHeight()
                    .liquidGlass(
                        shape = RoundedCornerShape(CghTokens.PanelRadius),
                        fillColor = Color(0xBD181C26),
                        tintAccent = CghTokens.CoralStart,
                        borderBrush = Brush.verticalGradient(
                            listOf(
                                CghTokens.CoralSoft.copy(alpha = 0.65f),
                                Color(0x30FFFFFF),
                            ),
                        ),
                    )
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BrandAppIcon(size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QUICK OVERLAY",
                            color = CghTokens.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            text = "Live Session Controls • ${if (controllerState.isConnected) controllerState.deviceName else "No Controller"}",
                            color = CghTokens.TextSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = CghTokens.GlassDivider)

                // Scrollable middle sections
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OverlaySectionHeader("LIVE TELEMETRY")
                    val pingMs = telemetry.pingMs ?: network.bestPingMs
                    val jitter = telemetry.jitterMs ?: network.estimatedJitterMs
                    val loss = telemetry.packetLossPct
                    val pingColor = when {
                        pingMs == null -> CghTokens.TextSecondary
                        pingMs < 40 -> CghTokens.HealthyGreen
                        pingMs < 80 -> CghTokens.WarningAmber
                        else -> CghTokens.CriticalRed
                    }
                    OverlayInfoRow(
                        icon = Icons.Rounded.NetworkPing,
                        title = "Network Ping",
                        subtitle = "Jitter: ${jitter?.let { "%.1f ms".format(it) } ?: "--"} • Loss: ${loss?.let { "%.1f%%".format(it) } ?: "--"}",
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(pingColor))
                            Text(pingMs?.let { "$it ms" } ?: "-- ms", color = pingColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Speed,
                        title = "Framerate",
                        subtitle = "${telemetry.refreshRateHz}Hz Refresh • ${if (isSessionActive) "Live" else "Ready"}",
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SparklineChart(
                                points = telemetry.fpsHistory.ifEmpty { network.pingHistory },
                                lineColor = CghTokens.HealthyGreen,
                                modifier = Modifier.width(56.dp).height(20.dp),
                            )
                            Text(
                                text = telemetry.fps?.let { "$it FPS" } ?: "-- FPS",
                                color = CghTokens.HealthyGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Cloud,
                        title = "Cloud Stream",
                        subtitle = if (activeGame != null) {
                            "${activeGame.primaryProvider.displayName} • ${activeGame.regionLabel} • ${telemetry.resolutionBadge.takeIf { it != "--" } ?: activeGame.resolutionLabel}"
                        } else {
                            "No active session • Ready to launch"
                        },
                    ) {}

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("HAPTICS & VIBRATION")

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Haptic Feedback Strength", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("Dual-motor tactile vibration scaling", color = CghTokens.TextMuted, fontSize = 9.5.sp)
                            }
                            SegmentedGlassSlider(
                                value = profile.globalHapticStrength,
                                onValueChange = onHapticStrengthChange,
                                segments = 12,
                                modifier = Modifier.width(140.dp),
                            )
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.SportsEsports,
                        title = "Trigger Impulse Vibration",
                        subtitle = null,
                    ) {
                        GlassSwitch(
                            checked = profile.triggerImpulseEnabled,
                            onCheckedChange = onTriggerImpulseToggle,
                        )
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Motor Test",
                        subtitle = null,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x28FFFFFF))
                                    .border(0.75.dp, Color(0x38FFFFFF), RoundedCornerShape(8.dp))
                                    .clickable(onClick = onTestRumble)
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                FaceButtonGlyph("X", CghTokens.TextPrimary, filled = false, size = 14.dp, fontSize = 8.sp)
                                Text("TAP TO RUMBLE", color = CghTokens.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            HapticWaveformVisualizer(
                                amplitude = maxOf(controllerState.leftMotorLevel, controllerState.rightMotorLevel, 0.22f),
                                color = CghTokens.CoralSoft,
                                modifier = Modifier.width(42.dp).height(18.dp),
                            )
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Speed,
                        title = "Haptic Preset",
                        subtitle = null,
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x26FFFFFF))
                                    .border(0.75.dp, Color(0x30FFFFFF), RoundedCornerShape(8.dp))
                                    .clickable { presetMenuOpen = true }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(profile.vibrationProfile.displayName, color = CghTokens.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(14.dp))
                            }
                            DropdownMenu(
                                expanded = presetMenuOpen,
                                onDismissRequest = { presetMenuOpen = false },
                                containerColor = Color(0xF0171A25),
                            ) {
                                HapticPreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.displayName, color = CghTokens.TextPrimary, fontSize = 12.sp) },
                                        onClick = {
                                            onPresetSelected(preset)
                                            presetMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("PERFORMANCE & CONTROLS")

                    OverlayInfoRow(
                        icon = Icons.Rounded.SportsEsports,
                        title = "Controller Profile",
                        subtitle = if (prefs.controllerCustomRemapEnabled) "Custom remap active" else "Default X-Input Layout",
                    ) {
                        GlassSwitch(checked = prefs.controllerCustomRemapEnabled, onCheckedChange = onCustomRemapToggle)
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.DoNotDisturb,
                        title = "Do Not Disturb",
                        subtitle = null,
                    ) {
                        GlassSwitch(checked = prefs.doNotDisturbInGame, onCheckedChange = onDndToggle)
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Speed,
                        title = "Performance Mode",
                        subtitle = null,
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x26FFFFFF))
                                    .border(0.75.dp, Color(0x30FFFFFF), RoundedCornerShape(8.dp))
                                    .clickable { perfMenuOpen = true }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(prefs.performanceMode.displayName, color = CghTokens.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(14.dp))
                            }
                            DropdownMenu(
                                expanded = perfMenuOpen,
                                onDismissRequest = { perfMenuOpen = false },
                                containerColor = Color(0xF0171A25),
                            ) {
                                PerformanceMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.displayName, color = CghTokens.TextPrimary, fontSize = 12.sp) },
                                        onClick = {
                                            onPerformanceModeSelected(mode)
                                            perfMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Audio Low Latency",
                        subtitle = null,
                    ) {
                        Text(
                            text = network.audioCodecLabel,
                            color = CghTokens.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x26FFFFFF))
                                .border(0.75.dp, Color(0x2FFFFFFF), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.DisplaySettings,
                        title = "Display Overlay",
                        subtitle = "Show FPS & Latency Pill",
                    ) {
                        GlassSwitch(checked = prefs.displayOverlayInGame, onCheckedChange = onDisplayOverlayToggle)
                    }

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("SESSION CONTROLS")

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
                        Text("Brightness", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(88.dp))
                        SegmentedGlassSlider(value = brightness, onValueChange = onBrightnessChange, segments = 12, modifier = Modifier.weight(1f))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
                        Text("System Volume", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(88.dp))
                        SegmentedGlassSlider(value = systemVolume, onValueChange = onVolumeChange, segments = 12, modifier = Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Bottom Coral & Cyan Action Buttons matching 04/05 screenshots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isSessionActive) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .background(CghTokens.BrandGradient)
                                .clickable(onClick = onDisconnectSession)
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FaceButtonGlyph("Y", Color.White, filled = false, size = 16.dp, fontSize = 9.sp)
                            Text("  DISCONNECT SESSION", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(CghTokens.PillRadius))
                            .background(CghTokens.CyanGradient)
                            .clickable(onClick = onResumeOrClose)
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FaceButtonGlyph("A", Color.White, filled = false, size = 16.dp, fontSize = 9.sp)
                        Text(
                            text = if (isSessionActive) "  RESUME GAME" else "  CLOSE OVERLAY",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlaySectionHeader(text: String) {
    Text(
        text = text,
        color = CghTokens.TextMuted,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun OverlayInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.5.sp, maxLines = 1)
            }
        }
        trailing()
    }
}
