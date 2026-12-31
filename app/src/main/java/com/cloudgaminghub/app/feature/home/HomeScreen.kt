package com.cloudgaminghub.app.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.ui.components.BumperGlyph
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.GameArtworkImage
import com.cloudgaminghub.app.core.ui.components.GameSquareCard
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Pixel-faithful recreation of the Home Screen reference (01-home-screen.png):
 * - Top 55% full-bleed ambient hero with dark left/bottom scrim + floating logo + CTA pills
 * - Bottom 35% horizontal shelf with 1.06x spring focused square cards and coral A LAUNCH pill
 * - Top-left coral icon + CLOUD GAMING HUB + category tabs; top-right telemetry pill
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onCategorySelected: (LibraryCategory) -> Unit,
    onFocusCard: (shelfIndex: Int, cardIndex: Int) -> Unit,
    onLaunchGame: (Game) -> Unit,
    onOpenGameOptions: (Game) -> Unit,
    onAmbientColorChanged: (Long) -> Unit,
    onTelemetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focused = state.focusedGame
    val ambientGlow by animateColorAsState(
        targetValue = Color(state.ambientColorHex).copy(alpha = 0.28f),
        animationSpec = tween(durationMillis = 550),
        label = "ambient_glow",
    )
    val listState = rememberLazyListState()

    LaunchedEffect(state.activeShelfIndex, state.focusedCardIndex) {
        if (state.focusedCardIndex >= 0) {
            runCatching { listState.animateScrollToItem(state.focusedCardIndex) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CghTokens.ObsidianDeep),
    ) {
        // Full-bleed hero artwork backdrop covering top ~68% with feathered scrims
        if (focused != null) {
            AnimatedContent(
                targetState = focused,
                transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(260)) },
                label = "hero_art",
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
                    .align(Alignment.TopCenter),
            ) { heroGame ->
                GameArtworkImage(
                    url = heroGame.heroUrl.ifBlank { heroGame.activeCoverUrl },
                    title = heroGame.title,
                    accentColorHex = heroGame.accentColorHex,
                    contentScale = ContentScale.Crop,
                    showFallbackTitle = false,
                    onDominantColorExtracted = { color ->
                        onAmbientColorChanged(color.toArgb().toLong() and 0xFFFFFFFFL)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Dynamic radial ambient glow sampled from focused artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ambientGlow, Color.Transparent),
                        radius = 1200f,
                    ),
                ),
        )

        // Left cinematic dark scrim (keeps hero typography razor-sharp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF507080C),
                        0.32f to Color(0xD608090E),
                        0.58f to Color(0x45090B10),
                        1.0f to Color(0x18090B10),
                    ),
                ),
        )

        // Bottom gradient scrim blending hero into obsidian shelf area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x55080A0F),
                        0.38f to Color(0x10080A0F),
                        0.58f to Color(0xCC0A0B0F),
                        0.72f to CghTokens.ObsidianDeep,
                        1.0f to CghTokens.ObsidianDeep,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 18.dp, bottom = 92.dp),
        ) {
            // Top bar matching 01-home-screen.png
            HubTopBar(
                activeCategory = state.activeCategory,
                onCategorySelected = onCategorySelected,
                controllerState = state.controllerState,
                network = state.network,
                onTelemetryClick = onTelemetryClick,
            )

            // Hero metadata section (middle-left)
            Box(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (focused != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(0.52f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (focused.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = focused.logoUrl,
                                contentDescription = focused.title,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(78.dp)
                                    .fillMaxWidth(0.85f),
                            )
                        } else {
                            Text(
                                text = focused.title.uppercase(),
                                color = CghTokens.TextPrimary,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 40.sp,
                                letterSpacing = (-0.5).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "${focused.studio.uppercase()} • ${focused.genre.uppercase()}",
                            color = CghTokens.TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        )

                        // Metadata pill: CLOUD • 4K 60FPS • 24ms LATENCY
                        val pingPart = focused.estimatedPingMs?.let { " • ${it}ms LATENCY" }
                            ?: state.network.bestPingMs?.takeIf { focused.primaryProvider.isCloud }?.let { " • ${it}ms LATENCY" }
                            ?: ""
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .background(Color(0x8811141E))
                                .border(0.75.dp, Color(0x33FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (focused.primaryProvider.isCloud) Icons.Rounded.Cloud else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = CghTokens.TextPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${if (focused.primaryProvider.isCloud) "CLOUD" else "NATIVE"} • ${focused.resolutionLabel}$pingPart",
                                color = CghTokens.TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Glowing Coral-Red A PLAY NOW button
                            Row(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 18.dp,
                                        shape = RoundedCornerShape(CghTokens.PillRadius),
                                        ambientColor = CghTokens.CoralGlow,
                                        spotColor = CghTokens.CrimsonEnd,
                                    )
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(CghTokens.BrandGradient)
                                    .clickable { onLaunchGame(focused) }
                                    .padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FaceButtonGlyph("A", Color.White, filled = true, size = 18.dp, fontSize = 10.sp)
                                Text(
                                    text = "PLAY NOW",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.9.sp,
                                )
                            }

                            // Frosted X GAME DETAILS button
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(Color(0x661C202C))
                                    .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                                    .clickable { onOpenGameOptions(focused) }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FaceButtonGlyph("X", Color.White, filled = true, size = 18.dp, fontSize = 10.sp)
                                Text(
                                    text = "GAME DETAILS",
                                    color = CghTokens.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom ~36% Horizontal Shelf (CONTINUE PLAYING, L2 / R2 Jump Shelves)
            val shelf = state.activeShelf
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (shelf != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp),
                    ) {
                        Text(
                            text = shelf.title,
                            color = CghTokens.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                        )
                        BumperGlyph("L2")
                        Text("/", color = CghTokens.TextMuted, fontSize = 10.sp)
                        BumperGlyph("R2")
                        Text(
                            text = "Jump Shelves (${state.activeShelfIndex + 1}/${state.shelves.size})",
                            color = CghTokens.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    LazyRow(
                        state = listState,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 18.dp, end = 24.dp, top = 4.dp),
                    ) {
                        itemsIndexed(shelf.games, key = { _, g -> g.id }) { index, game ->
                            GameSquareCard(
                                game = game,
                                isFocused = index == state.focusedCardIndex,
                                showDetailsOverlay = false,
                                onFocusRequested = { onFocusCard(state.activeShelfIndex, index) },
                                onClick = {
                                    if (index == state.focusedCardIndex) {
                                        onLaunchGame(game)
                                    } else {
                                        onFocusCard(state.activeShelfIndex, index)
                                    }
                                },
                                modifier = Modifier.width(156.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No games in this category yet. Press RB to switch tabs or sync your catalog in Settings.",
                            color = CghTokens.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}
