package com.alextos.thousand.presentation.menu.multiplayer

import kotlinx.serialization.Serializable

sealed interface MultiplayerRoute {
    @Serializable
    data object Multiplayer : MultiplayerRoute

    @Serializable
    data object CreateLobby : MultiplayerRoute

    @Serializable
    data class Lobby(val lobbyId: String) :
        MultiplayerRoute

    @Serializable
    data class MultiplayerGame(val gameId: String, val fromLobby: Boolean = false) :
        MultiplayerRoute
}
