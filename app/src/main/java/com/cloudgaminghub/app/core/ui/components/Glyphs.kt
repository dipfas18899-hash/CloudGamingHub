package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.R
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun BrandAppIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(12.dp, RoundedCornerShape(size * 0.28f), ambientColor = CghTokens.CoralGlow, spotColor = CghTokens.CoralGlow)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(CghTokens.BrandGradient),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_stat_cloud_gaming),
            contentDescription = "Cloud Gaming Hub",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 0.72f),
        )
    }
}

@Composable
fun FaceButtonGlyph(
    label: String,
    accentColor: Color,
    filled: Boolean = true,
    size: Dp = 18.dp,
    fontSize: TextUnit = 10.sp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) accentColor else Color(0x33FFFFFF))
            .then(
                if (!filled) Modifier.border(1.dp, accentColor.copy(alpha = 0.85f), CircleShape) else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (filled && (accentColor == Color.White || accentColor == CghTokens.ButtonY || accentColor == CghTokens.ButtonA)) {
                Color(0xFF0A0B0F)
            } else if (filled) {
                Color.White
            } else {
                accentColor
            },
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            lineHeight = fontSize,
        )
    }
}

@Composable
fun BumperGlyph(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x38FFFFFF))
            .border(0.75.dp, Color(0x4DFFFFFF), RoundedCornerShape(5.dp))
            .size(width = if (label.length > 2) 28.dp else 22.dp, height = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = CghTokens.TextPrimary,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
        )
    }
}

data class HintItem(
    val keyLabel: String,
    val description: String,
    val kind: HintKind = HintKind.FACE,
    val color: Color = CghTokens.TextPrimary,
)

enum class HintKind { FACE, BUMPER, GUIDE, DPAD }

@Composable
fun ControllerHintLegendBar(
    items: List<HintItem>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { idx, item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (item.kind) {
                    HintKind.BUMPER -> {
                        if (item.keyLabel.contains("/")) {
                            val parts = item.keyLabel.split("/")
                            BumperGlyph(parts[0].trim())
                            Text("/", color = CghTokens.TextMuted, fontSize = 10.sp)
                            BumperGlyph(parts[1].trim())
                        } else {
                            BumperGlyph(item.keyLabel)
                        }
                    }
                    HintKind.FACE -> FaceButtonGlyph(
                        label = item.keyLabel,
                        accentColor = item.color,
                        filled = false,
                        size = 15.dp,
                        fontSize = 8.5.sp,
                    )
                    HintKind.GUIDE -> Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = CghTokens.TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    HintKind.DPAD -> Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .border(1.dp, CghTokens.TextSecondary.copy(alpha = 0.7f), RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", color = CghTokens.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = item.description,
                    color = CghTokens.TextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (idx != items.lastIndex) {
                Text("•", color = CghTokens.TextMuted, fontSize = 10.sp)
            }
        }
    }
}
