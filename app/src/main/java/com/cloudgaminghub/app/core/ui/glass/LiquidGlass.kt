package com.cloudgaminghub.app.core.ui.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cloudgaminghub.app.core.ui.theme.CghTokens

private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;
uniform float refractionStrength;

float roundedBoxSdf(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 center = size * 0.5;
    float2 p = fragCoord - center;
    float d = roundedBoxSdf(p, center - 1.0, cornerRadius);
    float edgeMask = smoothstep(-28.0, 0.0, d);
    float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0);
    float2 refracted = fragCoord + dir * (edgeMask * refractionStrength);
    half4 base = content.eval(clamp(refracted, float2(0.0), max(size - 1.0, float2(1.0))));
    // Subtle top specular highlight matching Apple-inspired Liquid Glass
    float topSheen = pow(clamp(1.0 - (fragCoord.y / max(size.y, 1.0)), 0.0, 1.0), 3.0) * 0.11;
    float rimHighlight = smoothstep(-2.5, 0.0, d) * 0.16;
    half3 tinted = base.rgb + half3(topSheen + rimHighlight);
    return half4(clamp(tinted, half3(0.0), half3(1.0)), base.a);
}
"""

/**
 * Custom Liquid Glass surface modifier:
 * - On Android 13+ (API 33+): Optionally chains a subtle AGSL RuntimeShader edge refraction
 *   RenderEffect when [applyShaderRefraction] is enabled (safe for foreground overlays/chrome).
 * - On Android 12 (API 31–32): Graceful frosted alpha + gradient specular highlight border fallback.
 *
 * Note: Android RenderEffect modifies the *layer's own* drawing rather than sampling pixels
 * behind a sibling composable, so text-heavy panels keep refraction subtle (or off) while using
 * layered translucent fills, top specular sheen, and 1dp crisp edge highlights for legibility.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    fillColor: Color = CghTokens.GlassFillDark,
    tintAccent: Color? = null,
    borderWidth: Dp = 1.dp,
    borderBrush: Brush = CghTokens.GlassBorderBrush,
    topHighlightAlpha: Float = 0.14f,
    applyShaderRefraction: Boolean = false,
): Modifier {
    val shaderModifier = if (applyShaderRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberLiquidGlassShaderModifier()
    } else {
        Modifier
    }

    val backgroundBrush = if (tintAccent != null) {
        Brush.verticalGradient(
            colors = listOf(
                tintAccent.copy(alpha = 0.22f).compositeOverSafe(fillColor),
                fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.94f)),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topHighlightAlpha * 0.55f).compositeOverSafe(fillColor),
                fillColor.copy(alpha = (fillColor.alpha + 0.06f).coerceAtMost(0.92f)),
            ),
        )
    }

    return this
        .then(shaderModifier)
        .clip(shape)
        .background(brush = backgroundBrush, shape = shape)
        .drawWithContent {
            drawContent()
            // Specular top sheen line
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = topHighlightAlpha * 2.2f),
                        Color.Transparent,
                    ),
                ),
                start = Offset(size.width * 0.08f, 1f),
                end = Offset(size.width * 0.92f, 1f),
                strokeWidth = 1.5f,
            )
        }
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberLiquidGlassShaderModifier(): Modifier {
    val shader = remember {
        runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
    } ?: return Modifier

    return Modifier.graphicsLayer {
        if (size.width > 1f && size.height > 1f) {
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("cornerRadius", 28f)
            shader.setFloatUniform("refractionStrength", 1.2f)
            renderEffect = AndroidRenderEffect
                .createRuntimeShaderEffect(shader, "content")
                .asComposeRenderEffect()
        }
    }
}

private fun Color.compositeOverSafe(background: Color): Color {
    val fgA = this.alpha
    val bgA = background.alpha
    val outA = fgA + bgA * (1f - fgA)
    if (outA <= 0.0001f) return Color.Transparent
    val r = (this.red * fgA + background.red * bgA * (1f - fgA)) / outA
    val g = (this.green * fgA + background.green * bgA * (1f - fgA)) / outA
    val b = (this.blue * fgA + background.blue * bgA * (1f - fgA)) / outA
    return Color(r, g, b, outA)
}
