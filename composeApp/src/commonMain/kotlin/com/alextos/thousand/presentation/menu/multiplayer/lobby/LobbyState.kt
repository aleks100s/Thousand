package com.alextos.thousand.presentation.menu.multiplayer.lobby

import com.alextos.thousand.domain.models.GameSettings
import com.alextos.thousand.domain.models.User

data class LobbyState(
    val lobbyId: String = "",
    val gameSettings: GameSettings = GameSettings(),
    val players: List<User> = emptyList(),
    val isHost: Boolean = false,
    val hostId: String = "",
    val isClosed: Boolean = false,
    val isStarting: Boolean = false,
    val isLeaving: Boolean = false,
    val error: String? = null
) {
    val isStartButtonEnabled: Boolean = isHost && !isStarting && !isLeaving && players.size > 1
}
