package com.cloudgaminghub.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.db.GameDao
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
    private val gameDao: GameDao,
    networkTelemetryManager: NetworkTelemetryManager,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalHomeSelection())

    private data class LocalHomeSelection(
        val activeCategory: LibraryCategory = LibraryCategory.ALL_GAMES,
        val activeShelfIndex: Int = 0,
        val focusedCardIndex: Int = 0,
        val ambientOverrideHex: Long? = null,
    )

    val uiState: StateFlow<HomeUiState> = combine(
        gameDao.observeAllGames(),
        networkTelemetryManager.diagnostics,
        GamepadInputBus.state,
        localControls,
    ) { entities, network, controller, sel ->
        val games = entities.map { it.toDomain() }
        val filtered = when (sel.activeCategory) {
            LibraryCategory.ALL_GAMES -> games
            LibraryCategory.CLOUD_LIBRARY -> games.filter { it.primaryProvider.isCloud }
            LibraryCategory.INSTALLED -> games.filter { it.isInstalled }
            LibraryCategory.FAVORITES -> games.filter { it.isFavorite }
        }
        val shelves = buildShelves(filtered, sel.activeCategory)
        val shelfIdx = sel.activeShelfIndex.coerceIn(0, (shelves.size - 1).coerceAtLeast(0))
        val activeShelf = shelves.getOrNull(shelfIdx)
        val cardIdx = sel.focusedCardIndex.coerceIn(0, ((activeShelf?.games?.size ?: 1) - 1).coerceAtLeast(0))
        val focused = activeShelf?.games?.getOrNull(cardIdx)

        HomeUiState(
            activeCategory = sel.activeCategory,
            shelves = shelves,
            activeShelfIndex = shelfIdx,
            focusedCardIndex = cardIdx,
            network = network,
            controllerState = controller,
            ambientColorHex = sel.ambientOverrideHex ?: focused?.accentColorHex ?: 0xFFFF6342L,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private fun buildShelves(games: List<Game>, category: LibraryCategory): List<GameShelf> {
        if (games.isEmpty()) return emptyList()
        val list = mutableListOf<GameShelf>()

        val continuePlaying = games
            .sortedWith(compareByDescending<Game> { it.lastPlayedEpochMs }.thenByDescending { it.playtimeMinutes })
            .take(12)
        list.add(
            GameShelf(
                id = "continue",
                title = if (category == LibraryCategory.FAVORITES) "FAVORITES" else "CONTINUE PLAYING",
                games = continuePlaying,
            ),
        )

        val cloudIndia = games.filter { it.primaryProvider.isCloud }
        if (cloudIndia.isNotEmpty() && category != LibraryCategory.INSTALLED) {
            list.add(GameShelf("cloud_picks", "INDIA CLOUD PICKS", cloudIndia))
        }

        val installed = games.filter { it.isInstalled }
        if (installed.isNotEmpty()) {
            list.add(GameShelf("installed", "INSTALLED ON DEVICE", installed))
        }
        return list
    }

    fun selectCategory(category: LibraryCategory) {
        localControls.update {
            it.copy(activeCategory = category, activeShelfIndex = 0, focusedCardIndex = 0, ambientOverrideHex = null)
        }
    }

    fun cycleCategory(delta: Int) {
        val entries = LibraryCategory.entries
        val cur = localControls.value.activeCategory.ordinal
        val next = (cur + delta + entries.size) % entries.size
        selectCategory(entries[next])
    }

    fun moveCardFocus(delta: Int) {
        val shelf = uiState.value.activeShelf ?: return
        if (shelf.games.isEmpty()) return
        localControls.update { sel ->
            val next = (sel.focusedCardIndex + delta).coerceIn(0, shelf.games.lastIndex)
            sel.copy(focusedCardIndex = next, ambientOverrideHex = null)
        }
    }

    fun jumpShelf(delta: Int) {
        val shelves = uiState.value.shelves
        if (shelves.isEmpty()) return
        localControls.update { sel ->
            val next = (sel.activeShelfIndex + delta).coerceIn(0, shelves.lastIndex)
            sel.copy(activeShelfIndex = next, focusedCardIndex = 0, ambientOverrideHex = null)
        }
    }

    fun focusGame(shelfIndex: Int, cardIndex: Int) {
        localControls.update {
            it.copy(activeShelfIndex = shelfIndex, focusedCardIndex = cardIndex, ambientOverrideHex = null)
        }
    }

    fun setExtractedAmbientColor(colorHex: Long) {
        localControls.update { it.copy(ambientOverrideHex = colorHex) }
    }
}
