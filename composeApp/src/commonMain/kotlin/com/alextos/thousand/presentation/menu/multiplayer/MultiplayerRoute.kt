package com.alextos.thousand.presentation.menu.multiplayer

import kotlinx.serialization.Serializable

sealed interface MultiplayerRoute {
    @Serializable
    data object Multiplayer : MultiplayerRoute

    @Serializable
    data object CreateLobby : MultiplayerRoute

    @Serializable
    data class Game(val key: String) : MultiplayerRoute
}
