package com.alextos.thousand.presentation.menu.game_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alextos.thousand.application.analytics.GameAnalytics
import com.alextos.thousand.domain.usecase.game.crud.CreateRematchUseCase
import com.alextos.thousand.domain.usecase.game.crud.DeleteGameUseCase
import com.alextos.thousand.domain.usecase.game.crud.GetAllGamesUseCase
import com.alextos.thousand.presentation.models.toUi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GamesListViewModel(
    private val getAllGamesUseCase: GetAllGamesUseCase,
    private val deleteGameUseCase: DeleteGameUseCase,
    private val createRematchUseCase: CreateRematchUseCase,
    private val analytics: GameAnalytics,
) : ViewModel() {
    private val _state = MutableStateFlow(GamesListState())
    val state: StateFlow<GamesListState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<GamesListEvent>()
    val events: SharedFlow<GamesListEvent> = _events.asSharedFlow()

    fun onAction(action: GamesListAction) {
        when (action) {
            is GamesListAction.DeleteGame -> deleteGame(action.gameId)
            is GamesListAction.CreateRematch -> createRematch(action.gameId)
            GamesListAction.LoadGames -> observeGames()
        }
    }

    private fun observeGames() {
        viewModelScope.launch {
            getAllGamesUseCase().collect { games ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        games = games.reversed().map { game -> game.toUi() },
                    )
                }
            }
        }
    }

    private fun deleteGame(gameId: Long) {
        viewModelScope.launch {
            deleteGameUseCase(gameId)
        }
    }

    private fun createRematch(gameId: Long) {
        viewModelScope.launch {
            val game = createRematchUseCase(gameId) ?: return@launch
            analytics.localGameStarted(game, isRematch = true)
            _events.emit(GamesListEvent.OpenGame(game.id))
        }
    }

}
