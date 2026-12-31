package com.cloudgaminghub.app.feature.library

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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.SortOption
import com.cloudgaminghub.app.core.ui.components.FaceButtonGlyph
import com.cloudgaminghub.app.core.ui.components.GameSquareCard
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens

/**
 * Pixel-faithful recreation of Library Screen (02-library-screen.png):
 * - Search pill, telemetry pill, category tabs, filter chips, X SORT dropdown
 * - Responsive 5-column tablet grid of square game cards
 */
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onCategorySelected: (LibraryCategory) -> Unit,
    onFilterSelected: (LibraryFilter) -> Unit,
    onSortSelected: (SortOption) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSearchActiveChanged: (Boolean) -> Unit,
    onFocusIndex: (Int) -> Unit,
    onLaunchGame: (Game) -> Unit,
    onTelemetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(state.focusedIndex) {
        if (state.games.isNotEmpty() && state.focusedIndex in state.games.indices) {
            runCatching { gridState.animateScrollToItem(state.focusedIndex) }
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
                .padding(top = 18.dp),
        ) {
            HubTopBar(
                subtitle = "LIBRARY",
                activeCategory = state.activeCategory,
                onCategorySelected = onCategorySelected,
                searchPlaceholder = if (state.searchQuery.isBlank()) {
                    "Search ${state.totalCount} titles, providers, or genres..."
                } else {
                    state.searchQuery
                },
                onSearchClick = { onSearchActiveChanged(!state.isSearchActive) },
                controllerState = state.controllerState,
                network = state.network,
                onTelemetryClick = onTelemetryClick,
            )

            if (state.isSearchActive) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(14.dp), fillColor = Color(0xCC181C28))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text("Type a game title, provider (Xbox, GeForce, OnePlay, JioGames), or genre...", color = CghTokens.TextMuted, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            singleLine = true,
                            textStyle = TextStyle(color = CghTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(CghTokens.CoralStart),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = CghTokens.TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                onSearchQueryChanged("")
                                onSearchActiveChanged(false)
                            },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Heading + X SORT dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MY CLOUD LIBRARY (${state.games.size} GAMES)",
                    color = CghTokens.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                )

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(CghTokens.PillRadius))
                            .background(CghTokens.GlassFillSubtle)
                            .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(CghTokens.PillRadius))
                            .clickable { sortMenuExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FaceButtonGlyph("X", CghTokens.TextPrimary, filled = false, size = 16.dp, fontSize = 8.5.sp)
                        Text(
                            text = "SORT: ${state.sortOption.displayName.uppercase()}",
                            color = CghTokens.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = CghTokens.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = Color(0xF0171A25),
                    ) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.displayName,
                                        color = if (opt == state.sortOption) CghTokens.CoralSoft else CghTokens.TextPrimary,
                                        fontWeight = if (opt == state.sortOption) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    onSortSelected(opt)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Filter chips row matching screenshot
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
                            .background(if (selected) CghTokens.CoralStart.copy(alpha = 0.22f) else CghTokens.GlassFillSubtle)
                            .border(
                                width = 1.dp,
                                color = if (selected) CghTokens.CoralStart.copy(alpha = 0.85f) else Color(0x22FFFFFF),
                                shape = shape,
                            )
                            .clickable { onFilterSelected(filter) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = if (filter in setOf(LibraryFilter.ALL, LibraryFilter.CLOUD, LibraryFilter.INSTALLED, LibraryFilter.FAVORITES)) {
                                "${filter.label} ($count)"
                            } else {
                                filter.label
                            },
                            color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 5-column responsive tablet grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 175.dp),
                state = gridState,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(state.games, key = { _, g -> g.id }) { index, game ->
                    GameSquareCard(
                        game = game,
                        isFocused = index == state.focusedIndex,
                        showDetailsOverlay = true,
                        onFocusRequested = { onFocusIndex(index) },
                        onClick = {
                            if (index == state.focusedIndex) {
                                onLaunchGame(game)
                            } else {
                                onFocusIndex(index)
                            }
                        },
                    )
                }
            }
        }
    }
}
