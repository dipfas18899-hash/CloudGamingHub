package com.cloudgaminghub.app.feature.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cloudgaminghub.app.core.data.artwork.ArtworkLogoFilter
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.GameArtworkImage
import com.cloudgaminghub.app.core.ui.components.GameSquareCard
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

/**
 * Cloud-Only HomeScreen v1.1.0:
 * - Instant Crossfade hero artwork & cancellable Palette glow tied directly to card onFocusChanged
 * - Dedicated Free Games, Xbox Cloud, GeForce NOW, JioGames, OnePlay shelves
 * - Browse Live Store quick buttons for zero-missing-game guarantee
 * - Guaranteed initial focus on Play Now / first card so D-Pad works immediately!
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    primaryFocusRequester: FocusRequester,
    onCategorySelected: (LibraryCategory) -> Unit,
    onGameFocused: (Game) -> Unit,
    onLaunchGame: (Game) -> Unit,
    onOpenGameOptions: (Game) -> Unit,
    onBrowseStore: (CloudProvider) -> Unit,
    onAmbientColorChanged: (Long) -> Unit,
    onTelemetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focused = state.focusedGame
    val ambientGlow by animateColorAsState(
        targetValue = Color(state.ambientColorHex).copy(alpha = 0.30f),
        animationSpec = tween(durationMillis = 320),
        label = "ambient_glow",
    )

    val playButtonRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primaryFocusRequester.requestFocus() }
            .onFailure { runCatching { playButtonRequester.requestFocus() } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CghTokens.ObsidianDeep),
    ) {
        // Instant Crossfade Hero Backdrop (cancels stale extraction on rapid D-Pad hold)
        if (focused != null) {
            Crossfade(
                targetState = focused.heroUrl.ifBlank { focused.activeCoverUrl },
                animationSpec = tween(250),
                label = "hero_backdrop",
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
                    .align(Alignment.TopCenter),
            ) { heroUrl ->
                GameArtworkImage(
                    url = heroUrl,
                    title = focused.title,
                    accentColorHex = focused.accentColorHex,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    showFallbackTitle = false,
                    onDominantColorExtracted = { color ->
                        onAmbientColorChanged(color.toArgb().toLong() and 0xFFFFFFFFL)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Dynamic radial ambient glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(ambientGlow, Color.Transparent), radius = 1250f)),
        )

        // Cinematic dark left/bottom scrims
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF507080C),
                        0.32f to Color(0xD808090E),
                        0.60f to Color(0x45090B10),
                        1.0f to Color(0x16090B10),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x55080A0F),
                        0.36f to Color(0x10080A0F),
                        0.58f to Color(0xCC0A0B0F),
                        0.74f to CghTokens.ObsidianDeep,
                        1.0f to CghTokens.ObsidianDeep,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 16.dp, bottom = 78.dp),
        ) {
            HubTopBar(
                activeCategory = state.activeCategory,
                onCategorySelected = onCategorySelected,
                controllerState = state.controllerState,
                network = state.network,
                onTelemetryClick = onTelemetryClick,
            )

            // Hero info section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (focused != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(0.56f),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        val validLogo = focused.logoUrl.takeIf { ArtworkLogoFilter.isValidGameArtwork(it) }
                        Crossfade(targetState = focused.id, animationSpec = tween(220), label = "hero_title") {
                            if (validLogo != null) {
                                AsyncImage(
                                    model = validLogo,
                                    contentDescription = focused.title,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.CenterStart,
                                    modifier = Modifier.height(68.dp).fillMaxWidth(0.80f),
                                )
                            } else {
                                Text(
                                    text = focused.title.uppercase(),
                                    color = CghTokens.TextPrimary,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 35.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Text(
                            text = "${focused.studio.uppercase()} • ${focused.genre.uppercase()}",
                            color = CghTokens.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        )

                        val pingPart = focused.estimatedPingMs?.let { " • ${it}ms LATENCY" }
                            ?: state.network.bestPingMs?.let { " • ${it}ms LATENCY" }
                            ?: ""
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .background(if (focused.isFreeToPlay) Color(0xAA103121) else Color(0x8811141E))
                                .border(
                                    0.75.dp,
                                    if (focused.isFreeToPlay) CghTokens.HealthyGreen.copy(alpha = 0.65f) else Color(0x33FFFFFF),
                                    RoundedCornerShape(CghTokens.PillRadius),
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cloud,
                                contentDescription = null,
                                tint = if (focused.isFreeToPlay) CghTokens.HealthyGreen else CghTokens.TextPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${focused.subtitleBadges} • ${focused.resolutionLabel}$pingPart",
                                color = CghTokens.TextPrimary,
                                fontSize = 9.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp,
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .focusRequester(playButtonRequester)
                                    .shadow(16.dp, RoundedCornerShape(CghTokens.PillRadius), spotColor = CghTokens.CrimsonEnd)
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .gamepadFocusable(
                                        shape = RoundedCornerShape(CghTokens.PillRadius),
                                        focusedScale = 1.05f,
                                        onActivate = { onLaunchGame(focused) },
                                    )
                                    .background(CghTokens.BrandGradient)
                                    .clickable { onLaunchGame(focused) }
                                    .padding(horizontal = 22.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FaceButtonGlyph("A", Color.White, filled = true, size = 18.dp, fontSize = 10.sp)
                                Text(
                                    text = if (focused.isFreeToPlay) "PLAY FREE NOW" else "PLAY NOW",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .gamepadFocusable(
                                        shape = RoundedCornerShape(CghTokens.PillRadius),
                                        focusedScale = 1.04f,
                                        onActivate = { onOpenGameOptions(focused) },
                                    )
                                    .background(Color(0x661C202C))
                                    .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                                    .clickable { onOpenGameOptions(focused) }
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FaceButtonGlyph("X", Color.White, filled = true, size = 18.dp, fontSize = 10.sp)
                                Text(
                                    text = "GAME DETAILS",
                                    color = CghTokens.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Vertically scrollable shelves (Continue Playing, Free Games, Provider Shelves, Browse Live Store)
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(state.shelves, key = { _, s -> s.id }) { shelfIdx, shelf ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = shelf.title,
                            color = CghTokens.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 18.dp, top = 4.dp, end = 24.dp),
                        ) {
                            itemsIndexed(shelf.games, key = { _, g -> "${shelf.id}_${g.id}" }) { cardIdx, game ->
                                GameSquareCard(
                                    game = game,
                                    showDetailsOverlay = false,
                                    onFocused = { onGameFocused(game) },
                                    onClick = { onLaunchGame(game) },
                                    modifier = Modifier
                                        .width(154.dp)
                                        .then(
                                            if (shelfIdx == 0 && cardIdx == 0) {
                                                Modifier.focusRequester(primaryFocusRequester)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            }
                        }
                    }
                }

                // Zero-Missing-Game Guarantee: Browse Live Store quick launch buttons
                item(key = "browse_live_stores") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "BROWSE LIVE CLOUD STORES (${state.totalCloudCount} SYNCED • ${state.freeCount} FREE)",
                            color = CghTokens.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CloudProvider.entries.forEach { provider ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                                        .gamepadFocusable(
                                            shape = RoundedCornerShape(CghTokens.PillRadius),
                                            focusedScale = 1.03f,
                                            borderWidth = 2.dp,
                                            onActivate = { onBrowseStore(provider) },
                                        )
                                        .background(Color(0x661A202D))
                                        .border(1.dp, Color(0x36FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                                        .clickable { onBrowseStore(provider) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Open ${provider.displayName} Store",
                                        color = CghTokens.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
