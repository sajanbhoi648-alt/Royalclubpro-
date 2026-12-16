package com.example.domain.model

import java.util.Calendar
import java.util.Locale
import com.example.ui.i18n.tr

enum class MarketLivePhase { UPCOMING, RUNNING, CLOSED }

/** Which bid session the market is taking right now. */
enum class MarketBidSession { OPEN, CLOSE, NONE }

/**
 * Live open/close state of a market, worked out from its schedule and the
 * phone clock. The admin panel still owns the on/off switch, so a market that
 * the admin closed stays closed.
 *
 * The schedule follows the matka day:
 * - until the open time the OPEN bid is running,
 * - from the open time to the close time the CLOSE bid is running,
 * - after the close time the market is closed for the day.
 */
data class MarketLiveStatus(
    val phase: MarketLivePhase,
    val label: String,
    val minutesToChange: Int? = null,
    val session: MarketBidSession = MarketBidSession.NONE
) {
    /** Open bids run only in the open half, which ends at the open time. */
    val openBidsAllowed: Boolean
        get() = phase == MarketLivePhase.RUNNING && session == MarketBidSession.OPEN

    /**
     * Close bids stay open in both halves of a running market, so a close bid
     * can be placed at open time too. The server still has the last word.
     */
    val closeBidsAllowed: Boolean
        get() = phase == MarketLivePhase.RUNNING

    /** True when this session can take a bid right now. */
    fun accepts(sessionLabel: String): Boolean {
        if (phase != MarketLivePhase.RUNNING) return false
        return when (sessionLabel.trim().uppercase(Locale.US)) {
            "CLOSE" -> closeBidsAllowed
            // A full bid needs its open part, so it closes with the open time.
            "OPEN", "FULL" -> openBidsAllowed
            else -> false
        }
    }
}

object MarketLiveClock {

    /** "10:20 AM", "9:05 pm", "22:10" or "22.10" to minutes after midnight. */
    fun minutesOfDay(raw: String): Int? {
        val text = (raw as String?).orEmpty().trim().uppercase(Locale.US)
        if (text.isBlank()) return null
        val match = Regex("^(\\d{1,2})[:.](\\d{2})\\s*(AM|PM)?$").find(text) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val suffix = match.groupValues[3]
        if (minute !in 0..59) return null
        if (suffix.isNotBlank()) {
            if (hour !in 1..12) return null
            if (suffix == "PM" && hour != 12) hour += 12
            if (suffix == "AM" && hour == 12) hour = 0
        }
        if (hour !in 0..23) return null
        return hour * 60 + minute
    }

    /** Minutes after midnight to a short clock label, e.g. 620 -> "10:20 AM". */
    fun clockLabel(minutes: Int): String {
        val safe = ((minutes % 1440) + 1440) % 1440
        val hour24 = safe / 60
        val minute = safe % 60
        val suffix = if (hour24 < 12) "AM" else "PM"
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, suffix)
    }

    /**
     * Any admin/API time ("5:59 PM", "05:59 PM", "17:59", "5.59") to the
     * app clock label "05:59 PM". Unknown text comes back unchanged.
     */
    fun displayTime(raw: String, fallback: String = raw): String {
        val minutes = minutesOfDay(raw) ?: return fallback
        return clockLabel(minutes)
    }

    /** 125 -> "2h 5m", 60 -> "1h", 7 -> "7 min". */
    fun durationLabel(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        if (safe < 60) return if (safe == 1) tr("1 min") else tr("{0} min", safe)
        val hours = safe / 60
        val rest = safe % 60
        return if (rest == 0) tr("{0}h", hours) else tr("{0}h {1}m", hours, rest)
    }

    fun status(
        openTime: String,
        closeTime: String,
        nowMillis: Long = System.currentTimeMillis()
    ): MarketLiveStatus {
        val open = minutesOfDay(openTime)
        val close = minutesOfDay(closeTime)
        if (open == null || close == null) {
            return MarketLiveStatus(MarketLivePhase.CLOSED, tr("Timing not set"))
        }

        val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val now = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        // A market whose close time is before its open time runs past midnight.
        val overnight = close < open
        val inOpenSession = if (overnight) now >= close && now < open else now < open
        val inCloseSession = if (overnight) now >= open || now < close else now >= open && now < close

        if (inOpenSession) {
            val left = ((open - now) % 1440 + 1440) % 1440
            val label = when (left) {
                0 -> tr("Open bids • closing now")
                1 -> tr("Open bids • 1 min left")
                else -> tr("Open bids • {0} left", durationLabel(left))
            }
            return MarketLiveStatus(MarketLivePhase.RUNNING, label, left, MarketBidSession.OPEN)
        }

        if (inCloseSession) {
            val left = ((close - now) % 1440 + 1440) % 1440
            val label = when (left) {
                0 -> tr("Close bids • closing now")
                1 -> tr("Close bids • 1 min left")
                else -> tr("Close bids • {0} left", durationLabel(left))
            }
            return MarketLiveStatus(MarketLivePhase.RUNNING, label, left, MarketBidSession.CLOSE)
        }

        return MarketLiveStatus(
            MarketLivePhase.CLOSED,
            tr("Closed • opens {0}", clockLabel(open)),
            session = MarketBidSession.NONE
        )
    }
}
