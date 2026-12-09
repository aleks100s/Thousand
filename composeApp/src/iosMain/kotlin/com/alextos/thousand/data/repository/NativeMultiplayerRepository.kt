package com.alextos.thousand.data.repository

import com.alextos.thousand.domain.repository.MultiplayerRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

abstract class NativeMultiplayerRepository : MultiplayerRepository {
    final override suspend fun deleteGame(key: String) {
        val errorMessage = suspendCancellableCoroutine { continuation ->
            deleteGamePlatform(key) { message -> continuation.resume(message) }
        }
        if (errorMessage != null) {
            throw IllegalStateException(errorMessage)
        }
    }

    protected abstract fun deleteGamePlatform(key: String, onComplete: (String?) -> Unit)
}
