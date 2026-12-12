package com.alextos.thousand.presentation.menu.play_game

import com.alextos.thousand.presentation.components.AppBottomSheet as ModalBottomSheet
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alextos.thousand.domain.models.Game
import com.alextos.thousand.presentation.components.GameFinishEffect
import com.alextos.thousand.presentation.components.GameMessageBubble
import com.alextos.thousand.presentation.components.GameView
import com.alextos.thousand.presentation.menu.game_rules.GameRulesContent
import com.alextos.thousand.presentation.menu.play_game.components.GameSettingsSheet
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayGameScreen(
    onGoBack: () -> Unit,
    onScoreClick: (Game) -> Unit,
    onFinishGame: (Game) -> Unit
) {
    val viewModel: PlayGameViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = remember { mutableStateListOf<GameMessageBubble>() }
    var nextMessageId by remember { mutableStateOf(0L) }
    var isRulesSheetVisible by remember { mutableStateOf(false) }
    var isSettingsSheetVisible by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PlayGameEvent.ShowMessage -> {
                    messages.add(
                        GameMessageBubble(
                            id = nextMessageId++,
                            text = event.message,
                            isReply = event.isReply
                        )
                    )
                }
                is PlayGameEvent.FinishGame -> {
                    onFinishGame(event.game)
                }
            }
        }
    }

    val game = state.gameState.game
    GameView(
        modifier = Modifier,
        isManualInputEnabled = state.isManualInputEnabled,
        state = state.gameState,
        onAction = { action -> viewModel.onAction(PlayGameAction.SendGameAction(action)) },
        onFinishGame = { viewModel.onAction(PlayGameAction.FinishGame) },
        onRules = { isRulesSheetVisible = true },
        onSettings = game?.let { { isSettingsSheetVisible = true } },
        onScore = game?.takeIf { state.gameState.currentTurn.isEmpty() }?.let { { onScoreClick(it) } },
        onExit = onGoBack,
        messages = messages,
        onMessageDismiss = { messages.remove(it) },
    )
    if (game != null) {
        val winner = game.players.firstOrNull { it.isWinner }
        GameFinishEffect(isFinished = winner != null, isVictory = true, winnerName = winner?.user?.name)
    }

    if (isRulesSheetVisible) {
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                isRulesSheetVisible = false
            }
        ) {
            GameRulesContent(modifier = Modifier.fillMaxSize())
        }
    }

    if (isSettingsSheetVisible) {
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = {
                isSettingsSheetVisible = false
            }
        ) {
            state.gameState.game?.let { game ->
                GameSettingsSheet(
                    settings = game.settings,
                    isNotificationEnabled = state.isNotificationEnabled,
                    onNotificationEnabledChange = { isEnabled ->
                        viewModel.onAction(
                            PlayGameAction.SetNotificationEnabled(
                                isEnabled
                            )
                        )
                    },
                )
            }
        }
    }
}
