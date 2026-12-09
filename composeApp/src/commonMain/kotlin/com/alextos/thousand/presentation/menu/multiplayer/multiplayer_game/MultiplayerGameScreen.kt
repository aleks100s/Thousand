package com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game

import com.alextos.thousand.presentation.components.AppButtonStyle
import com.alextos.thousand.presentation.components.AppButton
import com.alextos.thousand.presentation.components.AppBottomSheet as ModalBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alextos.thousand.presentation.components.GameMessageBubble
import com.alextos.thousand.presentation.components.GameReactionButton
import com.alextos.thousand.presentation.components.GameStandingsDialog
import com.alextos.thousand.presentation.components.GameView
import com.alextos.thousand.presentation.menu.play_game.components.GameSettingsSheet
import com.alextos.thousand.presentation.menu.game_rules.GameRulesContent
import com.alextos.thousand.presentation.menu.achievements.AchievementCapsuleInResultDialog
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerGameScreen(
    goBack: () -> Unit,
) {
    val viewModel: MultiplayerGameViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = remember { mutableStateListOf<GameMessageBubble>() }
    var nextMessageId by remember { mutableStateOf(0L) }
    var isRulesSheetVisible by remember { mutableStateOf(false) }
    var isSettingsSheetVisible by remember { mutableStateOf(false) }
    var isScoreVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun leaveGame() {
        viewModel.onAction(MultiplayerGameAction.LeaveGameScreen)
        goBack()
    }

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.onAction(MultiplayerGameAction.LeaveGameScreen)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MultiplayerGameEvent.ShowMessage -> {
                    messages.add(
                        GameMessageBubble(
                            id = nextMessageId++,
                            text = event.message,
                            isReply = false,
                            isReaction = event.isReaction,
                        )
                    )
                }
                is MultiplayerGameEvent.Error -> {
                    errorMessage = event.message
                }
            }
        }
    }

    if (state.error != null) {
        ModalBottomSheet(
            onDismissRequest = ::leaveGame
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error ?: "")

                AppButton(onClick = ::leaveGame) {
                    Text("Выйти в меню")
                }
            }
        }
    }

    errorMessage?.let { message ->
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                errorMessage = null
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )

                AppButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        errorMessage = null
                    },
                ) {
                    Text("Ok")
                }
            }
        }
    }

    val game = state.gameState.game
    GameView(
        modifier = Modifier,
        isManualInputEnabled = false,
        state = state.gameState,
        onAction = { action -> viewModel.onAction(MultiplayerGameAction.SendGameAction(action)) },
        onFinishGame = {},
        onRules = { isRulesSheetVisible = true },
        onSettings = game?.let { { isSettingsSheetVisible = true } },
        onScore = game?.let { { isScoreVisible = true } },
        onExit = ::leaveGame,
        messages = messages,
        onMessageDismiss = { messages.remove(it) },
    ) {
        GameReactionButton(
            reactions = MultiplayerGameReactions,
            enabled = game != null && state.isReactionButtonEnabled,
            onReaction = { reaction -> viewModel.onAction(MultiplayerGameAction.SendReaction(reaction)) },
        )
    }

    if (game != null && isScoreVisible) {
        GameStandingsDialog(game.players, onDismissRequest = { isScoreVisible = false })
    }

    if (isRulesSheetVisible) {
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                isRulesSheetVisible = false
            },
        ) {
            GameRulesContent(modifier = Modifier.fillMaxSize())
        }
    }

    if (isSettingsSheetVisible) {
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                isSettingsSheetVisible = false
            },
        ) {
            state.gameState.game?.settings?.let { settings ->
                GameSettingsSheet(
                    settings = settings,
                    isNotificationEnabled = state.isNotificationEnabled,
                    onNotificationEnabledChange = {
                        viewModel.onAction(MultiplayerGameAction.ToggleNotifications(it))
                    },
                )
            }
        }
    }

    state.gameResultSheet?.let { gameResultSheet ->
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                viewModel.onAction(MultiplayerGameAction.DismissGameResultSheet)
            },
        ) {
            AchievementCapsuleInResultDialog()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = if (gameResultSheet.isCurrentUser) "Победа" else "Поражение",
                    style = MaterialTheme.typography.titleLarge,
                )

                Text(
                    text = "Победил ${gameResultSheet.winnerName}",
                    style = MaterialTheme.typography.bodyMedium,
                )

                AppButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        viewModel.onAction(MultiplayerGameAction.Rematch)
                    },
                ) {
                    Text(if (gameResultSheet.isCurrentUser) "Сыграть еще раз" else "Реванш")
                }

                AppButton(style = AppButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = ::leaveGame,
                ) {
                    Text("Выйти из игры")
                }
            }
        }
    }

}

private val MultiplayerGameReactions = listOf("😆", "😡", "😢", "😮", "👋", "😑", "👍", "👎", "🔥")
