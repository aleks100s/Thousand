package com.alextos.thousand.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.alextos.thousand.application.analytics.AnalyticsLogger
import com.alextos.thousand.data.service.AndroidAnalyticsLogger
import com.alextos.thousand.data.ThousandDatabase
import com.google.firebase.analytics.FirebaseAnalytics
import com.alextos.thousand.data.service.AndroidDiceHapticsService
import com.alextos.thousand.data.local.PREFERENCES_DATA_STORE_FILE_NAME
import com.alextos.thousand.data.local.createPreferencesDataStore
import com.alextos.thousand.data.getDatabaseBuilder
import com.alextos.thousand.data.getRoomDatabase
import com.alextos.thousand.domain.service.DiceHapticsService
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<AnalyticsLogger> { AndroidAnalyticsLogger(FirebaseAnalytics.getInstance(androidContext())) }
    single<ThousandDatabase> {
        getRoomDatabase(
            builder = getDatabaseBuilder(androidContext()),
        )
    }
    single<DataStore<Preferences>> {
        createPreferencesDataStore(
            producePath = {
                androidContext()
                    .filesDir
                    .resolve(PREFERENCES_DATA_STORE_FILE_NAME)
                    .absolutePath
            },
        )
    }
    single<DiceHapticsService> {
        AndroidDiceHapticsService(androidContext())
    }
}
