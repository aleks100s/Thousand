package com.alextos.thousand.domain.service

import com.alextos.thousand.domain.models.AchievementId
import com.alextos.thousand.domain.models.DiceSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

data class DiceSkinSelection(
    val achievements: Map<AchievementId, Instant> = emptyMap(),
    private val preferred: DiceSkin = DiceSkin.Standard,
) {
    val available = buildSet {
        add(DiceSkin.Standard)
        achievements.keys.forEach { add(it.diceSkinReward) }
    }
    val active = preferred.takeIf { it in available } ?: DiceSkin.Standard
}

class DiceSkinService(
    private val storage: StorageService,
    achievementService: AchievementService,
) {
    val selection: Flow<DiceSkinSelection> =
        combine(achievementService.unlockedAchievements, storage.selectedDiceSkin, ::DiceSkinSelection)

    suspend fun select(skin: DiceSkin) {
        val current = selection.first()
        if (skin in current.available && skin != current.active) storage.setDiceSkin(skin)
    }
}
