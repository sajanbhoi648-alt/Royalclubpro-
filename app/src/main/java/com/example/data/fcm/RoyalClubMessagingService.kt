package com.example.data.fcm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** In-process bridge that lets the UI layer observe incoming FCM tokens and foreground messages. */
object FcmSyncBridge {
    private val _latestToken = MutableSharedFlow<String>(replay = 1)
    val latestToken: SharedFlow<String> = _latestToken.asSharedFlow()

    private val _incomingNotifications = MutableSharedFlow<NotificationItem>(extraBufferCapacity = 16)
    val incomingNotifications: SharedFlow<NotificationItem> = _incomingNotifications.asSharedFlow()

    fun emitToken(token: String) {
        _latestToken.tryEmit(token)
    }

    fun emitNotification(item: NotificationItem) {
        _incomingNotifications.tryEmit(item)
    }

    private val _liveAlerts = MutableSharedFlow<LiveAlert>(extraBufferCapacity = 8)
    val liveAlerts: SharedFlow<LiveAlert> = _liveAlerts.asSharedFlow()

    /** Sends a push to the in-app Glacier banner while the app is open. */
    fun emitLiveAlert(alert: LiveAlert) {
        _liveAlerts.tryEmit(alert)
    }
}

class RoyalClubMessagingService : FirebaseMessagingService() {

    @Deprecated("Deprecated in FirebaseMessagingService")
    @Suppress("DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmSyncBridge.emitToken(token)
        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("royal_club_all")
        } catch (t: Throwable) {
            android.util.Log.w("RoyalClubFCM", "Topic subscribe failed: ${t.message}")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationChannelHelper.ensureChannelsCreated(this)

        val type = message.data["type"]?.lowercase(Locale.US) ?: "notification"
        val isResult = type == "result"

        val categoryRaw = message.data["category"]?.uppercase(Locale.US) ?: "ANNOUNCEMENT"
        val category = when (categoryRaw) {
            "SECURITY" -> NotificationCategory.SECURITY
            "ACCOUNT" -> NotificationCategory.ACCOUNT
            else -> NotificationCategory.ANNOUNCEMENT
        }

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new Royal Club Pro update."

        val now = Date()
        val dateLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(now)
        val timeLabel = SimpleDateFormat("hh:mm a", Locale.US).format(now)

        FcmSyncBridge.emitNotification(
            NotificationItem(
                id = message.messageId ?: UUID.randomUUID().toString(),
                title = title,
                description = body,
                category = category,
                dateLabel = dateLabel,
                timeLabel = timeLabel,
                isRead = false
            )
        )

        val marketName = message.data["market"]?.takeIf { it.isNotBlank() }
            ?: title.removePrefix("ROYAL CLUB PRO • ").removeSuffix(" RESULT")
        val resultDisplay = message.data["result"]?.takeIf { it.isNotBlank() } ?: body
        val session = message.data["session"]?.takeIf { it.isNotBlank() } ?: ""
        val subtitle = session.takeIf { it.isNotBlank() }
            ?.let { "$it SESSION  •  RESULT DECLARED" }
            ?: "RESULT DECLARED"

        // One delivery per event: while the member can see the screen, show the
        // in-app Glacier banner only. Else post exactly one system notification.
        if (AppVisibilityTracker.isVisible && isScreenOn()) {
            FcmSyncBridge.emitLiveAlert(
                LiveAlert(
                    id = (message.messageId ?: UUID.randomUUID().toString()) + "-live",
                    kind = if (isResult) LiveAlertKind.RESULT else LiveAlertKind.NOTIFICATION,
                    badge = if (isResult) subtitle else "NEW UPDATE",
                    title = if (isResult) marketName else title,
                    message = if (isResult) resultDisplay else body
                )
            )
            return
        }

        // Background: FCM draws a notification message itself. Data-only pushes
        // must be drawn here, or the member would see nothing.
        if (message.notification != null) return

        val channelId = if (category == NotificationCategory.SECURITY) {
            getString(R.string.fcm_security_channel_id)
        } else {
            getString(R.string.fcm_default_channel_id)
        }

        val navigateTo = message.data["navigate_to"] ?: "notifications"
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", navigateTo)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = ContextCompat.getColor(this, R.color.royal_purple_primary)

        val styledBody = SpannableStringBuilder().apply {
            val resultSpan = SpannableString(resultDisplay)
            resultSpan.setSpan(StyleSpan(Typeface.BOLD), 0, resultSpan.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            resultSpan.setSpan(ForegroundColorSpan(accentColor), 0, resultSpan.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            append(resultSpan)
            if (session.isNotBlank()) {
                append("\n")
                append(session.uppercase(Locale.US))
                append(" SESSION")
            }
        }

        // Result pushes use the frosted Glacier card: market name, result digits
        // in a pill, session label and declaration time.
        val compactViews = if (isResult) {
            RoyalResultNotification.buildCompactViews(
                context = this,
                marketName = marketName,
                resultText = resultDisplay,
                timeText = timeLabel,
                contentIntent = pendingIntent
            )
        } else {
            null
        }
        val expandedViews = if (isResult) {
            RoyalResultNotification.buildExpandedViews(
                context = this,
                marketName = marketName,
                resultText = resultDisplay,
                subtitle = subtitle,
                timeText = timeLabel,
                contentIntent = pendingIntent
            )
        } else {
            null
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification_crown)
            .setLargeIcon(
                android.graphics.BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)
            )
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(if (isResult) resultDisplay else body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVibrate(longArrayOf(0, 320, 160, 320))
            .setLights(accentColor, 300, 300)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(false)

        if (compactViews != null && expandedViews != null) {
            builder.setCustomContentView(compactViews)
            builder.setCustomBigContentView(expandedViews)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(styledBody))
        }

        val notification = builder.build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = when (type) {
            "result" -> 91001
            "notification" -> 91002
            else -> 91003
        }
        manager.notify(notificationId, notification)
    }

    /** True when the phone screen is awake, so an in-app banner can be seen. */
    private fun isScreenOn(): Boolean {
        val power = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            ?: return true
        return power.isInteractive
    }
}
