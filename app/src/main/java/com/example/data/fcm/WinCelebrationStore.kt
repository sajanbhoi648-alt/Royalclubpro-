package com.example.data.fcm

import android.content.Context
import com.example.domain.model.WinCelebration
import org.json.JSONArray
import org.json.JSONObject

/**
 * Holds won bids until the member closes each congratulations popup. A win
 * stays here across app restarts, so a win that came while the member was away
 * still shows on the next open. Each win shows one by one.
 *
 * All data is kept per member (user id), so one member's wins never show to
 * another member on the same phone.
 */
object WinCelebrationStore {

    private const val PREFS = "rcp_win_celebrations"
    private const val KEY_ACTIVE_USER = "active_user"
    private const val KEY_PENDING = "pending"
    private const val KEY_SEEN_KEYS = "seen_keys"
    private const val KEY_SEEN_BIDS = "seen_bid_ids"
    private const val KEY_SEEN_BIDS_INIT = "seen_bid_ids_init"
    private const val MAX_PENDING = 30
    private const val MAX_SEEN_KEYS = 300
    private const val MAX_SEEN_BIDS = 500

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun scopedKey(userId: String, name: String) = "u:$userId:$name"

    /** The member that is signed in now. Null when nobody is signed in. */
    fun activeUser(context: Context): String? =
        prefs(context).getString(KEY_ACTIVE_USER, null)?.trim()?.takeIf { it.isNotEmpty() }

    /** Sets the member that receives the popups. Null clears it on sign out. */
    fun setActiveUser(context: Context, userId: String?) {
        runCatching {
            val store = prefs(context)
            val clean = userId?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) store.edit().remove(KEY_ACTIVE_USER).apply()
            else store.edit().putString(KEY_ACTIVE_USER, clean).apply()
        }
    }

    /** Wins waiting for the member to see them. Does not clear the list. */
    fun pending(context: Context, userId: String? = activeUser(context)): List<WinCelebration> {
        if (userId.isNullOrBlank()) return emptyList()
        return runCatching { readPending(prefs(context), userId) }.getOrDefault(emptyList())
    }

    /**
     * Adds a win to the member's waiting list. Returns false when the same win
     * is already waiting or was already closed by the member. A new bid id (or
     * a new push event id) makes a new win, even for the same number on a later
     * day.
     */
    fun enqueue(
        context: Context,
        celebration: WinCelebration,
        userId: String? = activeUser(context)
    ): Boolean {
        if (userId.isNullOrBlank()) return false
        return runCatching {
            val store = prefs(context)
            val waiting = readPending(store, userId)
            if (waiting.any { it.id == celebration.id }) return false
            val keys = keysFor(celebration)
            val seen = readStringSet(store, scopedKey(userId, KEY_SEEN_KEYS))
            val waitingKeys = waiting.flatMap { keysFor(it) }.toSet()
            if (keys.any { it in seen || it in waitingKeys } && keys.isNotEmpty()) return false
            val next = (waiting + celebration).takeLast(MAX_PENDING)
            store.edit().putString(scopedKey(userId, KEY_PENDING), encodePending(next)).apply()
            true
        }.getOrDefault(false)
    }

    /** Called when the member closes the popup. The win never shows again. */
    fun dismiss(context: Context, id: String, userId: String? = activeUser(context)) {
        if (userId.isNullOrBlank()) return
        runCatching {
            val store = prefs(context)
            val waiting = readPending(store, userId)
            val closed = waiting.firstOrNull { it.id == id }
            val rest = waiting.filterNot { it.id == id }
            val editor = store.edit().putString(scopedKey(userId, KEY_PENDING), encodePending(rest))
            if (closed != null) {
                val seenKey = scopedKey(userId, KEY_SEEN_KEYS)
                val seen = (readStringSet(store, seenKey) + keysFor(closed)).toList().takeLast(MAX_SEEN_KEYS)
                editor.putString(seenKey, JSONArray(seen).toString())
            }
            editor.apply()
        }
    }

    /**
     * Bid ids whose win popup was already handled. Null on the first run for
     * this member, so old history wins can stay quiet.
     */
    fun seenBidIds(context: Context, userId: String? = activeUser(context)): Set<String>? {
        if (userId.isNullOrBlank()) return emptySet()
        val store = prefs(context)
        if (!store.getBoolean(scopedKey(userId, KEY_SEEN_BIDS_INIT), false)) return null
        return readStringSet(store, scopedKey(userId, KEY_SEEN_BIDS))
    }

    fun initSeenBidIds(
        context: Context,
        ids: Collection<String>,
        userId: String? = activeUser(context)
    ) {
        if (userId.isNullOrBlank()) return
        val store = prefs(context)
        val list = ids.toList().takeLast(MAX_SEEN_BIDS)
        store.edit()
            .putString(scopedKey(userId, KEY_SEEN_BIDS), JSONArray(list).toString())
            .putBoolean(scopedKey(userId, KEY_SEEN_BIDS_INIT), true)
            .apply()
    }

    fun addSeenBidIds(
        context: Context,
        ids: Collection<String>,
        userId: String? = activeUser(context)
    ) {
        if (ids.isEmpty() || userId.isNullOrBlank()) return
        val store = prefs(context)
        val key = scopedKey(userId, KEY_SEEN_BIDS)
        val next = (readStringSet(store, key) + ids).toList().takeLast(MAX_SEEN_BIDS)
        store.edit().putString(key, JSONArray(next).toString()).apply()
    }

    /**
     * One key per number: win id + market + session + number. The win id is the
     * bid id ("bid-...") or the push event id, so the same number played again
     * on a new bid or a new day gives a new key and a new popup.
     */
    private fun keysFor(c: WinCelebration): Set<String> {
        val id = c.id.trim().lowercase()
        val market = c.marketName.trim().lowercase()
        val session = c.gameType.substringBefore("•").trim().uppercase()
            .takeIf { it == "OPEN" || it == "CLOSE" } ?: ""
        val numbers = c.numbers.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val base = "$id|$market|$session"
        if (numbers.isEmpty()) {
            return setOf("$base|${c.gameType.trim().lowercase()}")
        }
        return numbers.mapTo(HashSet()) { "$base|$it" }
    }

    private fun readPending(store: android.content.SharedPreferences, userId: String): List<WinCelebration> {
        val raw = store.getString(scopedKey(userId, KEY_PENDING), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                WinCelebration(
                    id = obj.optString("id"),
                    marketName = obj.optString("market"),
                    numbers = obj.optString("numbers"),
                    winAmount = obj.optDouble("amount", 0.0),
                    winCount = obj.optInt("count", 1),
                    gameType = obj.optString("gameType")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePending(items: List<WinCelebration>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("market", item.marketName)
                    put("numbers", item.numbers)
                    put("amount", item.winAmount)
                    put("count", item.winCount)
                    put("gameType", item.gameType)
                }
            )
        }
        return array.toString()
    }

    private fun readStringSet(store: android.content.SharedPreferences, key: String): Set<String> {
        val raw = store.getString(key, null) ?: return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { array.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
        }.getOrDefault(emptySet())
    }
}
