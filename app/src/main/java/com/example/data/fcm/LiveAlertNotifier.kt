package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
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
 *
 * Each alert is posted as one notification. No group summary is used, because a
 * summary hides the real card behind a "1 notification" row.
 */
object LiveAlertNotifier {

    private const val TAG = "LiveAlertNotifier"

    /** Post one alert to the phone notification shade. */
    fun show(context: Context, alert: LiveAlert) {
        try {
            val appContext = context.applicationContext ?: context
            NotificationChannelHelper.ensureChannelsCreated(appContext)

            val manager = NotificationManagerCompat.from(appContext)
            if (!manager.areNotificationsEnabled()) return

            val title = alert.title.ifBlank { "ROYAL CLUB PRO" }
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
                .setLargeIcon(largeIcon(appContext))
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
                .addAction(R.drawable.ic_notification_crown, "Open", contentIntent)

            if (alert.kind == LiveAlertKind.RESULT) {
                val timeText = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                val marketName = title.removePrefix("ROYAL CLUB PRO • ").removeSuffix(" RESULT")
                builder
                    .setCustomContentView(
                        RoyalResultNotification.buildCompactViews(
                            context = appContext,
                            marketName = marketName,
                            resultText = body,
                            timeText = timeText,
                            contentIntent = contentIntent
                        )
                    )
                    .setCustomBigContentView(
                        RoyalResultNotification.buildExpandedViews(
                            context = appContext,
                            marketName = marketName,
                            resultText = body,
                            subtitle = alert.badge.ifBlank { "RESULT DECLARED" },
                            timeText = timeText,
                            contentIntent = contentIntent
                        )
                    )
            } else {
                builder.setStyle(
                    NotificationCompat.BigTextStyle().bigText(body).setSummaryText(alert.badge)
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_ALL)
            }

            manager.notify(alert.id.hashCode() and 0x7FFFFFFF, builder.build())
        } catch (t: Throwable) {
            Log.w(TAG, "Notification skipped: ${t.message}")
        }
    }

    private fun largeIcon(context: Context) =
        BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
}
