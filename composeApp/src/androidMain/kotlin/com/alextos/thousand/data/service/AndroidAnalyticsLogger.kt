package com.alextos.thousand.data.service

import android.os.Bundle
import com.alextos.thousand.application.analytics.AnalyticsLogger
import com.google.firebase.analytics.FirebaseAnalytics

internal class AndroidAnalyticsLogger(
    private val analytics: FirebaseAnalytics,
) : AnalyticsLogger {
    override fun logEvent(name: String, parameters: Map<String, Any>) {
        val bundle = Bundle()
        parameters.forEach { (key, value) ->
            when (value) {
                is String -> bundle.putString(key, value)
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
            }
        }
        analytics.logEvent(name, bundle)
    }
}
