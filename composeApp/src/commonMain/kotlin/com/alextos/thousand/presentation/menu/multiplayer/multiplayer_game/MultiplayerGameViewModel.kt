package com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alextos.thousand.application.analytics.GameAnalytics
import com.alextos.thousand.domain.models.GameButton
import com.alextos.thousand.domain.models.DiceRoll
import com.alextos.thousand.domain.models.Die
import com.alextos.thousand.domain.models.Game
import com.alextos.thousand.domain.models.RemoteGame
import com.alextos.thousand.domain.models.RemoteGameStatus
import com.alextos.thousand.domain.models.RollAbility
import com.alextos.thousand.domain.models.Turn
import com.alextos.thousand.domain.models.UserReaction
import com.alextos.thousand.domain.repository.LobbyNotFoundException
import com.alextos.thousand.domain.repository.MultiplayerRepository
import com.alextos.thousand.domain.service.GamePresenceObserver
import com.alextos.thousand.domain.service.GamePresenceObserverDelegate
import com.alextos.thousand.domain.service.AchievementService
import com.alextos.thousand.domain.service.DiceSkinService
import com.alextos.thousand.domain.service.NativeAccountService
import com.alextos.thousand.domain.service.ShakeDeviceObserver
import com.alextos.thousand.domain.service.ShakeDeviceObserverDelegate
import com.alextos.thousand.domain.usecase.game.CalculateDiceRollScoreUseCase
import com.alextos.thousand.domain.usecase.game.DetermineAvailableButtonsUseCase
import com.alextos.thousand.domain.usecase.game.FinishRemoteGameUseCase
import com.alextos.thousand.domain.usecase.game.FormatTurnEffectUseCase
import com.alextos.thousand.domain.usecase.game.RollTheDiceUseCase
import com.alextos.thousand.domain.usecase.game.SaveTurnUseCase
import com.alextos.thousand.domain.usecase.game.crud.UpdateGameUseCase
import com.alextos.thousand.domain.usecase.game.server.GameAction
import com.alextos.thousand.domain.usecase.game.server.GameState
import com.alextos.thousand.domain.usecase.game.server.GameStatus
import com.alextos.thousand.domain.usecase.user.GetAllUsersUseCase
import com.alextos.thousand.domain.models.UserKind
import com.alextos.thousand.presentation.menu.multiplayer.MultiplayerRoute
import com.alextos.thousand.presentation.menu.multiplayer.lobby.LobbyState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MultiplayerGameViewModel(
    savedStateHandle: SavedStateHandle,
    private val shakeDeviceObserver: ShakeDeviceObserver,
    private val gamePresenceObserver: GamePresenceObserver,
    private val accountService: NativeAccountService,
    private val multiplayerRepository: MultiplayerRepository,
    private val rollTheDice: RollTheDiceUseCase,
    private val calculateDiceRollScore: CalculateDiceRollScoreUseCase,
    private val determineAvailableButtons: DetermineAvailableButtonsUseCase,
    private val saveTurn: SaveTurnUseCase,
    private val formatTurnEffect: FormatTurnEffectUseCase,
    private val updateGame: UpdateGameUseCase,
    private val finishRemoteGame: FinishRemoteGameUseCase,
    private val achievementService: AchievementService,
    private val diceSkinService: DiceSkinService,
    private val getAllUsersUseCase: GetAllUsersUseCase,
    private val analytics: GameAnalytics,
) : ViewModel(), ShakeDeviceObserverDelegate, GamePresenceObserverDelegate {
    private val gameId = savedStateHandle.toRoute<MultiplayerRoute.Game>().key

    private val _state = MutableStateFlow(MultiplayerGameState(gameCode = gameId))
    val state: StateFlow<MultiplayerGameState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<MultiplayerGameEvent>()
    val events = _events.asSharedFlow()

    private var rollBlocked = false
    private var remoteGame: RemoteGame? = null
    private var pendingGameFinish: RemoteGame? = null
    private var hasReturned = false
    private var isUserAwayFromGame = false
    private var isDeletingGame = false
    private val shownReactionIds = mutableSetOf<String>()

    init {
        shakeDeviceObserver.delegate = this
        gamePresenceObserver.delegate = this
        observeGame()
    }

    private fun observeGame() {
        _state.update { it.copy(error = null) }
        viewModelScope.launch {
            multiplayerRepository.observeGame(gameId)
                .catch { error ->
                    if (isDeletingGame && error is LobbyNotFoundException) return@catch
                    _state.update { state ->
                        val lobby = state.lobby
                        if (error is LobbyNotFoundException && lobby != null) {
                            state.copy(lobby = lobby.copy(isClosed = true))
                        } else {
                            state.copy(error = error.message ?: "Не удалось открыть игру")
                        }
                    }
                }
                .collect { game ->
                    val previous = remoteGame
                    if (game.status == RemoteGameStatus.WAITING) {
                        remoteGame = game
                        _state.update {
                            it.copy(
                                lobby = LobbyState(
                                    lobbyId = game.displayCode,
                                    gameSettings = game.settings,
                                    players = game.players.map { player -> player.user },
                                    hostId = game.host,
                                    isHost = game.host == accountService.userId.value,
                                    isStarting = it.lobby?.isStarting == true,
                                ),
                            )
                        }
                        return@collect
                    }
                    if (!hasReturned) {
                        try {
                            multiplayerRepository.returnToGame(gameId)
                            hasReturned = true
                            if (isUserAwayFromGame) updateCurrentUserPresence(false)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            _state.update { it.copy(error = error.message ?: "Не удалось войти в игру") }
                            return@collect
                        }
                    }
                    showMessagesIfNeeded(previous, game)
                    showReactionIfNeeded(game.reaction)
                    handleGameUpdate(game)
                    val enteredGame = previous == null || previous.status == RemoteGameStatus.WAITING
                    if (enteredGame || previous.status == RemoteGameStatus.FINISHED) {
                        viewModelScope.launch { publishDiceSkin() }
                    }
                    if (previous?.status == RemoteGameStatus.WAITING && game.host == accountService.userId.value) {
                        analytics.lobbyGameStarted(game)
                    }
                    trackObservedGame(previous, game)
                    checkObservedAchievements(previous, game)
                }
        }
    }

    override fun deviceDidShake() {
        val isCurrentUser = accountService.userId.value == remoteGame?.currentPlayer()?.user?.id
        if (isCurrentUser) {
            rollDice()
        }
    }

    override fun userDidLeaveGame() {
        if (isUserAwayFromGame) {
            return
        }

        isUserAwayFromGame = true
        if (hasReturned && !state.value.isLeaving) updateCurrentUserPresence(isOnline = false)
    }

    override fun userDidReturnToGame() {
        if (isUserAwayFromGame.not()) {
            return
        }

        isUserAwayFromGame = false
        if (hasReturned && !state.value.isLeaving) {
            updateCurrentUserPresence(isOnline = true)
            viewModelScope.launch { publishDiceSkin() }
        }
    }

    override fun onCleared() {
        if (gamePresenceObserver.delegate === this) {
            gamePresenceObserver.delegate = null
        }
        if (shakeDeviceObserver.delegate === this) shakeDeviceObserver.delegate = null
        super.onCleared()
    }

    fun onAction(action: MultiplayerGameAction) {
        when (action) {
            MultiplayerGameAction.Rematch -> rematch()
            MultiplayerGameAction.StartGame -> startGame()
            MultiplayerGameAction.LeaveGameScreen -> leaveGame()
            MultiplayerGameAction.DeleteGame -> deleteGame()
            is MultiplayerGameAction.SendGameAction -> reduceGameAction(action.action)
            is MultiplayerGameAction.SendReaction -> sendReaction(action.reaction)
            is MultiplayerGameAction.ToggleNotifications -> toggleNotifications(action.isEnabled)
        }
    }

    private fun showMessagesIfNeeded(previous: RemoteGame?, game: RemoteGame) {
        val messages = game.messagesToShow
        if (messages.isEmpty() || !state.value.isNotificationEnabled) return

        val previousTurn = previous?.achievementTurn
        val completedTurn = game.achievementTurn
        val isNewTurn = previousTurn != null && completedTurn != null &&
            (previousTurn.roundId != completedTurn.roundId || previousTurn.number != completedTurn.number)
        if (previous?.messagesToShow == messages && previous.currentPlayerIndex == game.currentPlayerIndex && !isNewTurn) return

        viewModelScope.launch {
            messages.forEach { message ->
                _events.emit(MultiplayerGameEvent.ShowMessage(message))
            }
        }
    }

    private fun showReactionIfNeeded(reaction: UserReaction?) {
        val reaction = reaction ?: return

        if (shownReactionIds.add(reaction.id).not()) {
            return
        }

        viewModelScope.launch {
            _events.emit(MultiplayerGameEvent.ShowMessage("${reaction.author}: ${reaction.reaction}", isReaction = true))
        }
    }

    private fun handleGameUpdate(game: RemoteGame) {
        val previous = remoteGame
        if (previous?.currentTurn != game.currentTurn || previous.currentPlayer()?.user?.id != game.currentPlayer()?.user?.id) {
            rollBlocked = game.currentRoll != null
        }
        remoteGame = game
        _state.update {
            it.copy(
                isHost = game.host == accountService.userId.value,
                gameCode = game.displayCode,
                gameState = mapToGameState(game),
                lobby = null,
                result = game.results(),
                error = null,
            )
        }
    }

    private fun mapToGameState(game: RemoteGame): GameState {
        val currentPlayer = game.currentPlayer()
        val isCurrentUser = accountService.userId.value == currentPlayer?.user?.id
        return GameState(
            isLoading = false,
            game = Game(
                id = game.id,
                settings = game.settings,
                players = game.players,
            ),
            currentPlayer = currentPlayer,
            currentTurn = game.currentTurn,
            currentRoll = game.currentRoll,
            rollAbility = if (isCurrentUser) game.rollAbility else RollAbility.UNAVAILABLE,
            buttons = if (isCurrentUser) game.buttons else emptyList(),
            isOnlineGame = true,
            isOpponentTurn = !isCurrentUser,
            onlinePlayerIds = game.onlinePlayerIds,
            reactionsByAuthorId = game.reaction?.takeIf { reaction ->
                reaction.authorId.isNotBlank()
            }?.let { reaction ->
                mapOf(reaction.authorId to reaction)
            } ?: emptyMap(),
        )
    }

    private fun updateCurrentUserPresence(isOnline: Boolean) {
        viewModelScope.launch {
            try {
                multiplayerRepository.updatePlayerOnlineStatus(
                    gameKey = gameId,
                    isOnline = isOnline,
                )
            } catch (e: Exception) {
                _events.emit(MultiplayerGameEvent.Error(e.message ?: "Ошибка при обновлении статуса игрока"))
            }
        }
    }

    private suspend fun publishDiceSkin() {
        val game = remoteGame ?: return
        if (game.status != RemoteGameStatus.IN_PROGRESS) return
        val player = game.players.firstOrNull { it.user.id == accountService.userId.value } ?: return

        try {
            val skin = diceSkinService.selection.first().active
            if (skin != player.diceSkin) {
                multiplayerRepository.updatePlayerDiceSkin(game, skin)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Retry on the next roll or return to the game.
        }
    }

    private fun RemoteGame.results(): MultiplayerGameResultUi? {
        if (!isFinished()) return null
        val winner = players.firstOrNull { it.isWinner } ?: return null
        return MultiplayerGameResultUi(
            winner = winner,
            otherPlayers = players.filterNot { it.isWinner }.sortedByDescending { it.currentScore },
            isCurrentUserWinner = winner.user.id == accountService.userId.value,
        )
    }

    private fun startGame() {
        val lobby = state.value.lobby ?: return
        if (!lobby.isStartButtonEnabled || state.value.isLeaving) return
        _state.update { it.copy(lobby = lobby.copy(isStarting = true)) }
        viewModelScope.launch {
            try {
                multiplayerRepository.startGame(gameId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(lobby = it.lobby?.copy(isStarting = false)) }
                _events.emit(MultiplayerGameEvent.Error(error.message ?: "Не удалось начать игру"))
            }
        }
    }

    private fun leaveGame() {
        if (state.value.isLeaving || state.value.lobby?.isStarting == true) return
        _state.update { it.copy(isLeaving = true) }
        viewModelScope.launch {
            try {
                val game = remoteGame
                if (state.value.error == null && state.value.lobby?.isClosed != true && game != null) {
                    if (game.status == RemoteGameStatus.WAITING) {
                        multiplayerRepository.disconnectFromLobby(gameId)
                    } else {
                        multiplayerRepository.leaveGame(gameId)
                    }
                }
                _events.emit(MultiplayerGameEvent.LeftGame)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(MultiplayerGameEvent.Error(error.message ?: "Не удалось выйти из игры"))
            } finally {
                _state.update { it.copy(isLeaving = false) }
            }
        }
    }

    private fun deleteGame() {
        if (!state.value.isHost || state.value.isLeaving) return
        isDeletingGame = true
        _state.update { it.copy(isLeaving = true) }
        viewModelScope.launch {
            try {
                multiplayerRepository.deleteGame(gameId)
                _events.emit(MultiplayerGameEvent.LeftGame)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(MultiplayerGameEvent.Error(error.message ?: "Не удалось удалить игру"))
            } finally {
                isDeletingGame = false
                _state.update { it.copy(isLeaving = false) }
            }
        }
    }

    private fun rematch() {
        val game = remoteGame ?: return
        val roundId = game.achievementTurn?.roundId ?: return
        if (!game.isFinished() || state.value.isStartingRematch || state.value.isLeaving) return
        _state.update { it.copy(isStartingRematch = true) }
        viewModelScope.launch {
            try {
                multiplayerRepository.rematch(gameId, roundId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.emit(MultiplayerGameEvent.Error(error.message ?: "Не удалось начать реванш"))
            } finally {
                _state.update { it.copy(isStartingRematch = false) }
            }
        }
    }

    private fun reduceGameAction(action: GameAction) {
        when (action) {
            GameAction.RollDice -> rollDice()
            is GameAction.ApplyRoll -> applyDiceRoll(action.dice)
            GameAction.FinishRoll -> finishRoll()
            GameAction.FinishTurn -> {
                if (state.value.isSavingAction || state.value.isLeaving || rollBlocked) return
                _state.update { it.copy(isSavingAction = true) }
                viewModelScope.launch {
                    try {
                        finishTurn()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        _events.emit(MultiplayerGameEvent.Error(error.message ?: "Не удалось завершить ход"))
                    } finally {
                        _state.update { it.copy(isSavingAction = false) }
                    }
                }
            }
            GameAction.BotTurn -> Unit
        }
    }

    private fun rollDice() {
        viewModelScope.launch {
            if (!state.value.isSavingAction && state.value.gameState.rollAbility != RollAbility.UNAVAILABLE && rollBlocked.not()) {
                val count = state.value.gameState.rollAbility.count
                applyDiceRoll(rollTheDice(count))
            }
        }
    }

    private fun applyDiceRoll(dice: List<Die>) {
        if (state.value.isLeaving || state.value.isSavingAction || pendingGameFinish != null || rollBlocked || state.value.gameState.rollAbility == RollAbility.UNAVAILABLE) return
        val rawResult = calculateDiceRollScore(dice)
        val currentPlayer = remoteGame?.currentPlayer() ?: return
        val roll = DiceRoll(
            dice = dice,
            result = rawResult.score,
        )
        val currentTurn = state.value.gameState.currentTurn.toMutableList()
        currentTurn.add(roll)
        rollBlocked = true
        val newGame = remoteGame?.copy(
            currentTurn = currentTurn,
            currentRoll = roll,
            rollAbility = rawResult.rerollAbility,
            buttons = determineAvailableButtons(
                currentPlayer,
                isFirstRoll = false,
                isGameOver = false,
                rollAbility = rawResult.rerollAbility,
                isTutorial = false
            ),
            messagesToShow = emptyList()
        ) ?: return

        _state.update { it.copy(isSavingAction = true) }
        viewModelScope.launch {
            try {
                publishDiceSkin()
                multiplayerRepository.updateGame(newGame)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                rollBlocked = false
                _events.emit(MultiplayerGameEvent.Error(e.message ?: "Ошибка при обновлении игры"))
                return@launch
            } finally {
                _state.update { it.copy(isSavingAction = false) }
            }
            checkAchievements { accountId ->
                achievementService.onOnlineRollSaved(currentPlayer.user.id, accountId, roll, currentTurn.size)
            }
        }
    }

    private fun finishRoll() {
        rollBlocked = false
    }

    private suspend fun finishTurn() {
        if (state.value.isLeaving || pendingGameFinish != null || rollBlocked || GameButton.FINISH_TURN !in state.value.gameState.buttons) return
        val remoteGame = remoteGame ?: return
        val game = Game(settings = remoteGame.settings, players = remoteGame.players.map { it.copy() })
        val player = game.players.getOrNull(remoteGame.currentPlayerIndex) ?: return

        val turn = saveTurn(
            currentPlayer = player,
            rolls = state.value.gameState.currentTurn,
            game = game,
            skipSaving = true,
        )

        val messages = turn.effects.map { effect ->
            formatTurnEffect(effect, player, isTutorial = false)
        }

        when (updateGame(game, turn, skipSaving = true)) {
            GameStatus.ONGOING -> continueGame(game, messages, turn)
            GameStatus.FINISHED -> finishGame(messages, turn)
        }
    }

    private suspend fun continueGame(game: Game, messages: List<String>, turn: Turn) {
        val remoteGame = remoteGame ?: return
        val nextPlayerIndex = (remoteGame.currentPlayerIndex + 1) % remoteGame.players.count()
        val newGame = remoteGame.copy(
            players = game.players,
            currentPlayerIndex = nextPlayerIndex,
            currentTurn = emptyList(),
            currentRoll = null,
            rollAbility = RollAbility.REQUIRED,
            buttons = determineAvailableButtons(
                game.players.getOrNull(nextPlayerIndex),
                isFirstRoll = true,
                isGameOver = false,
                rollAbility = RollAbility.REQUIRED,
                isTutorial = false
            ),
            messagesToShow = messages,
            reaction = null,
        )
        val completedGame = newGame.withCompletedAchievementTurn(turn, nextPlayerIndex)
        if (updateRemote(completedGame)) {
            checkAchievements { accountId -> achievementService.onOnlineTurnSaved(completedGame, accountId) }
        }
    }

    private suspend fun finishGame(messages: List<String>, turn: Turn) {
        val game = remoteGame ?: return
        finishRemote(game.copy(messagesToShow = messages).withCompletedAchievementTurn(turn, nextPlayerIndex = -1))
    }

    private fun toggleNotifications(isEnabled: Boolean) {
        _state.update {
            it.copy(isNotificationEnabled = isEnabled)
        }
    }

    private fun sendReaction(reaction: String) {
        if (state.value.isReactionButtonEnabled.not()) {
            return
        }

        val remoteGame = remoteGame ?: return
        _state.update { it.copy(isReactionButtonEnabled = false) }
        viewModelScope.launch {
            try {
                val currentUserId = accountService.userId.value ?: error("Не удалось определить игрока")
                val currentPlayer = getAllUsersUseCase().first()
                    .firstOrNull { it.kind == UserKind.MainUser && it.id == currentUserId }
                    ?: error("Не удалось определить игрока")
                val userReaction = UserReaction(authorId = currentUserId, author = currentPlayer.name, reaction = reaction)
                multiplayerRepository.sendReaction(remoteGame.key, userReaction)
                delay(REACTION_COOLDOWN_MILLIS)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(MultiplayerGameEvent.Error(e.message ?: "Ошибка при отправке реакции"))
            } finally {
                _state.update { it.copy(isReactionButtonEnabled = true) }
            }
        }
    }

    private suspend fun updateRemote(game: RemoteGame): Boolean {
        try {
            multiplayerRepository.updateGame(game)
            return true
        } catch (e: Exception) {
            _events.emit(MultiplayerGameEvent.Error(e.message ?: "Ошибка при обновлении игры"))
            return false
        }
    }

    private suspend fun finishRemote(game: RemoteGame) {
        pendingGameFinish = game
        try {
            finishRemoteGame(game) { savedResult ->
                accountService.userId.value?.let {
                    analytics.onlineGameCompleted(savedResult.game, it, observedInPlay = true)
                }
                checkAchievements { accountId ->
                    achievementService.onOnlineGameFinished(savedResult.game, accountId)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _events.emit(MultiplayerGameEvent.Error(e.message ?: "Ошибка при завершении игры"))
        } finally {
            if (pendingGameFinish === game) pendingGameFinish = null
        }
    }

    private suspend fun trackObservedGame(previous: RemoteGame?, game: RemoteGame) {
        val accountId = accountService.userId.value ?: return
        if (game.players.none { it.user.id == accountId }) return
        if (game.isFinished()) {
            if (game.finishedAt != null && pendingGameFinish == null) {
                analytics.onlineGameCompleted(game, accountId, observedInPlay = previous?.isFinished() == false)
            }
            return
        }

        val roundId = game.achievementTurn?.roundId
        val newRound = previous != null && roundId != null && roundId != previous.achievementTurn?.roundId
        if (newRound) {
            analytics.onlineGameStarted(game, accountId, isRematch = game.achievementTurn.isRematch)
        } else if (previous == null) {
            analytics.onlineGameResumed(game, accountId)
        }
    }

    private suspend fun checkObservedAchievements(previous: RemoteGame?, game: RemoteGame) {
        val turn = game.achievementTurn ?: return
        if (turn.number == 0 || (game.isFinished() && (game.finishedAt == null || pendingGameFinish != null))) return

        checkAchievements { accountId ->
            if (game.finishedAt != null) {
                achievementService.onOnlineGameFinished(game, accountId)
                return@checkAchievements
            }

            val previousTurn = previous?.achievementTurn
            // Our own writes can appear in the Firebase listener before server acknowledgement.
            if (previous != null && turn.playerId != accountId &&
                (previousTurn == null || (previousTurn.roundId == turn.roundId && turn.number > previousTurn.number))
            ) {
                achievementService.onOnlineTurnSaved(game, accountId)
            }
        }
    }

    private suspend fun checkAchievements(check: suspend (String) -> Unit) {
        val accountId = accountService.userId.value ?: return
        try {
            check(accountId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _events.emit(MultiplayerGameEvent.Error(e.message ?: "Не удалось сохранить достижение"))
        }
    }
}

private const val REACTION_COOLDOWN_MILLIS = 10_000L
