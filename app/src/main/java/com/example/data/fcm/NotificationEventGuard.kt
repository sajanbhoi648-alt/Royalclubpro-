package com.example.data.fcm

import kotlin.math.absoluteValue

/**
 * Remembers the push events that were already shown, so one market result can
 * never appear twice: not from a token push plus a topic push, and not from a
 * repeated delivery of the same event.
 */
object NotificationEventGuard {

    private const val TTL_MS = 12 * 60 * 60 * 1000L
    private const val MAX_EVENTS = 128

    private val seen = LinkedHashMap<String, Long>()

    /**
     * True when this event was already shown. The first call for an event
     * remembers it and returns false.
     */
    @Synchronized
    fun isDuplicate(eventId: String?): Boolean {
        val id = eventId?.trim().orEmpty()
        if (id.isEmpty()) return false

        val now = System.currentTimeMillis()
        val iterator = seen.entries.iterator()
        while (iterator.hasNext()) {
            if (now - iterator.next().value > TTL_MS) iterator.remove()
        }

        val last = seen[id]
        if (last != null) return true

        seen[id] = now
        while (seen.size > MAX_EVENTS) {
            val oldest = seen.keys.firstOrNull() ?: break
            seen.remove(oldest)
        }
        return false
    }

    /** Stable Android notification id for one event. */
    fun notificationId(eventId: String?): Int {
        val id = eventId?.trim().orEmpty()
        if (id.isEmpty()) return 91001
        return (id.hashCode().absoluteValue % Int.MAX_VALUE).coerceAtLeast(1)
    }
}
