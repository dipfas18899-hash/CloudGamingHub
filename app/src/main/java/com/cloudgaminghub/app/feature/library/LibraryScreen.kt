package com.cloudgaminghub.app.feature.library

import android.view.KeyEvent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.SortOption
import com.cloudgaminghub.app.core.ui.components.GameSquareCard
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.focus.GamepadDropdownButton
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

/**
 * Cloud-Only LibraryScreen matching the attached v1.1.0 reference image:
 * - Accurate live counts (NEVER hardcoded 142)
 * - Free-to-Play + Free on Xbox/GeForce NOW/JioGames/OnePlay filter pills
 * - Typo-tolerant fuzzy search bar (D-Pad Down / B hides keyboard and jumps straight to grid)
 * - Browse Live Store quick actions for zero-missing-game guarantee
 * - Keyed 5-column tablet LazyVerticalGrid tuned for 3,000+ cloud games
 */
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    primaryFocusRequester: FocusRequester,
    onCategorySelected: (LibraryCategory) -> Unit,
    onFilterSelected: (LibraryFilter) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSearchActiveChanged: (Boolean) -> Unit,
    onGameFocused: (Game) -> Unit,
    onLaunchGame: (Game) -> Unit,
    onBrowseStore: (CloudProvider) -> Unit,
    onTelemetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val searchFieldRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(state.isSearchActive) {
        if (state.isSearchActive) {
            delay(50)
            runCatching { searchFieldRequester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        delay(60)
        if (!state.isSearchActive) {
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x28FE2142), CghTokens.ObsidianDeep),
                    radius = 1400f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 16.dp),
        ) {
            HubTopBar(
                subtitle = "LIBRARY > ${state.activeCategory.label.uppercase()}",
                activeCategory = state.activeCategory,
                onCategorySelected = onCategorySelected,
                searchPlaceholder = if (state.searchQuery.isBlank()) {
                    "Search titles, providers, or genres..."
                } else {
                    state.searchQuery
                },
                onSearchClick = { onSearchActiveChanged(!state.isSearchActive) },
                controllerState = state.controllerState,
                network = state.network,
                onTelemetryClick = onTelemetryClick,
            )

            if (state.isSearchActive) {
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(14.dp), fillColor = Color(0xD9181C28))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                "Fuzzy search: try \"fornite\", \"forza 5\", \"spiderman\", \"cod\"...",
                                color = CghTokens.TextMuted,
                                fontSize = 12.5.sp,
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            singleLine = true,
                            textStyle = TextStyle(color = CghTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(CghTokens.CoralStart),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFieldRequester)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && (
                                            ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                                                ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_B ||
                                                ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ESCAPE
                                            )
                                    ) {
                                        keyboard?.hide()
                                        onSearchActiveChanged(false)
                                        runCatching { primaryFocusRequester.requestFocus() }
                                        true
                                    } else {
                                        false
                                    }
                                },
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = CghTokens.TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .gamepadFocusable(
                                shape = RoundedCornerShape(99.dp),
                                onActivate = {
                                    onSearchQueryChanged("")
                                    keyboard?.hide()
                                    onSearchActiveChanged(false)
                                    runCatching { primaryFocusRequester.requestFocus() }
                                },
                            )
                            .clickable {
                                onSearchQueryChanged("")
                                keyboard?.hide()
                                onSearchActiveChanged(false)
                                runCatching { primaryFocusRequester.requestFocus() }
                            },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Heading with REAL synced count + Browse Store + Sort Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "MY CLOUD LIBRARY (${state.games.size} GAMES)",
                        color = CghTokens.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                    )

                    val activeStoreProvider = when (state.activeCategory) {
                        LibraryCategory.XBOX_CLOUD -> CloudProvider.XBOX_CLOUD
                        LibraryCategory.GEFORCE_NOW -> CloudProvider.GEFORCE_NOW
                        LibraryCategory.JIOGAMES -> CloudProvider.JIOGAMES
                        LibraryCategory.ONEPLAY -> CloudProvider.ONEPLAY
                        else -> null
                    }
                    if (activeStoreProvider != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(
                                    shape = RoundedCornerShape(CghTokens.PillRadius),
                                    focusedScale = 1.03f,
                                    borderWidth = 2.dp,
                                    onActivate = { onBrowseStore(activeStoreProvider) },
                                )
                                .background(CghTokens.CyanStart.copy(alpha = 0.16f))
                                .border(1.dp, CghTokens.CyanStart.copy(alpha = 0.55f), RoundedCornerShape(CghTokens.PillRadius))
                                .clickable { onBrowseStore(activeStoreProvider) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Browse Live ${activeStoreProvider.displayName} Store",
                                color = CghTokens.CyanStart,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                GamepadDropdownButton(
                    selectedLabel = "SORT: ${state.sortOption.displayName.uppercase()}",
                    options = SortOption.entries.map { it to it.displayName },
                    onSelected = onSortSelected,
                )
            }

            Spacer(Modifier.height(9.dp))

            // Filter Pills row with REAL accurate counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryFilter.entries.forEach { filter ->
                    val selected = filter == state.activeFilter
                    val count = state.filterCounts[filter] ?: 0
                    val shape = RoundedCornerShape(CghTokens.PillRadius)
                    Row(
                        modifier = Modifier
                            .clip(shape)
                            .gamepadFocusable(
                                shape = shape,
                                focusedScale = 1.04f,
                                borderWidth = 2.dp,
                                onActivate = { onFilterSelected(filter) },
                            )
                            .background(if (selected) CghTokens.CoralStart.copy(alpha = 0.24f) else CghTokens.GlassFillSubtle)
                            .border(
                                width = 1.dp,
                                color = if (selected) CghTokens.CoralStart.copy(alpha = 0.85f) else Color(0x22FFFFFF),
                                shape = shape,
                            )
                            .clickable { onFilterSelected(filter) }
                            .padding(horizontal = 11.dp, vertical = 5.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = "${filter.label} ($count)",
                            color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.games.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 110.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (state.searchQuery.isNotBlank()) {
                                "No cloud games matched \"${state.searchQuery}\"."
                            } else {
                                "No cloud games in this filter yet."
                            },
                            color = CghTokens.TextSecondary,
                            fontSize = 13.5.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CloudProvider.entries.forEach { provider ->
                                Text(
                                    text = "Open ${provider.displayName} Store",
                                    color = CghTokens.CyanStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                                        .gamepadFocusable(
                                            shape = RoundedCornerShape(CghTokens.PillRadius),
                                            onActivate = { onBrowseStore(provider) },
                                        )
                                        .background(CghTokens.CyanStart.copy(alpha = 0.16f))
                                        .clickable { onBrowseStore(provider) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                // Smooth 5-column responsive tablet grid keyed for 3,000+ titles
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 178.dp),
                    state = gridState,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.games, key = { _, g -> g.id }) { index, game ->
                        GameSquareCard(
                            game = game,
                            showDetailsOverlay = true,
                            onFocused = { onGameFocused(game) },
                            onClick = { onLaunchGame(game) },
                            modifier = Modifier.then(
                                if (index == 0) Modifier.focusRequester(primaryFocusRequester) else Modifier,
                            ),
                        )
                    }
                }
            }
        }
    }
}
