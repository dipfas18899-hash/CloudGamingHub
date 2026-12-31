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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.data.model.LiveTelemetrySnapshot
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.model.PerformanceMode
import com.cloudgaminghub.app.core.data.prefs.UserPrefs
import com.cloudgaminghub.app.core.ui.components.BrandAppIcon
import com.cloudgaminghub.app.core.ui.components.ControllerHintLegendBar
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.HapticWaveformVisualizer
import com.cloudgaminghub.app.core.ui.components.HintItem
import com.cloudgaminghub.app.core.ui.components.HintKind
import com.cloudgaminghub.app.core.ui.components.SparklineChart
import com.cloudgaminghub.app.core.ui.focus.GamepadDropdownButton
import com.cloudgaminghub.app.core.ui.focus.GamepadSliderRow
import com.cloudgaminghub.app.core.ui.focus.GamepadSwitchRow
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

/**
 * 100% Controller-Navigable Focus-Trapped Slide-In Quick Overlay v1.1.0:
 * - Reads real Bluetooth vs USB controller state from ActiveControllerRepository
 * - Guide Button Mode switch (PLATFORM_FIRST vs APP_FIRST) right inside the drawer
 * - Prominent "OPEN XBOX / GAME GUIDE" action pulsing HTML5 Gamepad buttons[16]
 * - D-Pad Left/Right adjusts sliders (Haptics, Brightness, Volume) cleanly without losing focus
 */
