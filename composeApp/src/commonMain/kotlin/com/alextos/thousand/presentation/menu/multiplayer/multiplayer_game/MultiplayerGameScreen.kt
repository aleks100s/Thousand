package com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game

import com.alextos.thousand.presentation.components.AppButton
import com.alextos.thousand.presentation.components.AppBottomSheet as ModalBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alextos.thousand.application.theme.AppDimens
import com.alextos.thousand.presentation.components.GameFinishEffect
import com.alextos.thousand.presentation.components.GameMessageBubble
import com.alextos.thousand.presentation.components.GameReactionButton
import com.alextos.thousand.presentation.components.GameStandingsDialog
import com.alextos.thousand.presentation.components.GameView
import com.alextos.thousand.presentation.menu.play_game.components.GameSettingsSheet
import com.alextos.thousand.presentation.menu.game_rules.GameRulesContent
import com.alextos.thousand.presentation.menu.multiplayer.lobby.LobbyAction
import com.alextos.thousand.presentation.menu.multiplayer.lobby.LobbyContent
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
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
    var errorMessage by remember { mutableStateOf<MultiplayerGameEvent.Error?>(null) }
    var isDeleteConfirmationVisible by remember { mutableStateOf(false) }

    fun leaveGame() {
        viewModel.onAction(MultiplayerGameAction.LeaveGameScreen)
    }

    BackHandler(enabled = state.error == null && state.lobby?.isClosed != true, onBack = ::leaveGame)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                MultiplayerGameEvent.LeftGame -> goBack()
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
                    errorMessage = event
                }
            }
        }
    }

    if (state.error != null) {
        ModalBottomSheet(
            onDismissRequest = goBack
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error ?: "")

                AppButton(onClick = goBack) {
                    Text("Выйти в меню")
                }
            }
        }
    }

    errorMessage?.let { error ->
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
                    text = error.message,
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

    state.lobby?.let { lobby ->
        LobbyContent(lobby.copy(isLeaving = state.isLeaving), ::leaveGame) { action ->
            when (action) {
                LobbyAction.LeaveGame -> leaveGame()
                LobbyAction.StartGame -> viewModel.onAction(MultiplayerGameAction.StartGame)
            }
        }
        return
    }

    val game = state.gameState.game
    if (game != null) {
        GameFinishEffect(isFinished = state.result != null, isVictory = state.result?.isCurrentUserWinner == true)
    }
    state.result?.let { result ->
        MultiplayerGameResultsScreen(
            result = result,
            actionsEnabled = !state.isStartingRematch && !state.isLeaving,
            isStartingRematch = state.isStartingRematch,
            isLeaving = state.isLeaving,
            goBack = ::leaveGame,
            onRematch = { viewModel.onAction(MultiplayerGameAction.Rematch) },
        )
        return
    }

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
        isActionPending = state.isSavingAction || state.isLeaving,
        onDelete = if (state.isHost && !state.isLeaving) {
            { isDeleteConfirmationVisible = true }
        } else null,
        messages = messages,
        onMessageDismiss = { messages.remove(it) },
    ) {
        if (state.isSavingAction || state.isLeaving) {
            CircularProgressIndicator(modifier = Modifier.size(AppDimens.TouchTarget).padding(8.dp))
        }
        GameReactionButton(
            reactions = MultiplayerGameReactions,
            enabled = game != null && state.isReactionButtonEnabled,
            onReaction = { reaction -> viewModel.onAction(MultiplayerGameAction.SendReaction(reaction)) },
        )
    }

    if (isDeleteConfirmationVisible) {
        AlertDialog(
            onDismissRequest = { isDeleteConfirmationVisible = false },
            title = { Text("Удалить игру?") },
            text = { Text("Игра будет удалена для всех участников.") },
            confirmButton = {
                TextButton(onClick = {
                    isDeleteConfirmationVisible = false
                    viewModel.onAction(MultiplayerGameAction.DeleteGame)
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { isDeleteConfirmationVisible = false }) { Text("Отмена") }
            },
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
}

private val MultiplayerGameReactions = listOf("😆", "😡", "😢", "😮", "👋", "😑", "👍", "👎", "🔥")
