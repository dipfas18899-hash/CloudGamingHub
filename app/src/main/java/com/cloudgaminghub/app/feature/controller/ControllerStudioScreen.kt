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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.ControllerTransport
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.HapticWaveformVisualizer
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.focus.GamepadSliderRow
import com.cloudgaminghub.app.core.ui.focus.GamepadSwitchRow
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * 100% D-Pad / Stick-navigable Controller & Haptics Studio v1.1.0:
 * - Left Column (45%): Interactive X-Ray Blueprint + accurate Bluetooth vs USB readout
 * - Right Column (55%): GamepadSliders, GamepadSwitches, Preset chips, Test Motors, Save/Reset
 */
@Composable
fun ControllerStudioScreen(
    state: ControllerStudioUiState,
    primaryFocusRequester: FocusRequester,
    onUpdateProfile: ((ControllerProfile) -> ControllerProfile) -> Unit,
    onSelectPreset: (HapticPreset) -> Unit,
    onTestMotors: () -> Unit,
    onSaveProfile: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile
    val ctrl = state.controllerState

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primaryFocusRequester.requestFocus() }
    }

    val transportIcon = when (ctrl.transport) {
        ControllerTransport.BLUETOOTH, ControllerTransport.WIRELESS_2_4GHZ -> Icons.Rounded.Bluetooth
        ControllerTransport.USB -> Icons.Rounded.Usb
        else -> Icons.Rounded.SportsEsports
    }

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
                .padding(top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HubTopBar(
                subtitle = "SETTINGS  >  CONTROLLER & HAPTICS STUDIO",
                controllerState = ctrl,
                network = state.network,
                showFullName = true,
            )

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // LEFT COLUMN (45%): X-Ray Blueprint + real Bluetooth/USB footer
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .liquidGlass(
                            shape = RoundedCornerShape(CghTokens.PanelRadius),
                            fillColor = Color(0xB8141A24),
                            tintAccent = Color(0xFF1F384D),
                        )
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(transportIcon, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(21.dp))
                        Column {
                            Text("INTERACTIVE CONTROLLER BLUEPRINT", color = CghTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
                            Text(
                                text = if (ctrl.isConnected) {
                                    "${ctrl.transport.label} • ${ctrl.shortName}" + (ctrl.batteryPercent?.let { " • $it% Battery" } ?: "")
                                } else {
                                    "Connect Bluetooth or USB X-Input controller"
                                },
                                color = CghTokens.TextSecondary,
                                fontSize = 10.sp,
                            )
                        }
                    }

                    ControllerBlueprintCanvas(
                        state = ctrl,
                        leftDeadzonePct = (profile.leftStickDeadzone * 100).roundToInt(),
                        rightDeadzonePct = (profile.rightStickDeadzone * 100).roundToInt(),
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(14.dp))
                            .gamepadFocusable(RoundedCornerShape(14.dp), onActivate = onTestMotors)
                            .background(Color(0x5510151F))
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                            .clickable(onClick = onTestMotors)
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val pollLabel = ctrl.pollingRateMs?.let { "${it}ms polling" } ?: "Standby"
                        Text(
                            text = "${ctrl.transport.label.uppercase()} • ${ctrl.deviceName}",
                            color = CghTokens.TextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Battery: ${ctrl.batteryPercent?.let { "$it%" } ?: "--"} • Input: $pollLabel • Tap/A to Test Motors",
                            color = CghTokens.TextSecondary,
                            fontSize = 9.5.sp,
                        )
                    }
                }

                // RIGHT COLUMN (55%): 100% D-Pad navigable tuning cards
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioPanel(icon = Icons.Rounded.GraphicEq, title = "HAPTIC FEEDBACK TUNING") {
                        GamepadSliderRow(
                            label = "Global Haptic Strength",
                            value = profile.globalHapticStrength,
                            onValueChange = { v -> onUpdateProfile { it.copy(globalHapticStrength = v) } },
                            modifier = Modifier.focusRequester(primaryFocusRequester),
                        )

                        GamepadSwitchRow(
                            title = "Trigger Impulse Vibration",
                            subtitle = "Analog LT/RT proportional tactile pulse",
                            checked = profile.triggerImpulseEnabled,
                            onCheckedChange = { en -> onUpdateProfile { it.copy(triggerImpulseEnabled = en) } },
                            showTextLabel = true,
                        )

                        GamepadSliderRow(
                            label = "Trigger Impulse Intensity (LT / RT)",
                            value = profile.triggerImpulseStrength,
                            onValueChange = { v -> onUpdateProfile { it.copy(triggerImpulseStrength = v) } },
                        )

                        Text("Vibration Profile", color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HapticPreset.entries.forEach { preset ->
                                val selected = preset == profile.vibrationProfile
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .gamepadFocusable(RoundedCornerShape(10.dp), onActivate = { onSelectPreset(preset) })
                                        .background(if (selected) Color(0x38FFFFFF) else Color(0x1CFFFFFF))
                                        .border(1.dp, if (selected) CghTokens.CyanStart.copy(alpha = 0.85f) else Color(0x28FFFFFF), RoundedCornerShape(10.dp))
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .gamepadFocusable(RoundedCornerShape(12.dp), onActivate = onTestMotors)
                                .background(Color(0x400E121B))
                                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(12.dp))
                                .clickable(onClick = onTestMotors)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HapticWaveformVisualizer(maxOf(ctrl.leftMotorLevel, 0.32f), Color(0xFF9AC5E5), Modifier.width(80.dp).height(18.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(15.dp))
                                FaceButtonGlyph("X", CghTokens.TextPrimary, filled = true, size = 16.dp, fontSize = 9.sp)
                                Text("TEST MOTORS", color = CghTokens.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            HapticWaveformVisualizer(maxOf(ctrl.rightMotorLevel, 0.32f), CghTokens.CoralSoft, Modifier.width(80.dp).height(18.dp))
                        }
                    }

                    StudioPanel(icon = Icons.Rounded.RadioButtonChecked, title = "STICK & TRIGGER CALIBRATION") {
                        GamepadSliderRow(
                            label = "Left Stick Deadzone",
                            value = profile.leftStickDeadzone / 0.30f,
                            labelText = "${(profile.leftStickDeadzone * 100).roundToInt()}%",
                            onValueChange = { v -> onUpdateProfile { it.copy(leftStickDeadzone = (v * 0.30f).coerceIn(0f, 0.30f)) } },
                        )
                        GamepadSliderRow(
                            label = "Right Stick Deadzone",
                            value = profile.rightStickDeadzone / 0.30f,
                            labelText = "${(profile.rightStickDeadzone * 100).roundToInt()}%",
                            onValueChange = { v -> onUpdateProfile { it.copy(rightStickDeadzone = (v * 0.30f).coerceIn(0f, 0.30f)) } },
                        )
                        GamepadSliderRow(
                            label = "Trigger Sensitivity (LT / RT)",
                            value = profile.triggerSensitivity,
                            onValueChange = { v -> onUpdateProfile { it.copy(triggerSensitivity = v) } },
                        )
                        GamepadSwitchRow(
                            title = "Invert Y-Axis",
                            checked = profile.invertAxes,
                            onCheckedChange = { inv -> onUpdateProfile { it.copy(invertAxes = inv) } },
                            showTextLabel = true,
                        )
                    }

                    StudioPanel(icon = Icons.AutoMirrored.Rounded.VolumeUp, title = "AUDIO-TO-HAPTICS SYNTHESIS") {
                        GamepadSwitchRow(
                            title = "Audio Haptic Rumble",
                            subtitle = "Frequency Filter: Low-Pass (Sub-${profile.audioCutoffHz.roundToInt()}Hz)",
                            checked = profile.audioToHapticsEnabled,
                            onCheckedChange = { en -> onUpdateProfile { it.copy(audioToHapticsEnabled = en) } },
                            showTextLabel = true,
                        )
                    }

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
                                text = state.saveBanner ?: "Active Profile:",
                                color = if (state.saveBanner != null) CghTokens.HealthyGreen else CghTokens.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(profile.name, color = CghTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .shadow(12.dp, RoundedCornerShape(CghTokens.PillRadius), spotColor = CghTokens.CrimsonEnd)
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onSaveProfile)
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
                                    .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onResetDefaults)
                                    .background(CghTokens.CyanGradient)
                                    .clickable(onClick = onResetDefaults)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FaceButtonGlyph("Y", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                                Text("RESET DEFAULTS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPanel(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(20.dp), fillColor = Color(0xB8171B26))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(16.dp))
            Text(title, color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
        }
        content()
    }
}