@Composable
fun QuickOverlayDrawer(
    visible: Boolean,
    isSessionActive: Boolean,
    activeGame: Game?,
    activeProvider: CloudProvider?,
    telemetry: LiveTelemetrySnapshot,
    network: NetworkDiagnostics,
    controllerState: ActiveControllerState,
    profile: ControllerProfile,
    prefs: UserPrefs,
    effectiveGuideMode: GuideButtonMode,
    systemVolume: Float,
    brightness: Float,
    onHapticStrengthChange: (Float) -> Unit,
    onTriggerImpulseToggle: (Boolean) -> Unit,
    onTestRumble: () -> Unit,
    onPresetSelected: (HapticPreset) -> Unit,
    onGuideModeChanged: (GuideButtonMode) -> Unit,
    onOpenPlatformGuide: () -> Unit,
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
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            delay(70)
            runCatching { firstFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x4505060A))
                    .clickable(onClick = onResumeOrClose),
            ) {
                ControllerHintLegendBar(
                    items = listOf(
                        HintItem("B", "Close Overlay", color = CghTokens.ButtonB),
                        HintItem("+", "Navigate / Adjust", kind = HintKind.DPAD),
                        HintItem("A", "Select / Toggle", color = CghTokens.ButtonA),
                        HintItem("X", "Test Rumble", color = CghTokens.ButtonX),
                        HintItem("Y", if (isSessionActive) "Disconnect" else "Close", color = CghTokens.ButtonY),
                    ),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 14.dp),
                )
            }
        }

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
                        fillColor = Color(0xC8181C26),
                        tintAccent = CghTokens.CoralStart,
                        borderBrush = Brush.verticalGradient(
                            listOf(CghTokens.CoralSoft.copy(alpha = 0.65f), Color(0x30FFFFFF)),
                        ),
                    )
                    .clickable(enabled = false) {}
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Header reading EXACT same transport from ActiveControllerRepository
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    BrandAppIcon(size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("QUICK OVERLAY", color = CghTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                        Text(
                            text = if (controllerState.isConnected) {
                                "${controllerState.transport.label} • ${controllerState.shortName}" +
                                    (controllerState.batteryPercent?.let { " • $it%" } ?: "")
                            } else {
                                "No Controller Connected"
                            },
                            color = CghTokens.CyanStart,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = CghTokens.GlassDivider)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    // Prominent Xbox / Platform Guide action + Mode toggle
                    if (isSessionActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(firstFocusRequester)
                                .clip(RoundedCornerShape(12.dp))
                                .gamepadFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.02f,
                                    onActivate = onOpenPlatformGuide,
                                )
                                .background(Color(0xFF134B2D))
                                .border(1.dp, CghTokens.HealthyGreen.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenPlatformGuide)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = CghTokens.HealthyGreen, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "OPEN ${activeProvider?.badgeLabel ?: "GAME"} GUIDE",
                                        color = CghTokens.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text("Sends Nexus / Guide button pulse to stream", color = CghTokens.TextSecondary, fontSize = 9.sp)
                                }
                            }
                            FaceButtonGlyph("A", CghTokens.HealthyGreen, filled = true, size = 16.dp, fontSize = 9.sp)
                        }
                    }

                    OverlaySectionHeader("LIVE TELEMETRY")
                    val pingMs = telemetry.pingMs ?: network.bestPingMs
                    val jitter = telemetry.jitterMs ?: network.estimatedJitterMs
                    val pingColor = when {
                        pingMs == null -> CghTokens.TextSecondary
                        pingMs < 40 -> CghTokens.HealthyGreen
                        pingMs < 80 -> CghTokens.WarningAmber
                        else -> CghTokens.CriticalRed
                    }
                    OverlayInfoRow(
                        icon = Icons.Rounded.NetworkPing,
                        title = "Network Ping",
                        subtitle = "Jitter: ${jitter?.let { "%.1f ms".format(it) } ?: "--"} • Loss: ${telemetry.packetLossPct?.let { "%.1f%%".format(it) } ?: "--"}",
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(pingColor))
                            Text(pingMs?.let { "$it ms" } ?: "-- ms", color = pingColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Speed,
                        title = "Framerate",
                        subtitle = "${telemetry.refreshRateHz}Hz Refresh • ${network.wifiStandardLabel}",
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SparklineChart(
                                points = telemetry.fpsHistory.ifEmpty { network.pingHistory },
                                lineColor = CghTokens.HealthyGreen,
                                modifier = Modifier.width(52.dp).height(18.dp),
                            )
                            Text(telemetry.fps?.let { "$it FPS" } ?: "-- FPS", color = CghTokens.HealthyGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OverlayInfoRow(
                        icon = Icons.Rounded.Cloud,
                        title = "Cloud Stream",
                        subtitle = activeGame?.let { "${it.primaryProvider.displayName} • ${it.title}" } ?: "Ready to launch",
                    ) {}

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("GUIDE BUTTON & CONTROLS")

                    OverlayInfoRow(icon = Icons.Rounded.SportsEsports, title = "Home / Guide Mode", subtitle = effectiveGuideMode.displayName) {
                        GamepadDropdownButton(
                            selectedLabel = if (effectiveGuideMode == GuideButtonMode.PLATFORM_FIRST) "Platform First" else "App First",
                            options = listOf(
                                GuideButtonMode.PLATFORM_FIRST to "Platform Guide First",
                                GuideButtonMode.APP_FIRST to "App Overlay First",
                            ),
                            onSelected = onGuideModeChanged,
                        )
                    }

                    GamepadSwitchRow(
                        title = "Controller Custom Profile",
                        checked = prefs.controllerCustomRemapEnabled,
                        onCheckedChange = onCustomRemapToggle,
                        modifier = if (!isSessionActive) Modifier.focusRequester(firstFocusRequester) else Modifier,
                    )

                    GamepadSwitchRow(
                        title = "Do Not Disturb",
                        checked = prefs.doNotDisturbInGame,
                        onCheckedChange = onDndToggle,
                        leading = { Icon(Icons.Rounded.DoNotDisturb, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp)) },
                    )

                    GamepadSwitchRow(
                        title = "Display Overlay Pill",
                        subtitle = "Show FPS & Latency during stream",
                        checked = prefs.displayOverlayInGame,
                        onCheckedChange = onDisplayOverlayToggle,
                        leading = { Icon(Icons.Rounded.DisplaySettings, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp)) },
                    )

                    OverlayInfoRow(icon = Icons.Rounded.Speed, title = "Performance Mode", subtitle = null) {
                        GamepadDropdownButton(
                            selectedLabel = prefs.performanceMode.displayName,
                            options = PerformanceMode.entries.map { it to it.displayName },
                            onSelected = onPerformanceModeSelected,
                        )
                    }

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("HAPTICS & VIBRATION")

                    GamepadSliderRow(
                        label = "Haptic Feedback Strength",
                        value = profile.globalHapticStrength,
                        onValueChange = onHapticStrengthChange,
                        segments = 12,
                    )

                    GamepadSwitchRow(
                        title = "Trigger Impulse Vibration",
                        checked = profile.triggerImpulseEnabled,
                        onCheckedChange = onTriggerImpulseToggle,
                        leading = { Icon(Icons.Rounded.Vibration, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp)) },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .gamepadFocusable(RoundedCornerShape(12.dp), onActivate = onTestRumble)
                            .background(Color(0x28FFFFFF))
                            .border(0.75.dp, Color(0x38FFFFFF), RoundedCornerShape(12.dp))
                            .clickable(onClick = onTestRumble)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(16.dp))
                            FaceButtonGlyph("X", CghTokens.TextPrimary, filled = false, size = 14.dp, fontSize = 8.sp)
                            Text("TAP TO RUMBLE", color = CghTokens.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        HapticWaveformVisualizer(
                            amplitude = maxOf(controllerState.leftMotorLevel, controllerState.rightMotorLevel, 0.25f),
                            color = CghTokens.CoralSoft,
                            modifier = Modifier.width(64.dp).height(18.dp),
                        )
                    }

                    OverlayInfoRow(icon = Icons.Rounded.Vibration, title = "Haptic Preset", subtitle = null) {
                        GamepadDropdownButton(
                            selectedLabel = profile.vibrationProfile.displayName,
                            options = HapticPreset.entries.map { it to it.displayName },
                            onSelected = onPresetSelected,
                        )
                    }

                    HorizontalDivider(color = CghTokens.GlassDivider, modifier = Modifier.padding(vertical = 2.dp))
                    OverlaySectionHeader("SESSION CONTROLS")

                    GamepadSliderRow(
                        label = "Brightness",
                        value = brightness,
                        onValueChange = onBrightnessChange,
                        segments = 12,
                        useCoralFill = false,
                    )

                    GamepadSliderRow(
                        label = "System Volume (${network.audioCodecLabel})",
                        value = systemVolume,
                        onValueChange = onVolumeChange,
                        segments = 12,
                        useCoralFill = false,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isSessionActive) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onDisconnectSession)
                                .background(CghTokens.BrandGradient)
                                .clickable(onClick = onDisconnectSession)
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FaceButtonGlyph("Y", Color.White, filled = false, size = 15.dp, fontSize = 8.5.sp)
                            Text("  DISCONNECT", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(CghTokens.PillRadius))
                            .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onResumeOrClose)
                            .background(CghTokens.CyanGradient)
                            .clickable(onClick = onResumeOrClose)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FaceButtonGlyph("A", Color.White, filled = false, size = 15.dp, fontSize = 8.5.sp)
                        Text(if (isSessionActive) "  RESUME GAME" else "  CLOSE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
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
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.0.sp,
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.2.sp, maxLines = 1)
            }
        }
        trailing()
    }
}
