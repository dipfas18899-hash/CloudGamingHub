package com.cloudgaminghub.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.db.GameDao
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.LibraryFilter
import com.cloudgaminghub.app.core.data.model.SortOption
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class LibraryViewModel(
    gameDao: GameDao,
    networkTelemetryManager: NetworkTelemetryManager,
) : ViewModel() {

    private data class Controls(
        val category: LibraryCategory = LibraryCategory.ALL_GAMES,
        val filter: LibraryFilter = LibraryFilter.ALL,
        val sort: SortOption = SortOption.RECENTLY_PLAYED,
        val query: String = "",
        val searchActive: Boolean = false,
        val focusedIndex: Int = 0,
    )

    private val controls = MutableStateFlow(Controls())

    val uiState: StateFlow<LibraryUiState> = combine(
        gameDao.observeAllGames(),
        networkTelemetryManager.diagnostics,
        GamepadInputBus.state,
        controls,
    ) { entities, network, controller, ctrl ->
        val allGames = entities.map { it.toDomain() }
        val categoryGames = when (ctrl.category) {
            LibraryCategory.ALL_GAMES -> allGames
            LibraryCategory.CLOUD_LIBRARY -> allGames.filter { it.primaryProvider.isCloud }
            LibraryCategory.INSTALLED -> allGames.filter { it.isInstalled }
            LibraryCategory.FAVORITES -> allGames.filter { it.isFavorite }
        }

        val counts = LibraryFilter.entries.associateWith { filter ->
            allGames.count { matchesFilter(it, filter) }
        }

        val filtered = categoryGames
            .filter { matchesFilter(it, ctrl.filter) }
            .filter { g ->
                val q = ctrl.query.trim()
                if (q.isEmpty()) {
                    true
                } else {
                    g.title.contains(q, ignoreCase = true) ||
                        g.genre.contains(q, ignoreCase = true) ||
                        g.studio.contains(q, ignoreCase = true) ||
                        g.availableProviders.any { it.displayName.contains(q, ignoreCase = true) }
                }
            }
            .let { sortGames(it, ctrl.sort) }

        LibraryUiState(
            activeCategory = ctrl.category,
            activeFilter = ctrl.filter,
            sortOption = ctrl.sort,
            searchQuery = ctrl.query,
            isSearchActive = ctrl.searchActive,
            games = filtered,
            filterCounts = counts,
            totalCount = allGames.size,
            focusedIndex = ctrl.focusedIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)),
            network = network,
            controllerState = controller,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    private fun matchesFilter(game: Game, filter: LibraryFilter): Boolean = when (filter) {
        LibraryFilter.ALL -> true
        LibraryFilter.CLOUD -> game.primaryProvider.isCloud
        LibraryFilter.INSTALLED -> game.isInstalled
        LibraryFilter.FAVORITES -> game.isFavorite
        LibraryFilter.GEFORCE_NOW -> CloudProvider.GEFORCE_NOW in game.availableProviders
        LibraryFilter.XBOX_CLOUD -> CloudProvider.XBOX_CLOUD in game.availableProviders
        LibraryFilter.ONEPLAY -> CloudProvider.ONEPLAY in game.availableProviders
        LibraryFilter.JIOGAMES -> CloudProvider.JIOGAMES in game.availableProviders
        LibraryFilter.NATIVE -> game.primaryProvider == CloudProvider.NATIVE_ANDROID
    }

    private fun sortGames(games: List<Game>, sort: SortOption): List<Game> = when (sort) {
        SortOption.RECENTLY_PLAYED -> games.sortedWith(
            compareByDescending<Game> { it.lastPlayedEpochMs }.thenByDescending { it.playtimeMinutes }.thenBy { it.title },
        )
        SortOption.TITLE_AZ -> games.sortedBy { it.title.lowercase() }
        SortOption.LOWEST_PING -> games.sortedBy { it.estimatedPingMs ?: Int.MAX_VALUE }
        SortOption.PLAYTIME -> games.sortedByDescending { it.playtimeMinutes }
        SortOption.PROVIDER -> games.sortedBy { it.primaryProvider.displayName }
    }

    fun selectCategory(category: LibraryCategory) = controls.update {
        it.copy(category = category, focusedIndex = 0)
    }

    fun cycleCategory(delta: Int) {
        val entries = LibraryCategory.entries
        val next = (controls.value.category.ordinal + delta + entries.size) % entries.size
        selectCategory(entries[next])
    }

    fun selectFilter(filter: LibraryFilter) = controls.update { it.copy(filter = filter, focusedIndex = 0) }
    fun selectSort(sort: SortOption) = controls.update { it.copy(sort = sort, focusedIndex = 0) }
    fun cycleSort() {
        val entries = SortOption.entries
        val next = (controls.value.sort.ordinal + 1) % entries.size
        selectSort(entries[next])
    }
    fun setSearchQuery(query: String) = controls.update { it.copy(query = query, focusedIndex = 0) }
    fun setSearchActive(active: Boolean) = controls.update { it.copy(searchActive = active) }
    fun focusIndex(index: Int) = controls.update { it.copy(focusedIndex = index) }

    fun moveFocusGrid(deltaColumns: Int, deltaRows: Int, columnCount: Int = 5) {
        val size = uiState.value.games.size
        if (size == 0) return
        controls.update { ctrl ->
            val next = (ctrl.focusedIndex + deltaColumns + deltaRows * columnCount).coerceIn(0, size - 1)
            ctrl.copy(focusedIndex = next)
        }
    }
}
