package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccountPreferences
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.royalPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "royal_club_pro_prefs"
)

@Serializable
data class CachedChartRow(
    val dateLabel: String = "",
    val resultRaw: String = ""
)

@Serializable
data class CachedMarketItem(
    val id: String = "",
    val marketName: String = "",
    val openTime: String = "",
    val closeTime: String = "",
    val resultDisplay: String = "",
    val isOpen: Boolean = true,
    val chartRows: List<CachedChartRow> = emptyList(),
    val declaredAt: String = "",
    val rateCard: Map<String, Int> = emptyMap(),
    val minBidPaise: Long = 1000L,
    val maxBidPaise: Long = 100000L
) {
    fun toDomain(fallbackIndex: Int = 0): MarketScheduleItem = MarketDataSanitizer.sanitizeItem(
        MarketScheduleItem(
            id = id,
            marketName = marketName,
            openTime = openTime,
            closeTime = closeTime,
            resultDisplay = resultDisplay,
            isOpen = isOpen,
            chartRows = chartRows.map { it.dateLabel to it.resultRaw },
            declaredAt = declaredAt,
            rateCard = rateCard,
            minBidPaise = minBidPaise,
            maxBidPaise = maxBidPaise
        ),
        fallbackIndex
    )

    companion object {
        fun fromDomain(item: MarketScheduleItem): CachedMarketItem = CachedMarketItem(
            id = item.id,
            marketName = item.marketName,
            openTime = item.openTime,
            closeTime = item.closeTime,
            resultDisplay = item.resultDisplay,
            isOpen = item.isOpen,
            chartRows = item.chartRows.map { CachedChartRow(it.first, it.second) },
            declaredAt = item.declaredAt,
            rateCard = item.rateCard,
            minBidPaise = item.minBidPaise,
            maxBidPaise = item.maxBidPaise
        )
    }
}

@Serializable
data class CachedAnnouncementItem(
    val id: String,
    val title: String,
    val summary: String,
    val fullContent: String,
    val badge: String,
    val timestamp: String,
    val isPinned: Boolean = false
) {
    fun toDomain(): AnnouncementItem = AnnouncementItem(
        id = id,
        title = title,
        summary = summary,
        fullContent = fullContent,
        badge = badge,
        timestamp = timestamp,
        isPinned = isPinned
    )

    companion object {
        fun fromDomain(item: AnnouncementItem): CachedAnnouncementItem = CachedAnnouncementItem(
            id = item.id,
            title = item.title,
            summary = item.summary,
            fullContent = item.fullContent,
            badge = item.badge,
            timestamp = item.timestamp,
            isPinned = item.isPinned
        )
    }
}

@Serializable
data class CachedNotificationItem(
    val id: String,
    val title: String,
    val description: String,
    val categoryName: String,
    val dateLabel: String,
    val timeLabel: String,
    val isRead: Boolean,
    val threadId: String = ""
) {
    fun toDomain(): NotificationItem = NotificationItem(
        id = id,
        title = title,
        description = description,
        category = NotificationCategory.entries.firstOrNull { it.name == categoryName }
            ?: NotificationCategory.ANNOUNCEMENT,
        dateLabel = dateLabel,
        timeLabel = timeLabel,
        isRead = isRead,
        threadId = threadId
    )

    companion object {
        fun fromDomain(item: NotificationItem): CachedNotificationItem = CachedNotificationItem(
            id = item.id,
            title = item.title,
            description = item.description,
            categoryName = item.category.name,
            dateLabel = item.dateLabel,
            timeLabel = item.timeLabel,
            isRead = item.isRead,
            threadId = item.threadId
        )
    }
}

@Serializable
data class CachedDashboardPayload(
    val cachedUserId: String? = null,
    val markets: List<CachedMarketItem> = emptyList(),
    val announcements: List<CachedAnnouncementItem> = emptyList(),
    val notifications: List<CachedNotificationItem> = emptyList(),
    val walletBalance: Double? = null,
    val updatedAtMs: Long = 0L,
    val cacheVersion: Int = 0
)

data class RestoredDashboardCache(
    val markets: List<MarketScheduleItem> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val walletBalance: Double? = null
)

class SessionPreferencesStore(private val context: Context) {

