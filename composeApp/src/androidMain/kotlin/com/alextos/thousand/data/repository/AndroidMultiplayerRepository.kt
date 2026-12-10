package com.alextos.thousand.data.repository

import android.util.Log
import com.alextos.thousand.data.mappers.firebase.FirebaseGameMapper
import com.alextos.thousand.data.mappers.firebase.FirebaseGameSettingsMapper
import com.alextos.thousand.data.mappers.firebase.FirebaseUserMapper
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.FinishedGameSaveResult
import com.alextos.thousand.domain.models.GameSettings
import com.alextos.thousand.domain.models.RemoteGame
import com.alextos.thousand.domain.models.User
import com.alextos.thousand.domain.models.UserReaction
import com.alextos.thousand.domain.repository.LobbyNotFoundException
import com.alextos.thousand.domain.repository.MultiplayerRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.functions.FirebaseFunctions
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AndroidMultiplayerRepository : MultiplayerRepository {
    companion object {
        private const val GAMES_NODE = "multiplayerGames"
        private const val ONLINE_PLAYER_IDS_NODE = "onlinePlayerIds"
        private const val FUNCTIONS_REGION = "europe-west1"
    }

    private val database: DatabaseReference
        get() = FirebaseDatabase.getInstance().reference

    private val functions: FirebaseFunctions
        get() = FirebaseFunctions.getInstance(FUNCTIONS_REGION)

    private val connection: DatabaseReference
        get() = database.child(".info/connected")

    private var presenceListener: ValueEventListener? = null
    private var presenceGameKey: String? = null

    private fun logFailure(operation: String, error: Exception): Exception {
        Log.e("ThousandFirebase", "Multiplayer.$operation failed", error)
        return error
    }

    private suspend fun callFunction(name: String, data: Map<String, Any?>): Any? =
        suspendCancellableCoroutine { continuation ->
            functions.getHttpsCallable(name).call(data)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result.data)
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(logFailure(name, error))
                    }
                }
        }

    private suspend fun callKeyFunction(name: String, key: String) {
        callFunction(name, mapOf("key" to key))
    }

    private suspend fun awaitTask(operation: String, task: Task<*>) {
        suspendCancellableCoroutine { continuation ->
            task.addOnSuccessListener {
                if (continuation.isActive) continuation.resume(Unit)
            }.addOnFailureListener { error ->
                if (continuation.isActive) {
                    continuation.resumeWithException(logFailure(operation, error))
                }
            }
        }
    }

    private fun Any?.asMap(): Map<*, *>? = this as? Map<*, *>

    override suspend fun createLobby(
        gameSettings: GameSettings,
        player: User,
        requestId: String,
    ): String {
        val response = callFunction(
            "createLobby",
            mapOf(
                "requestId" to requestId,
                "settings" to FirebaseGameSettingsMapper.dictionary(gameSettings),
                "player" to FirebaseUserMapper.dictionary(player),
            ),
        ).asMap()
        return response?.get("key") as? String
            ?: throw IllegalStateException("createLobby returned no game key")
    }

    override suspend fun joinLobby(id: String, player: User): String {
        val response = callFunction(
            "joinLobby",
            mapOf(
                "code" to id,
                "player" to FirebaseUserMapper.dictionary(player),
            ),
        ).asMap()
        return response?.get("key") as? String
            ?: throw LobbyNotFoundException()
    }

    override suspend fun disconnectFromLobby(key: String) {
        callKeyFunction("leaveLobby", key)
    }

    override suspend fun startGame(key: String) {
        callKeyFunction("startGame", key)
    }

    override fun observeGame(key: String): Flow<RemoteGame> {
        if (Firebase.auth.currentUser == null) return flow { error("Необходимо подключиться к мультиплееру") }

        return callbackFlow {
            val reference = database.child(GAMES_NODE).child(key)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        close(LobbyNotFoundException())
                        return
                    }
                    val game = FirebaseGameMapper.game(snapshot.value, snapshot.key)
                    if (game == null) {
                        close(logFailure("observeGame", IllegalStateException("Failed to decode game")))
                    } else {
                        trySend(game)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    close(logFailure("observeGame", error.toException()))
                }
            }
            reference.addValueEventListener(listener)
            awaitClose {
                reference.removeEventListener(listener)
                if (presenceGameKey == key) stopPresenceListener()
            }
        }
    }

    override suspend fun updateGame(game: RemoteGame) {
        updateGameValues(game.key, FirebaseGameMapper.roundUpdates(game))
    }

    private suspend fun updateGameValues(key: String, updates: Map<String, Any?>) {
        suspendCancellableCoroutine { continuation ->
            database.child(GAMES_NODE).child(key).updateChildren(updates)
                .addOnSuccessListener { if (continuation.isActive) continuation.resume(Unit) }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(logFailure("updateGame", error))
                }
        }
    }

    override suspend fun updatePlayerDiceSkin(game: RemoteGame, skin: DiceSkin) {
        val userId = Firebase.auth.currentUser?.uid ?: return
        val path = FirebaseGameMapper.diceSkinPath(game, userId) ?: return
        setGameValue(game.key, path, skin.storageId, "updatePlayerDiceSkin")
    }

    override suspend fun sendReaction(gameKey: String, reaction: UserReaction) {
        setGameValue(
            gameKey,
            "reaction",
            FirebaseGameMapper.reactionDictionary(reaction),
            "sendReaction",
        )
    }

    private suspend fun setGameValue(key: String, path: String, value: Any?, operation: String) {
        suspendCancellableCoroutine { continuation ->
            database.child(GAMES_NODE).child(key).child(path).setValue(value)
                .addOnSuccessListener { if (continuation.isActive) continuation.resume(Unit) }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(logFailure(operation, error))
                }
        }
    }

    private fun presence(gameKey: String): DatabaseReference? =
        Firebase.auth.currentUser?.uid?.let { userId ->
            database.child(GAMES_NODE).child(gameKey).child(ONLINE_PLAYER_IDS_NODE).child(userId)
        }

    private fun stopPresenceListener() {
        presenceListener?.let { connection.removeEventListener(it) }
        presenceListener = null
        presenceGameKey = null
    }

    private fun monitorPresence(key: String) {
        stopPresenceListener()
        val presence = presence(key) ?: return
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.getValue(Boolean::class.java) == true) {
                    presence.onDisconnect().setValue(false).addOnSuccessListener {
                        if (presenceListener === this) presence.setValue(true)
                    }.addOnFailureListener { logFailure("registerPresenceDisconnect", it) }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                logFailure("monitorPresence", error.toException())
            }
        }
        presenceListener = listener
        presenceGameKey = key
        connection.addValueEventListener(listener)
    }

    override suspend fun updatePlayerOnlineStatus(gameKey: String, isOnline: Boolean) {
        if (isOnline) {
            monitorPresence(gameKey)
        } else {
            stopPresenceListener()
            val presence = presence(gameKey) ?: return
            awaitTask("updatePlayerOnlineStatus", presence.setValue(false))
        }
    }

    override suspend fun saveGameResult(game: RemoteGame): FinishedGameSaveResult? {
        val achievementTurn = requireNotNull(game.achievementTurn)

        val response = callFunction(
            "finishGame",
            mapOf(
                "key" to game.key,
                "roundId" to achievementTurn.roundId,
                "turnNumber" to achievementTurn.number,
                "messagesToShow" to game.messagesToShow,
            ),
        ).asMap() ?: throw IllegalStateException("finishGame returned no result")

        val savedGame = FirebaseGameMapper.game(response["game"], game.key)
            ?: throw IllegalStateException("finishGame returned no game")
        return FinishedGameSaveResult(
            game = savedGame,
            newlyFinished = response["newlyFinished"] as? Boolean ?: false,
        )
    }

    override suspend fun deleteGame(key: String) {
        callKeyFunction("deleteGame", key)
    }

    override suspend fun leaveGame(key: String) {
        stopPresenceListener()
        try {
            callKeyFunction("leaveGame", key)
        } catch (error: Exception) {
            if (error !is CancellationException) monitorPresence(key)
            throw error
        }
        presence(key)?.onDisconnect()?.cancel()
    }

    override suspend fun returnToGame(key: String) {
        presence(key)?.let { awaitTask("registerPresenceDisconnect", it.onDisconnect().setValue(false)) }
        callKeyFunction("returnToGame", key)
        monitorPresence(key)
    }

    override suspend fun rematch(key: String, roundId: String) {
        callFunction("rematch", mapOf("key" to key, "roundId" to roundId))
    }

    override fun userGames(): Flow<List<RemoteGame>> {
        val userId = Firebase.auth.currentUser?.uid ?: return flow { error("Необходимо подключиться к мультиплееру") }

        return callbackFlow {
            val reference = database.child(GAMES_NODE)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val games = snapshot.children.mapNotNull { child ->
                        FirebaseGameMapper.game(child.value, child.key)
                            ?.takeIf { game -> game.players.any { it.user.id == userId } }
                    }
                    trySend(games)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(logFailure("userGames", error.toException()))
                }
            }
            reference.addValueEventListener(listener)
            awaitClose { reference.removeEventListener(listener) }
        }
    }
}
