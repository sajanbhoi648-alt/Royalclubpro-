package com.example.data.remote

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Keeps the session cookie that https://api.royalclubpro.com/api sets on login.
 * The admin panel runs in a browser and uses the same cookie, so the app must
 * send it back on every call (GET /me, GET /markets, ...).
 */
object SharedCookieJar : CookieJar {

    private val cookies = mutableListOf<Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookieList: List<Cookie>) {
        synchronized(cookies) {
            cookieList.forEach { newCookie ->
                cookies.removeAll { it.name == newCookie.name && it.domain == newCookie.domain }
                cookies.add(newCookie)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        synchronized(cookies) {
            cookies.removeAll { it.expiresAt < now }
            return cookies.filter { it.matches(url) }
        }
    }

    fun clear() {
        synchronized(cookies) { cookies.clear() }
    }
}
