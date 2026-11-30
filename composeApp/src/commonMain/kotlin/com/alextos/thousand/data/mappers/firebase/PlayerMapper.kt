package com.alextos.thousand.data.mappers.firebase

import com.alextos.thousand.domain.models.Player
import com.alextos.thousand.domain.models.DiceSkin

object FirebasePlayerMapper {
    fun dictionary(from: Player): Map<String, Any> =
        from.toFirebaseMap()

    fun player(from: Any?): Player =
        from.asFirebaseMap().toFirebasePlayer()
}

internal fun Player.toFirebaseMap(): Map<String, Any> =
    toFirebaseProgressMap() + mapOf(
        "id" to id,
        "user" to user.toFirebaseMap(),
        "diceSkin" to diceSkin.storageId,
    )

internal fun Player.toFirebaseProgressMap(): Map<String, Any> =
    mapOf(
        "currentScore" to currentScore,
        "isWinner" to isWinner,
        "boltCount" to boltCount,
        "hasPassedStartLimit" to hasPassedStartLimit,
    )

internal fun Map<*, *>?.toFirebasePlayer(slotId: Long? = null): Player {
    val userMap = this?.get("user").asFirebaseMap()
    val user = userMap?.toFirebaseUser() ?: toFirebaseLobbyPlayer()

    return Player(
        id = slotId ?: long("id") ?: 0L,
        user = user,
        currentScore = int("currentScore") ?: 0,
        isWinner = boolean("isWinner", false),
        boltCount = int("boltCount") ?: 0,
        hasPassedStartLimit = boolean("hasPassedStartLimit", false),
        diceSkin = DiceSkin.fromStorageId(string("diceSkin")),
    )
}
