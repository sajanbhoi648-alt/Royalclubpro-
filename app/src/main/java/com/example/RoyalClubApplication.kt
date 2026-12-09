package com.example

import android.app.Application
import com.example.data.fcm.NotificationChannelHelper
import com.google.firebase.messaging.FirebaseMessaging

class RoyalClubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { com.example.data.firebase.ensureFirebaseInitialized(this) }
        runCatching { NotificationChannelHelper.ensureChannelsCreated(this) }
        runCatching {
            FirebaseMessaging.getInstance().subscribeToTopic("royal_club_all")
        }
    }
}
