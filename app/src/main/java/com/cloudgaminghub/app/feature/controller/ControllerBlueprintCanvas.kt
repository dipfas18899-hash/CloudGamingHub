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
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun ControllerBlueprintCanvas(
    state: ActiveControllerState,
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

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x2826B7E8), Color.Transparent),
                center = Offset(cx, cy),
                radius = 220f * scale,
            ),
            radius = 220f * scale,
            center = Offset(cx, cy),
        )

        val shell = Path().apply {
            moveTo(cx - 110f * scale, cy - 82f * scale)
            cubicTo(cx - 60f * scale, cy - 95f * scale, cx + 60f * scale, cy - 95f * scale, cx + 110f * scale, cy - 82f * scale)
            cubicTo(cx + 150f * scale, cy - 68f * scale, cx + 188f * scale, cy + 40f * scale, cx + 178f * scale, cy + 98f * scale)
            cubicTo(cx + 168f * scale, cy + 128f * scale, cx + 128f * scale, cy + 126f * scale, cx + 106f * scale, cy + 84f * scale)
            cubicTo(cx + 82f * scale, cy + 42f * scale, cx + 42f * scale, cy + 36f * scale, cx, cy + 36f * scale)
            cubicTo(cx - 42f * scale, cy + 36f * scale, cx - 82f * scale, cy + 42f * scale, cx - 106f * scale, cy + 84f * scale)
            cubicTo(cx - 128f * scale, cy + 126f * scale, cx - 168f * scale, cy + 128f * scale, cx - 178f * scale, cy + 98f * scale)
            cubicTo(cx - 188f * scale, cy + 40f * scale, cx - 150f * scale, cy - 68f * scale, cx - 110f * scale, cy - 82f * scale)
            close()
        }

        drawPath(shell, Brush.verticalGradient(listOf(Color(0x3B9BC8E8), Color(0x142A3B52))))
        drawPath(shell, Color(0x99CBE8FF), style = Stroke(width = 2.2f * scale))

        // LB / RB bumper highlights
        val lbPressed = KeyEvent.KEYCODE_BUTTON_L1 in state.pressedButtons
        val rbPressed = KeyEvent.KEYCODE_BUTTON_R1 in state.pressedButtons
        drawRoundRect(
            color = if (lbPressed) CghTokens.CyanStart else Color(0x45CBE8FF),
            topLeft = Offset(cx - 140f * scale, cy - 86f * scale),
            size = Size(58f * scale, 10f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale),
        )
        drawRoundRect(
            color = if (rbPressed) CghTokens.CyanStart else Color(0x45CBE8FF),
            topLeft = Offset(cx + 82f * scale, cy - 86f * scale),
            size = Size(58f * scale, 10f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale),
        )

        // Analog LT / RT impulse wave arcs
        val ltGlow = maxOf(state.leftTrigger, if (state.triggerImpulseActive) 0.72f else 0.16f)
        val rtGlow = maxOf(state.rightTrigger, if (state.triggerImpulseActive) 0.72f else 0.16f)
        drawTriggerWaveArcs(Offset(cx - 112f * scale, cy - 88f * scale), 205f, 55f, ltGlow, scale)
        drawTriggerWaveArcs(Offset(cx + 112f * scale, cy - 88f * scale), 280f, 55f, rtGlow, scale)

        // Guide button
        val guidePressed = KeyEvent.KEYCODE_BUTTON_MODE in state.pressedButtons
        drawCircle(if (guidePressed) CghTokens.CoralStart else Color(0xCCFFFFFF), 13f * scale, Offset(cx, cy - 58f * scale))
        drawCircle(Color(0xFF0E141F), 10f * scale, Offset(cx, cy - 58f * scale), style = Stroke(width = 1.6f * scale))
        drawLine(Color(0xFF0E141F), Offset(cx - 6f * scale, cy - 64f * scale), Offset(cx + 6f * scale, cy - 52f * scale), 2f * scale)
        drawLine(Color(0xFF0E141F), Offset(cx + 6f * scale, cy - 64f * scale), Offset(cx - 6f * scale, cy - 52f * scale), 2f * scale)

        // View & Menu buttons
        drawCircle(if (KeyEvent.KEYCODE_BUTTON_SELECT in state.pressedButtons) CghTokens.CyanStart else Color(0x44FFFFFF), 7f * scale, Offset(cx - 32f * scale, cy - 30f * scale))
        drawCircle(if (KeyEvent.KEYCODE_BUTTON_START in state.pressedButtons) CghTokens.CyanStart else Color(0x44FFFFFF), 7f * scale, Offset(cx + 32f * scale, cy - 30f * scale))

        // Left Stick with crosshair & deadzone ring
        val lBase = Offset(cx - 98f * scale, cy - 22f * scale)
        val lPos = lBase + Offset(state.leftStickX * 15f * scale, state.leftStickY * 15f * scale)
        drawCircle(CghTokens.CyanStart.copy(alpha = 0.24f), 29f * scale, lBase)
        drawCircle(Color(0x66FFFFFF), (leftDeadzonePct / 100f * 26f * scale).coerceAtLeast(3f), lBase, style = Stroke(1f * scale))
        drawLine(CghTokens.CyanStart.copy(alpha = 0.7f), lBase, lPos, 2f * scale)
        drawCircle(CghTokens.CyanStart, 21f * scale, lPos, style = Stroke(2.4f * scale))
        drawCircle(Color(0xCC1E3A4C), 17f * scale, lPos)

        // Right Stick with crosshair & deadzone ring
        val rBase = Offset(cx + 56f * scale, cy + 20f * scale)
        val rPos = rBase + Offset(state.rightStickX * 15f * scale, state.rightStickY * 15f * scale)
        drawCircle(CghTokens.CoralStart.copy(alpha = 0.26f), 29f * scale, rBase)
        drawCircle(Color(0x66FFFFFF), (rightDeadzonePct / 100f * 26f * scale).coerceAtLeast(3f), rBase, style = Stroke(1f * scale))
        drawLine(CghTokens.CoralSoft.copy(alpha = 0.7f), rBase, rPos, 2f * scale)
        drawCircle(CghTokens.CoralSoft, 21f * scale, rPos, style = Stroke(2.4f * scale))
        drawCircle(Color(0xCC4B242A), 17f * scale, rPos)

        // D-Pad
        val dpadCenter = Offset(cx - 56f * scale, cy + 24f * scale)
        val dpadActive = state.dpadX != 0 || state.dpadY != 0
        val dpadCol = if (dpadActive) CghTokens.CyanStart else Color(0xAA4BB4D8)
        drawRoundRect(dpadCol.copy(alpha = 0.75f), Offset(dpadCenter.x - 24f * scale, dpadCenter.y - 8f * scale), Size(48f * scale, 16f * scale), CornerRadius(4f * scale, 4f * scale))
        drawRoundRect(dpadCol.copy(alpha = 0.75f), Offset(dpadCenter.x - 8f * scale, dpadCenter.y - 24f * scale), Size(16f * scale, 48f * scale), CornerRadius(4f * scale, 4f * scale))

        // ABXY Face buttons
        val faceCenter = Offset(cx + 102f * scale, cy - 26f * scale)
        drawFaceButton(faceCenter + Offset(0f, -21f * scale), "Y", CghTokens.ButtonY, KeyEvent.KEYCODE_BUTTON_Y in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(-22f * scale, 0f), "X", CghTokens.ButtonX, KeyEvent.KEYCODE_BUTTON_X in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(22f * scale, 0f), "B", CghTokens.ButtonB, KeyEvent.KEYCODE_BUTTON_B in state.pressedButtons, scale)
        drawFaceButton(faceCenter + Offset(0f, 21f * scale), "A", CghTokens.ButtonA, KeyEvent.KEYCODE_BUTTON_A in state.pressedButtons, scale)

        // Dual Motor Canisters
        drawMotorCanister(Offset(cx - 134f * scale, cy + 56f * scale), state.leftMotorLevel, true, scale)
        drawMotorCanister(Offset(cx + 134f * scale, cy + 56f * scale), state.rightMotorLevel, false, scale)

        val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(230, 226, 234, 248)
            textSize = 11.5f * scale
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val subPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(165, 174, 188, 212)
            textSize = 9.5f * scale
        }

        drawContext.canvas.nativeCanvas.apply {
            drawText("LT: ${(state.leftTrigger * 100).toInt()}%", cx - 210f * scale, cy - 118f * scale, textPaint)
            drawText("RT: ${(state.rightTrigger * 100).toInt()}%", cx + 135f * scale, cy - 118f * scale, textPaint)
            drawText("$leftDeadzonePct%", cx - 222f * scale, cy - 18f * scale, textPaint)
            drawText("LS Deadzone", cx - 222f * scale, cy - 5f * scale, subPaint)
            drawText("$rightDeadzonePct%", cx + 178f * scale, cy - 18f * scale, textPaint)
            drawText("RS Deadzone", cx + 178f * scale, cy - 5f * scale, subPaint)
            drawText("Left Heavy: ${if (state.leftMotorLevel > 0.05f) "Active" else "Standby"}", cx - 168f * scale, cy + 148f * scale, textPaint)
            drawText("Right Fine: ${if (state.rightMotorLevel > 0.05f) "Active" else "Standby"}", cx + 60f * scale, cy + 148f * scale, textPaint)
        }
    }
}

