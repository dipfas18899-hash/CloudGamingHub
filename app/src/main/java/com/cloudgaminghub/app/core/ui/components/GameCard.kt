package com.cloudgaminghub.app.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun GameSquareCard(
    game: Game,
    isFocused: Boolean,
    showDetailsOverlay: Boolean = false,
    onClick: () -> Unit,
    onFocusRequested: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "card_scale",
    )
    val shape = RoundedCornerShape(CghTokens.CardRadius)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 20.dp,
                        shape = shape,
                        ambientColor = CghTokens.CoralGlow,
                        spotColor = CghTokens.CrimsonEnd.copy(alpha = 0.7f),
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                onFocusRequested()
                onClick()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    brush = if (isFocused) {
                        CghTokens.CardFocusBorderBrush
                    } else {
                        Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x0FFFFFFF)))
                    },
                    shape = shape,
                ),
        ) {
            GameArtworkImage(
                url = game.activeCoverUrl,
                title = game.title,
                accentColorHex = game.accentColorHex,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                showFallbackTitle = !showDetailsOverlay,
            )

            // Subtle bottom gradient scrim for legible metadata
            if (showDetailsOverlay || isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.35f to Color.Transparent,
                                1.0f to Color(0xE8090B10),
                            ),
                        ),
                )
            }

            // Provider badge top-left (matching screenshot)
            val badgeText = if (game.primaryProvider.isCloud && game.estimatedPingMs != null && isFocused && !showDetailsOverlay) {
                "CLOUD • ${game.estimatedPingMs}ms"
            } else {
                game.primaryProvider.badgeLabel
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xB80E1118))
                    .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = badgeText,
                    color = CghTokens.TextPrimary,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                )
            }

            if (game.isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favorite",
                    tint = CghTokens.CoralStart,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(16.dp),
                )
            }

            if (showDetailsOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = game.title.uppercase(),
                        color = CghTokens.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (game.primaryProvider.isCloud) {
                            "CLOUD • ${game.primaryProvider.badgeLabel}"
                        } else {
                            "NATIVE • ${game.playtimeLabel}"
                        },
                        color = CghTokens.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (game.primaryProvider.isCloud) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = CghTokens.HealthyGreen,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = game.estimatedPingMs?.let { "${it}ms" } ?: "--",
                                    color = CghTokens.TextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (game.playtimeMinutes > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = CghTokens.TextMuted,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = game.playtimeLabel,
                                    color = CghTokens.TextSecondary,
                                    fontSize = 9.5.sp,
                                )
                            }
                        }
                        if (isFocused) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0x52FFFFFF))
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = CghTokens.TextPrimary,
                                    modifier = Modifier.size(9.dp),
                                )
                                Text(
                                    text = "Haptic: ${game.hapticPreset.shortLabel}",
                                    color = CghTokens.TextPrimary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    if (isFocused) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .background(Color(0x3DFFFFFF))
                                .border(0.75.dp, Color(0x45FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FaceButtonGlyph("A", Color.White, filled = true, size = 13.dp, fontSize = 8.sp)
                            Text(
                                text = "  LAUNCH • ${game.playtimeLongLabel}",
                                color = CghTokens.TextPrimary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }

        // Focused Home Shelf floating bottom coral "A LAUNCH" pill
        if (isFocused && !showDetailsOverlay) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 0.dp)
                    .graphicsLayer { translationY = 12.dp.toPx() }
                    .shadow(10.dp, RoundedCornerShape(CghTokens.PillRadius), spotColor = CghTokens.CrimsonEnd)
                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                    .background(CghTokens.BrandGradient)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                FaceButtonGlyph("A", Color.White, filled = true, size = 14.dp, fontSize = 8.5.sp)
                Text(
                    text = "LAUNCH",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}
