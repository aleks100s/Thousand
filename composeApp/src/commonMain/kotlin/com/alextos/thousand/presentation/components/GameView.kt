package com.alextos.thousand.presentation.components

import com.alextos.thousand.presentation.components.AppBottomSheet as ModalBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alextos.thousand.domain.usecase.game.TutorialNextAction
import com.alextos.thousand.domain.usecase.game.server.GameAction
import com.alextos.thousand.domain.usecase.game.server.GameState
import com.alextos.thousand.domain.models.DiceRoll
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.GameButton
import com.alextos.thousand.presentation.menu.play_game.components.ManualDiceInputView
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alextos.thousand.application.theme.AppDimens
import com.alextos.thousand.domain.service.DiceSkinService
import com.alextos.thousand.domain.service.DiceSkinSelection
import com.alextos.thousand.presentation.components.dice.DiceSceneBounds
import com.alextos.thousand.presentation.components.dice.DiceSceneConfiguration
import com.alextos.thousand.presentation.components.dice.DiceSceneCoordinator
import com.alextos.thousand.presentation.components.dice.DiceScenePhase
import com.alextos.thousand.presentation.components.dice.DiceSceneSurface
import com.alextos.thousand.presentation.components.dice.DiceSceneHeader
import com.alextos.thousand.presentation.components.dice.DiceSceneEvent
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameView(
    modifier: Modifier,
    isManualInputEnabled: Boolean,
    state: GameState,
    onAction: (GameAction) -> Unit,
    onFinishGame: () -> Unit,
    onRules: () -> Unit,
    onSettings: (() -> Unit)?,
    onScore: (() -> Unit)?,
    onExit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    isActionPending: Boolean = false,
    messages: List<GameMessageBubble> = emptyList(),
    onMessageDismiss: (GameMessageBubble) -> Unit = {},
    controls: @Composable ColumnScope.() -> Unit = {},
) {
    if (state.game == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator()
        }
        return
    }
    val isAnimated = isManualInputEnabled.not() || state.currentPlayer?.isBot() == true
    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
    val safeTop = safeDrawing.calculateTopPadding()
    val controlsRightPadding = safeDrawing.calculateRightPadding(LocalLayoutDirection.current) + 8.dp
    val latestAction = rememberUpdatedState(onAction)
    val coordinator = remember { DiceSceneCoordinator { latestAction.value(GameAction.FinishRoll) } }
    val presentation by coordinator.state.collectAsState()
    val player = state.currentPlayer
    val skin = if (!state.isOnlineGame && player?.isMain() == true) {
        val selection by koinInject<DiceSkinService>().selection.collectAsStateWithLifecycle(initialValue = DiceSkinSelection())
        selection.active
    } else {
        player?.diceSkin ?: DiceSkin.Standard
    }
    var headerAnimating by remember { mutableStateOf(false) }
    LaunchedEffect(headerAnimating, presentation.active, presentation.phase) {
        if (!presentation.active || presentation.phase == DiceScenePhase.Error) headerAnimating = false
        else if (headerAnimating) {
            delay(2_000)
            headerAnimating = false
            coordinator.fail()
        }
    }
    LaunchedEffect(state.game.id, state.currentPlayer?.user?.id, state.currentTurn, state.currentRoll, isAnimated) {
        coordinator.acceptSnapshot(state, isAnimated)
    }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    var historyHeight by remember { mutableStateOf(0) }
    var buttonsHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val margin = with(density) { 16.dp.toPx() }
    val wideLayout = with(density) { fieldSize.width.toDp() >= AppDimens.WideLayoutMinWidth }
    val headerBottom = safeTop + if (wideLayout) 100.dp else 122.dp
    val height = fieldSize.height.coerceAtLeast(1).toFloat()
    val width = fieldSize.width.coerceAtLeast(1).toFloat()
    val top = (with(density) { headerBottom.toPx() } + (if (state.currentTurn.size > 1) historyHeight else 0) + margin) / height
    val bottom = (height - buttonsHeight - margin) / height
    val bounds = DiceSceneBounds(
        left = (margin / width).coerceIn(0f, .4f),
        top = top.coerceIn(0f, .85f),
        right = (1f - margin / width).coerceIn(.6f, 1f),
        bottom = bottom.coerceIn((top + .05f).coerceAtMost(.9f), 1f),
    )
    val color = MaterialTheme.colorScheme.surfaceVariant.toArgb().toUInt().toString(16).padStart(8, '0').takeLast(6)
    val sceneConfiguration = DiceSceneConfiguration(
        presentation.request, "#$color", bounds, presentation.active,
        isOpponentTurn = if (state.isOnlineGame) state.isOpponentTurn else state.currentPlayer?.isMain() == false,
        header = DiceSceneHeader.from(state, false),
        isTutorial = state.isTutorial,
        gameFinished = state.game.isFinished(),
        messages = messages,
        safeTopInset = safeTop.value,
        notificationsRightInset = (controlsRightPadding + AppDimens.TouchTarget + 8.dp).value,
        turnScore = state.currentTurn.sumOf { it.result },
        advice = state.tutorialAdvice.takeIf { presentation.showResult && !headerAnimating },
        skin = skin,
    )
    Box(modifier.fillMaxSize().onSizeChanged { fieldSize = it }, contentAlignment = Alignment.Center) {
        DiceSceneSurface(
            coordinator, presentation,
            sceneConfiguration,
            Modifier.fillMaxSize().semantics {
                if (presentation.showResult) {
                    contentDescription = listOfNotNull(
                        state.currentRoll?.dice?.joinToString(", ") { it.value.value.toString() },
                        presentation.request?.scoreText,
                        sceneConfiguration.promptText.takeIf { it.isNotBlank() },
                    ).joinToString(". ")
                }
            },
            onSceneEvent = { event ->
                when (event) {
                    is DiceSceneEvent.PlayerSelected -> Unit
                    is DiceSceneEvent.HeaderAnimation -> headerAnimating = event.running
                    is DiceSceneEvent.MessageDismissed -> messages.find { it.id.toString() == event.messageId }?.let(onMessageDismiss)
                    else -> Unit
                }
            },
        )
        if (presentation.phase == DiceScenePhase.Error) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Не удалось загрузить игровую сцену", textAlign = TextAlign.Center)
                AppButton(onClick = onExit) {
                    Text("Выйти из игры")
                }
            }
            return@Box
        }
        Column(
            modifier = Modifier.align(AbsoluteAlignment.TopRight)
                .zIndex(1f)
                .absolutePadding(top = headerBottom + 8.dp, right = controlsRightPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (presentation.ready) {
                controls()
                GameMenuButton(onRules, onSettings, onScore, onExit, onDelete)
            }
        }
        if (!presentation.ready) {
            LoadingIndicator()
            return@Box
        }
        if (state.currentTurn.size > 1) {
            TurnHistoryView(
                Modifier.align(Alignment.TopStart).padding(top = headerBottom).onSizeChanged { historyHeight = it.height }.padding(16.dp),
                state.currentTurn,
                skin,
            )
        }
        val showActions = presentation.actionsEnabled && !headerAnimating && presentation.currentTurn == state.currentTurn
        ButtonsView(
            Modifier.align(Alignment.BottomCenter)
                .onSizeChanged { buttonsHeight = it.height }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .alpha(if (showActions) 1f else 0f)
                .then(if (showActions) Modifier else Modifier.clearAndSetSemantics {}),
            state, isManualInputEnabled,
            skin = skin,
            onAction = { action ->
                if (action == GameAction.FinishTurn) coordinator.clearCompletedRoll()
                onAction(action)
            },
            onFinishGame = onFinishGame,
            actionsEnabled = showActions && !isActionPending,
        )
    }
}

