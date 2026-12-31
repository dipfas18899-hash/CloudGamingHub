package com.cloudgaminghub.app.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlin.math.sin

@Composable
fun SparklineChart(
    points: List<Float>,
    lineColor: Color = CghTokens.HealthyGreen,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            // Flat subtle baseline when no real samples yet
            drawLine(
                color = lineColor.copy(alpha = 0.35f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.5.dp.toPx(),
            )
            return@Canvas
        }
        val minVal = (points.minOrNull() ?: 0f)
        val maxVal = (points.maxOrNull() ?: 1f)
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { index, value ->
            val x = index * stepX
            val normalized = (value - minVal) / range
            val y = size.height - (normalized * size.height * 0.78f + size.height * 0.11f)
            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun HapticWaveformVisualizer(
    amplitude: Float,
    color: Color = CghTokens.CoralStart,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val path = Path()
        val amp = (size.height * 0.42f * amplitude.coerceIn(0.08f, 1f))
        val steps = 48
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val envelope = sin(t * Math.PI).toFloat()
            val y = midY + sin(t * 14f + phase) * amp * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = if (amplitude > 0.1f) 0.95f else 0.40f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
