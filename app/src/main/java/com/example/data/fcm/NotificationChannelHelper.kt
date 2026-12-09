package com.example.data.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.R

object NotificationChannelHelper {

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        try {
            val appContext = context.applicationContext ?: context
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val topChannel = NotificationChannel(
                appContext.getString(R.string.fcm_default_channel_id),
                appContext.getString(R.string.fcm_top_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Result declarations, important notices, and club announcements shown at the top of the screen."
                enableVibration(true)
                enableLights(true)
            }

            val securityChannel = NotificationChannel(
                appContext.getString(R.string.fcm_security_channel_id),
                appContext.getString(R.string.fcm_security_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical sign-in alerts, MPIN updates, and device security notices."
                enableVibration(true)
                enableLights(true)
            }

            manager.createNotificationChannels(listOf(topChannel, securityChannel))
        } catch (t: Throwable) {
            Log.w("NotificationChannels", "Channel setup skipped: ${t.message}")
        }
    }
}
