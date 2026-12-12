package com.example.domain.model

/** What kind of admin update the member is looking at. */
enum class LiveAlertKind { NOTIFICATION, RESULT, ANNOUNCEMENT, WIN }

/**
 * One result that paid the member. The app shows it as a full-screen
 * congratulations popup.
 */
data class WinCelebration(
    val id: String,
    val marketName: String,
    val numbers: String,
    val winAmount: Double,
    val winCount: Int = 1,
    val gameType: String = ""
) {
    val amountDisplay: String
        get() {
            val rounded = kotlin.math.round(winAmount * 100.0) / 100.0
            return if (rounded % 1.0 == 0.0) "₹${rounded.toLong()}" else "₹$rounded"
        }
}

/**
 * One update sent from the admin panel: a notice, an announcement or a newly
 * declared result. The app shows it as an animated banner at the top.
 */
data class LiveAlert(
    val id: String,
    val kind: LiveAlertKind,
    val badge: String,
    val title: String,
    val message: String
) {
    companion object {
        fun fromNotification(item: NotificationItem): LiveAlert = LiveAlert(
            id = "notice-${item.id}",
            kind = LiveAlertKind.NOTIFICATION,
            badge = when (item.category) {
                NotificationCategory.SECURITY -> "SECURITY ALERT"
                NotificationCategory.ACCOUNT -> "ACCOUNT UPDATE"
                else -> "CLUB NOTICE"
            },
            title = item.title.ifBlank { "New notice from Royal Club" },
            message = item.description
        )

        fun fromAnnouncement(item: AnnouncementItem): LiveAlert = LiveAlert(
            id = "announcement-${item.id}",
            kind = LiveAlertKind.ANNOUNCEMENT,
            badge = item.badge.ifBlank { "ANNOUNCEMENT" }.uppercase(),
            title = item.title.ifBlank { "New announcement" },
            message = item.fullContent.ifBlank { item.summary }
        )

        fun fromResult(market: MarketScheduleItem): LiveAlert = LiveAlert(
            id = "result-${market.id}-${market.resultDisplay}",
            kind = LiveAlertKind.RESULT,
            badge = "RESULT DECLARED",
            title = market.marketName.ifBlank { "Market result" }.uppercase(),
            message = market.resultDisplay
                .replace("-", "  •  ")
                .replace(Regex("\\s+"), " ")
                .trim()
        )
    }
}