private fun DrawScope.drawFaceButton(center: Offset, letter: String, color: Color, pressed: Boolean, scale: Float) {
    drawCircle(if (pressed) color else color.copy(alpha = 0.25f), 12f * scale, center)
    drawCircle(color.copy(alpha = 0.90f), 12f * scale, center, style = Stroke(width = 1.6f * scale))
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        this.color = if (pressed) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        textSize = 11f * scale
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(letter, center.x, center.y + 4f * scale, paint)
}

private fun DrawScope.drawTriggerWaveArcs(center: Offset, startAngle: Float, sweepAngle: Float, intensity: Float, scale: Float) {
    for (i in 0 until 3) {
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

private fun DrawScope.drawMotorCanister(center: Offset, level: Float, isLeft: Boolean, scale: Float) {
    val accent = if (isLeft) Color(0xFF8FB8D8) else CghTokens.CyanStart
    drawRoundRect(accent.copy(alpha = 0.28f + level * 0.55f), Offset(center.x - 18f * scale, center.y - 12f * scale), Size(36f * scale, 24f * scale), CornerRadius(6f * scale, 6f * scale))
    drawRoundRect(accent.copy(alpha = 0.85f), Offset(center.x - 18f * scale, center.y - 12f * scale), Size(36f * scale, 24f * scale), CornerRadius(6f * scale, 6f * scale), style = Stroke(width = 1.6f * scale))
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
