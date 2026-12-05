package com.alextos.thousand.domain.service

import com.alextos.thousand.domain.models.DiceSkin
import kotlinx.coroutines.flow.Flow

interface StorageService {
    val isManualInputEnabled: Flow<Boolean>

    val isShakeEnabled: Flow<Boolean>

    val isNotificationEnabled: Flow<Boolean>

    val isSoundEnabled: Flow<Boolean>

    val isFirstLaunch: Flow<Boolean>

    val selectedDiceSkin: Flow<DiceSkin>

    suspend fun setManualInputEnabled(isEnabled: Boolean)

    suspend fun setShakeEnabled(isEnabled: Boolean)

    suspend fun setNotificationEnabled(isEnabled: Boolean)

    suspend fun setSoundEnabled(isEnabled: Boolean)

    suspend fun setFirstLaunch(isFirstLaunch: Boolean)

    suspend fun setDiceSkin(skin: DiceSkin)

    suspend fun clear()
}
