package com.alextos.thousand.application.analytics

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.alextos.thousand.data.local.DataStoreKeyValueStorage
import kotlinx.coroutines.flow.MutableStateFlow

internal val noopGameAnalytics: GameAnalytics
    get() = GameAnalytics(
        logger = AnalyticsLogger { _, _ -> },
        storage = DataStoreKeyValueStorage(object : DataStore<Preferences> {
            override val data = MutableStateFlow<Preferences>(emptyPreferences())

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                return transform(data.value).also { data.value = it }
            }
        }),
    )
