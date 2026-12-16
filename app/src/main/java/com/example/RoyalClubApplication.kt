package com.example

import android.app.Application
import com.example.data.fcm.NotificationChannelHelper
import com.google.firebase.messaging.FirebaseMessaging

class RoyalClubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { com.example.data.firebase.ensureFirebaseInitialized(this) }
        runCatching { NotificationChannelHelper.ensureChannelsCreated(this) }
        runCatching { com.example.ui.i18n.AutoTranslator.init(this) }
        runCatching {
            FirebaseMessaging.getInstance().subscribeToTopic("royal_club_all")
        }
        // One-device login and login alerts need a stable device id.
        runCatching {
            val id = android.provider.Settings.Secure.getString(
                contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            ).orEmpty()
            val name = listOf(android.os.Build.MANUFACTURER, android.os.Build.MODEL)
                .joinToString(" ")
                .trim()
            com.example.data.remote.NetworkClientFactory.setDeviceInfo(id, name)
        }
    }
}
