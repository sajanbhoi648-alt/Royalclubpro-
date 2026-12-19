package com.example.data.fcm

import android.content.Context
import com.example.MainActivity
import com.example.R
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.WinCelebration
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import com.example.ui.i18n.tr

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

    private val _supportReplies = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val supportReplies: SharedFlow<String> = _supportReplies.asSharedFlow()

    /** Tells the open app that an admin replied, so the chat updates at once. */
    fun emitSupportReply(threadId: String) {
        _supportReplies.tryEmit(threadId)
    }

    private val _liveAlerts = MutableSharedFlow<LiveAlert>(extraBufferCapacity = 8)
    val liveAlerts: SharedFlow<LiveAlert> = _liveAlerts.asSharedFlow()

    /** Sends a push to the in-app Glacier banner while the app is open. */
    fun emitLiveAlert(alert: LiveAlert) {
        _liveAlerts.tryEmit(alert)
    }

    private val _winCelebrations = MutableSharedFlow<WinCelebration>(extraBufferCapacity = 8)
    val winCelebrations: SharedFlow<WinCelebration> = _winCelebrations.asSharedFlow()

    /** Asks the open app to show the congratulations popup. */
    fun emitWinCelebration(celebration: WinCelebration) {
        _winCelebrations.tryEmit(celebration)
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
        val isWin = type == "win"
        val rawCategory = message.data["category"]?.uppercase(Locale.US)

        // Respect the member's Setting switches. Win alerts always arrive;
        // security and account alerts are not affected by the market switch.
        if (!isWin) {
            val isMarketPush = isResult || rawCategory == "MARKET"
            if (isMarketPush) {
                if (!PushSettingsCache.isMarketEnabled(this)) return
            } else if (rawCategory != "SECURITY" && rawCategory != "ACCOUNT") {
                if (!PushSettingsCache.isMainEnabled(this)) return
            }
        }

        // One event, one notification. A repeated delivery (token + topic, or a
        // retry) stops here, before a banner or a shade card is drawn.
        val eventId = message.data["event_id"]?.takeIf { it.isNotBlank() }
            ?: message.messageId
            ?: "${type}_${message.data["market"].orEmpty()}_${message.data["session"].orEmpty()}_${message.data["result"].orEmpty()}"
        if (NotificationEventGuard.isDuplicate(eventId)) return

        // A support reply refreshes the open chat (or the chat list) without waiting for the poll.
        if (type == "support_chat") {
            FcmSyncBridge.emitSupportReply(message.data["thread_id"]?.trim().orEmpty())
        }

        if (isWin) {
            showWinCelebration(message, eventId)
            return
        }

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
                    id = "$eventId-live",
                    kind = if (isResult) LiveAlertKind.RESULT else LiveAlertKind.NOTIFICATION,
                    badge = if (isResult) subtitle else "NEW UPDATE",
                    title = if (isResult) marketName else title,
                    message = if (isResult) resultDisplay else body
                )
            )
            return
        }

        // Background: FCM only draws a notification payload itself. Our backend
        // sends data-only pushes, so the app draws the card here. One event, one
        // notification, with the same card and actions as the banner path.
        if (message.notification != null) return

        LiveAlertNotifier.show(
            this,
            LiveAlert(
                id = eventId,
                kind = when {
                    isResult -> LiveAlertKind.RESULT
                    type == "announcement" -> LiveAlertKind.ANNOUNCEMENT
                    else -> LiveAlertKind.NOTIFICATION
                },
                badge = when {
                    isResult -> subtitle
                    type == "announcement" -> "ANNOUNCEMENT"
                    else -> "NEW UPDATE"
                },
                title = if (isResult) marketName else title,
                message = if (isResult) resultDisplay else body
            )
        )
    }

    /**
     * A result paid this member. Show the popup now when the app is open,
     * otherwise keep it and post a win notification.
     */
    private fun showWinCelebration(message: RemoteMessage, eventId: String) {
        val data = message.data
        val marketName = data["market"]?.takeIf { it.isNotBlank() } ?: "ROYAL CLUB PRO"
        val amount = data["win_amount"]?.toDoubleOrNull() ?: 0.0
        val celebration = WinCelebration(
            id = eventId,
            marketName = marketName,
            numbers = data["numbers"]?.takeIf { it.isNotBlank() }
                ?: data["number"].orEmpty(),
            winAmount = amount,
            winCount = data["win_count"]?.toIntOrNull() ?: 1,
            gameType = data["game_type"].orEmpty()
        )

        if (AppVisibilityTracker.isVisible && isScreenOn()) {
            FcmSyncBridge.emitWinCelebration(celebration)
            return
        }

        // Closed or in the background: keep it for the next open and post one
        // congratulations notification on the phone.
        WinCelebrationStore.enqueue(this, celebration)
        LiveAlertNotifier.show(
            this,
            LiveAlert(
                id = eventId,
                kind = LiveAlertKind.WIN,
                badge = tr("CONGRATULATIONS"),
                title = tr("You Won {0}", celebration.amountDisplay),
                message = "$marketName • ${celebration.numbers}".trim().trimEnd('•', ' ')
            )
        )
    }

    /** True when the phone screen is awake, so an in-app banner can be seen. */
    private fun isScreenOn(): Boolean {
        val power = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            ?: return true
        return power.isInteractive
    }
}
