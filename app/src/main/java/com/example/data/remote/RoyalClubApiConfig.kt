package com.example.data.remote

import com.example.BuildConfig

/**
 * Central configuration for connecting ROYAL CLUB PRO to your live backend and support channels.
 *
 * Configure [ROYAL_CLUB_API_BASE_URL] in AI Studio Secrets or `.env`
 * (e.g., "https://api.royalclubpro.com/api/v1/") to enable live REST auth and data sync.
 */
object RoyalClubApiConfig {
    const val DEFAULT_BASE_URL = "https://api.royalclubpro.com/api/"

    val BASE_URL: String
        get() = normalizeBaseUrl(BuildConfig.ROYAL_CLUB_API_BASE_URL).ifBlank { DEFAULT_BASE_URL }

    val isConfigured: Boolean
        get() = BASE_URL.isNotBlank()

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().removeSurrounding("\"")
        if (trimmed.isBlank()) return ""
        val withTrailingSlash = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return if (
            withTrailingSlash.startsWith("https://", ignoreCase = true) ||
            withTrailingSlash.startsWith("http://", ignoreCase = true)
        ) {
            withTrailingSlash
        } else {
            ""
        }
    }

    const val WHATSAPP_SUPPORT_URL = "https://wa.me/15550199000?text=Hello%20Royal%20Club%20Pro%20Concierge"
    const val TELEGRAM_SUPPORT_URL = "https://t.me/RoyalClubProSupport"

    const val TOPIC_GENERAL_ANNOUNCEMENTS = "rcp_general_announcements"
    const val TOPIC_SECURITY_ALERTS = "rcp_security_alerts"
    const val TOPIC_MARKET_UPDATES = "rcp_market_updates"
}
