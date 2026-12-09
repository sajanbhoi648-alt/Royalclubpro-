package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shows every admin update (notice, announcement, new result) as a real phone
 * notification. The member sees it in the notification shade, on the lock screen
 * and as a banner at the top of the screen, also when the app is closed.
 */
object LiveAlertNotifier {

    private const val TAG = "LiveAlertNotifier"
    private const val GROUP_KEY = "com.example.ROYAL_LIVE_ALERTS"
    private const val SUMMARY_ID = 880001

    /** Post one alert to the phone notification shade. */
    fun show(context: Context, alert: LiveAlert) {
        try {
            val appContext = context.applicationContext ?: context
            NotificationChannelHelper.ensureChannelsCreated(appContext)

            val manager = NotificationManagerCompat.from(appContext)
            if (!manager.areNotificationsEnabled()) return

            val title = when (alert.kind) {
                LiveAlertKind.RESULT -> alert.title.ifBlank { "ROYAL CLUB PRO" }
                else -> alert.title.ifBlank { "ROYAL CLUB PRO" }
            }
            val body = alert.message.ifBlank { "Open the app to see the update." }

            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(
                    "navigate_to",
                    if (alert.kind == LiveAlertKind.NOTIFICATION) "notifications" else "dashboard"
                )
            }
            val contentIntent = PendingIntent.getActivity(
                appContext,
                alert.id.hashCode() and 0xFFFF,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(appContext, NotificationChannelHelper.LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_crown)
                .setColor(ContextCompat.getColor(appContext, R.color.royal_purple_primary))
                .setContentTitle(title)
                .setContentText(body)
                .setSubText(alert.badge)
                .setTicker("ROYAL CLUB PRO: " + title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body).setSummaryText(alert.badge))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setOnlyAlertOnce(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVibrate(longArrayOf(0, 320, 160, 320))
                .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
                .setGroup(GROUP_KEY)
                .addAction(R.drawable.ic_notification_crown, "Open", contentIntent)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            }

            if (alert.kind == LiveAlertKind.RESULT) {
                val timeText = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                builder.setCustomContentView(
                    RoyalResultNotification.buildCompactViews(
                        context = appContext,
                        marketName = title,
                        resultText = body,
                        timeText = timeText,
                        contentIntent = contentIntent
                    )
                )
                builder.setCustomBigContentView(
                    RoyalResultNotification.buildExpandedViews(
                        context = appContext,
                        marketName = title,
                        resultText = body,
                        subtitle = alert.badge,
                        timeText = timeText,
                        contentIntent = contentIntent
                    )
                )
            }

            manager.notify(alert.id.hashCode() and 0x7FFFFFFF, builder.build())

            val summary = NotificationCompat.Builder(appContext, NotificationChannelHelper.LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_crown)
                .setColor(ContextCompat.getColor(appContext, R.color.royal_purple_primary))
                .setContentTitle("ROYAL CLUB PRO")
                .setContentText("New club updates are ready.")
                .setStyle(NotificationCompat.InboxStyle().addLine(alert.badge).setSummaryText("ROYAL CLUB PRO"))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setGroup(GROUP_KEY)
                .setGroupSummary(true)
                .build()
            manager.notify(SUMMARY_ID, summary)
        } catch (t: Throwable) {
            Log.w(TAG, "Notification skipped: ${t.message}")
        }
    }
}
