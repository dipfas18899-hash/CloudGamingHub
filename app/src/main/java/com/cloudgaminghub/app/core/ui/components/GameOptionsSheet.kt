package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameOptionsModal(
    game: Game,
    onDismiss: () -> Unit,
    onLaunch: (Game) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onSelectProvider: (String, CloudProvider) -> Unit,
    onSelectHapticPreset: (String, HapticPreset) -> Unit,
    onSelectArtworkIndex: (String, Int) -> Unit,
) {
    val playRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(50)
        runCatching { playRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9905060A))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(CghTokens.PanelRadius),
                    fillColor = Color(0xEC161923),
                    tintAccent = Color(game.accentColorHex),
                )
                .clickable(enabled = false) {}
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
                ) {
                    GameArtworkImage(
                        url = game.activeCoverUrl,
                        title = game.title,
                        accentColorHex = game.accentColorHex,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(game.title.uppercase(), color = CghTokens.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text(
                        "${game.studio.uppercase()} • ${game.genre.uppercase()}",
                        color = CghTokens.TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        game.subtitleBadges,
                        color = if (game.isFreeToPlay) CghTokens.HealthyGreen else CghTokens.CyanStart,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            onActivate = { onToggleFavorite(game.id, !game.isFavorite) },
                        )
                        .background(if (game.isFavorite) CghTokens.CoralStart.copy(alpha = 0.25f) else Color(0x28FFFFFF))
                        .border(1.dp, if (game.isFavorite) CghTokens.CoralStart else Color(0x30FFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                        .clickable { onToggleFavorite(game.id, !game.isFavorite) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (game.isFavorite) CghTokens.CoralStart else CghTokens.TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(if (game.isFavorite) "FAVORITED" else "FAVORITE", color = CghTokens.TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (game.description.isNotBlank()) {
                Text(text = game.description, color = CghTokens.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
            }

            if (game.availableProviders.size > 1) {
                OptionSection("CHOOSE CLOUD PLATFORM") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        game.availableProviders.forEach { provider ->
                            val freeTag = if (game.isFreeOn(provider)) " • FREE" else ""
                            SelectableChip(
                                label = "${provider.displayName}$freeTag",
                                selected = provider == game.primaryProvider,
                                accent = if (game.isFreeOn(provider)) CghTokens.HealthyGreen else CghTokens.CoralStart,
                                onClick = { onSelectProvider(game.id, provider) },
                            )
                        }
                    }
                }
            }

            OptionSection("PER-GAME HAPTIC PRESET") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HapticPreset.entries.forEach { preset ->
                        SelectableChip(
                            label = preset.displayName,
                            selected = preset == game.hapticPreset,
                            accent = CghTokens.CyanStart,
                            onClick = { onSelectHapticPreset(game.id, preset) },
                        )
                    }
                }
            }

            if (game.altCoverUrls.size > 1) {
                OptionSection("ALTERNATE ARTWORK") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        game.altCoverUrls.take(5).forEachIndexed { idx, url ->
                            val selected = idx == game.selectedArtworkIndex
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .gamepadFocusable(
                                        shape = RoundedCornerShape(10.dp),
                                        onActivate = { onSelectArtworkIndex(game.id, idx) },
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) CghTokens.CoralStart else Color(0x28FFFFFF),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onSelectArtworkIndex(game.id, idx) },
                            ) {
                                GameArtworkImage(
                                    url = url,
                                    title = game.title,
                                    accentColorHex = game.accentColorHex,
                                    contentScale = ContentScale.Crop,
                                    showFallbackTitle = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            onActivate = onDismiss,
                        )
                        .background(Color(0x28FFFFFF))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FaceButtonGlyph("B", CghTokens.ButtonB, filled = false, size = 16.dp, fontSize = 9.sp)
                    Text("CLOSE", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier
                        .focusRequester(playRequester)
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            onActivate = {
                                onDismiss()
                                onLaunch(game)
                            },
                        )
                        .background(CghTokens.BrandGradient)
                        .clickable {
                            onDismiss()
                            onLaunch(game)
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FaceButtonGlyph("A", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                    Text(if (game.isFreeToPlay) "PLAY FREE" else "PLAY NOW", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun OptionSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(text = title, color = CghTokens.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        content()
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(CghTokens.PillRadius)
    Text(
        text = label,
        color = if (selected) Color.White else CghTokens.TextSecondary,
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(shape)
            .gamepadFocusable(shape = shape, onActivate = onClick)
            .background(if (selected) accent.copy(alpha = 0.28f) else Color(0x1FFFFFFF))
            .border(1.dp, if (selected) accent else Color(0x28FFFFFF), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
