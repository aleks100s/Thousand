package com.alextos.thousand.presentation.menu.multiplayer.create_lobby

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alextos.thousand.application.analytics.GameAnalytics
import com.alextos.thousand.domain.repository.MultiplayerRepository
import com.alextos.thousand.domain.models.UserKind
import com.alextos.thousand.domain.usecase.user.GetAllUsersUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class CreateLobbyViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: MultiplayerRepository,
    private val getAllUsersUseCase: GetAllUsersUseCase,
    private val analytics: GameAnalytics,
) : ViewModel() {
    private val _state = MutableStateFlow(CreateLobbyState())
    val state: StateFlow<CreateLobbyState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<CreateLobbyEvent>()
    val events: SharedFlow<CreateLobbyEvent> = _events.asSharedFlow()

    fun onAction(action: CreateLobbyAction) {
        when (action) {
            is CreateLobbyAction.UpdateGameSettings -> updateGameSettings(action)
            CreateLobbyAction.OpenLobby -> openLobby()
        }
    }

    private fun updateGameSettings(action: CreateLobbyAction.UpdateGameSettings) {
        _state.update {
            it.copy(gameSettings = action.settings)
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun openLobby() {
        if (state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val requestId = savedStateHandle.get<String>("createLobbyRequestId")
                    ?: Uuid.random().toString().also { savedStateHandle["createLobbyRequestId"] = it }
                val player = getAllUsersUseCase().first().first { it.kind == UserKind.MainUser }
                val key = repository.createLobby(state.value.gameSettings, player, requestId)
                check(key.isNotBlank()) { "Не удалось создать лобби" }
                analytics.lobbyCreated()
                _events.emit(CreateLobbyEvent.OpenLobby(lobbyId = key))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = error.message ?: "Не удалось создать лобби") }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}
