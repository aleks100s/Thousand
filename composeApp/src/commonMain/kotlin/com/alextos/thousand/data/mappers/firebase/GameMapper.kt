package com.alextos.thousand.data.mappers.firebase

import com.alextos.thousand.domain.models.RemoteGameStatus
import com.alextos.thousand.domain.models.RemoteAchievementTurn
import com.alextos.thousand.domain.models.RemoteGame
import com.alextos.thousand.domain.models.UserReaction
import kotlin.time.Instant

object FirebaseGameMapper {
    fun roundUpdates(from: RemoteGame): Map<String, Any?> {
        val turn = requireNotNull(from.achievementTurn)
        val round = buildMap {
            put("progress", from.players.associate { it.id.toString() to it.toFirebaseProgressMap() })
            put("currentPlayerIndex", from.currentPlayerIndex)
            put("currentTurn", from.currentTurn.map { it.toFirebaseMap() })
            put("rollAbility", from.rollAbility.name)
            put("buttons", from.buttons.map { it.name })
            put("messagesToShow", from.messagesToShow)
            put("achievementTurn", turn.toFirebaseMap())
            from.currentRoll?.let { put("currentRoll", it.toFirebaseMap()) }
        }
        return mapOf(
            "rounds/${turn.roundId}" to round,
            "lastGameplayAt" to mapOf(".sv" to "timestamp"),
        )
    }

    fun diceSkinPath(game: RemoteGame, userId: String): String? =
        game.players.firstOrNull { it.user.id == userId }?.let { "players/${it.id}/diceSkin" }

    fun reactionDictionary(from: UserReaction): Map<String, Any> = from.toFirebaseMap()

    fun game(from: Any?, key: String?): RemoteGame? = from.asFirebaseMap()?.toFirebaseGame(key)
}

private fun Map<*, *>.toFirebaseGame(key: String?): RemoteGame? {
    val status = RemoteGameStatus.entries.firstOrNull { it.name == string("status") } ?: return null
    val roundId = string("roundId")
    val round = if (status == RemoteGameStatus.WAITING) {
        emptyMap<String, Any>()
    } else {
        val rounds = get("rounds").asFirebaseMap()
        rounds?.get(roundId).asFirebaseMap() ?: return null
    }
    val progress = round["progress"].asFirebaseKeyedMaps().toMap()
    val players = get("players").asFirebaseKeyedMaps().map { (slot, player) ->
        val stats = progress[slot].orEmpty()
        (player + stats).toFirebasePlayer(slotId = slot.toLongOrNull())
    }
    val currentPlayerIndex = round.int("currentPlayerIndex") ?: -1
    val finishedAt = long("finishedAt")?.takeIf { status == RemoteGameStatus.FINISHED }

    return RemoteGame(
        id = long("id") ?: 0L,
        settings = get("settings").asFirebaseMap().toFirebaseGameSettings(),
        players = players,
        host = string("host").orEmpty(),
        key = key.orEmpty(),
        lobbyCode = string("lobbyCode").orEmpty(),
        status = status,
        createdAt = long("createdAt")?.let(Instant::fromEpochMilliseconds),
        currentPlayerIndex = currentPlayerIndex,
        currentTurn = round["currentTurn"].asFirebaseMapList().map { it.toFirebaseDiceRoll() },
        currentRoll = round["currentRoll"].asFirebaseMap()?.toFirebaseDiceRoll(),
        rollAbility = round["rollAbility"].toFirebaseRollAbility(),
        buttons = round["buttons"].asFirebaseStringList().mapNotNull { it.toFirebaseGameButton() },
        messagesToShow = round["messagesToShow"].asFirebaseStringList(),
        reaction = get("reaction").toFirebaseUserReaction(),
        onlinePlayerIds = get("onlinePlayerIds").asFirebaseOnlinePlayerIds(),
        finishedAt = finishedAt?.let(Instant::fromEpochMilliseconds),
        lastGameplayAt = long("lastGameplayAt")?.let(Instant::fromEpochMilliseconds),
        achievementTurn = round["achievementTurn"].asFirebaseMap()
            ?.toAchievementTurn()
            ?.takeIf { it.roundId == roundId && it.nextPlayerIndex == currentPlayerIndex },
    )
}

private fun RemoteAchievementTurn.toFirebaseMap(): Map<String, Any> = buildMap {
    put("roundId", roundId)
    put("number", number)
    put("nextPlayerIndex", nextPlayerIndex)
    put("total", total)
    put("hasCompleteNumbering", hasCompleteNumbering)
    put("isRematch", isRematch)
    if (startedAt != null) {
        put("startedAt", startedAt.toEpochMilliseconds())
    } else if (number == 0) {
        put("startedAt", mapOf(".sv" to "timestamp"))
    }
    if (nextPlayerIndex == -1) put("finishedAt", mapOf(".sv" to "timestamp"))
    playerId?.let { put("playerId", it) }
    if (pitPlayerIds.isNotEmpty()) put("pitPlayerIds", pitPlayerIds.toList())
}

private fun Map<*, *>.toAchievementTurn(): RemoteAchievementTurn? {
    return RemoteAchievementTurn(
        roundId = string("roundId")?.takeIf { it.isNotBlank() } ?: return null,
        number = int("number")?.takeIf { it >= 0 } ?: return null,
        nextPlayerIndex = int("nextPlayerIndex") ?: return null,
        hasCompleteNumbering = boolean("hasCompleteNumbering", defaultValue = false),
        playerId = string("playerId"),
        total = int("total") ?: return null,
        startedAt = long("startedAt")?.let(Instant::fromEpochMilliseconds),
        isRematch = boolean("isRematch", false),
        pitPlayerIds = get("pitPlayerIds").asFirebaseStringList().toSet(),
    )
}

private fun Any?.asFirebaseOnlinePlayerIds(): Set<String> =
    asFirebaseMap()
        ?.entries
        ?.mapNotNull { entry ->
            val userId = entry.key as? String ?: return@mapNotNull null

            if (entry.value == true) {
                userId
            } else {
                null
            }
        }
        ?.toSet()
        ?: emptySet()

private fun UserReaction.toFirebaseMap(): Map<String, Any> =
    mapOf(
        "id" to id,
        "authorId" to authorId,
        "author" to author,
        "reaction" to reaction,
    )

private fun Any?.toFirebaseUserReaction(): UserReaction? =
    asFirebaseMap()?.let { reaction ->
        val reactionValue = reaction.string("reaction") ?: return@let null
        val id = reaction.string("id")

        if (id.isNullOrBlank()) {
            UserReaction(
                authorId = reaction.string("authorId").orEmpty(),
                author = reaction.string("author").orEmpty(),
                reaction = reactionValue,
            )
        } else {
            UserReaction(
                id = id,
                authorId = reaction.string("authorId").orEmpty(),
                author = reaction.string("author").orEmpty(),
                reaction = reactionValue,
            )
        }
    }
