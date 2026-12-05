package com.alextos.thousand.application.analytics

import com.alextos.thousand.data.local.KeyValueStorage
import com.alextos.thousand.domain.models.AchievementId
import com.alextos.thousand.domain.models.Game
import com.alextos.thousand.domain.models.Lobby
import com.alextos.thousand.domain.models.RemoteGame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant

fun interface AnalyticsLogger {
    fun logEvent(name: String, parameters: Map<String, Any>)
}

class GameAnalytics(
    private val logger: AnalyticsLogger,
    private val storage: KeyValueStorage,
) {
    private val roundEventsMutex = Mutex()

    fun tutorialBegin() = logger.logEvent("tutorial_begin", emptyMap())

    fun tutorialComplete() = logger.logEvent("tutorial_complete", emptyMap())

    fun localGameStarted(game: Game, isRematch: Boolean) {
        logGameStarted(LOCAL, game.players.size, game.players.count { it.isBot() },
            game.settings.isVirtualDiceEnabled, isRematch)
    }

    fun localGameCompleted(game: Game, turnCount: Int) {
        val duration = game.finishedAt?.let { (it - game.startedAt).inWholeSeconds }
        logGameCompleted(LOCAL, game.players.size, duration, turnCount,
            game.players.firstOrNull { it.isMain() }?.isWinner)
    }

    suspend fun recordLocalTurn(gameId: Long) = withAnalyticsStorage {
        storage.saveLong("analytics_local_turn_$gameId", Clock.System.now().toEpochMilliseconds())
    }

    suspend fun localGameResumed(game: Game) {
        val lastPlayed = withAnalyticsStorage {
            storage.getLong("analytics_local_turn_${game.id}").first()
        }
        logGameResumed(LOCAL, lastPlayed?.let(Instant::fromEpochMilliseconds))
    }

    suspend fun onlineGameStarted(
        game: RemoteGame,
        accountId: String,
        isRematch: Boolean = game.achievementTurn?.isRematch == true,
    ) {
        oncePerRound("game_started", game, accountId) {
            logGameStarted(ONLINE, game.players.size, 0, virtualDice = true, isRematch = isRematch)
        }
    }

    suspend fun onlineGameCompleted(game: RemoteGame, accountId: String, observedInPlay: Boolean) {
        val player = game.players.firstOrNull { it.user.id == accountId } ?: return
        val round = game.achievementTurn
        val finishedAt = game.finishedAt ?: Clock.System.now()
        val duration = round?.startedAt?.let { (finishedAt - it).inWholeSeconds }
        if (!observedInPlay && withAnalyticsStorage {
                storage.getBoolean(roundEventKey("active", game, accountId)).first() != true &&
                    storage.getBoolean(roundEventKey("game_started", game, accountId)).first() != true
            } != false
        ) return

        oncePerRound("game_completed", game, accountId) {
            logGameCompleted(ONLINE, game.players.size, duration,
                round?.number?.takeIf { round.hasCompleteNumbering }, player.isWinner)
        }
    }

    suspend fun onlineGameResumed(game: RemoteGame, accountId: String) {
        withAnalyticsStorage { storage.saveBoolean(roundEventKey("active", game, accountId), true) }
        logGameResumed(ONLINE, game.lastGameplayAt)
    }

    fun lobbyCreated() = logger.logEvent("lobby_created", emptyMap())

    fun lobbyJoinAttempted(fromInvite: Boolean) =
        logger.logEvent("lobby_join_attempted", mapOf("join_source" to joinSource(fromInvite)))

    fun lobbyJoinResult(fromInvite: Boolean, failureReason: String? = null) =
        logger.logEvent("lobby_join_result", buildMap {
            put("join_source", joinSource(fromInvite))
            put("result", if (failureReason == null) "success" else "failure")
            failureReason?.let { put("failure_reason", it) }
        })

    fun lobbyGameStarted(lobby: Lobby) = logger.logEvent("lobby_game_started", buildMap {
        put("player_count", lobby.players.size)
        lobby.createdAt?.let { (Clock.System.now() - it).inWholeSeconds }
            ?.takeIf { it >= 0 }?.let { put("lobby_wait_sec", it) }
    })

    fun achievementUnlocked(achievement: AchievementId, online: Boolean) =
        logger.logEvent("unlock_achievement", mapOf(
            "achievement_id" to achievement.storageId,
            "game_mode" to if (online) ONLINE else LOCAL,
        ))

    private fun logGameStarted(
        mode: String,
        playerCount: Int,
        botCount: Int,
        virtualDice: Boolean,
        isRematch: Boolean,
    ) = logger.logEvent("game_started", mapOf(
        "game_mode" to mode,
        "player_count" to playerCount,
        "bot_count" to botCount,
        "dice_mode" to if (virtualDice) "virtual" else "physical",
        "is_rematch" to if (isRematch) 1 else 0,
    ))

    private fun logGameCompleted(
        mode: String,
        playerCount: Int,
        durationSeconds: Long?,
        turnCount: Int?,
        won: Boolean?,
    ) = logger.logEvent("game_completed", buildMap {
        put("game_mode", mode)
        put("player_count", playerCount)
        durationSeconds?.takeIf { it >= 0 }?.let { put("duration_sec", it) }
        turnCount?.let { put("turn_count", it) }
        won?.let { put("result", if (it) "win" else "loss") }
    })

    private fun logGameResumed(mode: String, lastPlayed: Instant?) =
        logger.logEvent("game_resumed", buildMap {
            put("game_mode", mode)
            lastPlayed?.let { (Clock.System.now() - it).inWholeDays }
                ?.takeIf { it >= 0 }?.let { put("days_since_last_play", it) }
        })

    private suspend fun oncePerRound(
        event: String,
        game: RemoteGame,
        accountId: String,
        log: () -> Unit,
    ) {
        val key = roundEventKey(event, game, accountId)
        roundEventsMutex.withLock {
            withAnalyticsStorage {
                if (storage.getBoolean(key).first() != true) {
                    storage.saveBoolean(key, true)
                    log()
                }
            }
        }
    }

    // IDs stay on the device and prevent duplicate events when a round is reopened.
    private fun roundEventKey(event: String, game: RemoteGame, accountId: String): String {
        val round = game.achievementTurn?.roundId ?: game.key
        return "analytics_${event}_${accountId}_$round"
    }

    private fun joinSource(fromInvite: Boolean) = if (fromInvite) "invite" else "code"

    private suspend fun <T> withAnalyticsStorage(block: suspend () -> T): T? =
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val LOCAL = "local"
        const val ONLINE = "online"
    }
}
