package com.cloudgaminghub.app.feature.controller

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Interactive X-Ray Xbox/X-Input controller schematic rendered via Compose Canvas matching
 * 06-controller-haptics-studio.png. Animates live analog sticks, deadzone rings, A/B/X/Y,
 * D-Pad, LB/RB, LT/RT impulse arcs, and Left Heavy / Right Fine motor vibration waves.
 */
@Composable
fun ControllerBlueprintCanvas(
    state: ControllerLiveState,
    leftDeadzonePct: Int,
    rightDeadzonePct: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.48f
        val scale = minOf(w / 500f, h / 330f)

        // Subtle ambient cyan/coral blueprint halo behind controller
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x2826B7E8), Color.Transparent),
                center = Offset(cx, cy),
                radius = 220f * scale,
            ),
            radius = 220f * scale,
            center = Offset(cx, cy),
        )

        // Outer translucent X-ray controller silhouette
        val shell = Path().apply {
            moveTo(cx - 110f * scale, cy - 82f * scale)
            cubicTo(
                cx - 60f * scale, cy - 95f * scale,
                cx + 60f * scale, cy - 95f * scale,
                cx + 110f * scale, cy - 82f * scale,
            )
            cubicTo(
                cx + 150f * scale, cy - 68f * scale,
                cx + 188f * scale, cy + 40f * scale,
                cx + 178f * scale, cy + 98f * scale,
            )
            cubicTo(
                cx + 168f * scale, cy + 128f * scale,
                cx + 128f * scale, cy + 126f * scale,
                cx + 106f * scale, cy + 84f * scale,
            )
            cubicTo(
                cx + 82f * scale, cy + 42f * scale,
                cx + 42f * scale, cy + 36f * scale,
                cx, cy + 36f * scale,
            )
            cubicTo(
                cx - 42f * scale, cy + 36f * scale,
                cx - 82f * scale, cy + 42f * scale,
                cx - 106f * scale, cy + 84f * scale,
            )
            cubicTo(
                cx - 128f * scale, cy + 126f * scale,
                cx - 168f * scale, cy + 128f * scale,
                cx - 178f * scale, cy + 98f * scale,
            )
            cubicTo(
                cx - 188f * scale, cy + 40f * scale,
                cx - 150f * scale, cy - 68f * scale,
                cx - 110f * scale, cy - 82f * scale,
            )
            close()
        }

        drawPath(
            path = shell,
            brush = Brush.verticalGradient(
                listOf(Color(0x3B9BC8E8), Color(0x142A3B52)),
            ),
        )
        drawPath(
            path = shell,
            color = Color(0x99CBE8FF),
            style = Stroke(width = 2.2f * scale),
        )

        // LT / RT shoulder highlights + radiating impulse wave arcs
        val ltGlow = maxOf(state.leftTrigger, if (state.triggerImpulseActive) 0.72f else 0.18f)
        val rtGlow = maxOf(state.rightTrigger, if (state.triggerImpulseActive) 0.72f else 0.18f)
        drawTriggerWaveArcs(
            center = Offset(cx - 112f * scale, cy - 88f * scale),
            startAngle = 205f,
            sweepAngle = 55f,
            intensity = ltGlow,
            scale = scale,
        )
        drawTriggerWaveArcs(
            center = Offset(cx + 112f * scale, cy - 88f * scale),
            startAngle = 280f,
            sweepAngle = 55f,
            intensity = rtGlow,
            scale = scale,
        )

        // Xbox / Guide Home button
        val guidePressed = KeyEvent.KEYCODE_BUTTON_MODE in state.pressedButtons
        drawCircle(
            color = if (guidePressed) CghTokens.CoralStart else Color(0xCCFFFFFF),
            radius = 13f * scale,
            center = Offset(cx, cy - 58f * scale),
        )
        drawCircle(
            color = Color(0xFF0E141F),
            radius = 10f * scale,
            center = Offset(cx, cy - 58f * scale),
            style = Stroke(width = 1.6f * scale),
        )
        // Cross X inside Guide button
        drawLine(
            color = Color(0xFF0E141F),
            start = Offset(cx - 6f * scale, cy - 64f * scale),
            end = Offset(cx + 6f * scale, cy - 52f * scale),
            strokeWidth = 2f * scale,
        )
        drawLine(
            color = Color(0xFF0E141F),
            start = Offset(cx + 6f * scale, cy - 64f * scale),
            end = Offset(cx - 6f * scale, cy - 52f * scale),
            strokeWidth = 2f * scale,
        )

        // View & Menu mini buttons
        val selPressed = KeyEvent.KEYCODE_BUTTON_SELECT in state.pressedButtons
        val startPressed = KeyEvent.KEYCODE_BUTTON_START in state.pressedButtons
        drawCircle(
            color = if (selPressed) CghTokens.CyanStart else Color(0x44FFFFFF),
            radius = 7f * scale,
            center = Offset(cx - 32f * scale, cy - 30f * scale),
        )
        drawCircle(
            color = if (startPressed) CghTokens.CyanStart else Color(0x44FFFFFF),
            radius = 7f * scale,
            center = Offset(cx + 32f * scale, cy - 30f * scale),
        )

        // Left Analog Stick (cyan halo) + deadzone ring
        val lStickBase = Offset(cx - 98f * scale, cy - 22f * scale)
        val lStickPos = lStickBase + Offset(state.leftStickX * 14f * scale, state.leftStickY * 14f * scale)
        drawCircle(
            color = CghTokens.CyanStart.copy(alpha = 0.28f),
            radius = 29f * scale,
            center = lStickBase,
        )
        drawCircle(
            color = CghTokens.CyanStart.copy(alpha = 0.72f),
            radius = 22f * scale,
            center = lStickPos,
            style = Stroke(width = 2.6f * scale),
        )
        drawCircle(
            color = Color(0xCC1E3A4C),
            radius = 18f * scale,
            center = lStickPos,
        )

        // Right Analog Stick (coral halo) + deadzone ring
        val rStickBase = Offset(cx + 56f * scale, cy + 20f * scale)
        val rStickPos = rStickBase + Offset(state.rightStickX * 14f * scale, state.rightStickY * 14f * scale)
        drawCircle(
            color = CghTokens.CoralStart.copy(alpha = 0.30f),
            radius = 29f * scale,
            center = rStickBase,
        )
        drawCircle(
            color = CghTokens.CoralSoft.copy(alpha = 0.85f),
            radius = 22f * scale,
            center = rStickPos,
            style = Stroke(width = 2.6f * scale),
        )
        drawCircle(
            color = Color(0xCC4B242A),
            radius = 18f * scale,
            center = rStickPos,
        )

        // D-Pad (cyan translucent cross)
        val dpadCenter = Offset(cx - 56f * scale, cy + 24f * scale)
        val dpadGlow = state.dpadX != 0 || state.dpadY != 0
        val dpadColor = if (dpadGlow) CghTokens.CyanStart else Color(0xAA4BB4D8)
        drawRoundRect(
            color = dpadColor.copy(alpha = 0.72f),
            topLeft = Offset(dpadCenter.x - 24f * scale, dpadCenter.y - 8f * scale),
            size = Size(48f * scale, 16f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
        )
        drawRoundRect(
            color = dpadColor.copy(alpha = 0.72f),
            topLeft = Offset(dpadCenter.x - 8f * scale, dpadCenter.y - 24f * scale),
            size = Size(16f * scale, 48f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
        )

        // ABXY Face Buttons (Y amber, X cyan, B coral/red, A green)
        val faceCenter = Offset(cx + 102f * scale, cy - 26f * scale)
        drawFaceButton(faceCenter + Offset(0f, -21f * scale), "Y", CghTokens.ButtonY, KeyEvent.KEYCODE_BUTTON_Y in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(-22f * scale, 0f), "X", CghTokens.ButtonX, KeyEvent.KEYCODE_BUTTON_X in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(22f * scale, 0f), "B", CghTokens.ButtonB, KeyEvent.KEYCODE_BUTTON_B in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(0f, 21f * scale), "A", CghTokens.ButtonA, KeyEvent.KEYCODE_BUTTON_A in state.pressedButtons, scale)

        // Internal Left Heavy Motor & Right Fine Motor canisters in grips
        drawMotorCanister(
            center = Offset(cx - 134f * scale, cy + 56f * scale),
            level = state.leftMotorLevel,
            isLeft = true,
            scale = scale,
        )
        drawMotorCanister(
            center = Offset(cx + 134f * scale, cy + 56f * scale),
            level = state.rightMotorLevel,
            isLeft = false,
            scale = scale,
        )

        // Technical blueprint callout labels
        val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(225, 226, 234, 248)
            textSize = 11.5f * scale
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val subPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(165, 174, 188, 212)
            textSize = 10f * scale
        }

        drawContext.canvas.nativeCanvas.apply {
            val ltPct = (state.leftTrigger * 100).toInt()
            val rtPct = (state.rightTrigger * 100).toInt()
            drawText("LT: $ltPct% Impulse", cx - 220f * scale, cy - 118f * scale, textPaint)
            drawText("RT: $rtPct% Impulse", cx + 115f * scale, cy - 118f * scale, textPaint)
            drawText("$leftDeadzonePct%", cx - 230f * scale, cy - 18f * scale, textPaint)
            drawText("Deadzone", cx - 230f * scale, cy - 5f * scale, subPaint)
            drawText("$rightDeadzonePct%", cx + 190f * scale, cy - 18f * scale, textPaint)
            drawText("Deadzone", cx + 190f * scale, cy - 5f * scale, subPaint)
            drawText(
                "Left Heavy Motor: ${if (state.leftMotorLevel > 0.05f) "Active" else "Standby"}",
                cx - 165f * scale,
                cy + 148f * scale,
                textPaint,
            )
            drawText(
                "Right Fine Motor: ${if (state.rightMotorLevel > 0.05f) "Active" else "Standby"}",
                cx + 55f * scale,
                cy + 148f * scale,
                textPaint,
            )
        }
    }
}

