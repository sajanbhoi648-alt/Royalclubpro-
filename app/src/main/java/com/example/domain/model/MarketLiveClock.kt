package com.example.domain.model

import java.util.Calendar
import java.util.Locale

enum class MarketLivePhase { UPCOMING, RUNNING, CLOSED }

/**
 * Live open/close state of a market, worked out from its schedule and the
 * phone clock. The admin panel still owns the on/off switch, so a market that
 * the admin closed stays closed.
 */
data class MarketLiveStatus(
    val phase: MarketLivePhase,
    val label: String,
    val minutesToChange: Int? = null
)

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
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    fun status(
        openTime: String,
        closeTime: String,
        nowMillis: Long = System.currentTimeMillis()
    ): MarketLiveStatus {
        val open = minutesOfDay(openTime)
        val close = minutesOfDay(closeTime)
        if (open == null || close == null) {
            return MarketLiveStatus(MarketLivePhase.CLOSED, "Timing not set")
        }

        val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val now = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        val overnight = close <= open
        val running = if (overnight) {
            now >= open || now < close
        } else {
            now in open until close
        }

        if (running) {
            val left = if (overnight && now >= open) {
                (1440 - now) + close
            } else {
                close - now
            }
            val label = when {
                left <= 0 -> "Live • closing now"
                left == 1 -> "Live • 1 min left"
                else -> "Live • $left min left"
            }
            return MarketLiveStatus(MarketLivePhase.RUNNING, label, left)
        }

        // Before the open time today: it opens later today.
        if (!overnight && now < open) {
            val wait = open - now
            val label = if (wait == 1) "Opens in 1 min" else "Opens in $wait min"
            return MarketLiveStatus(MarketLivePhase.UPCOMING, label, wait)
        }
        if (overnight && now in close until open) {
            val wait = open - now
            val label = if (wait == 1) "Opens in 1 min" else "Opens in $wait min"
            return MarketLiveStatus(MarketLivePhase.UPCOMING, label, wait)
        }

        return MarketLiveStatus(MarketLivePhase.CLOSED, "Closed • opens ${clockLabel(open)}")
    }
}
