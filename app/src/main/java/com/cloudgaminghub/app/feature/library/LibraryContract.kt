package com.cloudgaminghub.app.feature.library

import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.model.SortOption

data class LibraryUiState(
    val activeCategory: LibraryCategory = LibraryCategory.ALL_CLOUD,
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val sortOption: SortOption = SortOption.RECENTLY_PLAYED,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val games: List<Game> = emptyList(),
    val filterCounts: Map<LibraryFilter, Int> = emptyMap(),
    val totalCount: Int = 0,
    val focusedGame: Game? = null,
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ActiveControllerState = ActiveControllerState(),
)
