package com.example.data.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import com.example.R

object NotificationChannelHelper {

    /**
     * Channel used for every admin notice, announcement and new result.
     * The id ends in _v2: the old channel may be set to silent on the phone,
     * and a silent channel makes One UI hide the card in a "1 notification" row.
     */
    const val LIVE_CHANNEL_ID = "rcp_live_alerts_v2"

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        try {
            val appContext = context.applicationContext ?: context
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val topChannel = NotificationChannel(
                appContext.getString(R.string.fcm_default_channel_id),
                appContext.getString(R.string.fcm_top_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Result declarations, important notices, and club announcements shown at the top of the screen."
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                setSound(soundUri, audioAttrs)
            }

            val securityChannel = NotificationChannel(
                appContext.getString(R.string.fcm_security_channel_id),
                appContext.getString(R.string.fcm_security_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical sign-in alerts, MPIN updates, and device security notices."
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                setSound(soundUri, audioAttrs)
            }

            val liveChannel = NotificationChannel(
                appContext.getString(R.string.fcm_live_channel_id),
                appContext.getString(R.string.fcm_live_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Market results, club notices and announcements, shown as a banner at the top of the screen."
                enableVibration(true)
                enableLights(true)
                vibrationPattern = longArrayOf(0, 320, 160, 320)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            manager.createNotificationChannels(listOf(topChannel, securityChannel, liveChannel))

            // Remove the old live channel, so its silent card can not hide the
            // new one inside a "1 notification" row. Its notifications go too.
            runCatching { manager.deleteNotificationChannel("rcp_live_alerts") }
        } catch (t: Throwable) {
            Log.w("NotificationChannels", "Channel setup skipped: ${t.message}")
        }
    }
}
