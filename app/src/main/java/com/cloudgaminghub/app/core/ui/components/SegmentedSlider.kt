package com.cloudgaminghub.app.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlin.math.roundToInt

/**
 * Matches the dashed/segmented translucent Liquid Glass slider from the Quick Overlay and Studio screenshots.
 */
@Composable
fun SegmentedGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    labelText: String = "${(value * 100).roundToInt()}%",
    segments: Int = 20,
    activeColor: Color = Color.White,
    useCoralFill: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(ratio)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(ratio)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val gap = 3.dp.toPx()
                val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
                val filledCount = (value * segments).roundToInt().coerceIn(0, segments)
                val barHeight = 3.dp.toPx()
                val topY = (size.height - barHeight) / 2f

                for (i in 0 until segments) {
                    val x = i * (segWidth + gap)
                    val filled = i < filledCount
                    val color = when {
                        filled && useCoralFill -> {
                            val t = i.toFloat() / (segments - 1).coerceAtLeast(1)
                            Color(
                                red = CghTokens.CoralStart.red + (CghTokens.CrimsonEnd.red - CghTokens.CoralStart.red) * t,
                                green = CghTokens.CoralStart.green + (CghTokens.CrimsonEnd.green - CghTokens.CoralStart.green) * t,
                                blue = CghTokens.CoralStart.blue + (CghTokens.CrimsonEnd.blue - CghTokens.CoralStart.blue) * t,
                            )
                        }
                        filled -> activeColor.copy(alpha = 0.90f)
                        else -> Color.White.copy(alpha = 0.16f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, topY),
                        size = Size(segWidth, barHeight),
                        cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
                    )
                }

                val thumbX = (value.coerceIn(0f, 1f) * size.width).coerceIn(2f, size.width - 2f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(thumbX - 1.5.dp.toPx(), 1.dp.toPx()),
                    size = Size(3.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }

        Text(
            text = labelText,
            color = CghTokens.TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp),
        )
    }
}

/**
 * Matches the cyan-track / coral-knob Liquid Glass toggle switch from the reference screenshots.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showTextLabel: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val thumbOffset by animateDpAsState(targetValue = if (checked) 20.dp else 2.dp, label = "switch_thumb")
    val trackColor by animateColorAsState(
        targetValue = if (checked) CghTokens.CoralStart else Color(0x40FFFFFF),
        label = "switch_track",
    )

    Box(
        modifier = modifier
            .width(if (showTextLabel) 52.dp else 44.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(CghTokens.PillRadius))
            .background(
                brush = if (checked) {
                    Brush.horizontalGradient(listOf(CghTokens.CoralStart, CghTokens.CrimsonEnd))
                } else {
                    Brush.horizontalGradient(listOf(Color(0x38FFFFFF), Color(0x28FFFFFF)))
                },
            )
            .border(
                width = 1.dp,
                color = if (checked) CghTokens.CyanStart.copy(alpha = 0.65f) else Color(0x30FFFFFF),
                shape = RoundedCornerShape(CghTokens.PillRadius),
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (showTextLabel) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 7.dp),
            )
        }
        Spacer(
            modifier = Modifier
                .offset(x = if (showTextLabel && checked) 30.dp else thumbOffset)
                .size(19.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else Color(0xFFE4E7EE)),
        )
    }
}
