package com.example.data.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.R

object NotificationChannelHelper {

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val generalChannel = NotificationChannel(
            context.getString(R.string.fcm_default_channel_id),
            context.getString(R.string.fcm_general_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Club announcements, concierge updates, and member events."
        }

        val securityChannel = NotificationChannel(
            context.getString(R.string.fcm_security_channel_id),
            context.getString(R.string.fcm_security_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Critical sign-in alerts, MPIN updates, and device security notices."
        }

        manager.createNotificationChannels(listOf(generalChannel, securityChannel))
    }
}
