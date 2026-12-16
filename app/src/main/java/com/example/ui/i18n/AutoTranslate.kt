package com.example.ui.i18n

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Translates free text that comes from the server (notices, banners, announcements,
 * server messages) into the selected app language. Results are cached in memory and
 * saved on the phone, so the same translation shows at once after the app is opened again.
 */
object AutoTranslator {
    private const val TAG = "AutoTranslator"
    private const val PREFS = "royal_auto_translations"
    private const val KEY_MAP = "map"
    private const val MAX_SAVED = 600
    // Bump when translation quality changes, so old saved results are not shown again.
    const val KEY_VERSION = "v2"
    private val codes = listOf("hi", "kn", "te", "mr", "gu")
    @Volatile private var prefs: android.content.SharedPreferences? = null
    private var loaded = false
    // Disk copy of the translations. Saved on a worker thread, never on the UI thread.
    private val diskLock = Any()
    private val diskMap = LinkedHashMap<String, String>()
    private val saveQueued = AtomicBoolean(false)
    private val saveExecutor = Executors.newSingleThreadExecutor()

    /** Loads saved translations from the phone. Call once at app start, on the main thread. */
    fun init(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs = p
            val saved = p.getString(KEY_MAP, null) ?: return@runCatching
            val obj = JSONObject(saved)
            val map = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) map[k] = v
            }
            if (map.isNotEmpty()) {
                AppLocale.autoTranslations.putAll(map)
                synchronized(diskLock) { diskMap.putAll(map) }
            }
        }.onFailure { Log.w(TAG, "Load saved translations failed: ${it.message}") }
    }

    /**
     * Asks the worker thread to save the translations. Many new lines in one frame
     * become one write, and the UI thread does no file work.
     */
    private fun schedulePersist() {
        if (!saveQueued.compareAndSet(false, true)) return
        saveExecutor.execute {
            saveQueued.set(false)
            val p = prefs ?: return@execute
            val snapshot = synchronized(diskLock) {
                if (diskMap.size > MAX_SAVED) {
                    val trimmed = LinkedHashMap<String, String>()
                    diskMap.entries.toList().takeLast(MAX_SAVED).forEach { trimmed[it.key] = it.value }
                    diskMap.clear()
                    diskMap.putAll(trimmed)
                }
                LinkedHashMap(diskMap)
            }
            val obj = JSONObject()
            for ((k, v) in snapshot) obj.put(k, v)
            runCatching { p.edit().putString(KEY_MAP, obj.toString()).apply() }
                .onFailure { Log.w(TAG, "Save translations failed: ${it.message}") }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    // A line that failed once is not requested again on every redraw. A fresh app open retries it.
    private val attempted = ConcurrentHashMap.newKeySet<String>()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Schedules a translation for [text] when it is English or Hinglish text. */
    fun request(text: String, index: Int) {
        if (index !in codes.indices) return
        val key = "${KEY_VERSION}|$index|$text"
        if (!attempted.add(key)) return
        if (!inFlight.add(key)) return
        scope.launch {
            try {
                val translated = translateLines(text, codes[index])
                if (translated.isNotBlank() && translated != text) {
                    mainHandler.post {
                        AppLocale.autoTranslations[key] = translated
                        synchronized(diskLock) { diskMap[key] = translated }
                        schedulePersist()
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

    /** Translates one line. Hinglish goes through Hindi first, so every language gets the meaning. */
    private fun translateChunk(raw: String, code: String): String? {
        if (raw.isBlank()) return raw
        if (!HinglishDetector.looksLikeHinglish(raw)) return translateRaw(raw, "en", code)
        val hindi = translateRaw(raw, "en", "hi") ?: return null
        if (code == "hi") return hindi
        return translateRaw(hindi, "hi", code)
    }

    /** One source language to one target language; long text is split into safe chunks. */
    private fun translateRaw(raw: String, from: String, code: String): String? {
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
                val done = translateRaw(part, from, code) ?: return null
                out.append(done)
                start = end
            }
            return out.toString()
        }
        val encoded = URLEncoder.encode(raw, "UTF-8")
        val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=$from&tl=$code&dt=t&q=$encoded")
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
