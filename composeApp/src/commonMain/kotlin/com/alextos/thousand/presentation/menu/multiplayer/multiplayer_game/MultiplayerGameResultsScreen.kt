package com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alextos.thousand.application.theme.AppColors
import com.alextos.thousand.presentation.components.appPanel
import com.alextos.thousand.common.Screen
import com.alextos.thousand.domain.models.Player
import com.alextos.thousand.presentation.components.AppButton
import com.alextos.thousand.presentation.components.AppButtonStyle
import com.alextos.thousand.presentation.components.PlayerAvatarView
import com.alextos.thousand.presentation.menu.achievements.AchievementCapsuleInResultDialog

@Composable
internal fun MultiplayerGameResultsScreen(
    result: MultiplayerGameResultUi,
    actionsEnabled: Boolean,
    isStartingRematch: Boolean,
    isLeaving: Boolean,
    goBack: () -> Unit,
    onRematch: () -> Unit,
) {
    Screen(
        modifier = Modifier,
        title = "Итоги игры",
        goBack = goBack,
        constrainListWidth = true,
    ) { modifier ->
        Column(
            modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = if (result.isCurrentUserWinner) "Победа" else "Поражение",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                item { AchievementCapsuleInResultDialog() }
                item {
                    Text("Победитель", style = MaterialTheme.typography.titleMedium)
                }
                item { ResultPlayerRow(result.winner) }
                if (result.otherPlayers.isNotEmpty()) {
                    item {
                        Text(
                            "Проигравшие",
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(result.otherPlayers, key = { it.id }) { ResultPlayerRow(it) }
                }
            }

            AppButton(Modifier.fillMaxWidth(), enabled = actionsEnabled, onClick = onRematch) {
                if (isStartingRematch) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Реванш")
            }
            AppButton(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                style = AppButtonStyle.Secondary,
                enabled = actionsEnabled,
                onClick = goBack,
            ) {
                if (isLeaving) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Выйти из игры")
            }
        }
    }
}

@Composable
private fun ResultPlayerRow(player: Player) {
    Row(
        modifier = Modifier.fillMaxWidth().appPanel().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatarView(player.user)
        Text(player.user.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(player.currentScore.toString(), color = AppColors.Accent, style = MaterialTheme.typography.titleLarge)
    }
}
