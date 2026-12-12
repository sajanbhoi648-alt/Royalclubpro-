package com.example.data.fcm

import android.content.Context
import com.example.domain.model.WinCelebration
import org.json.JSONArray
import org.json.JSONObject

/**
 * Holds a win that arrived while the app was closed, so the congratulations
 * popup still shows on the next open.
 */
object WinCelebrationStore {

    private const val PREFS = "rcp_win_celebrations"
    private const val KEY_PENDING = "pending"
    private const val MAX_PENDING = 5

    fun save(context: Context, celebration: WinCelebration) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val list = read(prefs)
            if (list.any { it.id == celebration.id }) return
            val next = (list + celebration).takeLast(MAX_PENDING)
            prefs.edit().putString(KEY_PENDING, encode(next)).apply()
        }
    }

    /** Returns the saved wins and clears them. */
    fun takeAll(context: Context): List<WinCelebration> {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val list = read(prefs)
            if (list.isNotEmpty()) prefs.edit().remove(KEY_PENDING).apply()
            list
        }.getOrDefault(emptyList())
    }

    private fun read(prefs: android.content.SharedPreferences): List<WinCelebration> {
        val raw = prefs.getString(KEY_PENDING, null) ?: return emptyList()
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

    private fun encode(items: List<WinCelebration>): String {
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
}
