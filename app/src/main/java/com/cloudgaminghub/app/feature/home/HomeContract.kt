package com.cloudgaminghub.app.feature.home

import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState

data class GameShelf(
    val id: String,
    val title: String,
    val games: List<Game>,
)

data class HomeUiState(
    val activeCategory: LibraryCategory = LibraryCategory.ALL_GAMES,
    val shelves: List<GameShelf> = emptyList(),
    val activeShelfIndex: Int = 0,
    val focusedCardIndex: Int = 0,
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ControllerLiveState = ControllerLiveState(),
    val ambientColorHex: Long = 0xFFFF6342L,
) {
    val activeShelf: GameShelf? get() = shelves.getOrNull(activeShelfIndex)
    val focusedGame: Game?
        get() = activeShelf?.games?.getOrNull(focusedCardIndex)
            ?: shelves.firstOrNull()?.games?.firstOrNull()
}
