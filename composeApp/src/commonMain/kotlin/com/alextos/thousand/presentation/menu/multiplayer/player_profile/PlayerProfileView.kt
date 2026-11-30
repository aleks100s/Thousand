package com.alextos.thousand.presentation.menu.multiplayer.player_profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.alextos.thousand.application.theme.AppBackground
import com.alextos.thousand.application.theme.AppColors
import com.alextos.thousand.application.theme.ThousandTheme
import com.alextos.thousand.common.Screen
import com.alextos.thousand.domain.models.User
import com.alextos.thousand.domain.models.PlayerAvatar
import com.alextos.thousand.domain.models.UserKind
import com.alextos.thousand.presentation.menu.achievements.AchievementCatalog
import com.alextos.thousand.presentation.menu.achievements.AchievementList
import com.alextos.thousand.presentation.components.PlayerAvatarView
import com.alextos.thousand.presentation.components.AppPanel

@Composable
fun PlayerProfileView(
    state: PlayerProfileState,
    onAction: (PlayerProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.user ?: User(id = "local-profile", name = "Игрок", kind = UserKind.MainUser)
    LazyColumn(
        modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "profile") {
            ProfileIdentityCard(profile)
        }
        item(key = "dice-skins") {
            DiceSkinCarousel(
                selection = state.diceSkins,
                enabled = !state.isDiceSkinSaving,
                saveFailed = state.diceSkinSaveFailed && state.rewardAchievement == null,
                onSelect = { onAction(PlayerProfileAction.SelectDiceSkin(it)) },
            )
        }
        item(key = "achievements-title") {
            Text(
                text = AchievementCatalog.titleWithProgress(state.diceSkins.achievements.keys),
                color = AppColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        item(key = "achievements") {
            AchievementList(state.diceSkins.achievements) {
                onAction(PlayerProfileAction.ShowAchievementReward(it))
            }
        }
    }
    state.rewardAchievement?.let { achievement ->
        DiceSkinRewardSheet(
            skin = achievement.diceSkinReward,
            active = state.diceSkins.active,
            isAvailable = achievement.diceSkinReward in state.diceSkins.available,
            isSaving = state.isDiceSkinSaving,
            saveFailed = state.diceSkinSaveFailed,
            onUse = { onAction(PlayerProfileAction.SelectDiceSkin(achievement.diceSkinReward)) },
            onDismiss = { onAction(PlayerProfileAction.HideAchievementReward) },
        )
    }
}

@Composable
private fun ProfileIdentityCard(user: User) {
    AppPanel(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PlayerAvatarView(user, size = 96.dp)
            Text(user.name, color = AppColors.TextPrimary, style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Preview
@Composable
internal fun PlayerProfilePreview() {
    ThousandTheme {
        AppBackground {
            Screen(Modifier, title = "Профиль игрока", goBack = {}, constrainListWidth = true) {
                PlayerProfileView(
                    state = PlayerProfileState(user = User("profile-preview", "Маша", UserKind.MainUser, avatar = PlayerAvatar.Female)),
                    onAction = {},
                    modifier = it,
                )
            }
        }
    }
}