private fun DrawScope.drawFaceButton(
    center: Offset,
    letter: String,
    color: Color,
    pressed: Boolean,
    scale: Float,
) {
    drawCircle(
        color = if (pressed) color else color.copy(alpha = 0.25f),
        radius = 12f * scale,
        center = center,
    )
    drawCircle(
        color = color.copy(alpha = 0.90f),
        radius = 12f * scale,
        center = center,
        style = Stroke(width = 1.6f * scale),
    )
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        this.color = if (pressed) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        textSize = 11f * scale
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(letter, center.x, center.y + 4f * scale, paint)
}

private fun DrawScope.drawTriggerWaveArcs(
    center: Offset,
    startAngle: Float,
    sweepAngle: Float,
    intensity: Float,
    scale: Float,
) {
    val waves = 3
    for (i in 0 until waves) {
        val r = (24f + i * 11f) * scale
        val alpha = (intensity * (0.95f - i * 0.25f)).coerceIn(0.08f, 0.95f)
        drawArc(
            color = CghTokens.CoralStart.copy(alpha = alpha),
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = (2.6f - i * 0.5f) * scale, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawMotorCanister(
    center: Offset,
    level: Float,
    isLeft: Boolean,
    scale: Float,
) {
    val accent = if (isLeft) Color(0xFF8FB8D8) else CghTokens.CyanStart
    drawRoundRect(
        color = accent.copy(alpha = 0.28f + level * 0.55f),
        topLeft = Offset(center.x - 18f * scale, center.y - 12f * scale),
        size = Size(36f * scale, 24f * scale),
        cornerRadius = CornerRadius(6f * scale, 6f * scale),
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.85f),
        topLeft = Offset(center.x - 18f * scale, center.y - 12f * scale),
        size = Size(36f * scale, 24f * scale),
        cornerRadius = CornerRadius(6f * scale, 6f * scale),
        style = Stroke(width = 1.6f * scale),
    )

    // External vibration wave arcs pulsing out of grips
    val dir = if (isLeft) -1f else 1f
    val arcAlpha = (0.20f + level * 0.80f).coerceIn(0.15f, 1f)
    for (i in 1..3) {
        val r = (24f + i * 10f) * scale
        drawArc(
            color = Color(0xFFCDE6FF).copy(alpha = arcAlpha * (1f - i * 0.22f)),
            startAngle = if (dir < 0) 140f else -40f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(center.x + dir * 10f * scale - r, center.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round),
        )
    }
}
