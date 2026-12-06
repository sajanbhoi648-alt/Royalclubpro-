package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccountPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.royalPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "royal_club_pro_prefs"
)

class SessionPreferencesStore(private val context: Context) {

    private object Keys {
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val MPIN_CONFIGURED = booleanPreferencesKey("mpin_configured")
        val ANNOUNCEMENTS_PUSH = booleanPreferencesKey("announcements_push")
        val SECURITY_ALERTS_PUSH = booleanPreferencesKey("security_alerts_push")
        val COMPACT_DASHBOARD = booleanPreferencesKey("compact_dashboard")
        val NOTIF_PERMISSION_PROMPTED = booleanPreferencesKey("notif_permission_prompted")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FCM_TOKEN_PREVIEW = stringPreferencesKey("fcm_token_preview")
        val LOCAL_AVATAR_URI = stringPreferencesKey("local_avatar_uri")
        val LAST_MEMBER_ID = stringPreferencesKey("last_member_id")
    }

    val preferencesFlow: Flow<AccountPreferences> = context.royalPrefsDataStore.data.map { prefs ->
        AccountPreferences(
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            mpinConfigured = prefs[Keys.MPIN_CONFIGURED] ?: false,
            announcementsPushEnabled = prefs[Keys.ANNOUNCEMENTS_PUSH] ?: true,
            securityAlertsPushEnabled = prefs[Keys.SECURITY_ALERTS_PUSH] ?: true,
            compactDashboardMode = prefs[Keys.COMPACT_DASHBOARD] ?: false,
            notificationPermissionPrompted = prefs[Keys.NOTIF_PERMISSION_PROMPTED] ?: false,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "हिन्दी",
            fcmTokenPreview = prefs[Keys.FCM_TOKEN_PREVIEW] ?: "Pending FCM Registration",
            localAvatarUri = prefs[Keys.LOCAL_AVATAR_URI],
            lastMemberId = prefs[Keys.LAST_MEMBER_ID]
        )
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setMpinConfigured(configured: Boolean) {
        context.royalPrefsDataStore.edit { it[Keys.MPIN_CONFIGURED] = configured }
    }

    suspend fun setAnnouncementsPush(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[Keys.ANNOUNCEMENTS_PUSH] = enabled }
    }

    suspend fun setSecurityAlertsPush(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[Keys.SECURITY_ALERTS_PUSH] = enabled }
    }

    suspend fun setCompactDashboard(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[Keys.COMPACT_DASHBOARD] = enabled }
    }

    suspend fun markNotificationPermissionPrompted() {
        context.royalPrefsDataStore.edit { it[Keys.NOTIF_PERMISSION_PROMPTED] = true }
    }

    suspend fun setAppLanguage(language: String) {
        context.royalPrefsDataStore.edit { it[Keys.APP_LANGUAGE] = language }
    }

    suspend fun updateFcmToken(token: String) {
        context.royalPrefsDataStore.edit { it[Keys.FCM_TOKEN_PREVIEW] = token }
    }

    suspend fun updateAvatarUri(uri: String?) {
        context.royalPrefsDataStore.edit { prefs ->
            if (uri == null) prefs.remove(Keys.LOCAL_AVATAR_URI)
            else prefs[Keys.LOCAL_AVATAR_URI] = uri
        }
    }

    suspend fun updateLastMemberId(memberId: String?) {
        context.royalPrefsDataStore.edit { prefs ->
            if (memberId == null) prefs.remove(Keys.LAST_MEMBER_ID)
            else prefs[Keys.LAST_MEMBER_ID] = memberId
        }
    }

    suspend fun clearSession() {
        context.royalPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_MEMBER_ID)
            prefs.remove(Keys.LOCAL_AVATAR_URI)
            prefs[Keys.MPIN_CONFIGURED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
        }
    }
}
