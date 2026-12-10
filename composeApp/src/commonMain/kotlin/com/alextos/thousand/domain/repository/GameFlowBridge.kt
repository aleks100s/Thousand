package com.alextos.thousand.domain.repository

import com.alextos.thousand.domain.models.RemoteGame
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.receiveAsFlow

class GameFlowBridge {
    private val channel = Channel<RemoteGame>(Channel.BUFFERED)

    fun flow(removeObserver: () -> Unit): Flow<RemoteGame> =
        channel.receiveAsFlow().onCompletion { removeObserver() }

    fun emit(game: RemoteGame) {
        channel.trySend(game)
    }

    fun closeMissingGame() {
        channel.close(LobbyNotFoundException())
    }

    fun closeWithError(message: String?) {
        channel.close(IllegalStateException(message ?: "Failed to load game."))
    }
}
