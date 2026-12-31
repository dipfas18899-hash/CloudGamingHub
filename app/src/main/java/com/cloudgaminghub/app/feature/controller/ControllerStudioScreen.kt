package com.cloudgaminghub.app.feature.controller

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.GlassSwitch
import com.cloudgaminghub.app.core.ui.components.HapticWaveformVisualizer
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.components.SegmentedGlassSlider
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlin.math.roundToInt

/**
 * Pixel-faithful recreation of Controller & Haptics Studio (06-controller-haptics-studio.png):
 * - Left Panel: Interactive X-Ray Controller Blueprint with real-time stick/button/trigger/motor animation
 * - Right Panel: Haptic Feedback Tuning, Stick & Trigger Calibration, Audio-to-Haptics Synthesis,
 *   and bottom Profile + A SAVE PROFILE + Y RESET TO DEFAULTS buttons.
 */
@Composable
fun ControllerStudioScreen(
    state: ControllerStudioUiState,
    onUpdateProfile: ((ControllerProfile) -> ControllerProfile) -> Unit,
    onSelectPreset: (HapticPreset) -> Unit,
    onTestMotors: () -> Unit,
    onSaveProfile: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile
    val ctrl = state.controllerState

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x28FE2142), Color(0x1826B7E8), CghTokens.ObsidianDeep),
                    radius = 1500f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 18.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HubTopBar(
                subtitle = "SETTINGS  >  CONTROLLER & HAPTICS STUDIO",
                controllerState = ctrl,
                network = state.network,
                showConnectedName = true,
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // LEFT PANEL: Interactive X-Ray Controller Blueprint
                Column(
                    modifier = Modifier
                        .weight(0.49f)
                        .fillMaxHeight()
                        .liquidGlass(
                            shape = RoundedCornerShape(CghTokens.PanelRadius),
                            fillColor = Color(0xB8141A24),
                            tintAccent = Color(0xFF1F384D),
                        )
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "INTERACTIVE CONTROLLER BLUEPRINT",
                                color = CghTokens.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                            )
                            val pollInfo = ctrl.pollingRateMs?.let { ", ${it}ms Polling" } ?: ""
                            Text(
                                text = if (ctrl.isConnected) {
                                    "Connected via ${ctrl.connectionLabel} (${state.network.audioCodecLabel}$pollInfo)"
                                } else {
                                    "Connect Cosmic Byte / Xbox X-Input controller for live telemetry"
                                },
                                color = CghTokens.TextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }
                    }

                    ControllerBlueprintCanvas(
                        state = ctrl,
                        leftDeadzonePct = (profile.leftStickDeadzone * 100).roundToInt(),
                        rightDeadzonePct = (profile.rightStickDeadzone * 100).roundToInt(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    )

                    // Bottom INPUT TEST status box
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x5510151F))
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "INPUT TEST:",
                            color = CghTokens.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        )
                        val pollLabel = ctrl.pollingRateMs?.let { "${it}ms Polling" } ?: "Ready"
                        Text(
                            text = if (ctrl.isConnected) {
                                "${ctrl.deviceName} • ${ctrl.connectionLabel} ($pollLabel)"
                            } else {
                                "Move sticks, pull LT/RT, or press buttons to animate live"
                            },
                            color = CghTokens.TextSecondary,
                            fontSize = 10.5.sp,
                        )
                    }
                }

                // RIGHT PANEL: Tuning cards
                Column(
                    modifier = Modifier
                        .weight(0.51f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Card 1: HAPTIC FEEDBACK TUNING
                    StudioPanel(icon = Icons.Rounded.GraphicEq, title = "HAPTIC FEEDBACK TUNING") {
                        Text("Global Haptic Strength", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        SegmentedGlassSlider(
                            value = profile.globalHapticStrength,
                            onValueChange = { v -> onUpdateProfile { it.copy(globalHapticStrength = v) } },
                            useCoralFill = true,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(modifier = Modifier.weight(0.45f)) {
                                Text("Trigger Impulse Vibration", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("Analog LT/RT tactile pulse", color = CghTokens.TextMuted, fontSize = 9.5.sp)
                            }
                            GlassSwitch(
                                checked = profile.triggerImpulseEnabled,
                                onCheckedChange = { enabled -> onUpdateProfile { it.copy(triggerImpulseEnabled = enabled) } },
                                showTextLabel = true,
                            )
                            Column(modifier = Modifier.weight(0.55f)) {
                                Text("(LT / RT)", color = CghTokens.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                SegmentedGlassSlider(
                                    value = profile.triggerImpulseStrength,
                                    onValueChange = { v -> onUpdateProfile { it.copy(triggerImpulseStrength = v) } },
                                    segments = 14,
                                    useCoralFill = true,
                                )
                            }
                        }

                        Text("Vibration Profile", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HapticPreset.entries.forEach { preset ->
                                val selected = preset == profile.vibrationProfile
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) Color(0x38FFFFFF) else Color(0x1CFFFFFF))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) CghTokens.CyanStart.copy(alpha = 0.8f) else Color(0x28FFFFFF),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable { onSelectPreset(preset) }
                                        .padding(horizontal = 6.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(11.dp))
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = preset.shortLabel,
                                        color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Text("Test Vibration Pulse", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x400E121B))
                                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(12.dp))
                                .clickable(onClick = onTestMotors)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HapticWaveformVisualizer(
                                amplitude = maxOf(ctrl.leftMotorLevel, 0.35f),
                                color = Color(0xFF9AC5E5),
                                modifier = Modifier.width(86.dp).height(20.dp),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(15.dp))
                                FaceButtonGlyph("X", CghTokens.TextPrimary, filled = true, size = 16.dp, fontSize = 9.sp)
                                Text(
                                    text = "TEST MOTORS (TAP TO RUMBLE)",
                                    color = CghTokens.TextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            HapticWaveformVisualizer(
                                amplitude = maxOf(ctrl.rightMotorLevel, 0.35f),
                                color = CghTokens.CoralSoft,
                                modifier = Modifier.width(86.dp).height(20.dp),
                            )
                        }
                    }

                    // Card 2: STICK & TRIGGER CALIBRATION
                    StudioPanel(icon = Icons.Rounded.RadioButtonChecked, title = "STICK & TRIGGER CALIBRATION") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Left Stick Deadzone", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                SegmentedGlassSlider(
                                    value = profile.leftStickDeadzone / 0.30f,
                                    onValueChange = { v -> onUpdateProfile { it.copy(leftStickDeadzone = (v * 0.30f).coerceIn(0f, 0.30f)) } },
                                    labelText = "${(profile.leftStickDeadzone * 100).roundToInt()}%",
                                    segments = 14,
                                    useCoralFill = true,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Right Stick Deadzone", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                SegmentedGlassSlider(
                                    value = profile.rightStickDeadzone / 0.30f,
                                    onValueChange = { v -> onUpdateProfile { it.copy(rightStickDeadzone = (v * 0.30f).coerceIn(0f, 0.30f)) } },
                                    labelText = "${(profile.rightStickDeadzone * 100).roundToInt()}%",
                                    segments = 14,
                                    useCoralFill = true,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Trigger Sensitivity (LT / RT)", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                SegmentedGlassSlider(
                                    value = profile.triggerSensitivity,
                                    onValueChange = { v -> onUpdateProfile { it.copy(triggerSensitivity = v) } },
                                    segments = 14,
                                    useCoralFill = true,
                                )
                            }
                            Column(modifier = Modifier.weight(0.6f), horizontalAlignment = Alignment.End) {
                                Text("Invert Axes", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                GlassSwitch(
                                    checked = profile.invertAxes,
                                    onCheckedChange = { inv -> onUpdateProfile { it.copy(invertAxes = inv) } },
                                    showTextLabel = true,
                                )
                            }
                        }
                    }

                    // Card 3: AUDIO-TO-HAPTICS SYNTHESIS
                    StudioPanel(icon = Icons.Rounded.VolumeUp, title = "AUDIO-TO-HAPTICS SYNTHESIS") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Audio Haptic Rumble", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text("Converts bass sound to physical rumble", color = CghTokens.TextMuted, fontSize = 9.5.sp)
                            }
                            GlassSwitch(
                                checked = profile.audioToHapticsEnabled,
                                onCheckedChange = { en -> onUpdateProfile { it.copy(audioToHapticsEnabled = en) } },
                                showTextLabel = true,
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Frequency Filter", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Low-Pass (Sub-${profile.audioCutoffHz.roundToInt()}Hz)", color = CghTokens.TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }

                    // Bottom Save / Reset Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(18.dp), fillColor = CghTokens.GlassFillDark)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = state.saveBanner ?: "Current Profile:",
                                color = if (state.saveBanner != null) CghTokens.HealthyGreen else CghTokens.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = profile.name,
                                color = CghTokens.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .shadow(12.dp, RoundedCornerShape(CghTokens.PillRadius), spotColor = CghTokens.CrimsonEnd)
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(CghTokens.BrandGradient)
                                    .clickable(onClick = onSaveProfile)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FaceButtonGlyph("A", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                                Text("SAVE PROFILE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(CghTokens.CyanGradient)
                                    .clickable(onClick = onResetDefaults)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FaceButtonGlyph("Y", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                                Text("RESET TO DEFAULTS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPanel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(20.dp), fillColor = Color(0xB8171B26))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(16.dp))
            Text(
                text = title,
                color = CghTokens.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp,
            )
        }
        content()
    }
}
