package com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game

import com.alextos.thousand.domain.models.Player
import com.alextos.thousand.domain.usecase.game.server.GameState
import com.alextos.thousand.presentation.menu.multiplayer.lobby.LobbyState

data class MultiplayerGameState(
    val gameCode: String = "",
    val isHost: Boolean = false,
    val error: String? = null,
    val gameState: GameState = GameState(),
    val isNotificationEnabled: Boolean = true,
    val isReactionButtonEnabled: Boolean = true,
    val lobby: LobbyState? = null,
    val result: MultiplayerGameResultUi? = null,
    val isLeaving: Boolean = false,
    val isStartingRematch: Boolean = false,
    val isSavingAction: Boolean = false,
)

data class MultiplayerGameResultUi(
    val winner: Player,
    val otherPlayers: List<Player>,
    val isCurrentUserWinner: Boolean,
)
