package com.alextos.thousand.presentation.menu.multiplayer.player_profile

import com.alextos.thousand.domain.models.AchievementId
import com.alextos.thousand.domain.models.DiceSkin

sealed interface PlayerProfileAction {
    data object ShowDeleteAccountDialog : PlayerProfileAction
    data object HideDeleteAccountDialog : PlayerProfileAction
    data object DeleteAccount : PlayerProfileAction
    data class ShowAchievementReward(val achievement: AchievementId) : PlayerProfileAction
    data object HideAchievementReward : PlayerProfileAction
    data class SelectDiceSkin(val skin: DiceSkin) : PlayerProfileAction
}
