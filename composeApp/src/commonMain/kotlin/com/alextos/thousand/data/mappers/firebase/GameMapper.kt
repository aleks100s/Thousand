package com.alextos.thousand.data.mappers.firebase

import com.alextos.thousand.domain.models.Player
import com.alextos.thousand.domain.models.RemoteAchievementTurn
import com.alextos.thousand.domain.models.RemoteGame
import com.alextos.thousand.domain.models.UserReaction
import kotlin.time.Instant

object FirebaseGameMapper {
    fun dictionary(from: RemoteGame): Map<String, Any> = from.toFirebaseMap()

    fun creationDictionary(from: RemoteGame): Map<String, Any> =
        dictionary(from) + ("lobbyCode" to from.lobbyCode)

    fun playerUpdates(from: RemoteGame): Map<String, Any> = buildMap {
        // Update score fields without replacing a player's independently written skin.
        from.players.forEach { player ->
            val path = player.firebasePath
            player.toFirebaseProgressMap().forEach { (field, value) -> put("$path/$field", value) }
        }
    }

    fun diceSkinPath(game: RemoteGame, userId: String): String? =
        game.players.firstOrNull { it.user.id == userId }?.let { "${it.firebasePath}/diceSkin" }

    fun reactionDictionary(from: UserReaction): Map<String, Any> = from.toFirebaseMap()

    fun game(from: Any?, key: String?): RemoteGame? = from.asFirebaseMap()?.toFirebaseGame(key)
}

private val Player.firebasePath: String get() = "players/$id"

internal fun RemoteGame.toFirebaseMap(): Map<String, Any> =
    buildMap {
        put("lastGameplayAt", mapOf(".sv" to "timestamp"))
        put("id", id)
        put("settings", settings.toFirebaseMap())
        put("players", players.map { player -> player.toFirebaseMap() })
        put("host", host)
        put("memberIds", players.mapIndexed { index, player -> player.user.id to index.toString() }.toMap())
        put("currentTurn", currentTurn.map { roll -> roll.toFirebaseMap() })
        put("rollAbility", rollAbility.name)
        put("buttons", buttons.map { button -> button.name })
        put("messagesToShow", messagesToShow)
        put("currentPlayerIndex", currentPlayerIndex)
        put("onlinePlayerIds", onlinePlayerIds.associateWith { true })

        achievementTurn?.let { turn ->
            put("achievementTurn", turn.toFirebaseMap())
        }

        reaction?.let { reaction ->
            put("reaction", reaction.toFirebaseMap())
        }

        currentRoll?.let { roll ->
            put("currentRoll", roll.toFirebaseMap())
        }
    }

internal fun Map<*, *>.toFirebaseGame(key: String?): RemoteGame {
    val players = get("players").asFirebaseKeyedMaps().map { (slot, player) ->
        // Older iOS games stored the same player id in every slot.
        player.toFirebasePlayer(slotId = slot.toLongOrNull())
    }
    val currentPlayerIndex = int("currentPlayerIndex") ?: 0
    // Older clients can leave a previous finish timestamp behind after a rematch.
    val finishedAt = long("finishedAt")?.takeIf {
        currentPlayerIndex == -1 && it == long("lastGameplayAt")
    }

    return RemoteGame(
        id = long("id") ?: 0L,
        settings = get("settings").asFirebaseMap().toFirebaseGameSettings(),
        players = players,
        host = string("host").orEmpty(),
        key = key.orEmpty(),
        lobbyCode = string("lobbyCode").orEmpty(),
        currentPlayerIndex = currentPlayerIndex,
        currentTurn = get("currentTurn").asFirebaseMapList().map { roll -> roll.toFirebaseDiceRoll() },
        currentRoll = get("currentRoll").asFirebaseMap()?.toFirebaseDiceRoll(),
        rollAbility = get("rollAbility").toFirebaseRollAbility(),
        buttons = when (val value = get("buttons")) {
            is List<*> -> value.mapNotNull { item -> item.toFirebaseGameButton() }
            is Map<*, *> -> value.entries
                .sortedWith(
                    compareBy<Map.Entry<*, *>> { entry -> entry.key.toString().toIntOrNull() ?: Int.MAX_VALUE }
                        .thenBy { entry -> entry.key.toString() },
                )
                .mapNotNull { entry -> entry.value.toFirebaseGameButton() }
            else -> emptyList()
        },
        messagesToShow = get("messagesToShow").asFirebaseStringList(),
        reaction = get("reaction").toFirebaseUserReaction(),
        onlinePlayerIds = get("onlinePlayerIds").asFirebaseOnlinePlayerIds(),
        finishedAt = finishedAt?.let(Instant::fromEpochMilliseconds),
        lastGameplayAt = long("lastGameplayAt")?.let(Instant::fromEpochMilliseconds),
        achievementTurn = get("achievementTurn").asFirebaseMap()
            ?.takeIf { currentPlayerIndex >= 0 || (finishedAt != null && it.long("finishedAt") == finishedAt) }
            ?.toAchievementTurn()
            ?.takeIf { it.nextPlayerIndex == currentPlayerIndex },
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
