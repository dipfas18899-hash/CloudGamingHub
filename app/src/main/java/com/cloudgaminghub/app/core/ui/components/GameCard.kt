package com.cloudgaminghub.app.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Cloud-Only Game Card matching the attached v1.1.0 Library reference:
 * - Full-bleed clean cover art (TopCenter aligned so titles are never awkwardly clipped)
 * - FREE • XBOX CLOUD • GEFORCE NOW / CLOUD • ... metadata
 * - Live ping, playtime, Haptic preset pill
 * - Glowing coral border + coral "A LAUNCH • FREE TO PLAY" pill on focus
 */
@Composable
fun GameSquareCard(
    game: Game,
    isFocusedExternal: Boolean = false,
    showDetailsOverlay: Boolean = false,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var hasComposeFocus by remember { mutableStateOf(false) }
    val isFocused = hasComposeFocus || isFocusedExternal
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.055f else 1.0f,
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
            .onFocusChanged { fs ->
                val gained = fs.isFocused && !hasComposeFocus
                hasComposeFocus = fs.isFocused
                if (gained) {
                    GamepadInputBus.onMicroHaptic?.invoke()
                    onFocused()
                }
            }
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.repeatCount == 0 && (
                        ev.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A ||
                            ev.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                            ev.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER
                        )
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 20.dp,
                        shape = shape,
                        ambientColor = CghTokens.CoralGlow,
                        spotColor = CghTokens.CrimsonEnd.copy(alpha = 0.72f),
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                onFocused()
                onClick()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .clip(shape)
                .border(
                    width = if (isFocused) 2.5.dp else 1.dp,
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
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                showFallbackTitle = !showDetailsOverlay,
            )

            // Bottom gradient scrim for razor-sharp titles
            if (showDetailsOverlay || isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.30f to Color.Transparent,
                                0.72f to Color(0xBA090B10),
                                1.0f to Color(0xF2080A0F),
                            ),
                        ),
                )
            }

            // Top-left provider / FREE badge on Home cards
            if (!showDetailsOverlay) {
                val badgeText = when {
                    game.isFreeToPlay -> "FREE • ${game.primaryProvider.badgeLabel}"
                    game.estimatedPingMs != null && isFocused -> "${game.primaryProvider.badgeLabel} • ${game.estimatedPingMs}ms"
                    else -> game.primaryProvider.badgeLabel
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (game.isFreeToPlay) Color(0xCC113624) else Color(0xB80E1118))
                        .border(
                            0.75.dp,
                            if (game.isFreeToPlay) CghTokens.HealthyGreen.copy(alpha = 0.7f) else Color(0x33FFFFFF),
                            RoundedCornerShape(7.dp),
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badgeText,
                        color = if (game.isFreeToPlay) CghTokens.HealthyGreen else CghTokens.TextPrimary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                    )
                }
            }

            if (game.isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favorite",
                    tint = CghTokens.CoralStart,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(15.dp),
                )
            }

            if (showDetailsOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    Text(
                        text = game.title.uppercase(),
                        color = CghTokens.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = game.subtitleBadges,
                        color = if (game.isFreeToPlay) CghTokens.HealthyGreen.copy(alpha = 0.92f) else CghTokens.TextSecondary,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = CghTokens.HealthyGreen, modifier = Modifier.size(10.dp))
                            Text(
                                text = game.estimatedPingMs?.let { "${it}ms" } ?: "--",
                                color = CghTokens.TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (game.playtimeMinutes > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CghTokens.TextMuted, modifier = Modifier.size(10.dp))
                                Text(text = game.playtimeLabel, color = CghTokens.TextSecondary, fontSize = 9.sp)
                            }
                        }
                        if (isFocused) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0x45FFFFFF))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = CghTokens.TextPrimary, modifier = Modifier.size(8.5.dp))
                                Text(
                                    text = "Haptic: ${game.hapticPreset.shortLabel}",
                                    color = CghTokens.TextPrimary,
                                    fontSize = 7.5.sp,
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
                                .background(CghTokens.BrandGradient)
                                .padding(vertical = 4.5.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FaceButtonGlyph("A", Color.White, filled = true, size = 13.dp, fontSize = 8.sp)
                            Text(
                                text = "  ${game.launchCtaLabel}",
                                color = Color.White,
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp,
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
                    text = if (game.isFreeToPlay) "FREE • PLAY" else "LAUNCH",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp,
                )
            }
        }
    }
}
