package com.example.ui.i18n

import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Translates free text that comes from the server (notices, banners, announcements,
 * server messages) into the selected app language. Results are cached in memory and
 * pushed into [AppLocale.autoTranslations], so the screen redraws as soon as a line is ready.
 */
object AutoTranslator {
    private const val TAG = "AutoTranslator"
    private val codes = listOf("hi", "kn", "te", "mr", "gu")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Schedules a translation for [text] when it is plain English text. */
    fun request(text: String, index: Int) {
        if (index !in codes.indices) return
        val key = "$index|$text"
        if (!inFlight.add(key)) return
        scope.launch {
            try {
                val translated = translateLines(text, codes[index])
                if (translated.isNotBlank() && translated != text) {
                    mainHandler.post {
                        AppLocale.autoTranslations = AppLocale.autoTranslations + (key to translated)
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Auto translate failed: ${t.message}")
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun translateLines(text: String, code: String): String {
        val lines = text.split('\n')
        if (lines.size == 1) return translateChunk(text, code) ?: text
        return lines.joinToString("\n") { line ->
            if (line.isBlank()) line else translateChunk(line, code) ?: line
        }
    }

    /** One GET to the public translate endpoint; long lines are split into safe chunks. */
    private fun translateChunk(raw: String, code: String): String? {
        if (raw.isBlank()) return raw
        if (raw.length > 900) {
            val out = StringBuilder()
            var start = 0
            while (start < raw.length) {
                var end = (start + 900).coerceAtMost(raw.length)
                if (end < raw.length) {
                    val cut = raw.lastIndexOf(' ', end)
                    if (cut > start + 300) end = cut
                }
                val part = raw.substring(start, end)
                val done = translateChunk(part, code) ?: return null
                out.append(done)
                start = end
            }
            return out.toString()
        }
        val encoded = URLEncoder.encode(raw, "UTF-8")
        val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=$code&dt=t&q=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONArray(body)
            val parts = root.optJSONArray(0) ?: return null
            val out = StringBuilder()
            for (i in 0 until parts.length()) {
                val seg = parts.optJSONArray(i) ?: continue
                out.append(seg.optString(0))
            }
            out.toString().ifBlank { null }
        } finally {
            conn.disconnect()
        }
    }
}
