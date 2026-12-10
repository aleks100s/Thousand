package com.alextos.thousand.domain.repository

import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.GameSettings
import com.alextos.thousand.domain.models.RemoteGame
import com.alextos.thousand.domain.models.FinishedGameSaveResult
import com.alextos.thousand.domain.models.User
import com.alextos.thousand.domain.models.UserReaction
import kotlinx.coroutines.flow.Flow

class LobbyNotFoundException : IllegalStateException("Лобби больше недоступно.")

interface MultiplayerRepository {
    suspend fun createLobby(gameSettings: GameSettings, player: User, requestId: String): String
    suspend fun joinLobby(id: String, player: User): String
    suspend fun disconnectFromLobby(key: String)
    suspend fun startGame(key: String)
    suspend fun leaveGame(key: String)
    suspend fun returnToGame(key: String)
    suspend fun rematch(key: String, roundId: String)
    fun observeGame(key: String): Flow<RemoteGame>
    suspend fun updateGame(game: RemoteGame)
    suspend fun updatePlayerDiceSkin(game: RemoteGame, skin: DiceSkin)
    suspend fun sendReaction(gameKey: String, reaction: UserReaction)
    suspend fun updatePlayerOnlineStatus(gameKey: String, isOnline: Boolean)
    suspend fun saveGameResult(game: RemoteGame): FinishedGameSaveResult?
    suspend fun deleteGame(key: String)
    fun userGames(): Flow<List<RemoteGame>>
}