@Composable
private fun TurnHistoryView(
    modifier: Modifier,
    turn: List<DiceRoll>,
    skin: DiceSkin,
) {
    val rolls = remember(turn) {
        turn.dropLast(1)
    }

    Column(modifier) {
        rolls.forEach { roll ->
            RollHistoryView(roll, skin)
        }

        HorizontalDivider(Modifier.width(80.dp), color = Color(0xFF402919))

        Text(rolls.sumOf { it.result }.toString(), color = Color(0xFF402919))
    }
}

@Composable
private fun RollHistoryView(roll: DiceRoll, skin: DiceSkin) {
    Row {
        roll.dice.forEach { die ->
            SingleDieView(Modifier.size(16.dp), die.value, skin)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
private fun ButtonsView(
    modifier: Modifier,
    state: GameState,
    isManualInputEnabled: Boolean,
    skin: DiceSkin,
    onAction: (GameAction) -> Unit,
    onFinishGame: () -> Unit,
    actionsEnabled: Boolean,
) {
    var isManualInputShown by remember { mutableStateOf(false) }
    val shouldUseManualInput = isManualInputEnabled && state.isTutorial.not()
    val tutorialNextAction = state.tutorialNextAction
    val isFinishTurnEnabled = if (state.isTutorial && tutorialNextAction != null) tutorialNextAction == TutorialNextAction.FinishTurn else true
    val isRollEnabled = if (state.isTutorial && tutorialNextAction != null) tutorialNextAction == TutorialNextAction.Reroll else true

    if (isManualInputShown) {
        ModalBottomSheet(
            onDismissRequest = {
                isManualInputShown = false
            }
        ) {
            ManualDiceInputView(
                count = state.rollAbility.count,
                skin = skin,
            ) {
                isManualInputShown = false
                onAction(GameAction.ApplyRoll(it))
            }
        }
    }

    Column(
        modifier = modifier.padding(16.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 400.dp * state.buttons.size + 12.dp * (state.buttons.size - 1).coerceAtLeast(0))
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.buttons.forEach { button ->
                when (button) {
                    GameButton.FINISH_GAME -> {
                        AppButton(
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                            enabled = actionsEnabled,
                            onClick = {
                                onFinishGame()
                            },
                        ) {
                            Text("Закончить игру")
                        }
                    }
                    GameButton.FINISH_TURN -> {
                        AppButton(
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                            enabled = actionsEnabled && isFinishTurnEnabled,
                            onClick = {
                                onAction(GameAction.FinishTurn)
                            },
                        ) {
                            Text("Закончить ход")
                        }
                    }
                    GameButton.ROLL_THE_DICE -> {
                        AppButton(
                            style = AppButtonStyle.Primary,
                            modifier = Modifier.weight(1f),
                            enabled = actionsEnabled && isRollEnabled,
                            onClick = {
                                if (shouldUseManualInput) {
                                    isManualInputShown = true
                                } else {
                                    onAction(GameAction.RollDice)
                                }
                            },
                        ) {
                            Text("Бросить кубики")
                        }
                    }
                    GameButton.ROLL_AGAIN -> {
                        AppButton(
                            style = AppButtonStyle.Primary,
                            modifier = Modifier.weight(1f),
                            enabled = actionsEnabled && isRollEnabled,
                            onClick = {
                                if (shouldUseManualInput) {
                                    isManualInputShown = true
                                } else {
                                    onAction(GameAction.RollDice)
                                }
                            },
                        ) {
                            Text("Перебросить (${state.rollAbility.count})")
                        }
                    }
                    GameButton.BOT_TURN -> {
                        AppButton(
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                            enabled = actionsEnabled,
                            onClick = {
                                onAction(GameAction.BotTurn)
                            },
                        ) {
                            Text("Ход оппонента")
                        }
                    }
                }
            }
        }
    }
}