    private val cacheJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private object Keys {
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val MPIN_CONFIGURED = booleanPreferencesKey("mpin_configured")
        val MPIN_VERIFY_PENDING = booleanPreferencesKey("mpin_verify_pending")
        val MPIN_SET_ON_SERVER = booleanPreferencesKey("mpin_set_on_server")
        val ANNOUNCEMENTS_PUSH = booleanPreferencesKey("announcements_push")
        val SECURITY_ALERTS_PUSH = booleanPreferencesKey("security_alerts_push")
        val COMPACT_DASHBOARD = booleanPreferencesKey("compact_dashboard")
        val MARKET_PUSH = booleanPreferencesKey("market_push")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIF_PERMISSION_PROMPTED = booleanPreferencesKey("notif_permission_prompted")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FCM_TOKEN_PREVIEW = stringPreferencesKey("fcm_token_preview")
        val LOCAL_AVATAR_URI = stringPreferencesKey("local_avatar_uri")
        val LAST_MEMBER_ID = stringPreferencesKey("last_member_id")
        val DASHBOARD_CACHE_JSON = stringPreferencesKey("dashboard_display_cache_v2")
    }

    val preferencesFlow: Flow<AccountPreferences> = context.royalPrefsDataStore.data
        .catch { err ->
            Log.w(TAG, "Preferences DataStore read failed, falling back to defaults: ${err.message}")
            emit(emptyPreferences())
        }
        .map { prefs ->
            AccountPreferences(
                biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
                mpinConfigured = prefs[Keys.MPIN_CONFIGURED] ?: false,
                mpinVerifyPending = prefs[Keys.MPIN_VERIFY_PENDING] ?: false,
                mpinSetOnServer = prefs[Keys.MPIN_SET_ON_SERVER] ?: true,
                announcementsPushEnabled = prefs[Keys.ANNOUNCEMENTS_PUSH] ?: true,
                securityAlertsPushEnabled = prefs[Keys.SECURITY_ALERTS_PUSH] ?: true,
                compactDashboardMode = prefs[Keys.COMPACT_DASHBOARD] ?: false,
                marketPushEnabled = prefs[Keys.MARKET_PUSH] ?: true,
                darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
                notificationPermissionPrompted = prefs[Keys.NOTIF_PERMISSION_PROMPTED] ?: false,
                appLanguage = prefs[Keys.APP_LANGUAGE] ?: "English",
                fcmTokenPreview = prefs[Keys.FCM_TOKEN_PREVIEW] ?: "Pending FCM Registration",
                localAvatarUri = prefs[Keys.LOCAL_AVATAR_URI],
                lastMemberId = prefs[Keys.LAST_MEMBER_ID]
            )
        }

