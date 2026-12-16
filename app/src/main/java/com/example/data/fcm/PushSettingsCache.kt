package com.example.data.fcm

import android.content.Context

/**
 * Synchronous copy of the member's push switches. The FCM service can run while
 * the app UI is closed, so it reads these values from SharedPreferences.
 * DataStore stays the source of truth; MainViewModel keeps this copy in sync.
 */
object PushSettingsCache {
    private const val PREFS = "royal_push_settings"
    private const val KEY_MAIN = "main_notification"
    private const val KEY_MARKET = "market_notification"

    @Volatile private var loaded = false
    @Volatile private var mainEnabled = true
    @Volatile private var marketEnabled = true

    fun update(context: Context, main: Boolean? = null, market: Boolean? = null) {
        if (main != null) mainEnabled = main
        if (market != null) marketEnabled = market
        loaded = true
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MAIN, mainEnabled)
                .putBoolean(KEY_MARKET, marketEnabled)
                .apply()
        }
    }

    fun sync(context: Context, main: Boolean, market: Boolean) {
        if (loaded && mainEnabled == main && marketEnabled == market) return
        update(context, main = main, market = market)
    }

    fun isMainEnabled(context: Context): Boolean {
        ensureLoaded(context)
        return mainEnabled
    }

    fun isMarketEnabled(context: Context): Boolean {
        ensureLoaded(context)
        return marketEnabled
    }

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            mainEnabled = prefs.getBoolean(KEY_MAIN, true)
            marketEnabled = prefs.getBoolean(KEY_MARKET, true)
        }
        loaded = true
    }
}
