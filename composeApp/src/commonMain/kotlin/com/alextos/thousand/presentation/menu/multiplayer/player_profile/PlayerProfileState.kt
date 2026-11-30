package com.alextos.thousand.presentation.menu.multiplayer.player_profile

import com.alextos.thousand.domain.models.User
import com.alextos.thousand.domain.models.AchievementId
import com.alextos.thousand.domain.service.DiceSkinSelection

data class PlayerProfileState(
    val user: User? = null,
    val isDeleteAccountDialogVisible: Boolean = false,
    val isDeleteInProgress: Boolean = false,
    val deleteError: String? = null,
    val diceSkins: DiceSkinSelection = DiceSkinSelection(),
    val rewardAchievement: AchievementId? = null,
    val isDiceSkinSaving: Boolean = false,
    val diceSkinSaveFailed: Boolean = false,
)
