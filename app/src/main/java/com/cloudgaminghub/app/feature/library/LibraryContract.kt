package com.cloudgaminghub.app.feature.library

import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.model.SortOption
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState

data class LibraryUiState(
    val activeCategory: LibraryCategory = LibraryCategory.ALL_GAMES,
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val sortOption: SortOption = SortOption.RECENTLY_PLAYED,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val games: List<Game> = emptyList(),
    val filterCounts: Map<LibraryFilter, Int> = emptyMap(),
    val totalCount: Int = 0,
    val focusedIndex: Int = 0,
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ControllerLiveState = ControllerLiveState(),
) {
    val focusedGame: Game? get() = games.getOrNull(focusedIndex)
}
