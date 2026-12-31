package com.cloudgaminghub.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.db.GameDao
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.model.SortOption
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.data.search.FuzzySearchEngine
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class LibraryViewModel(
    gameDao: GameDao,
    networkTelemetryManager: NetworkTelemetryManager,
) : ViewModel() {

    private data class Controls(
        val category: LibraryCategory = LibraryCategory.ALL_CLOUD,
        val filter: LibraryFilter = LibraryFilter.ALL,
        val sort: SortOption = SortOption.RECENTLY_PLAYED,
        val query: String = "",
        val searchActive: Boolean = false,
        val focusedGameId: String? = null,
    )

    private val controls = MutableStateFlow(Controls())

    val uiState: StateFlow<LibraryUiState> = combine(
        gameDao.observeAllGames(),
        networkTelemetryManager.diagnostics,
        GamepadInputBus.state,
        controls,
    ) { entities, network: NetworkDiagnostics, controller: ActiveControllerState, ctrl ->
        val allGames = entities.map { it.toDomain() }

        val counts = LibraryFilter.entries.associateWith { filter ->
            allGames.count { matchesFilter(it, filter) }
        }

        val categoryGames = when (ctrl.category) {
            LibraryCategory.ALL_CLOUD -> allGames
            LibraryCategory.FREE_GAMES -> allGames.filter { it.isFreeToPlay }
            LibraryCategory.XBOX_CLOUD -> allGames.filter { CloudProvider.XBOX_CLOUD in it.availableProviders }
            LibraryCategory.GEFORCE_NOW -> allGames.filter { CloudProvider.GEFORCE_NOW in it.availableProviders }
            LibraryCategory.JIOGAMES -> allGames.filter { CloudProvider.JIOGAMES in it.availableProviders }
            LibraryCategory.ONEPLAY -> allGames.filter { CloudProvider.ONEPLAY in it.availableProviders }
            LibraryCategory.FAVORITES -> allGames.filter { it.isFavorite }
        }

        val filterApplied = categoryGames.filter { matchesFilter(it, ctrl.filter) }
        val searchedAndSorted = if (ctrl.query.isNotBlank()) {
            FuzzySearchEngine.search(filterApplied, ctrl.query)
        } else {
            sortGames(filterApplied, ctrl.sort)
        }

        val focused = searchedAndSorted.firstOrNull { it.id == ctrl.focusedGameId }
            ?: searchedAndSorted.firstOrNull()

        LibraryUiState(
            activeCategory = ctrl.category,
            activeFilter = ctrl.filter,
            sortOption = ctrl.sort,
            searchQuery = ctrl.query,
            isSearchActive = ctrl.searchActive,
            games = searchedAndSorted,
            filterCounts = counts,
            totalCount = allGames.size,
            focusedGame = focused,
            network = network,
            controllerState = controller,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    private fun matchesFilter(game: Game, filter: LibraryFilter): Boolean = when (filter) {
        LibraryFilter.ALL -> true
        LibraryFilter.FREE_TO_PLAY -> game.isFreeToPlay
        LibraryFilter.FREE_ON_XBOX -> game.isFreeOn(CloudProvider.XBOX_CLOUD)
        LibraryFilter.FREE_ON_GFN -> game.isFreeOn(CloudProvider.GEFORCE_NOW)
        LibraryFilter.FREE_ON_JIOGAMES -> game.isFreeOn(CloudProvider.JIOGAMES)
        LibraryFilter.FREE_ON_ONEPLAY -> game.isFreeOn(CloudProvider.ONEPLAY)
        LibraryFilter.XBOX_CLOUD -> CloudProvider.XBOX_CLOUD in game.availableProviders
        LibraryFilter.GEFORCE_NOW -> CloudProvider.GEFORCE_NOW in game.availableProviders
        LibraryFilter.JIOGAMES -> CloudProvider.JIOGAMES in game.availableProviders
        LibraryFilter.ONEPLAY -> CloudProvider.ONEPLAY in game.availableProviders
        LibraryFilter.FAVORITES -> game.isFavorite
    }

    private fun sortGames(games: List<Game>, sort: SortOption): List<Game> = when (sort) {
        SortOption.RECENTLY_PLAYED -> games.sortedWith(
            compareByDescending<Game> { it.lastPlayedEpochMs > 0L }
                .thenByDescending { it.lastPlayedEpochMs }
                .thenByDescending { it.isFreeToPlay }
                .thenByDescending { it.availableProviders.size }
                .thenBy { it.title.lowercase() },
        )
        SortOption.TITLE_AZ -> games.sortedBy { it.title.lowercase() }
        SortOption.FREE_FIRST -> games.sortedWith(
            compareByDescending<Game> { it.isFreeToPlay }
                .thenByDescending { it.availableProviders.size }
                .thenBy { it.title.lowercase() },
        )
        SortOption.LOWEST_PING -> games.sortedWith(
            compareBy<Game> { it.estimatedPingMs ?: Int.MAX_VALUE }
                .thenBy { it.title.lowercase() },
        )
        SortOption.PLAYTIME -> games.sortedByDescending { it.playtimeMinutes }
        SortOption.PROVIDER -> games.sortedBy { it.primaryProvider.displayName }
    }

    fun selectCategory(category: LibraryCategory) = controls.update { it.copy(category = category, focusedGameId = null) }
    fun cycleCategory(delta: Int) {
        val entries = LibraryCategory.entries
        val next = (controls.value.category.ordinal + delta + entries.size) % entries.size
        selectCategory(entries[next])
    }

    fun selectFilter(filter: LibraryFilter) = controls.update { it.copy(filter = filter, focusedGameId = null) }
    fun selectSort(sort: SortOption) = controls.update { it.copy(sort = sort) }
    fun cycleSort() {
        val entries = SortOption.entries
        val next = (controls.value.sort.ordinal + 1) % entries.size
        selectSort(entries[next])
    }
    fun setSearchQuery(query: String) = controls.update { it.copy(query = query, focusedGameId = null) }
    fun setSearchActive(active: Boolean) = controls.update { it.copy(searchActive = active) }
    fun onGameFocused(game: Game) = controls.update { it.copy(focusedGameId = game.id) }
}
