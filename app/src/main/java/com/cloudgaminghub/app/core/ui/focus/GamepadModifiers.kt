package com.cloudgaminghub.app.core.ui.focus

import android.view.KeyEvent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.cloudgaminghub.app.core.ui.components.GlassSwitch
import com.cloudgaminghub.app.core.ui.components.SegmentedGlassSlider
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Unified high-visibility controller focus modifier applied across every interactive element:
 * - Animated glowing coral-to-crimson border (2.5dp) + outer ambient shadow
 * - Spring scale (default 1.04f)
 * - Automatic BringIntoView scrolling
 * - 14ms fine-motor micro-haptic tick on focus change
 * - A / DPAD_CENTER / ENTER activation
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.gamepadFocusable(
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.04f,
    borderWidth: Dp = 2.5.dp,
    enabled: Boolean = true,
    onFocused: (() -> Unit)? = null,
    onActivate: (() -> Unit)? = null,
    onHorizontalKey: ((delta: Int) -> Boolean)? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) focusedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gp_focus_scale",
    )

    this
        .bringIntoViewRequester(bringIntoView)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (isFocused && enabled) {
                Modifier
                    .shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = CghTokens.CoralGlow,
                        spotColor = CghTokens.CrimsonEnd.copy(alpha = 0.65f),
                    )
                    .border(
                        width = borderWidth,
                        brush = Brush.linearGradient(listOf(CghTokens.CoralStart, CghTokens.CrimsonEnd, CghTokens.CoralSoft)),
                        shape = shape,
                    )
            } else {
                Modifier
            },
        )
        .onFocusChanged { state ->
            val gained = state.isFocused && !isFocused
            isFocused = state.isFocused
            if (gained) {
                scope.launch { bringIntoView.bringIntoView() }
                GamepadInputBus.onMicroHaptic?.invoke()
                onFocused?.invoke()
            }
        }
        .onPreviewKeyEvent { ev ->
            if (!enabled) return@onPreviewKeyEvent false
            if (ev.type == KeyEventType.KeyDown) {
                val code = ev.nativeKeyEvent.keyCode
                if (onHorizontalKey != null) {
                    if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                        if (onHorizontalKey(-1)) return@onPreviewKeyEvent true
                    }
                    if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        if (onHorizontalKey(1)) return@onPreviewKeyEvent true
                    }
                }
                if (onActivate != null && (
                        code == KeyEvent.KEYCODE_BUTTON_A ||
                            code == KeyEvent.KEYCODE_DPAD_CENTER ||
                            code == KeyEvent.KEYCODE_ENTER
                        ) && ev.nativeKeyEvent.repeatCount == 0
                ) {
                    GamepadInputBus.onMicroHaptic?.invoke()
                    onActivate()
                    return@onPreviewKeyEvent true
                }
            }
            false
        }
        .focusable(enabled = enabled)
}

/**
 * Controller-operated slider: Left/Right adjusts value by [step] (default 5%) while keeping focus!
 * Up/Down naturally moves focus to adjacent controls.
 */
@Composable
fun GamepadSliderRow(
    label: String,
    subtitle: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    labelText: String = "${(value * 100).toInt()}%",
    step: Float = 0.05f,
    segments: Int = 16,
    useCoralFill: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .gamepadFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.015f,
                borderWidth = 2.dp,
                onHorizontalKey = { delta ->
                    onValueChange((value + delta * step).coerceIn(0f, 1f))
                    GamepadInputBus.onMicroHaptic?.invoke()
                    true
                },
            )
            .background(Color(0x220E1118))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label, color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.5.sp)
        }
        SegmentedGlassSlider(
            value = value,
            onValueChange = onValueChange,
            labelText = labelText,
            segments = segments,
            useCoralFill = useCoralFill,
        )
    }
}

/**
 * Controller-operated toggle switch row: focusing highlights the row; pressing A toggles ON/OFF.
 */
@Composable
fun GamepadSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showTextLabel: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .gamepadFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.015f,
                borderWidth = 2.dp,
                onActivate = { onCheckedChange(!checked) },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCheckedChange(!checked) }
            .background(Color(0x1E0E1118))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.5.sp, maxLines = 2)
            }
        }
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            showTextLabel = showTextLabel,
        )
    }
}

/**
 * Controller-operated Liquid Glass dropdown: pressing A opens a focus-trapped popup navigable
 * with D-Pad Up/Down, A to select, B to cancel.
 */
@Composable
fun <T> GamepadDropdownButton(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val firstOptionRequester = remember { FocusRequester() }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .gamepadFocusable(
                    shape = RoundedCornerShape(10.dp),
                    focusedScale = 1.03f,
                    borderWidth = 2.dp,
                    onActivate = { expanded = !expanded },
                )
                .background(Color(0x28FFFFFF))
                .border(0.75.dp, Color(0x36FFFFFF), RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(selectedLabel, color = CghTokens.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(15.dp))
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                LaunchedEffect(Unit) {
                    delay(40)
                    runCatching { firstOptionRequester.requestFocus() }
                }
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .liquidGlass(RoundedCornerShape(14.dp), fillColor = Color(0xF5171A25))
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                                expanded = false
                                true
                            } else {
                                false
                            }
                        }
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    options.forEachIndexed { idx, (value, label) ->
                        val isSelected = label == selectedLabel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (idx == 0) Modifier.focusRequester(firstOptionRequester) else Modifier)
                                .clip(RoundedCornerShape(10.dp))
                                .gamepadFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    focusedScale = 1.02f,
                                    borderWidth = 2.dp,
                                    onActivate = {
                                        onSelected(value)
                                        expanded = false
                                    },
                                )
                                .clickable {
                                    onSelected(value)
                                    expanded = false
                                }
                                .background(if (isSelected) CghTokens.CoralStart.copy(alpha = 0.22f) else Color.Transparent)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) CghTokens.CoralSoft else CghTokens.TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
