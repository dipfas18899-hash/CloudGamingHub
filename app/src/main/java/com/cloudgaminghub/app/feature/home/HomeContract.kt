package com.cloudgaminghub.app.feature.home

import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics

data class GameShelf(
    val id: String,
    val title: String,
    val games: List<Game>,
)

data class HomeUiState(
    val activeCategory: LibraryCategory = LibraryCategory.ALL_CLOUD,
    val shelves: List<GameShelf> = emptyList(),
    val focusedGame: Game? = null,
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ActiveControllerState = ActiveControllerState(),
    val ambientColorHex: Long = 0xFFFF6342L,
    val totalCloudCount: Int = 0,
    val freeCount: Int = 0,
)
