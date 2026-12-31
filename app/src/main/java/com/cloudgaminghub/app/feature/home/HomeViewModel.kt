package com.cloudgaminghub.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.db.GameDao
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class HomeViewModel(
    gameDao: GameDao,
    networkTelemetryManager: NetworkTelemetryManager,
) : ViewModel() {

    private val activeCategory = MutableStateFlow(LibraryCategory.ALL_CLOUD)
    private val focusedGameOverride = MutableStateFlow<Game?>(null)
    private val ambientOverrideHex = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        gameDao.observeAllGames(),
        networkTelemetryManager.diagnostics,
        GamepadInputBus.state,
        activeCategory,
        focusedGameOverride,
        ambientOverrideHex,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val entities = values[0] as List<com.cloudgaminghub.app.core.data.db.GameEntity>
        val network = values[1] as com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
        val controller = values[2] as com.cloudgaminghub.app.core.data.controller.ActiveControllerState
        val cat = values[3] as LibraryCategory
        val focusedOverride = values[4] as Game?
        val ambientOverride = values[5] as Long?

        val allGames = entities.map { it.toDomain() }
        val filtered = filterByCategory(allGames, cat)
        val shelves = buildShelves(filtered, allGames, cat)
        val resolvedFocus = focusedOverride?.takeIf { f -> filtered.any { it.id == f.id } }
            ?: shelves.firstOrNull()?.games?.firstOrNull()

        HomeUiState(
            activeCategory = cat,
            shelves = shelves,
            focusedGame = resolvedFocus,
            network = network,
            controllerState = controller,
            ambientColorHex = ambientOverride ?: resolvedFocus?.accentColorHex ?: 0xFFFF6342L,
            totalCloudCount = allGames.size,
            freeCount = allGames.count { it.isFreeToPlay },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private fun filterByCategory(games: List<Game>, cat: LibraryCategory): List<Game> = when (cat) {
        LibraryCategory.ALL_CLOUD -> games
        LibraryCategory.FREE_GAMES -> games.filter { it.isFreeToPlay }
        LibraryCategory.XBOX_CLOUD -> games.filter { CloudProvider.XBOX_CLOUD in it.availableProviders }
        LibraryCategory.GEFORCE_NOW -> games.filter { CloudProvider.GEFORCE_NOW in it.availableProviders }
        LibraryCategory.JIOGAMES -> games.filter { CloudProvider.JIOGAMES in it.availableProviders }
        LibraryCategory.ONEPLAY -> games.filter { CloudProvider.ONEPLAY in it.availableProviders }
        LibraryCategory.FAVORITES -> games.filter { it.isFavorite }
    }

    private fun buildShelves(filtered: List<Game>, allGames: List<Game>, category: LibraryCategory): List<GameShelf> {
        if (filtered.isEmpty()) return emptyList()
        val list = mutableListOf<GameShelf>()

        // Continue Playing / Flagship picks first (prioritizing Fortnite, Forza, Cyberpunk, Apex, Elden Ring, Halo, Warzone)
        val flagshipRank = listOf(
            "fortnite", "forza horizon 5", "cyberpunk 2077", "apex legends",
            "elden ring", "halo infinite", "counter strike 2", "call of duty warzone",
            "genshin impact", "ghostrunner",
        )
        val continuePlaying = filtered.sortedWith(
            compareByDescending<Game> { it.lastPlayedEpochMs > 0L }
                .thenByDescending { it.lastPlayedEpochMs }
                .thenByDescending { g ->
                    val norm = g.normalizedTitle
                    val idx = flagshipRank.indexOfFirst { it in norm }
                    if (idx >= 0) 100 - idx else 0
                }
                .thenByDescending { it.heroUrl.isNotBlank() && it.logoUrl.isNotBlank() }
                .thenByDescending { it.isFreeToPlay },
        ).take(18)

        list.add(
            GameShelf(
                id = "continue",
                title = when (category) {
                    LibraryCategory.FREE_GAMES -> "FREE TO PLAY SPOTLIGHT"
                    LibraryCategory.FAVORITES -> "FAVORITE CLOUD GAMES"
                    else -> "CONTINUE PLAYING"
                },
                games = continuePlaying,
            ),
        )

        val freeShelf = (if (category == LibraryCategory.ALL_CLOUD) allGames else filtered)
            .filter { it.isFreeToPlay }
            .sortedByDescending { it.availableProviders.size }
            .take(20)
        if (freeShelf.isNotEmpty() && category != LibraryCategory.FREE_GAMES) {
            list.add(GameShelf("free_games", "FREE GAMES (${freeShelf.size}+)", freeShelf))
        }

        val xboxShelf = filtered.filter { CloudProvider.XBOX_CLOUD in it.availableProviders }.take(18)
        if (xboxShelf.isNotEmpty() && category == LibraryCategory.ALL_CLOUD) {
            list.add(GameShelf("xbox_cloud", "XBOX CLOUD GAMING", xboxShelf))
        }

        val gfnShelf = filtered.filter { CloudProvider.GEFORCE_NOW in it.availableProviders }.take(18)
        if (gfnShelf.isNotEmpty() && category == LibraryCategory.ALL_CLOUD) {
            list.add(GameShelf("gfn", "GEFORCE NOW", gfnShelf))
        }

        val jioShelf = filtered.filter { CloudProvider.JIOGAMES in it.availableProviders }.take(18)
        if (jioShelf.isNotEmpty() && category == LibraryCategory.ALL_CLOUD) {
            list.add(GameShelf("jiogames", "JIOGAMES CLOUD", jioShelf))
        }

        val opShelf = filtered.filter { CloudProvider.ONEPLAY in it.availableProviders }.take(18)
        if (opShelf.isNotEmpty() && category == LibraryCategory.ALL_CLOUD) {
            list.add(GameShelf("oneplay", "ONEPLAY INDIA", opShelf))
        }
        return list
    }

    fun selectCategory(category: LibraryCategory) {
        activeCategory.value = category
        focusedGameOverride.value = null
        ambientOverrideHex.value = null
    }

    fun cycleCategory(delta: Int) {
        val entries = LibraryCategory.entries
        val next = (activeCategory.value.ordinal + delta + entries.size) % entries.size
        selectCategory(entries[next])
    }

    fun onGameFocused(game: Game) {
        if (focusedGameOverride.value?.id != game.id) {
            focusedGameOverride.value = game
            ambientOverrideHex.value = null
        }
    }

    fun setExtractedAmbientColor(colorHex: Long) {
        ambientOverrideHex.update { colorHex }
    }
}
