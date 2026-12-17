package com.example.data.fcm

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.graphics.BitmapFactory
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind

/**
 * Shows admin updates (notice, announcement, new result) on the phone.
 *
 * Every result gets its own id, so each market result is a new row in the
 * notification list. An older result is never changed or replaced.
 */
object LiveAlertNotifier {

    private const val TAG = "LiveAlertNotifier"

    /** Post one alert to the phone notification shade. */
    fun show(context: Context, alert: LiveAlert) {
        try {
            val appContext = context.applicationContext ?: context
            NotificationChannelHelper.ensureChannelsCreated(appContext)

            // Android 13+ needs the runtime permission before a notify call.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return

            val manager = NotificationManagerCompat.from(appContext)
            if (!manager.areNotificationsEnabled()) return

            val title = alert.title.ifBlank { "ROYAL CLUB PRO" }
            val body = alert.message.ifBlank { "Open the app to see the update." }
            val requestCode = alert.id.hashCode() and 0xFFFF

            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("navigate_to", "dashboard")
            }
            val contentIntent = PendingIntent.getActivity(
                appContext,
                requestCode,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val postedAt = System.currentTimeMillis()

            val builder = NotificationCompat.Builder(appContext, NotificationChannelHelper.LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_crown)
                // Full new app logo on the right side of every notification.
                .setLargeIcon(
                    BitmapFactory.decodeResource(appContext.resources, R.drawable.ic_notification_logo)
                )
                .setColor(ContextCompat.getColor(appContext, R.color.royal_purple_primary))
                .setContentTitle(title)
                .setContentText(body)
                .setTicker("ROYAL CLUB PRO: " + title)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setWhen(postedAt)
                .setShowWhen(true)
                .setOnlyAlertOnce(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                // No group: a group makes One UI show the "1 notification"
                // bubble in place of the card.
                .setGroup(null)
                .setGroupSummary(false)
                .setNumber(0)

            if (alert.kind == LiveAlertKind.RESULT) {
                // Plain phone-built card: market name on the first line and the
                // result right under it. No custom view, so One UI always
                // draws it and never turns it into a group row. Ongoing, so it
                // stays pinned until the next result.
                builder.setContentTitle(title)
                    .setContentText(body)
                    .setSubText(null)
                    .setShowWhen(true)
                    .setNumber(0)
                    .setOngoing(false)
                    .setAutoCancel(true)
                    .setGroup(null)
                    .setGroupSummary(false)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            } else {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
            }

            // One id per event: a new market result adds a new row and never
            // overwrites an older result.
            val notificationId = NotificationEventGuard.notificationId(alert.id)
            manager.notify(notificationId, builder.build())
        } catch (t: Throwable) {
            Log.w(TAG, "Notification skipped: ${t.message}")
        }
    }
}