    suspend fun readDashboardCache(expectedUserId: String?): RestoredDashboardCache = withContext(Dispatchers.IO) {
        try {
            val raw = context.royalPrefsDataStore.data.first()[Keys.DASHBOARD_CACHE_JSON]
                ?: return@withContext RestoredDashboardCache()
            withContext(Dispatchers.Default) {
                val payload = cacheJson.decodeFromString<CachedDashboardPayload>(raw)
                // Version 3 drops the old built-in demo market cache written by earlier builds.
                if (payload.cacheVersion < 3) return@withContext RestoredDashboardCache()
                val userMatches = !expectedUserId.isNullOrBlank() && payload.cachedUserId == expectedUserId
                val restoredMarkets = MarketDataSanitizer.sanitizeList(
                    payload.markets.mapIndexed { idx, item -> item.toDomain(idx) }
                )
                RestoredDashboardCache(
                    markets = restoredMarkets,
                    announcements = payload.announcements.map { it.toDomain() },
                    notifications = if (userMatches) payload.notifications.map { it.toDomain() } else emptyList(),
                    walletBalance = if (userMatches) payload.walletBalance else null
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Dashboard cache read failed: ${t.message}")
            RestoredDashboardCache()
        }
    }

    suspend fun saveDashboardCache(
        userId: String?,
        markets: List<MarketScheduleItem>,
        announcements: List<AnnouncementItem>,
        notifications: List<NotificationItem>,
        walletBalance: Double?
    ) {
        val encoded = withContext(Dispatchers.Default) {
            val safeMarkets = MarketDataSanitizer.sanitizeList(markets)
            val payload = CachedDashboardPayload(
                cachedUserId = userId?.takeIf { it.isNotBlank() },
                markets = safeMarkets.take(40).map { CachedMarketItem.fromDomain(it) },
                announcements = announcements.take(30).map { CachedAnnouncementItem.fromDomain(it) },
                notifications = if (!userId.isNullOrBlank()) {
                    notifications.take(50).map { CachedNotificationItem.fromDomain(it) }
                } else {
                    emptyList()
                },
                walletBalance = if (!userId.isNullOrBlank()) walletBalance else null,
                updatedAtMs = System.currentTimeMillis(),
                cacheVersion = 3
            )
            cacheJson.encodeToString(payload)
        }
        withContext(Dispatchers.IO) {
            safeEdit { prefs ->
                prefs[Keys.DASHBOARD_CACHE_JSON] = encoded
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        safeEdit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setMpinConfigured(configured: Boolean) {
        safeEdit { it[Keys.MPIN_CONFIGURED] = configured }
    }

    suspend fun setMpinVerifyPending(pending: Boolean) {
        safeEdit { it[Keys.MPIN_VERIFY_PENDING] = pending }
    }

    suspend fun setMpinSetOnServer(onServer: Boolean) {
        safeEdit { it[Keys.MPIN_SET_ON_SERVER] = onServer }
    }

    suspend fun setAnnouncementsPush(enabled: Boolean) {
        safeEdit { it[Keys.ANNOUNCEMENTS_PUSH] = enabled }
    }

    suspend fun setSecurityAlertsPush(enabled: Boolean) {
        safeEdit { it[Keys.SECURITY_ALERTS_PUSH] = enabled }
    }

    suspend fun setCompactDashboard(enabled: Boolean) {
        safeEdit { it[Keys.COMPACT_DASHBOARD] = enabled }
    }

    suspend fun setMarketPush(enabled: Boolean) {
        safeEdit { it[Keys.MARKET_PUSH] = enabled }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        safeEdit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun markNotificationPermissionPrompted() {
        safeEdit { it[Keys.NOTIF_PERMISSION_PROMPTED] = true }
    }

    suspend fun setAppLanguage(language: String) {
        safeEdit { it[Keys.APP_LANGUAGE] = language }
    }

    suspend fun updateFcmToken(token: String) {
        safeEdit { it[Keys.FCM_TOKEN_PREVIEW] = token }
    }

    suspend fun updateAvatarUri(uri: String?) {
        safeEdit { prefs ->
            if (uri == null) prefs.remove(Keys.LOCAL_AVATAR_URI)
            else prefs[Keys.LOCAL_AVATAR_URI] = uri
        }
    }

    suspend fun updateLastMemberId(memberId: String?) {
        safeEdit { prefs ->
            if (memberId == null) prefs.remove(Keys.LAST_MEMBER_ID)
            else prefs[Keys.LAST_MEMBER_ID] = memberId
        }
    }

    suspend fun clearSession() {
        safeEdit { prefs ->
            prefs.remove(Keys.LAST_MEMBER_ID)
            prefs.remove(Keys.LOCAL_AVATAR_URI)
            prefs[Keys.MPIN_CONFIGURED] = false
            prefs[Keys.MPIN_VERIFY_PENDING] = false
            prefs.remove(Keys.MPIN_SET_ON_SERVER)
            prefs[Keys.BIOMETRIC_ENABLED] = false
            val rawCache = prefs[Keys.DASHBOARD_CACHE_JSON]
            if (!rawCache.isNullOrBlank()) {
                runCatching {
                    val existing = cacheJson.decodeFromString<CachedDashboardPayload>(rawCache)
                    prefs[Keys.DASHBOARD_CACHE_JSON] = cacheJson.encodeToString(
                        existing.copy(
                            cachedUserId = null,
                            notifications = emptyList(),
                            walletBalance = null
                        )
                    )
                }.onFailure {
                    prefs.remove(Keys.DASHBOARD_CACHE_JSON)
                }
            }
        }
    }

    private suspend fun safeEdit(transform: suspend (MutablePreferences) -> Unit) {
        try {
            context.royalPrefsDataStore.edit(transform)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Preferences DataStore write failed: ${t.message}")
        }
    }

    private companion object {
        const val TAG = "SessionPreferences"
    }
}
