package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.fcm.FcmSyncBridge
import com.example.data.fcm.NotificationChannelHelper
import com.example.data.fcm.WinCelebrationStore
import com.example.data.firebase.FirebaseFirestoreRepository
import com.example.data.firebase.safeFirebaseAuth
import com.example.data.firebase.safeFirebaseUser
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.local.AndroidKeystoreSessionVault
import com.example.data.local.MpinSecurityHasher
import com.example.data.local.MpinVerifyOutcome
import com.example.data.local.SessionPreferencesStore
import com.example.data.local.SessionVault
import com.example.data.local.StoredSessionRecord
import com.example.data.network.NetworkMonitor
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.RoyalClubApiConfig
import com.example.data.repository.BackendRoyalClubRepository
import com.example.data.repository.RoyalClubPreviewCatalog
import com.example.domain.model.AccountPreferences
import com.example.domain.model.AdminAuditEntry
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminProfile
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.ApiError
import com.example.domain.model.ApiResult
import com.example.domain.model.AuthInputValidator
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.DepositRecord
import com.example.domain.model.DraftBidItem
import com.example.domain.model.FaqItem
import com.example.domain.model.GameModeInfo
import com.example.domain.model.LiveAlert
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketBidSession
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberBidPlacementBundle
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PaymentGatewayInput
import com.example.domain.model.PaymentGatewayOption
import com.example.domain.model.PaymentOrder
import com.example.domain.model.PayoutDetails
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatThread
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserRole
import com.example.domain.model.WinCelebration
import com.example.domain.model.WithdrawalRecord
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    ANNOUNCEMENT("Announcements"),
    SECURITY("Security")
}

enum class ConfirmActionKind {
    PLACE_BID,
    LOGOUT
}

sealed interface SystemPopup {
    data class ValidationError(
        val title: String = "Check Input",
        val message: String,
        val badge: String = "VALIDATION"
    ) : SystemPopup

    data class InsufficientBalance(
        val title: String = "Insufficient Balance",
        val message: String,
        val requiredAmount: Double = 0.0,
        val currentBalance: Double = 0.0
    ) : SystemPopup

    data class MarketClosed(
        val title: String = "Market Closed",
        val message: String,
        val badge: String = "TIMING RESTRICTION"
    ) : SystemPopup

    data class ConfirmAction(
        val badge: String,
        val title: String,
        val message: String,
        val confirmText: String = "Confirm",
        val cancelText: String = "Cancel",
        val summaryLines: List<Pair<String, String>> = emptyList(),
        val kind: ConfirmActionKind
    ) : SystemPopup

    data class Success(
        val badge: String = "SUCCESS",
        val title: String,
        val message: String,
        val detailLines: List<Pair<String, String>> = emptyList()
    ) : SystemPopup

    data class NetworkError(
        val badge: String = "SYSTEM ERROR",
        val title: String = "Connection Error",
        val message: String,
        val canRetry: Boolean = true
    ) : SystemPopup
}

data class RoyalClubUiState(
    val isSessionChecking: Boolean = true,
    val isAuthenticated: Boolean = false,
    val hasPersistedUnlockSession: Boolean = false,
    val pendingQuickUnlock: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    // True only when the app syncs by itself (polling). Manual refresh leaves it false,
    // so the floating sync panel stays hidden on pull-to-refresh and on the refresh button.
    val isAutoSyncing: Boolean = false,
    val isOnline: Boolean = true,
    val simulatedOfflineMode: Boolean = false,
    val activeError: ApiError? = null,
    val transientMessage: String? = null,
    val memberProfile: MemberProfile? = null,
    val announcements: List<AnnouncementItem> = emptyList(),
    val markets: List<MarketScheduleItem> = emptyList(),
    val walletBalance: Double = 0.0,
    val bidsReference: List<BidReferenceItem> = emptyList(),
    val passbookReference: List<PassbookReferenceItem> = emptyList(),
    val deposits: List<DepositRecord> = emptyList(),
    val withdrawals: List<WithdrawalRecord> = emptyList(),
    val payoutDetails: PayoutDetails = PayoutDetails(),
    val notifications: List<NotificationItem> = emptyList(),
    val notificationFilter: NotificationFilter = NotificationFilter.ALL,
    val supportTickets: List<SupportTicket> = emptyList(),
    val supportChatThreads: List<SupportChatThread> = emptyList(),
    val activeSupportChat: SupportChatThread? = null,
    val isSupportChatLoading: Boolean = false,
    val isSendingSupportChat: Boolean = false,
    val faqs: List<FaqItem> = RoyalClubPreviewCatalog.staticFaqs,
    val adminUsers: List<AdminUserRecord> = emptyList(),
    val adminAuditLogs: List<AdminAuditEntry> = emptyList(),
    val preferences: AccountPreferences = AccountPreferences(),
    val lastSyncedLabel: String = "Not synced yet",
    val backendConfigured: Boolean = RoyalClubApiConfig.isConfigured,
    val selectedPlayMarketId: String = "",
    val selectedModeIndex: Int = 0,
    val firebaseUserId: String? = null,
    val isAdminAuthenticated: Boolean = false,
    val adminProfile: AdminProfile? = null,
    val otpCooldownSeconds: Int = 0,
    val otpSentContact: String? = null,
    val resetOtpCooldownSeconds: Int = 0,
    val resetOtpSentContact: String? = null,
    val mpinFailedAttempts: Int = 0,
    val mpinMaxAttempts: Int = MpinSecurityHasher.MAX_FAILED_ATTEMPTS,
    val mpinLockedOut: Boolean = false,
    // True when the server rejected the token (401). The sheet stays until LOGIN is pressed.
    val sessionExpired: Boolean = false,
    val paymentGateways: List<PaymentGatewayOption> = emptyList(),
    val activePaymentOrder: PaymentOrder? = null,
    val isPaymentProcessing: Boolean = false,
    val adminPaymentGateways: List<AdminPaymentGateway> = emptyList(),
    val systemPopup: SystemPopup? = null,
    val liveAlert: LiveAlert? = null,
    val winCelebration: WinCelebration? = null
) {
    val walletDisplay: String
        get() {
            val rounded = kotlin.math.round(walletBalance * 10.0) / 10.0
            return if (rounded % 1.0 == 0.0) {
                "₹${rounded.toLong()}"
            } else {
                "₹$rounded"
            }
        }

    val unreadNotificationCount: Int
        get() = notifications.count { !it.isRead }

    val filteredNotifications: List<NotificationItem>
        get() = when (notificationFilter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filter { !it.isRead }
            NotificationFilter.ANNOUNCEMENT -> notifications.filter {
                it.category == NotificationCategory.ANNOUNCEMENT
            }
            NotificationFilter.SECURITY -> notifications.filter {
                it.category == NotificationCategory.SECURITY
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val networkMonitor = NetworkMonitor(application)
    private val preferencesStore = SessionPreferencesStore(application)
    private val sessionVault: SessionVault = AndroidKeystoreSessionVault(application)
    private val repository = BackendRoyalClubRepository(networkMonitor)
    private val firestoreRepo = FirebaseFirestoreRepository(application)
    private var firestoreSyncJob: Job? = null
    private var dashboardRefreshJob: Job? = null
    private var dashboardAutoRefreshJob: Job? = null

    /* Live alerts: admin notices, announcements and new results. */
    private val pendingLiveAlerts = ArrayDeque<LiveAlert>()
    private val seenNotificationIds = HashSet<String>()
    private val seenAnnouncementIds = HashSet<String>()
    private val lastMarketResults = HashMap<String, String>()
    private var liveAlertsPrimed = false
    private var adminRefreshJob: Job? = null
    private var otpCooldownJob: Job? = null
    private var resetOtpCooldownJob: Job? = null

    private data class PendingBidRequest(
        val market: MarketScheduleItem,
        val mode: GameModeInfo,
        val session: String,
        val bids: List<DraftBidItem>,
        val onSuccess: () -> Unit
    )

    private var pendingBidRequest: PendingBidRequest? = null
    private var pendingRetryAction: (() -> Unit)? = null

    private val _state = MutableStateFlow(
        RoyalClubUiState(
            isOnline = networkMonitor.isOnline.value,
            backendConfigured = RoyalClubApiConfig.isConfigured
        )
    )

    val uiState: StateFlow<RoyalClubUiState> = combine(
        _state,
        networkMonitor.isOnline,
        preferencesStore.preferencesFlow
    ) { internal, online, prefs ->
        val effectiveOnline = online && !internal.simulatedOfflineMode
        internal.copy(
            isOnline = effectiveOnline,
            preferences = prefs,
            memberProfile = internal.memberProfile?.copy(localAvatarUri = prefs.localAvatarUri)
        )
    }.catch { t ->
        Log.w(VIEWMODEL_TAG, "uiState combine error: ${t.message}")
        emit(_state.value.copy(isSessionChecking = false))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoyalClubUiState()
    )

    private val _authActionSuccessEvent = MutableStateFlow<String?>(null)
    val authActionSuccessEvent: StateFlow<String?> = _authActionSuccessEvent.asStateFlow()

    private val safeCoroutineHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        Log.e(VIEWMODEL_TAG, "Unhandled coroutine exception safely intercepted: ${throwable.message}", throwable)
        _state.update {
            it.copy(
                isSessionChecking = false,
                isLoading = false,
                isRefreshing = false,
                isAutoSyncing = false
            )
        }
    }

    init {
        NotificationChannelHelper.ensureChannelsCreated(application)

        NetworkClientFactory.setTokensUpdatedListener { accessToken, refreshToken ->
            viewModelScope.launch(safeCoroutineHandler) {
                runCatching { sessionVault.updateMemberTokens(accessToken, refreshToken) }
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            NetworkClientFactory.sessionExpiredEvents.collect { reason ->
                runCatching {
                    if (_state.value.isAuthenticated || _state.value.hasPersistedUnlockSession) {
                        forceSessionExpiredLogout(reason)
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(VIEWMODEL_TAG, "sessionExpiredEvents collect error: ${err.message}")
                }
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            restorePersistedSession()
        }

        viewModelScope.launch(safeCoroutineHandler) {
            FcmSyncBridge.latestToken.collect { token ->
                try {
                    preferencesStore.updateFcmToken(token)
                    try {
                        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("royal_club_all")
                    } catch (t: Throwable) {
                        Log.w(VIEWMODEL_TAG, "FCM topic subscribe error: ${t.message}")
                    }
                    if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
                        val topics = buildSelectedTopics(uiState.value.preferences)
                        repository.syncFcmToken(token, topics)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "FCM token sync error: ${t.message}")
                }
            }
        }

        // Every time a member signs in, send the current device token to the server
        // again. A token made before login is never sent otherwise.
        viewModelScope.launch(safeCoroutineHandler) {
            var wasAuthenticated = false
            _state.collect { snapshot ->
                if (snapshot.isAuthenticated && !wasAuthenticated) {
                    syncDevicePushToken()
                    showPendingWinCelebrations()
                }
                wasAuthenticated = snapshot.isAuthenticated
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            FcmSyncBridge.winCelebrations.collect { celebration ->
                try {
                    _state.update { current ->
                        current.copy(winCelebration = current.winCelebration ?: celebration)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "Win celebration receive error: ${t.message}")
                }
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            FcmSyncBridge.incomingNotifications.collect { incoming ->
                try {
                    if (_state.value.isAuthenticated) {
                        _state.update { current ->
                            current.copy(notifications = listOf(incoming) + current.notifications)
                        }
                        seenNotificationIds.add(incoming.id)
                        // The real Firebase system notification is shown by
                        // RoyalClubMessagingService (foreground) or auto-displayed
                        // by FCM (background/killed). Do not also show an in-app
                        // banner, to avoid duplicate notifications per event.
                        refreshDashboardData()
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "FCM notification receive error: ${t.message}")
                }
            }
        }
    }

    /**
     * Reads the current Firebase token, joins the broadcast topic and saves the
     * token on the server. This keeps background pushes coming after a restart.
     */
    private fun syncDevicePushToken() {
        runCatching {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    val token = if (task.isSuccessful) task.result else null
                    if (token.isNullOrBlank()) return@addOnCompleteListener
                    viewModelScope.launch(safeCoroutineHandler) {
                        runCatching {
                            preferencesStore.updateFcmToken(token)
                            runCatching {
                                com.google.firebase.messaging.FirebaseMessaging.getInstance()
                                    .subscribeToTopic("royal_club_all")
                            }
                            if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
                                val topics = buildSelectedTopics(_state.value.preferences)
                                repository.syncFcmToken(token, topics)
                            }
                        }.onFailure { err ->
                            Log.w(VIEWMODEL_TAG, "Device token sync error: ${err.message}")
                        }
                    }
                }
        }.onFailure { err ->
            Log.w(VIEWMODEL_TAG, "Device token read error: ${err.message}")
        }
    }

    private suspend fun restorePersistedSession() {
        try {
            val stored = try {
                sessionVault.readSession()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(VIEWMODEL_TAG, "Failed to read encrypted session: ${t.message}")
                StoredSessionRecord()
            }

            val prefs = try {
                preferencesStore.preferencesFlow.first()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(VIEWMODEL_TAG, "Failed to read preferences: ${t.message}")
                AccountPreferences()
            }

            val firebaseUser = safeFirebaseUser(getApplication())
            val expectedCacheUid = stored.sessionUserId ?: stored.member?.memberId ?: firebaseUser?.uid
            val dashboardCache = runCatching {
                preferencesStore.readDashboardCache(expectedCacheUid)
            }.getOrNull()
            if (dashboardCache != null &&
                (dashboardCache.markets.isNotEmpty() || dashboardCache.announcements.isNotEmpty() || dashboardCache.notifications.isNotEmpty() || dashboardCache.walletBalance != null)
            ) {
                // Do not restore stale result numbers from the cache: keep schedule/times,
                // but show the pending placeholder until fresh backend data arrives.
                val safeCachedMarkets = MarketDataSanitizer.sanitizeList(
                    dashboardCache.markets.map { it.copy(resultDisplay = "", chartRows = emptyList(), declaredAt = "") }
                )
                _state.update { current ->
                    current.copy(
                        markets = if (safeCachedMarkets.isNotEmpty()) safeCachedMarkets else current.markets,
                        announcements = if (dashboardCache.announcements.isNotEmpty()) dashboardCache.announcements else current.announcements,
                        notifications = if (dashboardCache.notifications.isNotEmpty()) dashboardCache.notifications else current.notifications,
                        walletBalance = dashboardCache.walletBalance ?: current.walletBalance
                    )
                }
            }

            // Restore admin token if backend configured
            if (RoyalClubApiConfig.isConfigured && !stored.adminToken.isNullOrBlank()) {
                NetworkClientFactory.setAdminToken(stored.adminToken)
                _state.update {
                    it.copy(
                        isAdminAuthenticated = true,
                        adminProfile = stored.adminProfile?.toDomain()
                    )
                }
                refreshAdminConsoleData()
            } else if (!stored.adminToken.isNullOrBlank()) {
                sessionVault.clearAdminSession()
                NetworkClientFactory.clearAdminToken()
            }

            // Restore member session strictly from verified backend tokens or Firebase Auth
            if (RoyalClubApiConfig.isConfigured && (!stored.accessToken.isNullOrBlank() || !stored.refreshToken.isNullOrBlank())) {
                NetworkClientFactory.setAuthToken(stored.accessToken, stored.refreshToken)
                if (stored.member != null && !stored.accessToken.isNullOrBlank() && !stored.mpinLockedOut) {
                    applyCachedBackendSnapshot(stored, prefs, triggerBackgroundRefresh = true)
                } else {
                    val profileRes = withTimeoutOrNull(STARTUP_SESSION_PROBE_TIMEOUT_MS) {
                        repository.fetchProfile()
                    }
                    when (profileRes) {
                        is ApiResult.Success -> {
                            val hasLock = (prefs.mpinConfigured || prefs.biometricEnabled) && !stored.mpinLockedOut
                            _state.update {
                                it.copy(
                                    isSessionChecking = false,
                                    isAuthenticated = !hasLock,
                                    hasPersistedUnlockSession = true,
                                    pendingQuickUnlock = hasLock,
                                    memberProfile = profileRes.data,
                                    walletBalance = profileRes.data.referenceBadgeValue.toDoubleOrNull() ?: it.walletBalance,
                                    mpinFailedAttempts = stored.mpinFailedAttempts,
                                    mpinLockedOut = stored.mpinLockedOut,
                                    lastSyncedLabel = "Session Restored"
                                )
                            }
                            if (!hasLock) {
                                refreshDashboardData()
                                startDashboardAutoRefresh()
                            }
                        }
                        is ApiResult.Error -> {
                            if (profileRes.error is ApiError.Unauthorized) {
                                sessionVault.clearMemberSessionOnly()
                                NetworkClientFactory.clearAuthToken()
                                preferencesStore.clearSession()
                                _state.update {
                                    it.copy(
                                        isSessionChecking = false,
                                        isAuthenticated = false,
                                        hasPersistedUnlockSession = false,
                                        pendingQuickUnlock = false,
                                        activeError = profileRes.error
                                    )
                                }
                            } else {
                                applyCachedBackendSnapshot(stored, prefs)
                            }
                        }
                        null, is ApiResult.Loading -> {
                            // Startup network probe timed out (e.g. cold start); use cached snapshot if valid
                            applyCachedBackendSnapshot(stored, prefs, triggerBackgroundRefresh = true)
                        }
                    }
                }
            } else if (firebaseUser != null) {
                if (stored.mpinLockedOut) {
                    runCatching { safeFirebaseAuth(getApplication())?.signOut() }
                    sessionVault.clearMemberSessionOnly()
                    preferencesStore.clearSession()
                    _state.update {
                        it.copy(
                            isSessionChecking = false,
                            isAuthenticated = false,
                            hasPersistedUnlockSession = false,
                            pendingQuickUnlock = false,
                            mpinLockedOut = true,
                            activeError = ApiError.Unauthorized("MPIN was locked after failed attempts. Sign in with Password or Phone OTP.")
                        )
                    }
                    return
                }
                val requiresQuickUnlock = prefs.mpinConfigured || prefs.biometricEnabled
                if (requiresQuickUnlock) {
                    _state.update {
                        it.copy(
                            isSessionChecking = false,
                            isAuthenticated = false,
                            hasPersistedUnlockSession = true,
                            pendingQuickUnlock = true,
                            firebaseUserId = firebaseUser.uid,
                            memberProfile = stored.member?.toDomain() ?: buildFirebaseFallbackProfile(firebaseUser),
                            mpinFailedAttempts = stored.mpinFailedAttempts,
                            mpinLockedOut = stored.mpinLockedOut
                        )
                    }
                } else {
                    _state.update { it.copy(isSessionChecking = false) }
                    onGoogleFirebaseAuthenticated(firebaseUser)
                }
            } else {
                // Unauthenticated on startup: purge any dangling MPIN/biometric flags or tokens
                sessionVault.clearMemberSessionOnly()
                NetworkClientFactory.clearAuthToken()
                if (prefs.mpinConfigured || prefs.biometricEnabled) {
                    preferencesStore.clearSession()
                }
                _state.update {
                    it.copy(
                        isSessionChecking = false,
                        isAuthenticated = false,
                        hasPersistedUnlockSession = false,
                        pendingQuickUnlock = false
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.e(VIEWMODEL_TAG, "Startup session check failed safely: ${t.message}", t)
            _state.update {
                it.copy(
                    isSessionChecking = false,
                    isAuthenticated = false,
                    hasPersistedUnlockSession = false,
                    pendingQuickUnlock = false
                )
            }
        } finally {
            if (_state.value.isSessionChecking) {
                _state.update { it.copy(isSessionChecking = false) }
            }
        }
    }

    private fun applyCachedBackendSnapshot(
        stored: StoredSessionRecord,
        prefs: AccountPreferences,
        triggerBackgroundRefresh: Boolean = false
    ) {
        val cachedMember = stored.member?.toDomain()
        val hasValidSnapshot = cachedMember != null && !stored.accessToken.isNullOrBlank()
        val hasLock = hasValidSnapshot && (prefs.mpinConfigured || prefs.biometricEnabled) && !stored.mpinLockedOut
        _state.update {
            it.copy(
                isSessionChecking = false,
                isAuthenticated = hasValidSnapshot && !hasLock,
                hasPersistedUnlockSession = hasValidSnapshot,
                pendingQuickUnlock = hasLock,
                memberProfile = cachedMember,
                mpinFailedAttempts = stored.mpinFailedAttempts,
                mpinLockedOut = stored.mpinLockedOut,
                lastSyncedLabel = if (hasValidSnapshot) "Syncing live session..." else it.lastSyncedLabel
            )
        }
        if (triggerBackgroundRefresh && hasValidSnapshot && !hasLock) {
            refreshDashboardData()
            startDashboardAutoRefresh()
        }
    }

    private fun buildFirebaseFallbackProfile(user: FirebaseUser): MemberProfile = MemberProfile(
        memberId = "RCP-${user.uid.take(4).uppercase(Locale.US)}-VIP",
        fullName = (user.displayName ?: user.email?.substringBefore("@") ?: "Royal Member").ifBlank { "Royal Member" },
        email = user.email.orEmpty(),
        phone = user.phoneNumber.orEmpty(),
        tier = MembershipTier.ROYAL_GOLD,
        memberSince = "Verified Member",
        statusLabel = "Active Membership",
        securityScore = 85,
        isEmailVerified = user.isEmailVerified,
        isPhoneVerified = !user.phoneNumber.isNullOrBlank(),
        role = UserRole.MEMBER
    )

    private fun buildSelectedTopics(prefs: AccountPreferences): List<String> = buildList {
        if (prefs.announcementsPushEnabled) add(RoyalClubApiConfig.TOPIC_GENERAL_ANNOUNCEMENTS)
        if (prefs.securityAlertsPushEnabled) add(RoyalClubApiConfig.TOPIC_SECURITY_ALERTS)
    }

    fun clearError() {
        _state.update { current ->
            val clearPopup = when (current.systemPopup) {
                is SystemPopup.ValidationError,
                is SystemPopup.NetworkError -> null
                else -> current.systemPopup
            }
            current.copy(activeError = null, systemPopup = clearPopup)
        }
    }

    fun dismissSystemPopup() {
        pendingBidRequest = null
        pendingRetryAction = null
        // The popup already showed this error, so clear the inline banner state with it
        // instead of leaving a duplicate error card on the screen behind it.
        _state.update { it.copy(systemPopup = null, activeError = null) }
    }

    fun retryFailedSystemPopup() {
        val action = pendingRetryAction
        pendingRetryAction = null
        _state.update { it.copy(systemPopup = null, activeError = null) }
        action?.invoke()
    }

    fun showValidationPopup(title: String = "Check Input", message: String) {
        _state.update {
            it.copy(
                systemPopup = SystemPopup.ValidationError(
                    title = title,
                    message = message
                )
            )
        }
    }

    fun showMarketClosedPopup(market: MarketScheduleItem) {
        val status = liveStatusOf(market)
        val message = if (status == null) {
            "${market.marketName} is closed for today.\nOpen: ${market.openTime} • Close: ${market.closeTime}"
        } else {
            "${market.marketName} is not taking bids right now.\n${status.label}"
        }
        _state.update {
            it.copy(
                systemPopup = SystemPopup.MarketClosed(
                    title = "Market Closed",
                    message = message,
                    badge = "CLOSED FOR TODAY"
                )
            )
        }
    }

    /**
     * Popup for a bid that arrived in the wrong session: an open bid after the
     * open time, or any bid after the close time.
     */
    fun showBidWindowClosedPopup(market: MarketScheduleItem, sessionLabel: String = "") {
        if (!market.isOpen) {
            showMarketClosedPopup(market)
            return
        }
        val status = liveStatusOf(market)
        if (status == null) {
            showMarketClosedPopup(market)
            return
        }
        val title: String
        val message: String
        val badge: String
        when {
            status.phase == MarketLivePhase.CLOSED -> {
                title = "Market Closed"
                message = "${market.marketName} closed at ${market.closeTime} for today.\nOpens again at ${market.openTime}."
                badge = "CLOSED FOR TODAY"
            }

            status.session == MarketBidSession.CLOSE -> {
                title = "Open Bid Closed"
                message = "Open bids for ${market.marketName} closed at ${market.openTime}.\nClose bids run now until ${market.closeTime}."
                badge = "OPEN BID CLOSED"
            }

            else -> {
                title = "Close Bid Closed"
                message = "Close bids for ${market.marketName} closed at ${market.closeTime}.\nThe market is closed for today. Opens at ${market.openTime}."
                badge = "CLOSE BID CLOSED"
            }
        }
        _state.update {
            it.copy(
                systemPopup = SystemPopup.MarketClosed(
                    title = title,
                    message = message,
                    badge = badge
                )
            )
        }
    }

    private fun liveStatusOf(market: MarketScheduleItem): com.example.domain.model.MarketLiveStatus? {
        val hasTiming = MarketLiveClock.minutesOfDay(market.openTime) != null &&
            MarketLiveClock.minutesOfDay(market.closeTime) != null
        if (!hasTiming) return null
        return runCatching { MarketLiveClock.status(market.openTime, market.closeTime) }.getOrNull()
    }

    /** True when the admin switch is on and the market is inside a live session. */
    fun isMarketLiveNow(market: MarketScheduleItem): Boolean {
        if (!market.isOpen) return false
        val status = liveStatusOf(market) ?: return true
        return status.phase == MarketLivePhase.RUNNING
    }

    fun requestLogoutConfirmation() {
        _state.update {
            it.copy(
                systemPopup = SystemPopup.ConfirmAction(
                    badge = "LOGOUT",
                    title = "Confirm Logout",
                    message = "Are you sure you want to log out of your ROYAL CLUB PRO account?",
                    confirmText = "Logout",
                    cancelText = "Stay Logged In",
                    kind = ConfirmActionKind.LOGOUT
                )
            )
        }
    }

    fun clearTransientMessage() {
        _state.update { it.copy(transientMessage = null) }
    }

    fun showTransientMessage(msg: String) {
        _state.update { it.copy(transientMessage = msg) }
    }

    fun consumeAuthActionSuccess() {
        _authActionSuccessEvent.value = null
    }

    /** Any 401 while signed in means the token died, so the session sheet must show. */
    fun markSessionExpired() {
        _state.update { current ->
            if (current.sessionExpired || !current.isAuthenticated) current
            else current.copy(sessionExpired = true)
        }
    }

    /** LOGIN on the session sheet: drop the old token and go back to the login page. */
    fun confirmSessionExpiredLogin() {
        signOut()
        _state.update {
            it.copy(sessionExpired = false, systemPopup = null, activeError = null)
        }
    }

    private fun apiErrorToPopup(
        error: ApiError,
        titleOverride: String? = null,
        retryAction: (() -> Unit)? = null
    ): SystemPopup {
        if (error is ApiError.Unauthorized) markSessionExpired()
        pendingRetryAction = retryAction
        return when (error) {
            is ApiError.NetworkOffline -> SystemPopup.NetworkError(
                badge = "OFFLINE",
                title = titleOverride ?: "No Internet Connection",
                message = "You appear to be offline. Check your Wi-Fi or mobile data and try again.",
                canRetry = retryAction != null
            )
            is ApiError.BackendNotConfigured -> SystemPopup.NetworkError(
                badge = "SYSTEM NOTICE",
                title = titleOverride ?: "Service Unavailable",
                message = error.message,
                canRetry = false
            )
            is ApiError.ServerError -> SystemPopup.NetworkError(
                badge = "SERVER ERROR",
                title = titleOverride ?: "Server Error",
                message = error.message,
                canRetry = retryAction != null
            )
            is ApiError.Unauthorized -> SystemPopup.ValidationError(
                title = titleOverride ?: "Authentication Failed",
                message = error.message,
                badge = "AUTH ERROR"
            )
            is ApiError.Forbidden -> SystemPopup.ValidationError(
                title = titleOverride ?: "Access Restricted",
                message = error.message,
                badge = "RESTRICTED"
            )
            is ApiError.ValidationError -> SystemPopup.ValidationError(
                title = titleOverride ?: "Check Input",
                message = error.message,
                badge = "VALIDATION"
            )
        }
    }

    fun openMarketPlayPage(marketId: String) {
        _state.update { current ->
            val resolvedId = current.markets.firstOrNull { it.id == marketId }?.id
                ?: current.markets.firstOrNull()?.id.orEmpty()
            current.copy(selectedPlayMarketId = resolvedId)
        }
    }

    fun openModeDetailScreen(marketId: String, modeIndex: Int) {
        val clamped = com.example.domain.model.clampModeIndex(modeIndex)
        _state.update { current ->
            val resolvedId = current.markets.firstOrNull { it.id == marketId }?.id
                ?: current.selectedPlayMarketId
            current.copy(
                selectedPlayMarketId = resolvedId,
                selectedModeIndex = clamped
            )
        }
    }

    fun onGoogleFirebaseAuthenticated(user: FirebaseUser, forceUnlock: Boolean = false) {
        val uid = user.uid
        if (uid.isBlank()) return
        if (!forceUnlock && _state.value.pendingQuickUnlock && !_state.value.isAuthenticated) {
            return
        }
        if (firestoreSyncJob?.isActive == true && _state.value.firebaseUserId == uid && _state.value.isAuthenticated) {
            return
        }
        firestoreSyncJob?.cancel()
        val initialProfile = _state.value.memberProfile ?: buildFirebaseFallbackProfile(user)
        _state.update {
            it.copy(
                isSessionChecking = false,
                isAuthenticated = true,
                hasPersistedUnlockSession = true,
                pendingQuickUnlock = false,
                firebaseUserId = uid,
                memberProfile = initialProfile,
                isLoading = false,
                activeError = null,
                mpinFailedAttempts = 0,
                mpinLockedOut = false,
                lastSyncedLabel = "Syncing Cloud Firestore..."
            )
        }
        viewModelScope.launch(safeCoroutineHandler) {
            runCatching {
                sessionVault.saveMemberSession(
                    accessToken = "",
                    refreshToken = "",
                    authProvider = "GOOGLE_FIREBASE",
                    userId = uid,
                    member = initialProfile
                )
                preferencesStore.updateLastMemberId(initialProfile.memberId)
            }
        }
        firestoreSyncJob = viewModelScope.launch(safeCoroutineHandler) {
            val initResult = runCatching {
                firestoreRepo.ensureUserAccountInitialized(user)
            }.getOrElse { Result.failure(it) }
            initResult.onFailure { err ->
                val apiErr = ApiError.ServerError(
                    500,
                    err.unwrapFirestoreMessage("Unable to initialize Cloud Firestore account.")
                )
                _state.update {
                    it.copy(
                        activeError = apiErr,
                        systemPopup = apiErrorToPopup(apiErr, "Account Sync Error") {
                            safeFirebaseUser(getApplication())?.let { u ->
                                onGoogleFirebaseAuthenticated(u, forceUnlock = true)
                            } ?: refreshDashboardData()
                        }
                    )
                }
            }

            launch(safeCoroutineHandler) {
                firestoreRepo.observeUserAccount(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync account") }
                    .collect { doc ->
                        try {
                            if (doc != null) {
                                val profile = doc.toMemberProfile()
                                _state.update { current ->
                                    current.copy(
                                        memberProfile = profile,
                                        walletBalance = doc.walletBalance,
                                        payoutDetails = doc.toPayoutDetails(),
                                        lastSyncedLabel = "Cloud Firestore Live"
                                    )
                                }
                                sessionVault.saveMemberSession(
                                    accessToken = "",
                                    refreshToken = "",
                                    authProvider = "GOOGLE_FIREBASE",
                                    userId = uid,
                                    member = profile
                                )
                                if (doc.appLanguage.isNotBlank() && doc.appLanguage != uiState.value.preferences.appLanguage) {
                                    preferencesStore.setAppLanguage(doc.appLanguage)
                                }
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (t: Throwable) {
                            Log.w(VIEWMODEL_TAG, "Account collector error: ${t.message}")
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeBids(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync bids") }
                    .collect { bids ->
                        // The server list is the record of truth. Firestore may
                        // answer with an empty or older list, and that must never
                        // wipe the bids the member can see.
                        if (!backendFinanceLoaded) {
                            _state.update { it.copy(bidsReference = bids) }
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observePassbook(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync passbook") }
                    .collect { entries ->
                        if (!backendFinanceLoaded) {
                            _state.update { it.copy(passbookReference = entries) }
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeDeposits(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync deposits") }
                    .collect { items ->
                        if (!backendFinanceLoaded) {
                            _state.update { it.copy(deposits = items) }
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeWithdrawals(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync withdrawals") }
                    .collect { items ->
                        if (!backendFinanceLoaded) {
                            _state.update { it.copy(withdrawals = items) }
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeSupportTickets(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync support tickets") }
                    .collect { items ->
                        _state.update { it.copy(supportTickets = items) }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeNotifications(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync notifications") }
                    .collect { items ->
                        _state.update { it.copy(notifications = items) }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeMarkets(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync markets") }
                    .collect { items ->
                        val sanitized = runCatching { MarketDataSanitizer.sanitizeList(items) }
                            .getOrDefault(emptyList())
                        // The backend admin panel is the source of truth. Firestore only fills an empty board.
                        if (sanitized.isNotEmpty() && _state.value.markets.isEmpty()) {
                            _state.update { it.copy(markets = sanitized) }
                        }
                    }
            }
            launch(safeCoroutineHandler) {
                firestoreRepo.observeAnnouncements(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync announcements") }
                    .collect { items ->
                        // Backend announcements win; Firestore is only a fallback for an empty board.
                        if (items.isNotEmpty() && _state.value.announcements.isEmpty()) {
                            _state.update { it.copy(announcements = items) }
                        }
                    }
            }
        }
        startDashboardAutoRefresh()
    }

    private fun handleFlowFailure(error: Throwable, fallback: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (safeFirebaseUser(getApplication()) == null) return
        val root = firestoreError ?: error
        val apiErr = ApiError.ServerError(500, root.unwrapFirestoreMessage(fallback))
        _state.update {
            it.copy(
                activeError = apiErr,
                systemPopup = apiErrorToPopup(apiErr, "Data Sync Error") {
                    safeFirebaseUser(getApplication())?.let { u ->
                        onGoogleFirebaseAuthenticated(u, forceUnlock = true)
                    } ?: refreshDashboardData()
                }
            )
        }
    }

    fun reportGoogleAuthError(message: String) {
        val err = ApiError.Unauthorized(message)
        _state.update {
            it.copy(
                isLoading = false,
                activeError = err,
                systemPopup = apiErrorToPopup(err, "Google Sign-In Error")
            )
        }
    }

    fun stopFirestoreListenersBeforeSignOut() {
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
    }

    fun signInWithEmail(identifier: String, password: String, onAuthenticated: () -> Unit) {
        val validationError = AuthInputValidator.validateLogin(identifier, password)
        if (validationError != null) {
            val err = ApiError.ValidationError(validationError)
            _state.update {
                it.copy(
                    activeError = err,
                    systemPopup = SystemPopup.ValidationError("Invalid Login Details", validationError)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.loginWithEmail(identifier.trim(), password)) {
                is ApiResult.Success -> {
                    val session = res.data
                    sessionVault.saveMemberSession(
                        accessToken = session.accessToken,
                        refreshToken = session.refreshToken,
                        authProvider = "BACKEND",
                        userId = session.member.memberId,
                        member = session.member
                    )
                    preferencesStore.updateLastMemberId(session.member.memberId)
                    _state.update {
                        it.copy(
                            isAuthenticated = true,
                            hasPersistedUnlockSession = true,
                            pendingQuickUnlock = false,
                            isLoading = false,
                            memberProfile = session.member,
                            walletBalance = session.walletBalance ?: it.walletBalance,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            lastSyncedLabel = "Live Synced"
                        )
                    }
                    refreshDashboardData()
                    startDashboardAutoRefresh()
                    onAuthenticated()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Login Failed") {
                                signInWithEmail(identifier, password, onAuthenticated)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun signInAsAdmin(adminEmail: String, password: String, onAuthenticated: () -> Unit) {
        val validationError = AuthInputValidator.validateLogin(adminEmail, password)
        if (validationError != null) {
            _state.update { it.copy(activeError = ApiError.ValidationError(validationError)) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.adminLogin(adminEmail.trim(), password)) {
                is ApiResult.Success -> {
                    sessionVault.saveAdminSession(res.data.accessToken, res.data.admin)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isAdminAuthenticated = true,
                            adminProfile = res.data.admin,
                            transientMessage = "Admin session authorized."
                        )
                    }
                    refreshAdminConsoleData()
                    onAuthenticated()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminSignOut() {
        viewModelScope.launch {
            if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveAdminToken()) {
                repository.adminLogout()
            }
            sessionVault.clearAdminSession()
            NetworkClientFactory.clearAdminToken()
        }
        _state.update {
            it.copy(
                isAdminAuthenticated = false,
                adminProfile = null,
                adminUsers = emptyList(),
                adminAuditLogs = emptyList(),
                transientMessage = "Signed out of Admin Console."
            )
        }
    }

    private fun refreshAdminConsoleData() {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveAdminToken()) return
        if (adminRefreshJob?.isActive == true) return
        adminRefreshJob = viewModelScope.launch {
            coroutineScope {
                val usersDeferred = async { repository.adminFetchUsers() }
                val auditDeferred = async { repository.adminFetchAuditLogs() }
                val usersRes = usersDeferred.await()
                val auditRes = auditDeferred.await()
                _state.update { current ->
                    current.copy(
                        adminUsers = (usersRes as? ApiResult.Success)?.data ?: current.adminUsers,
                        adminAuditLogs = (auditRes as? ApiResult.Success)?.data ?: current.adminAuditLogs
                    )
                }
            }
        }
    }

    fun signUp(
        fullName: String,
        username: String = "",
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        referralCode: String,
        acceptedTerms: Boolean,
        onAuthenticated: () -> Unit = {},
        onOtpRequired: (String) -> Unit
    ) {
        val errorMsg = AuthInputValidator.validateSignup(
            fullName = fullName,
            email = email,
            phone = phone,
            password = password,
            confirmPassword = confirmPassword,
            acceptedTerms = acceptedTerms,
            username = username
        )
        if (errorMsg != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(errorMsg),
                    systemPopup = SystemPopup.ValidationError("Invalid Sign-Up Details", errorMsg)
                )
            }
            return
        }

        val cleanName = AuthInputValidator.normalizeFullName(fullName)
        val cleanPhone = AuthInputValidator.normalizePhoneForApi(phone)
        val cleanEmail = AuthInputValidator.normalizeOptionalEmail(email).orEmpty()
        val cleanUsername = AuthInputValidator.normalizeOptionalUsername(username).orEmpty()
        val cleanReferral = AuthInputValidator.normalizeOptionalReferralCode(referralCode)
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (
                val res = repository.signup(
                    fullName = cleanName,
                    username = cleanUsername,
                    email = cleanEmail,
                    phone = cleanPhone,
                    password = password,
                    referralCode = cleanReferral
                )
            ) {
                is ApiResult.Success -> {
                    val session = res.data
                    // The server sends the OTP, so verification can also create the session.
                    val shouldVerifyPhoneWithServer = !session.requiresOtp &&
                        !session.member.isPhoneVerified
                    if (session.accessToken.isNotBlank() && !session.requiresOtp && !shouldVerifyPhoneWithServer) {
                        sessionVault.saveMemberSession(
                            accessToken = session.accessToken,
                            refreshToken = session.refreshToken,
                            authProvider = "BACKEND",
                            userId = session.member.memberId,
                            member = session.member
                        )
                        preferencesStore.updateLastMemberId(session.member.memberId)
                        _state.update {
                            it.copy(
                                isAuthenticated = true,
                                hasPersistedUnlockSession = true,
                                pendingQuickUnlock = false,
                                isLoading = false,
                                memberProfile = session.member,
                                walletBalance = session.walletBalance ?: it.walletBalance,
                                mpinFailedAttempts = 0,
                                mpinLockedOut = false,
                                lastSyncedLabel = "Live Synced",
                                systemPopup = SystemPopup.Success(
                                    badge = "WELCOME",
                                    title = "Account Created",
                                    message = "Welcome to ROYAL CLUB PRO, ${session.member.fullName}!"
                                )
                            )
                        }
                        refreshDashboardData()
                        startDashboardAutoRefresh()
                        onAuthenticated()
                    } else {
                        if (session.accessToken.isNotBlank()) {
                            sessionVault.saveMemberSession(
                                accessToken = session.accessToken,
                                refreshToken = session.refreshToken,
                                authProvider = "BACKEND",
                                userId = session.member.memberId,
                                member = session.member
                            )
                            preferencesStore.updateLastMemberId(session.member.memberId)
                        }
                        if (shouldVerifyPhoneWithServer) {
                            when (val otpRes = repository.requestDirectRenflairOtp(cleanPhone)) {
                                is ApiResult.Success -> {
                                    startOtpCooldown(cleanPhone)
                                    _state.update {
                                        it.copy(
                                            isLoading = false,
                                            memberProfile = session.member,
                                            walletBalance = session.walletBalance ?: it.walletBalance,
                                            systemPopup = SystemPopup.Success(
                                                badge = "OTP SENT",
                                                title = "Verify Mobile Number",
                                                message = "OTP Sent to : $cleanPhone"
                                            )
                                        )
                                    }
                                    onOtpRequired(cleanPhone)
                                }
                                is ApiResult.Error -> {
                                    _state.update {
                                        it.copy(
                                            isLoading = false,
                                            memberProfile = session.member,
                                            activeError = otpRes.error,
                                            systemPopup = apiErrorToPopup(otpRes.error, "OTP Delivery Failed") {
                                                requestMemberPhoneVerificationOtp(cleanPhone) { onOtpRequired(cleanPhone) }
                                            }
                                        )
                                    }
                                }
                                is ApiResult.Loading -> Unit
                            }
                        } else {
                            startOtpCooldown(cleanPhone)
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    memberProfile = session.member,
                                    systemPopup = SystemPopup.Success(
                                        badge = "OTP SENT",
                                        title = "Verify Mobile Number",
                                        message = "OTP Sent to : $cleanPhone"
                                    )
                                )
                            }
                            onOtpRequired(cleanPhone)
                        }
                    }
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Sign-Up Failed") {
                                signUp(
                                    fullName, username, email, phone, password,
                                    confirmPassword, referralCode, acceptedTerms,
                                    onAuthenticated, onOtpRequired
                                )
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestPhoneOtp(countryCode: String, phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            val msg = "Please wait ${_state.value.otpCooldownSeconds}s before requesting another OTP."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("OTP Cooldown", msg)
                )
            }
            return
        }
        val phoneErr = AuthInputValidator.validatePhone(phone)
        if (phoneErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(phoneErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Mobile Number", phoneErr)
                )
            }
            return
        }
        val digits = phone.filter(Char::isDigit)
        val fullContact = if (countryCode.isBlank()) phone.trim() else "${countryCode.trim()}$digits"

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestPhoneOtp(countryCode, digits)) {
                is ApiResult.Success -> {
                    startOtpCooldown(fullContact)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            systemPopup = SystemPopup.Success(
                                badge = "OTP SENT",
                                title = "OTP Sent",
                                message = res.data
                            )
                        )
                    }
                    onOtpSent(fullContact)
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "OTP Request Failed") {
                                requestPhoneOtp(countryCode, phone, onOtpSent)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestMemberPhoneVerificationOtp(phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            val msg = "Please wait ${_state.value.otpCooldownSeconds}s before requesting another OTP."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("OTP Cooldown", msg)
                )
            }
            return
        }
        val phoneErr = AuthInputValidator.validatePhone(phone)
        if (phoneErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(phoneErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Mobile Number", phoneErr)
                )
            }
            return
        }
        val cleanContact = AuthInputValidator.normalizePhoneForApi(phone)
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestDirectRenflairOtp(cleanContact)) {
                is ApiResult.Success -> {
                    startOtpCooldown(cleanContact)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            systemPopup = SystemPopup.Success(
                                badge = "OTP SENT",
                                title = "OTP Sent",
                                message = res.data
                            )
                        )
                    }
                    onOtpSent(cleanContact)
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "OTP Request Failed") {
                                requestMemberPhoneVerificationOtp(phone, onOtpSent)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun verifyOtp(contact: String, otpCode: String, flowType: String, onVerified: () -> Unit) {
        val otpErr = AuthInputValidator.validateOtp(otpCode)
        if (otpErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(otpErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Verification Code", otpErr)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.verifyOtp(contact.trim(), otpCode.trim(), flowType)) {
                is ApiResult.Success -> {
                    val session = res.data
                    val stored = sessionVault.readSession()
                    val currentProfile = _state.value.memberProfile
                    val mergedProfile = if (session.accessToken.isBlank() && currentProfile != null) {
                        currentProfile.copy(
                            phone = currentProfile.phone.ifBlank { contact.trim() },
                            isPhoneVerified = true
                        )
                    } else {
                        session.member.copy(isPhoneVerified = true)
                    }
                    val resolvedAccessToken = session.accessToken.ifBlank { stored.accessToken.orEmpty() }
                    val resolvedRefreshToken = session.refreshToken.ifBlank { stored.refreshToken.orEmpty() }

                    otpCooldownJob?.cancel()
                    sessionVault.saveMemberSession(
                        accessToken = resolvedAccessToken,
                        refreshToken = resolvedRefreshToken,
                        authProvider = stored.authProvider ?: "BACKEND_OTP",
                        userId = mergedProfile.memberId,
                        member = mergedProfile
                    )
                    preferencesStore.updateLastMemberId(mergedProfile.memberId)

                    val isVerifyOnly = flowType == "VERIFY_PHONE" && _state.value.isAuthenticated
                    _state.update {
                        it.copy(
                            isAuthenticated = true,
                            hasPersistedUnlockSession = true,
                            pendingQuickUnlock = false,
                            isLoading = false,
                            memberProfile = mergedProfile,
                            walletBalance = session.walletBalance ?: it.walletBalance,
                            otpCooldownSeconds = 0,
                            otpSentContact = null,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            systemPopup = SystemPopup.Success(
                                badge = "VERIFIED",
                                title = "Phone Verified",
                                message = if (isVerifyOnly) {
                                    "Your mobile number (${contact.trim()}) has been verified."
                                } else {
                                    "OTP verified for ${contact.trim()}. Welcome to ROYAL CLUB PRO!"
                                }
                            )
                        )
                    }
                    if (!isVerifyOnly) {
                        refreshDashboardData()
                        startDashboardAutoRefresh()
                    }
                    onVerified()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "OTP Verification Failed") {
                                verifyOtp(contact, otpCode, flowType, onVerified)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestPasswordResetOtp(contact: String) {
        if (_state.value.resetOtpCooldownSeconds > 0) {
            val msg = "Wait ${_state.value.resetOtpCooldownSeconds}s before requesting another reset code."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("OTP Cooldown", msg)
                )
            }
            return
        }
        val clean = contact.trim()
        if (AuthInputValidator.validatePhone(clean) != null && !clean.contains("@")) {
            val msg = "Enter a valid registered phone number or email address."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Invalid Mobile", msg)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestPasswordReset(clean)) {
                is ApiResult.Success -> {
                    startResetOtpCooldown(clean)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpSentContact = clean,
                            systemPopup = SystemPopup.Success(
                                badge = "OTP SENT",
                                title = "Reset Code Sent",
                                message = res.data
                            )
                        )
                    }
                    _authActionSuccessEvent.value = res.data
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Reset Request Failed") {
                                requestPasswordResetOtp(contact)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun resetPasswordWithOtp(
        phoneOrEmail: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
        onResetSuccess: () -> Unit
    ) {
        val errorMsg = AuthInputValidator.validatePasswordReset(
            contact = phoneOrEmail,
            otpCode = otp,
            newPassword = newPassword,
            confirmPassword = confirmPassword
        )
        if (errorMsg != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(errorMsg),
                    systemPopup = SystemPopup.ValidationError("Invalid Password Reset", errorMsg)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.resetPassword(phoneOrEmail.trim(), otp.trim(), newPassword)) {
                is ApiResult.Success -> {
                    resetOtpCooldownJob?.cancel()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpCooldownSeconds = 0,
                            resetOtpSentContact = null,
                            systemPopup = SystemPopup.Success(
                                badge = "PASSWORD CHANGED",
                                title = "Password Changed",
                                message = res.data
                            )
                        )
                    }
                    _authActionSuccessEvent.value = res.data
                    onResetSuccess()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Password Reset Failed") {
                                resetPasswordWithOtp(phoneOrEmail, otp, newPassword, confirmPassword, onResetSuccess)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun submitMpin(mpin: String, isSetupMode: Boolean, onSuccess: () -> Unit) {
        val mpinErr = AuthInputValidator.validateMpin(mpin)
        if (mpinErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(mpinErr),
                    systemPopup = SystemPopup.ValidationError("Invalid MPIN", mpinErr)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            val stored = sessionVault.readSession()
            val firebaseUser = safeFirebaseUser(getApplication())
            val resolvedUserId = firebaseUser?.uid
                ?: _state.value.memberProfile?.memberId
                ?: stored.sessionUserId

            if (isSetupMode) {
                if (!_state.value.isAuthenticated || resolvedUserId.isNullOrBlank()) {
                    val err = ApiError.Unauthorized("Sign in with an active account before configuring MPIN.")
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = err,
                            systemPopup = apiErrorToPopup(err)
                        )
                    }
                    return@launch
                }

                if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
                    when (val res = repository.updateMpin(mpin)) {
                        is ApiResult.Success -> {
                            sessionVault.saveMpinForUser(resolvedUserId, mpin)
                            preferencesStore.setMpinConfigured(true)
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    mpinFailedAttempts = 0,
                                    mpinLockedOut = false,
                                    systemPopup = SystemPopup.Success(
                                        badge = "PASSWORD / PIN UPDATED",
                                        title = "Security PIN Updated",
                                        message = res.data
                                    )
                                )
                            }
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    activeError = res.error,
                                    systemPopup = apiErrorToPopup(res.error, "MPIN Update Failed") {
                                        submitMpin(mpin, isSetupMode, onSuccess)
                                    }
                                )
                            }
                        }
                        is ApiResult.Loading -> Unit
                    }
                } else if (firebaseUser != null) {
                    sessionVault.saveMpinForUser(firebaseUser.uid, mpin)
                    preferencesStore.setMpinConfigured(true)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            systemPopup = SystemPopup.Success(
                                badge = "PASSWORD / PIN UPDATED",
                                title = "Security PIN Updated",
                                message = "4-digit MPIN encrypted & bound to your account."
                            )
                        )
                    }
                    onSuccess()
                } else {
                    val err = ApiError.BackendNotConfigured(
                        "Live backend URL is required to update MPIN for backend accounts."
                    )
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = err,
                            systemPopup = apiErrorToPopup(err)
                        )
                    }
                }
            } else {
                // UNLOCK MODE: must have an active persisted session and must not be locked out
                if (_state.value.mpinLockedOut || stored.mpinLockedOut) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinLockedOut = true,
                            activeError = ApiError.Unauthorized(
                                "MPIN is locked after ${MpinSecurityHasher.MAX_FAILED_ATTEMPTS} failed attempts. Sign in with Password or Phone OTP."
                            )
                        )
                    }
                    return@launch
                }

                val hasBackendSession = RoyalClubApiConfig.isConfigured && !stored.accessToken.isNullOrBlank()
                if (!hasBackendSession && firebaseUser == null) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            hasPersistedUnlockSession = false,
                            activeError = ApiError.Unauthorized(
                                "No active session is linked on this device. Please sign in first."
                            )
                        )
                    }
                    return@launch
                }

                if (hasBackendSession) {
                    NetworkClientFactory.setAuthToken(stored.accessToken, stored.refreshToken)
                    when (val res = repository.verifyMpin(mpin)) {
                        is ApiResult.Success -> {
                            val session = res.data
                            sessionVault.saveMemberSession(
                                accessToken = session.accessToken,
                                refreshToken = session.refreshToken,
                                authProvider = "BACKEND",
                                userId = session.member.memberId,
                                member = session.member
                            )
                            sessionVault.resetMpinFailures()
                            _state.update {
                                it.copy(
                                    isAuthenticated = true,
                                    hasPersistedUnlockSession = true,
                                    pendingQuickUnlock = false,
                                    isLoading = false,
                                    memberProfile = session.member,
                                    walletBalance = session.walletBalance ?: it.walletBalance,
                                    mpinFailedAttempts = 0,
                                    mpinLockedOut = false
                                )
                            }
                            refreshDashboardData()
                            startDashboardAutoRefresh()
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            if (res.error is ApiError.Unauthorized || res.error is ApiError.ValidationError) {
                                handleMpinVerificationFailure(res.error)
                            } else {
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        activeError = res.error,
                                        systemPopup = apiErrorToPopup(res.error, "MPIN Verification Error") {
                                            submitMpin(mpin, isSetupMode, onSuccess)
                                        }
                                    )
                                }
                            }
                        }
                        is ApiResult.Loading -> Unit
                    }
                } else if (firebaseUser != null) {
                    when (val outcome = sessionVault.verifyStoredMpin(firebaseUser.uid, mpin)) {
                        MpinVerifyOutcome.Verified -> {
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    pendingQuickUnlock = false,
                                    mpinFailedAttempts = 0,
                                    mpinLockedOut = false
                                )
                            }
                            onGoogleFirebaseAuthenticated(firebaseUser, forceUnlock = true)
                            onSuccess()
                        }
                        MpinVerifyOutcome.NotConfigured -> {
                            val msg = "MPIN is not set for this account yet. Sign in and configure MPIN in Settings."
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    activeError = ApiError.ValidationError(msg),
                                    systemPopup = SystemPopup.ValidationError("MPIN Not Configured", msg)
                                )
                            }
                        }
                        is MpinVerifyOutcome.Invalid -> {
                            val used = MpinSecurityHasher.MAX_FAILED_ATTEMPTS - outcome.remainingAttempts
                            val msg = "Incorrect MPIN. ${outcome.remainingAttempts} attempt(s) remaining before lock."
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    mpinFailedAttempts = used,
                                    activeError = ApiError.Unauthorized(msg),
                                    systemPopup = SystemPopup.ValidationError("Incorrect MPIN", msg, badge = "AUTH ERROR")
                                )
                            }
                        }
                        MpinVerifyOutcome.LockedOut -> {
                            forceLockoutOnMpinExhaustion()
                        }
                    }
                }
            }
        }
    }

    private suspend fun handleMpinVerificationFailure(originalError: ApiError) {
        when (val outcome = sessionVault.recordExternalMpinFailure()) {
            is MpinVerifyOutcome.Invalid -> {
                val used = MpinSecurityHasher.MAX_FAILED_ATTEMPTS - outcome.remainingAttempts
                val baseMsg = when (originalError) {
                    is ApiError.Unauthorized -> originalError.message
                    is ApiError.ValidationError -> originalError.message
                    else -> "Invalid MPIN."
                }
                val fullMsg = "$baseMsg (${outcome.remainingAttempts} attempt(s) remaining)"
                _state.update {
                    it.copy(
                        isLoading = false,
                        mpinFailedAttempts = used,
                        activeError = ApiError.Unauthorized(fullMsg),
                        systemPopup = SystemPopup.ValidationError("Incorrect MPIN", fullMsg, badge = "AUTH ERROR")
                    )
                }
            }
            MpinVerifyOutcome.LockedOut,
            MpinVerifyOutcome.NotConfigured,
            MpinVerifyOutcome.Verified -> forceLockoutOnMpinExhaustion()
        }
    }

    private suspend fun forceLockoutOnMpinExhaustion() {
        stopFirestoreListenersBeforeSignOut()
        runCatching { safeFirebaseAuth(getApplication())?.signOut() }
        NetworkClientFactory.clearAuthToken()
        sessionVault.clearMemberSessionOnly()
        preferencesStore.clearSession()
        val msg = "MPIN locked after ${MpinSecurityHasher.MAX_FAILED_ATTEMPTS} failed attempts. Please sign in with Password or Phone OTP."
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured,
                mpinFailedAttempts = MpinSecurityHasher.MAX_FAILED_ATTEMPTS,
                mpinLockedOut = true,
                activeError = ApiError.Unauthorized(msg),
                systemPopup = SystemPopup.ValidationError("MPIN Locked", msg, badge = "SECURITY LOCK")
            )
        }
    }

    fun onBiometricHardwareSuccess(onUnlocked: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            val stored = sessionVault.readSession()
            val firebaseUser = safeFirebaseUser(getApplication())
            if (stored.mpinLockedOut || _state.value.mpinLockedOut) {
                val msg = "Quick unlock is locked. Please sign in with your primary credentials."
                _state.update {
                    it.copy(
                        isLoading = false,
                        activeError = ApiError.Unauthorized(msg),
                        systemPopup = SystemPopup.ValidationError("Quick Unlock Locked", msg, badge = "SECURITY LOCK")
                    )
                }
                return@launch
            }

            if (RoyalClubApiConfig.isConfigured && !stored.accessToken.isNullOrBlank()) {
                NetworkClientFactory.setAuthToken(stored.accessToken, stored.refreshToken)
                when (val profileRes = repository.fetchProfile()) {
                    is ApiResult.Success -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isAuthenticated = true,
                                hasPersistedUnlockSession = true,
                                pendingQuickUnlock = false,
                                memberProfile = profileRes.data,
                                transientMessage = "Biometric identity verified."
                            )
                        }
                        refreshDashboardData()
                        startDashboardAutoRefresh()
                        onUnlocked()
                    }
                    is ApiResult.Error -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                activeError = profileRes.error,
                                systemPopup = apiErrorToPopup(profileRes.error, "Biometric Unlock Failed") {
                                    onBiometricHardwareSuccess(onUnlocked)
                                }
                            )
                        }
                    }
                    is ApiResult.Loading -> Unit
                }
            } else if (firebaseUser != null) {
                _state.update { it.copy(isLoading = false, pendingQuickUnlock = false) }
                onGoogleFirebaseAuthenticated(firebaseUser, forceUnlock = true)
                onUnlocked()
            } else {
                val msg = "No active session is linked on this device. Sign in with Password or Phone OTP first."
                _state.update {
                    it.copy(
                        isLoading = false,
                        hasPersistedUnlockSession = false,
                        activeError = ApiError.Unauthorized(msg),
                        systemPopup = SystemPopup.ValidationError("No Active Session", msg, badge = "AUTH ERROR")
                    )
                }
            }
        }
    }

    fun refreshDashboardData(automatic: Boolean = false) {
        if (dashboardRefreshJob?.isActive == true) return
        dashboardRefreshJob = viewModelScope.launch(safeCoroutineHandler) {
            try {
                _state.update {
                    it.copy(isRefreshing = true, isAutoSyncing = automatic, activeError = null)
                }
                val online = networkMonitor.refreshConnectivity() && !_state.value.simulatedOfflineMode
                if (!online) {
                    _state.update {
                        it.copy(isRefreshing = false, isAutoSyncing = false, activeError = ApiError.NetworkOffline)
                    }
                    return@launch
                }

                if (!RoyalClubApiConfig.isConfigured) {
                    val nowTime = shortTimeFormat.get()?.format(Date()).orEmpty()
                    _state.update {
                        it.copy(
                            isRefreshing = false,
                            isAutoSyncing = false,
                            lastSyncedLabel = if (it.firebaseUserId != null) {
                                "Firestore Synced • $nowTime"
                            } else {
                                "Market Schedule • $nowTime"
                            },
                            transientMessage = "Latest market schedule synced."
                        )
                    }
                    return@launch
                }

                val hasToken = NetworkClientFactory.hasActiveToken()
                // Bids, passbook and fund history come from the server database.
                // Firestore is only a mirror, so the app must read the server too.
                val financeBundle = if (hasToken) coroutineScope {
                    val bidsDeferred = async { repository.fetchUserBids() }
                    val passbookDeferred = async { repository.fetchUserPassbook() }
                    val depositsDeferred = async { repository.fetchUserDeposits() }
                    val withdrawalsDeferred = async { repository.fetchUserWithdrawals() }
                    DashboardFinanceBundle(
                        bids = bidsDeferred.await(),
                        passbook = passbookDeferred.await(),
                        deposits = depositsDeferred.await(),
                        withdrawals = withdrawalsDeferred.await()
                    )
                } else null
                val (profileRes, annRes, notifRes, marketsRes) = coroutineScope {
                    val profileDeferred = if (hasToken) async { repository.fetchProfile() } else null
                    val annDeferred = async { repository.fetchAnnouncements() }
                    val notifDeferred = if (hasToken) async { repository.fetchNotifications() } else null
                    val marketsDeferred = async { repository.fetchMarkets() }
                    DashboardFetchBundle(
                        profile = profileDeferred?.await(),
                        announcements = annDeferred.await(),
                        notifications = notifDeferred?.await(),
                        markets = marketsDeferred.await()
                    )
                }

                var updatedMarketsForCache: List<MarketScheduleItem> = emptyList()
                var updatedAnnouncementsForCache: List<AnnouncementItem> = emptyList()
                var updatedNotificationsForCache: List<NotificationItem> = emptyList()
                var updatedBalanceForCache: Double? = null
                var updatedUserIdForCache: String? = null

                _state.update { current ->
                    var error: ApiError? = null
                    val nextProfile = when (profileRes) {
                        is ApiResult.Success -> profileRes.data
                        is ApiResult.Error -> {
                            error = profileRes.error
                            current.memberProfile
                        }
                        else -> current.memberProfile
                    }
                    val nextWalletBalance = (profileRes as? ApiResult.Success)
                        ?.data?.referenceBadgeValue?.toDoubleOrNull()
                        ?.takeIf { it > 0.0 || current.walletBalance == 0.0 }
                        ?: current.walletBalance
                    val nextAnns = when (annRes) {
                        is ApiResult.Success -> annRes.data
                        is ApiResult.Error -> {
                            if (error == null && (annRes.error as? ApiError.ServerError)?.code != 404) {
                                error = annRes.error
                            }
                            current.announcements
                        }
                        is ApiResult.Loading -> current.announcements
                    }
                    val nextNotifs = when (notifRes) {
                        is ApiResult.Success -> notifRes.data
                        is ApiResult.Error -> {
                            if (error == null && (notifRes.error as? ApiError.ServerError)?.code != 404) {
                                error = notifRes.error
                            }
                            current.notifications
                        }
                        else -> current.notifications
                    }
                    val nextMarkets = when (marketsRes) {
                        // The admin panel is the only source of truth: use exactly what the server sends,
                        // even when the list is empty. Never substitute built-in demo markets.
                        is ApiResult.Success -> MarketDataSanitizer.sanitizeList(marketsRes.data)
                        is ApiResult.Error -> {
                            if (error == null && (marketsRes.error as? ApiError.ServerError)?.code != 404) {
                                error = marketsRes.error
                            }
                            MarketDataSanitizer.sanitizeList(current.markets)
                        }
                        is ApiResult.Loading -> MarketDataSanitizer.sanitizeList(current.markets)
                    }

                    // Server history wins, and records only held on the phone are
                    // kept. A failed call never empties a list.
                    val serverBids = (financeBundle?.bids as? ApiResult.Success)?.data as? List<BidReferenceItem>
                    val nextBids = serverBids
                        ?.let { mergeHistory(it, current.bidsReference) { bid -> bid.id } }
                        ?: current.bidsReference
                    val serverPassbook = (financeBundle?.passbook as? ApiResult.Success)?.data
                        as? List<PassbookReferenceItem>
                    val nextPassbook = serverPassbook
                        ?.let { mergeHistory(it, current.passbookReference) { row -> row.id } }
                        ?: current.passbookReference
                    val serverDeposits = (financeBundle?.deposits as? ApiResult.Success)?.data
                        as? List<DepositRecord>
                    val nextDeposits = serverDeposits
                        ?.let { mergeHistory(it, current.deposits) { row -> row.id } }
                        ?: current.deposits
                    val serverWithdrawals = (financeBundle?.withdrawals as? ApiResult.Success)?.data
                        as? List<WithdrawalRecord>
                    val nextWithdrawals = serverWithdrawals
                        ?.let { mergeHistory(it, current.withdrawals) { row -> row.id } }
                        ?: current.withdrawals

                    updatedMarketsForCache = nextMarkets
                    updatedAnnouncementsForCache = nextAnns
                    updatedNotificationsForCache = nextNotifs
                    updatedBalanceForCache = nextWalletBalance
                    updatedUserIdForCache = nextProfile?.memberId ?: current.firebaseUserId

                    current.copy(
                        isRefreshing = false,
                        isAutoSyncing = false,
                        memberProfile = nextProfile,
                        walletBalance = nextWalletBalance,
                        announcements = nextAnns,
                        notifications = nextNotifs,
                        markets = nextMarkets,
                        bidsReference = nextBids,
                        passbookReference = nextPassbook,
                        deposits = nextDeposits,
                        withdrawals = nextWithdrawals,
                        activeError = error,
                        systemPopup = error?.let {
                            apiErrorToPopup(it, "Sync Failed") { refreshDashboardData() }
                        } ?: current.systemPopup,
                        lastSyncedLabel = if (error == null) "Live Synced" else current.lastSyncedLabel
                    )
                }

                if (financeBundle?.bids is ApiResult.Success) {
                    backendFinanceLoaded = true
                    detectWinCelebrations(_state.value.bidsReference)
                }
                val marketsSyncedFromServer = marketsRes is ApiResult.Success
                syncLiveAlerts(
                    nextAnnouncements = updatedAnnouncementsForCache,
                    nextNotifications = updatedNotificationsForCache,
                    nextMarkets = updatedMarketsForCache
                )
                if (marketsSyncedFromServer || updatedAnnouncementsForCache.isNotEmpty() || updatedNotificationsForCache.isNotEmpty()) {
                    runCatching {
                        preferencesStore.saveDashboardCache(
                            userId = updatedUserIdForCache,
                            markets = updatedMarketsForCache,
                            announcements = updatedAnnouncementsForCache,
                            notifications = updatedNotificationsForCache,
                            walletBalance = updatedBalanceForCache
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(VIEWMODEL_TAG, "refreshDashboardData failed safely: ${t.message}")
                _state.update {
                    it.copy(
                        isRefreshing = false,
                        isAutoSyncing = false,
                        activeError = ApiError.ServerError(500, t.message ?: "Unable to sync dashboard.")
                    )
                }
            }
        }
    }

    private fun syncLiveAlerts(
        nextAnnouncements: List<AnnouncementItem>,
        nextNotifications: List<NotificationItem>,
        nextMarkets: List<MarketScheduleItem>
    ) {
        // Keep tracking seen ids/results for dedup, but do not show an in-app
        // banner. Real notifications come only from Firebase system pushes to
        // avoid duplicates (in-app banner vs mobile screen notification).
        nextAnnouncements.forEach { item -> seenAnnouncementIds.add(item.id) }
        nextNotifications.forEach { item -> seenNotificationIds.add(item.id) }
        nextMarkets.forEach { market ->
            lastMarketResults[market.id] = market.resultDisplay.trim()
        }
        if (!liveAlertsPrimed) {
            liveAlertsPrimed = true
        }
    }

    private fun enqueueLiveAlert(alert: LiveAlert) {
        if (pendingLiveAlerts.size >= 5) return
        if (_state.value.liveAlert?.id == alert.id) return
        // System notifications are posted by RoyalClubMessagingService (foreground)
        // or auto-displayed by FCM (background/killed), so do not post a second
        // copy here. This avoids duplicate notifications per event.
        pendingLiveAlerts.addLast(alert)
        _state.update { current ->
            if (current.liveAlert == null) current.copy(liveAlert = pendingLiveAlerts.removeFirstOrNull()) else current
        }
    }

    /** Called by the banner when its time is over or the member closes it. */
    fun dismissLiveAlert() {
        _state.update { current ->
            current.copy(liveAlert = pendingLiveAlerts.removeFirstOrNull())
        }
    }

    /** Shows a win that arrived while the app was closed. */
    private fun showPendingWinCelebrations() {
        val pending = WinCelebrationStore.takeAll(getApplication<Application>())
        if (pending.isEmpty()) return
        _state.update { current ->
            current.copy(winCelebration = current.winCelebration ?: pending.first())
        }
    }

    /** Called by the congratulations popup when the member closes it. */
    fun dismissWinCelebration() {
        _state.update { current -> current.copy(winCelebration = null) }
        showPendingWinCelebrations()
    }

    /**
     * Backup for a missing push: a bid that turns WON in the member's own
     * history also raises the congratulations popup. Old wins are primed and
     * stay silent.
     */
    private var seenWonBidIds: MutableSet<String>? = null

    private fun detectWinCelebrations(bids: List<BidReferenceItem>) {
        val won = bids.filter {
            it.statusLabel.contains("WON", ignoreCase = true) ||
                it.statusLabel.contains("WIN", ignoreCase = true)
        }
        val known = seenWonBidIds
        if (known == null) {
            seenWonBidIds = won.mapTo(HashSet()) { it.id }
            return
        }
        val fresh = won.filterNot { it.id in known }
        if (fresh.isEmpty()) return
        known.addAll(fresh.map { it.id })
        if (!_state.value.isAuthenticated) return
        val celebration = WinCelebration(
            id = "win-" + fresh.joinToString("_") { it.id },
            marketName = fresh.first().marketName,
            numbers = fresh.joinToString(", ") { it.numberValue },
            winAmount = fresh.sumOf { it.amount * it.multiplier },
            winCount = fresh.size,
            gameType = fresh.first().gameType
        )
        _state.update { current ->
            current.copy(winCelebration = current.winCelebration ?: celebration)
        }
    }

    /** True once the server sent the member's own bid history. */
    private var backendFinanceLoaded = false

    /** Server rows first, then the rows the server does not have yet. */
    private fun <T> mergeHistory(server: List<T>, local: List<T>, id: (T) -> String): List<T> {
        if (server.isEmpty()) return local
        if (local.isEmpty()) return server
        val serverIds = server.mapTo(HashSet()) { id(it) }
        return server + local.filterNot { id(it) in serverIds }
    }

    private data class DashboardFinanceBundle(
        val bids: ApiResult<List<BidReferenceItem>>,
        val passbook: ApiResult<List<PassbookReferenceItem>>,
        val deposits: ApiResult<List<DepositRecord>>,
        val withdrawals: ApiResult<List<WithdrawalRecord>>
    )

    private fun startDashboardAutoRefresh() {
        dashboardAutoRefreshJob?.cancel()
        dashboardAutoRefreshJob = viewModelScope.launch(safeCoroutineHandler) {
            while (true) {
                // Load once right away, so history is on screen after sign in.
                if (_state.value.isAuthenticated && RoyalClubApiConfig.isConfigured) {
                    refreshDashboardData(automatic = true)
                }
                delay(15_000)
            }
        }
    }

    private fun stopDashboardAutoRefresh() {
        dashboardAutoRefreshJob?.cancel()
        dashboardAutoRefreshJob = null
    }

    private data class DashboardFetchBundle(
        val profile: ApiResult<MemberProfile>?,
        val announcements: ApiResult<List<AnnouncementItem>>,
        val notifications: ApiResult<List<NotificationItem>>?,
        val markets: ApiResult<List<MarketScheduleItem>>
    )

    fun updateProfileDetails(fullName: String, email: String, phone: String) {
        if (fullName.isBlank() || (email.isNotBlank() && !email.contains("@"))) {
            val msg = "Enter a valid name and email address."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Invalid Profile Details", msg)
                )
            }
            return
        }

        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            _state.update { current ->
                current.copy(
                    memberProfile = current.memberProfile?.copy(
                        fullName = fullName.trim(),
                        email = email.trim(),
                        phone = phone.trim()
                    ),
                    systemPopup = SystemPopup.Success(
                        badge = "PROFILE SAVED",
                        title = "Profile Updated",
                        message = "Your personal profile details have been updated."
                    )
                )
            }
            viewModelScope.launch {
                firestoreRepo.updateProfileDetails(activeFirebaseUid, fullName, email, phone)
                    .onFailure { err ->
                        val apiErr = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to update profile"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Profile Update Failed") {
                                    updateProfileDetails(fullName, email, phone)
                                }
                            )
                        }
                    }
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.updateProfile(fullName.trim(), email.trim(), phone.trim())) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            memberProfile = res.data,
                            systemPopup = SystemPopup.Success(
                                badge = "PROFILE SAVED",
                                title = "Profile Updated",
                                message = "Your personal profile details have been saved."
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Profile Update Failed") {
                                updateProfileDetails(fullName, email, phone)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun updateLocalAvatar(uriString: String?) {
        viewModelScope.launch {
            preferencesStore.updateAvatarUri(uriString)
            _state.update { it.copy(transientMessage = "Profile photo updated.") }
        }
    }

    fun setNotificationFilter(filter: NotificationFilter) {
        _state.update { it.copy(notificationFilter = filter) }
    }

    fun markNotificationRead(id: String) {
        _state.update { current ->
            current.copy(
                notifications = current.notifications.map { item ->
                    if (item.id == id) item.copy(isRead = true) else item
                }
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch { firestoreRepo.markNotificationRead(activeFirebaseUid, id) }
        }
        if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
            viewModelScope.launch { repository.markNotificationRead(id) }
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _state.value.notifications.filter { !it.isRead }.map { it.id }
        _state.update { current ->
            current.copy(
                notifications = current.notifications.map { it.copy(isRead = true) },
                transientMessage = "All notifications marked as read."
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                unreadIds.forEach { firestoreRepo.markNotificationRead(activeFirebaseUid, it) }
            }
        }
        if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
            viewModelScope.launch {
                unreadIds.forEach { repository.markNotificationRead(it) }
            }
        }
    }

    fun submitSupportTicket(
        subject: String,
        category: SupportCategory,
        priority: TicketPriority,
        message: String,
        onSubmitted: () -> Unit
    ) {
        if (subject.isBlank() || message.length < 10) {
            val msg = "Please enter a subject and at least 10 characters describing your request."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Incomplete Support Form", msg)
                )
            }
            return
        }

        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            val ticket = SupportTicket(
                id = "TKT-${System.currentTimeMillis().toString().takeLast(6)}",
                subject = subject.trim(),
                category = category,
                priority = priority,
                message = message.trim(),
                status = TicketStatus.OPEN,
                createdAt = currentTimestampLabel()
            )
            _state.update { current ->
                current.copy(
                    supportTickets = listOf(ticket) + current.supportTickets,
                    systemPopup = SystemPopup.Success(
                        badge = "TICKET CREATED",
                        title = "Support Request Submitted",
                        message = "Ticket ${ticket.id} has been logged with our support desk."
                    )
                )
            }
            viewModelScope.launch {
                firestoreRepo.createSupportTicket(activeFirebaseUid, ticket)
                    .onFailure { err ->
                        val apiErr = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to submit ticket"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Support Ticket Error") {
                                    submitSupportTicket(subject, category, priority, message, onSubmitted)
                                }
                            )
                        }
                    }
            }
            onSubmitted()
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (
                val res = repository.submitSupportTicket(
                    subject.trim(),
                    category,
                    priority,
                    message.trim()
                )
            ) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            isLoading = false,
                            supportTickets = listOf(res.data) + current.supportTickets,
                            systemPopup = SystemPopup.Success(
                                badge = "TICKET CREATED",
                                title = "Support Request Submitted",
                                message = "Ticket ${res.data.id} submitted successfully."
                            )
                        )
                    }
                    onSubmitted()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Support Ticket Error") {
                                submitSupportTicket(subject, category, priority, message, onSubmitted)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun loadSupportChats() {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveToken()) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.fetchSupportChatThreads()) {
                is ApiResult.Success -> _state.update { it.copy(supportChatThreads = res.data) }
                is ApiResult.Error, is ApiResult.Loading -> Unit
            }
        }
    }

    fun openSupportChat(threadId: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isSupportChatLoading = true) }
            when (val res = repository.openSupportChat(threadId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(isSupportChatLoading = false, activeSupportChat = res.data)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isSupportChatLoading = false, activeError = res.error)
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun startSupportChat(
        category: SupportCategory,
        reason: String,
        message: String,
        onStarted: () -> Unit
    ) {
        if (reason.isBlank() || message.trim().length < 5) {
            val msg = "Choose a reason and write at least 5 characters about the problem."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Chat Not Started", msg)
                )
            }
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isSupportChatLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.startSupportChat(category, reason, message.trim())) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            isSupportChatLoading = false,
                            activeSupportChat = res.data,
                            supportChatThreads = listOf(res.data) + current.supportChatThreads
                        )
                    }
                    onStarted()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isSupportChatLoading = false, activeError = res.error)
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun sendSupportChatMessage(
        body: String,
        attachment: SupportChatDraftAttachment?,
        onSent: () -> Unit
    ) {
        val threadId = _state.value.activeSupportChat?.id ?: return
        if (body.isBlank() && attachment == null) return
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isSendingSupportChat = true) }
            when (val res = repository.sendSupportChatMessage(threadId, body.trim(), attachment)) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            isSendingSupportChat = false,
                            activeSupportChat = res.data,
                            supportChatThreads = current.supportChatThreads.map {
                                if (it.id == res.data.id) res.data else it
                            }
                        )
                    }
                    onSent()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(isSendingSupportChat = false, activeError = res.error)
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Reloads the open chat, so new admin replies show up while the screen is open. */
    fun refreshActiveSupportChat() {
        val threadId = _state.value.activeSupportChat?.id ?: return
        if (_state.value.isSendingSupportChat) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.openSupportChat(threadId)) {
                is ApiResult.Success -> _state.update { current ->
                    if (current.activeSupportChat?.id == threadId) {
                        current.copy(activeSupportChat = res.data)
                    } else {
                        current
                    }
                }
                is ApiResult.Error, is ApiResult.Loading -> Unit
            }
        }
    }

    fun leaveSupportChat() {
        _state.update { it.copy(activeSupportChat = null) }
    }

    fun adminUpdateMarketSchedule(marketId: String, resultDisplay: String, isOpen: Boolean) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update {
                it.copy(activeError = ApiError.Forbidden("Administrator login required."))
            }
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.adminUpdateMarket(marketId, resultDisplay, isOpen)) {
                is ApiResult.Success -> {
                    val sanitizedUpdated = MarketDataSanitizer.sanitizeItem(res.data)
                    _state.update { current ->
                        current.copy(
                            markets = MarketDataSanitizer.sanitizeList(
                                current.markets.map { if (it.id == marketId) sanitizedUpdated else it }
                            ),
                            transientMessage = "Market display updated on server."
                        )
                    }
                    refreshAdminConsoleData()
                }
                is ApiResult.Error -> _state.update { it.copy(activeError = res.error) }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminToggleUserStatus(userId: String) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update {
                it.copy(activeError = ApiError.Forbidden("Administrator login required."))
            }
            return
        }
        val currentUser = _state.value.adminUsers.firstOrNull { it.id == userId } ?: return
        val nextStatus = if (currentUser.status == "Active") "Suspended" else "Active"

        viewModelScope.launch {
            when (val res = repository.adminUpdateUserStatus(userId, nextStatus)) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            adminUsers = current.adminUsers.map { if (it.id == userId) res.data else it },
                            transientMessage = "Member status updated to $nextStatus."
                        )
                    }
                    refreshAdminConsoleData()
                }
                is ApiResult.Error -> _state.update { it.copy(activeError = res.error) }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminAddAnnouncement(title: String, summary: String, badge: String) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Forbidden("Administrator login required.")) }
            return
        }
        if (title.isBlank() || summary.isBlank()) {
            _state.update {
                it.copy(activeError = ApiError.ValidationError("Enter both an announcement title and summary."))
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.adminCreateAnnouncement(title.trim(), summary.trim(), badge.ifBlank { "ADMIN" })) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            announcements = listOf(res.data) + current.announcements,
                            transientMessage = "Announcement published on server."
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(activeError = res.error) }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminBroadcastNotification(title: String, body: String, category: NotificationCategory) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Forbidden("Administrator login required.")) }
            return
        }
        if (title.isBlank() || body.isBlank()) {
            _state.update {
                it.copy(activeError = ApiError.ValidationError("Enter both a notification title and message body."))
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.adminBroadcastNotification(title.trim(), body.trim(), category)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(transientMessage = res.data) }
                    refreshDashboardData()
                }
                is ApiResult.Error -> _state.update { it.copy(activeError = res.error) }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminAdvanceTicketStatus(ticketId: String) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Forbidden("Administrator login required.")) }
            return
        }
        _state.update { current ->
            current.copy(
                supportTickets = current.supportTickets.map { t ->
                    if (t.id == ticketId) {
                        val next = when (t.status) {
                            TicketStatus.OPEN -> TicketStatus.IN_REVIEW
                            TicketStatus.IN_REVIEW -> TicketStatus.RESOLVED
                            TicketStatus.RESOLVED -> TicketStatus.OPEN
                        }
                        t.copy(status = next)
                    } else t
                },
                transientMessage = "Ticket status updated."
            )
        }
    }

    fun adminReplyToTicket(ticketId: String, reply: String) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Forbidden("Administrator login required.")) }
            return
        }
        val cleanReply = reply.trim()
        if (cleanReply.isBlank()) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Enter a response before sending.")) }
            return
        }
        _state.update { current ->
            current.copy(
                supportTickets = current.supportTickets.map { t ->
                    if (t.id == ticketId) {
                        val nextStatus = if (t.status == TicketStatus.OPEN) TicketStatus.IN_REVIEW else t.status
                        t.copy(adminReply = cleanReply, status = nextStatus)
                    } else t
                },
                adminAuditLogs = listOf(
                    AdminAuditEntry(
                        id = "AUD-${(100..999).random()}",
                        actor = current.adminProfile?.fullName ?: "Admin Panel",
                        action = "Replied to Support Ticket",
                        target = ticketId,
                        timestamp = "Just now"
                    )
                ) + current.adminAuditLogs,
                transientMessage = "Reply saved to ticket $ticketId."
            )
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        if (enabled && !_state.value.isAuthenticated) {
            _state.update {
                it.copy(activeError = ApiError.Unauthorized("Sign in before enabling fingerprint unlock."))
            }
            return
        }
        viewModelScope.launch {
            preferencesStore.setBiometricEnabled(enabled)
            syncSettingsIfConfigured()
        }
    }

    fun setAnnouncementsPush(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAnnouncementsPush(enabled)
            syncSettingsIfConfigured()
        }
    }

    fun setSecurityAlertsPush(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setSecurityAlertsPush(enabled)
            syncSettingsIfConfigured()
        }
    }

    fun setCompactDashboard(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setCompactDashboard(enabled)
            syncSettingsIfConfigured()
        }
    }

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            preferencesStore.setAppLanguage(language)
            val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
            if (activeFirebaseUid != null) {
                firestoreRepo.updateAppLanguage(activeFirebaseUid, language)
            }
            _state.update { it.copy(transientMessage = "Language updated to $language.") }
        }
    }

    fun setMarketPush(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setMarketPush(enabled) }
    }

    fun setStarlinePush(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setStarlinePush(enabled) }
    }

    fun setJackpotPush(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setJackpotPush(enabled) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDarkMode(enabled) }
    }

    /**
     * Change MPIN from the side menu: the old PIN must match the one stored
     * for this account, then the new PIN is saved for the account.
     */
    fun changeMpin(oldMpin: String, newMpin: String, onSuccess: () -> Unit) {
        val oldErr = AuthInputValidator.validateMpin(oldMpin)
        if (oldErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError("Enter your old MPIN."),
                    systemPopup = SystemPopup.ValidationError("Invalid Old MPIN", oldErr)
                )
            }
            return
        }
        val newErr = AuthInputValidator.validateMpin(newMpin)
        if (newErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(newErr),
                    systemPopup = SystemPopup.ValidationError("Invalid New MPIN", newErr)
                )
            }
            return
        }
        if (oldMpin == newMpin) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError("New MPIN must be different from the old MPIN."),
                    systemPopup = SystemPopup.ValidationError(
                        "Same MPIN",
                        "New MPIN must be different from the old MPIN."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            val stored = sessionVault.readSession()
            val resolvedUserId = safeFirebaseUser(getApplication())?.uid
                ?: _state.value.memberProfile?.memberId
                ?: stored.sessionUserId

            if (resolvedUserId.isNullOrBlank()) {
                val err = ApiError.Unauthorized("Sign in before changing your MPIN.")
                _state.update {
                    it.copy(isLoading = false, activeError = err, systemPopup = apiErrorToPopup(err))
                }
                return@launch
            }

            when (val outcome = sessionVault.verifyStoredMpin(resolvedUserId, oldMpin)) {
                is MpinVerifyOutcome.Verified,
                is MpinVerifyOutcome.NotConfigured -> {
                    sessionVault.saveMpinForUser(resolvedUserId, newMpin)
                    sessionVault.resetMpinFailures()
                    preferencesStore.setMpinConfigured(true)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            systemPopup = SystemPopup.Success(
                                badge = "MPIN UPDATED",
                                title = "MPIN Changed",
                                message = "Your new 4-digit MPIN is active for this account."
                            )
                        )
                    }
                    onSuccess()
                }
                is MpinVerifyOutcome.Invalid -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinFailedAttempts = outcome.remainingAttempts,
                            systemPopup = SystemPopup.ValidationError(
                                title = "Old MPIN Is Wrong",
                                message = "${outcome.remainingAttempts} attempt(s) left before the MPIN locks.",
                                badge = "WRONG MPIN"
                            )
                        )
                    }
                }
                is MpinVerifyOutcome.LockedOut -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinLockedOut = true,
                            systemPopup = SystemPopup.ValidationError(
                                title = "MPIN Locked",
                                message = "Too many wrong attempts. Sign in again with phone OTP.",
                                badge = "LOCKED"
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * True when the admin switch is on and the clock is inside the session that
     * this bid needs: open bids until the open time, close bids after it.
     * A market with no timing strings is left to the admin switch.
     */
    private fun bettingWindowOpen(market: MarketScheduleItem, sessionLabel: String): Boolean {
        if (!market.isOpen) return false
        val status = liveStatusOf(market) ?: return true
        return status.accepts(sessionLabel)
    }

    /** One bid request is in flight at a time, so a tap cannot post twice. */
    private var bidsInFlight = false

    private sealed interface BidCheck {
        data class Invalid(val message: String) : BidCheck
        data class Insufficient(val required: Double) : BidCheck
    }

    /** Shared rule set for a new bid and a repeated bid. */
    private fun bidCheck(bids: List<DraftBidItem>): BidCheck? {
        if (bids.isEmpty()) {
            return BidCheck.Invalid("Add at least one number selection before placing a bid.")
        }
        if (bids.minOf { it.amount } < 10) {
            return BidCheck.Invalid("Minimum bid amount is ₹10.")
        }
        if (bids.maxOf { it.amount } > 10_000) {
            return BidCheck.Invalid("Maximum bid amount per selection is ₹10,000.")
        }
        val total = bids.sumOf { it.amount }.toDouble()
        if (total > _state.value.walletBalance) {
            return BidCheck.Insufficient(total)
        }
        return null
    }

    private fun showBidCheck(issue: BidCheck) {
        when (issue) {
            is BidCheck.Invalid -> _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(issue.message),
                    systemPopup = SystemPopup.ValidationError("Invalid Bid", issue.message)
                )
            }

            is BidCheck.Insufficient -> _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(
                        "Insufficient wallet balance for ₹${issue.required.toInt()} total stake."
                    ),
                    systemPopup = SystemPopup.InsufficientBalance(
                        title = "Insufficient Balance",
                        message = "Your wallet balance (${it.walletDisplay}) is lower than total bid stake (₹${issue.required.toInt()}). Add funds to continue.",
                        requiredAmount = issue.required,
                        currentBalance = it.walletBalance
                    )
                )
            }
        }
    }

    fun requestBidConfirmation(
        market: MarketScheduleItem,
        mode: GameModeInfo,
        session: String,
        bids: List<DraftBidItem>,
        onSuccess: () -> Unit
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to place bids."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to place bids.", badge = "AUTH ERROR")
                )
            }
            return
        }
        if (!bettingWindowOpen(market, session)) {
            showBidWindowClosedPopup(market, session)
            return
        }
        val totalCost = bids.sumOf { it.amount }.toDouble()
        bidCheck(bids)?.let { issue ->
            showBidCheck(issue)
            return
        }

        pendingBidRequest = PendingBidRequest(
            market = market,
            mode = mode,
            session = session,
            bids = bids,
            onSuccess = onSuccess
        )
        _state.update {
            it.copy(
                systemPopup = SystemPopup.ConfirmAction(
                    badge = "CONFIRM BID",
                    title = "Confirm Bid Placement",
                    message = "Please review your bid details before submitting.",
                    confirmText = "Place Bid",
                    cancelText = "Cancel",
                    summaryLines = listOf(
                        "Market" to market.marketName,
                        "Game Mode" to "${mode.name} ($session)",
                        "Total Bids" to "${bids.size}",
                        "Total Amount" to "₹${totalCost.toInt()}"
                    ),
                    kind = ConfirmActionKind.PLACE_BID
                )
            )
        }
    }

    fun confirmPendingBids() {
        val pending = pendingBidRequest ?: return
        pendingBidRequest = null
        placeBids(
            market = pending.market,
            mode = pending.mode,
            session = pending.session,
            bids = pending.bids,
            onSuccess = pending.onSuccess
        )
    }

    fun placeBids(
        market: MarketScheduleItem,
        mode: GameModeInfo,
        session: String,
        bids: List<DraftBidItem>,
        onSuccess: () -> Unit
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to place bids."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to place bids.", badge = "AUTH ERROR")
                )
            }
            return
        }
        if (!bettingWindowOpen(market, session)) {
            showBidWindowClosedPopup(market, session)
            return
        }
        if (bidsInFlight) return
        val totalCost = bids.sumOf { it.amount }.toDouble()
        bidCheck(bids)?.let { issue ->
            showBidCheck(issue)
            return
        }
        submitBidsToBackend(market, mode, session, bids, totalCost.toInt(), onSuccess)
    }

    /** Sends the draft bids to the backend and mirrors the reply in the app. */
    private fun submitBidsToBackend(
        market: MarketScheduleItem,
        mode: GameModeInfo,
        session: String,
        bids: List<DraftBidItem>,
        totalCost: Int,
        onSuccess: () -> Unit
    ) {
        bidsInFlight = true
        viewModelScope.launch {
            try {
                when (
                    val result = repository.placeMemberBids(
                        marketId = market.id,
                        marketName = market.marketName,
                        sessionLabel = session.uppercase(),
                        bids = bids
                    )
                ) {
                    is ApiResult.Success -> applyPlacedBids(
                        bundle = result.data,
                        popupFor = { balance ->
                            SystemPopup.Success(
                                badge = "BID PLACED",
                                title = "Bid Placed Successfully",
                                message = "${bids.size} bid(s) placed on ${market.marketName}.",
                                detailLines = listOf(
                                    "Market" to market.marketName,
                                    "Mode / Session" to "${mode.name} ($session)",
                                    "Total Stake" to "₹$totalCost",
                                    "Remaining Balance" to "₹$balance"
                                )
                            )
                        },
                        onDone = onSuccess
                    )

                    is ApiResult.Error -> reportBidFailure(result.error) {
                        placeBids(market, mode, session, bids, onSuccess)
                    }

                    ApiResult.Loading -> Unit
                }
            } finally {
                bidsInFlight = false
            }
        }
    }

    fun repeatLatestBid() {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to repeat bids."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to repeat bids.", badge = "AUTH ERROR")
                )
            }
            return
        }
        val latest = _state.value.bidsReference.firstOrNull()
        if (latest == null) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        title = "No Previous Bid",
                        message = "No previous bid is available to repeat."
                    )
                )
            }
            return
        }
        if (bidsInFlight) return
        val draft = DraftBidItem(
            id = "REPEAT-${System.currentTimeMillis()}",
            number = latest.numberValue,
            amount = latest.amount.toInt(),
            typeLabel = latest.gameType,
            multiplier = latest.multiplier
        )
        bidCheck(listOf(draft))?.let { issue ->
            showBidCheck(issue)
            return
        }
        repeatBidOnBackend(latest, draft)
    }

    /** Places the last bid again through the backend. */
    private fun repeatBidOnBackend(latest: BidReferenceItem, draft: DraftBidItem) {
        val market = _state.value.markets.firstOrNull {
            it.marketName.equals(latest.marketName, ignoreCase = true)
        }
        if (market != null && !bettingWindowOpen(market, latest.sessionLabel)) {
            showBidWindowClosedPopup(market, latest.sessionLabel)
            return
        }
        bidsInFlight = true
        viewModelScope.launch {
            try {
                when (
                    val result = repository.placeMemberBids(
                        marketId = market?.id ?: "",
                        marketName = latest.marketName,
                        sessionLabel = latest.sessionLabel.uppercase(),
                        bids = listOf(draft)
                    )
                ) {
                    is ApiResult.Success -> applyPlacedBids(
                        bundle = result.data,
                        popupFor = { balance ->
                            SystemPopup.Success(
                                badge = "BID PLACED",
                                title = "Bid Repeated",
                                message = "Repeated ${latest.marketName} (${latest.numberValue}) successfully.",
                                detailLines = listOf(
                                    "Market" to latest.marketName,
                                    "Number" to latest.numberValue,
                                    "Stake" to "₹${latest.amount.toInt()}",
                                    "Remaining Balance" to "₹$balance"
                                )
                            )
                        },
                        onDone = {}
                    )

                    is ApiResult.Error -> reportBidFailure(result.error) {
                        repeatBidOnBackend(latest, draft)
                    }

                    ApiResult.Loading -> Unit
                }
            } finally {
                bidsInFlight = false
            }
        }
    }

    /** Mirrors a backend bid reply into the app state and Firestore. */
    private suspend fun applyPlacedBids(
        bundle: MemberBidPlacementBundle,
        popupFor: (String) -> SystemPopup.Success,
        onDone: () -> Unit
    ) {
        val nextBalance = bundle.walletBalance
        val balanceText = formatBalanceRaw(nextBalance)
        // The bid is on the server now, so Firestore must stop replacing the list.
        backendFinanceLoaded = true
        _state.update { current ->
            current.copy(
                walletBalance = nextBalance,
                memberProfile = current.memberProfile?.copy(
                    referenceBadgeValue = balanceText
                ),
                bidsReference = bundle.bids.reversed() + current.bidsReference,
                passbookReference = bundle.passbookEntries.reversed() + current.passbookReference,
                systemPopup = popupFor(balanceText)
            )
        }
        // Firestore is only a mirror. The bid is already saved on the server,
        // so a mirror failure must not block the member or ask again.
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            firestoreRepo.recordBidsAndPassbook(
                activeFirebaseUid,
                nextBalance,
                bundle.bids,
                bundle.passbookEntries
            ).onFailure { err ->
                Log.w("RoyalClubBids", "Firestore mirror failed: ${err.message}")
            }
        }
        onDone()
    }

    /** One error popup for both bid paths, with the same retry action. */
    private fun reportBidFailure(error: ApiError, retry: () -> Unit) {
        _state.update {
            it.copy(
                activeError = error,
                systemPopup = apiErrorToPopup(error, "Bid Failed", retry)
            )
        }
    }

    fun addFunds(amount: Double, method: String, onSuccess: () -> Unit = {}) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to manage funds."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to manage funds.", badge = "AUTH ERROR")
                )
            }
            return
        }
        val amountErr = AuthInputValidator.validateAddFundsAmount(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(amountErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Deposit Amount", amountErr)
                )
            }
            return
        }
        val stamp = currentTimestampLabel()
        val before = _state.value.walletBalance
        val after = before + amount
        val depId = "DEP-${System.currentTimeMillis().toString().takeLast(5)}"
        val txnId = "TXN-${System.currentTimeMillis().toString().takeLast(6)}"
        val dep = DepositRecord(
            id = depId,
            method = method,
            amount = amount,
            status = "CREDITED",
            timestamp = stamp
        )
        val ledger = PassbookReferenceItem(
            id = txnId,
            title = "Wallet Top-Up ($method)",
            referenceCode = txnId,
            dateTimeLabel = stamp,
            categoryLabel = "CREDIT",
            transactionType = "DEPOSIT",
            gameType = method,
            session = "WALLET",
            numberValue = depId,
            isDebit = false,
            amount = amount,
            balanceBefore = before,
            balanceAfter = after
        )
        _state.update { current ->
            val nextDisplay = "₹${formatBalanceRaw(after)}"
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                deposits = listOf(dep) + current.deposits,
                passbookReference = listOf(ledger) + current.passbookReference,
                systemPopup = SystemPopup.Success(
                    badge = "FUND ADDED",
                    title = "Fund Added Successfully",
                    message = "₹${amount.toInt()} has been credited to your wallet via $method.",
                    detailLines = listOf(
                        "Deposit ID" to depId,
                        "Payment Mode" to method,
                        "Credited Amount" to "₹${amount.toInt()}",
                        "New Balance" to nextDisplay
                    )
                )
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordDeposit(activeFirebaseUid, after, dep, ledger)
                    .onFailure { err ->
                        val apiErr = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync deposit"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Deposit Sync Failed")
                            )
                        }
                    }
            }
        }
        onSuccess()
    }

    /** Loads the UPI merchant accounts the admin has connected. */
    fun loadPaymentGateways() {
        if (!RoyalClubApiConfig.isConfigured || !_state.value.isAuthenticated) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.fetchPaymentGateways()) {
                is ApiResult.Success -> _state.update { it.copy(paymentGateways = res.data) }
                is ApiResult.Error -> Unit
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Creates a real UPI payment order on the connected merchant account. */
    fun startUpiPayment(amount: Double, gatewayId: String = "") {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to manage funds."),
                    systemPopup = SystemPopup.ValidationError(
                        "Sign In Required",
                        "Sign in to manage funds.",
                        badge = "AUTH ERROR"
                    )
                )
            }
            return
        }
        val amountErr = AuthInputValidator.validateAddFundsAmount(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(amountErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Deposit Amount", amountErr)
                )
            }
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isPaymentProcessing = true, activeError = null) }
            when (val res = repository.createPaymentOrder(amount, gatewayId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(isPaymentProcessing = false, activePaymentOrder = res.data.order)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        isPaymentProcessing = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Payment Could Not Start")
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Asks the server to confirm the UPI payment and credit the wallet. */
    fun checkUpiPaymentStatus() {
        val order = _state.value.activePaymentOrder ?: return
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isPaymentProcessing = true) }
            when (val res = repository.syncPaymentOrder(order.id)) {
                is ApiResult.Success -> {
                    val result = res.data
                    if (result.credited) {
                        _state.update { current ->
                            val balance = result.walletBalance ?: current.walletBalance
                            current.copy(
                                isPaymentProcessing = false,
                                activePaymentOrder = null,
                                walletBalance = balance,
                                memberProfile = current.memberProfile?.copy(
                                    referenceBadgeValue = formatBalanceRaw(balance)
                                ),
                                systemPopup = SystemPopup.Success(
                                    badge = "PAYMENT RECEIVED",
                                    title = "Wallet Credited",
                                    message = "₹${result.order.amount.toInt()} was added to your wallet.",
                                    detailLines = listOf(
                                        "Payment ID" to result.order.id,
                                        "Merchant" to result.order.gatewayLabel.ifBlank { result.order.provider },
                                        "Amount" to "₹${result.order.amount.toInt()}",
                                        "New Balance" to "₹${formatBalanceRaw(balance)}"
                                    )
                                )
                            )
                        }
                        refreshDashboardData()
                    } else {
                        _state.update {
                            it.copy(
                                isPaymentProcessing = false,
                                activePaymentOrder = result.order,
                                systemPopup = SystemPopup.ValidationError(
                                    title = "Payment Pending",
                                    message = result.message.ifBlank {
                                        "The merchant account has not confirmed this payment yet. Try again in a minute."
                                    },
                                    badge = "PENDING"
                                )
                            )
                        }
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        isPaymentProcessing = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Status Check Failed")
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun cancelUpiPayment() {
        _state.update { it.copy(activePaymentOrder = null, isPaymentProcessing = false) }
    }

    fun adminLoadPaymentGateways() {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveAdminToken()) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.adminFetchPaymentGateways()) {
                is ApiResult.Success -> _state.update { it.copy(adminPaymentGateways = res.data) }
                is ApiResult.Error -> _state.update {
                    it.copy(activeError = res.error)
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminCreatePaymentGateway(input: PaymentGatewayInput) {
        if (!NetworkClientFactory.hasActiveAdminToken()) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        "Admin Login Required",
                        "Sign in as an administrator to connect a merchant account.",
                        badge = "AUTH ERROR"
                    )
                )
            }
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.adminCreatePaymentGateway(input)) {
                is ApiResult.Success -> _state.update { current ->
                    current.copy(
                        isLoading = false,
                        adminPaymentGateways = current.adminPaymentGateways + res.data,
                        systemPopup = SystemPopup.Success(
                            badge = "GATEWAY CONNECTED",
                            title = "Merchant Account Connected",
                            message = "${res.data.label} is now available for UPI deposits.",
                            detailLines = listOf(
                                "Provider" to res.data.provider,
                                "UPI ID" to res.data.upiId
                            )
                        )
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        isLoading = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Could Not Connect Merchant")
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminSetPaymentGatewayActive(gatewayId: String, isActive: Boolean) {
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.adminSetPaymentGatewayActive(gatewayId, isActive)) {
                is ApiResult.Success -> _state.update { current ->
                    current.copy(
                        adminPaymentGateways = current.adminPaymentGateways.map {
                            if (it.id == res.data.id) res.data else it
                        },
                        transientMessage = if (isActive) "Gateway enabled." else "Gateway disabled."
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(activeError = res.error, systemPopup = apiErrorToPopup(res.error, "Update Failed"))
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminDeletePaymentGateway(gatewayId: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.adminDeletePaymentGateway(gatewayId)) {
                is ApiResult.Success -> _state.update { current ->
                    current.copy(
                        adminPaymentGateways = current.adminPaymentGateways.filterNot { it.id == gatewayId },
                        transientMessage = "Merchant account removed."
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(activeError = res.error, systemPopup = apiErrorToPopup(res.error, "Delete Failed"))
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun saveBankDetails(
        accountNumber: String,
        holderName: String,
        bankName: String,
        ifscCode: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to update bank details."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to update bank details.", badge = "AUTH ERROR")
                )
            }
            return
        }
        val err = AuthInputValidator.validateBankDetails(accountNumber, holderName, bankName, ifscCode)
        if (err != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(err),
                    systemPopup = SystemPopup.ValidationError("Invalid Bank Details", err)
                )
            }
            return
        }
        val current = _state.value.payoutDetails
        val cleanAcc = accountNumber.trim()
        val cleanHolder = AuthInputValidator.normalizeFullName(holderName)
        val cleanBank = AuthInputValidator.normalizeFullName(bankName)
        val cleanIfsc = ifscCode.trim().uppercase(Locale.US)
        val updated = current.copy(
            accountHolderName = cleanHolder,
            bankAccountNumber = cleanAcc,
            bankName = cleanBank,
            ifscCode = cleanIfsc
        )
        _state.update {
            it.copy(
                payoutDetails = updated,
                activeError = null,
                systemPopup = SystemPopup.Success(
                    badge = "BANK UPDATED",
                    title = "Bank Details Updated",
                    message = "Your withdrawal bank account details have been saved securely.",
                    detailLines = listOf(
                        "Bank Name" to cleanBank,
                        "Account" to "••••${cleanAcc.takeLast(4)}",
                        "IFSC Code" to cleanIfsc
                    )
                )
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.updatePayoutDetails(activeFirebaseUid, updated)
                    .onFailure { throwable ->
                        val apiErr = ApiError.ServerError(500, throwable.unwrapFirestoreMessage("Failed to save bank details"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Bank Update Failed") {
                                    saveBankDetails(accountNumber, holderName, bankName, ifscCode, onSuccess)
                                }
                            )
                        }
                    }
            }
        }
        onSuccess()
    }

    fun saveUpiDetails(
        holderName: String,
        upiId: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to update UPI details."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to update UPI details.", badge = "AUTH ERROR")
                )
            }
            return
        }
        val err = AuthInputValidator.validateUpiDetails(holderName, upiId)
        if (err != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(err),
                    systemPopup = SystemPopup.ValidationError("Invalid UPI Details", err)
                )
            }
            return
        }
        val current = _state.value.payoutDetails
        val cleanHolder = AuthInputValidator.normalizeFullName(holderName)
        val cleanUpi = upiId.trim()
        val updated = current.copy(
            accountHolderName = cleanHolder,
            upiIdOrPhone = cleanUpi
        )
        _state.update {
            it.copy(
                payoutDetails = updated,
                activeError = null,
                systemPopup = SystemPopup.Success(
                    badge = "UPI UPDATED",
                    title = "UPI Details Updated",
                    message = "Your UPI ID has been saved for instant payouts.",
                    detailLines = listOf(
                        "Account Holder" to cleanHolder,
                        "UPI ID" to cleanUpi
                    )
                )
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.updatePayoutDetails(activeFirebaseUid, updated)
                    .onFailure { throwable ->
                        val apiErr = ApiError.ServerError(500, throwable.unwrapFirestoreMessage("Failed to save UPI details"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "UPI Update Failed") {
                                    saveUpiDetails(holderName, upiId, onSuccess)
                                }
                            )
                        }
                    }
            }
        }
        onSuccess()
    }

    fun savePayoutDetails(
        upiIdOrPhone: String,
        accountHolderName: String,
        bankAccountNumber: String,
        ifscCode: String,
        bankName: String = _state.value.payoutDetails.bankName
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Unauthorized("Sign in to save payout details.")) }
            return
        }
        if (upiIdOrPhone.isBlank() && bankAccountNumber.isBlank()) {
            val msg = "Provide a UPI ID / mobile number or bank account."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Invalid Payout Details", msg)
                )
            }
            return
        }
        val details = PayoutDetails(
            upiIdOrPhone = upiIdOrPhone.trim(),
            accountHolderName = accountHolderName.trim(),
            bankAccountNumber = bankAccountNumber.trim(),
            ifscCode = ifscCode.trim().uppercase(),
            bankName = bankName.trim()
        )
        _state.update { current ->
            current.copy(
                payoutDetails = details,
                systemPopup = SystemPopup.Success(
                    badge = "PAYOUT SAVED",
                    title = "Payout Details Updated",
                    message = "Payout details saved securely."
                )
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.updatePayoutDetails(activeFirebaseUid, details)
                    .onFailure { err ->
                        val apiErr = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to save payout details"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Payout Update Failed")
                            )
                        }
                    }
            }
        }
    }

    fun requestWithdrawal(
        amount: Double,
        destination: String,
        method: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to request withdrawals."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to request withdrawals.", badge = "AUTH ERROR")
                )
            }
            return
        }
        val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (!AuthInputValidator.isWithinWithdrawalHours(hourOfDay)) {
            val msg = "Withdrawal requests are accepted between 09:00 AM and 11:59 PM. Please try again during active hours."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.MarketClosed(
                        title = "Outside Withdrawal Hours",
                        message = msg,
                        badge = "TIMING RESTRICTION"
                    )
                )
            }
            return
        }

        val amountErr = AuthInputValidator.validateWithdrawalAmount(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(amountErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Withdrawal Amount", amountErr)
                )
            }
            return
        }

        val saved = _state.value.payoutDetails
        val dest = when {
            method.equals("UPI", ignoreCase = true) -> saved.upiIdOrPhone.trim()
            method.equals("Bank", ignoreCase = true) -> saved.bankAccountNumber.trim()
            else -> destination.trim().ifBlank { saved.upiIdOrPhone.ifBlank { saved.bankAccountNumber } }
        }
        if (dest.isBlank() || dest.equals("UPI", ignoreCase = true) || dest.equals("Bank", ignoreCase = true)) {
            val targetLabel = method.ifBlank { "Bank or UPI" }
            val msg = "Please add your $targetLabel details in Funds before requesting a withdrawal."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Payout Details Required", msg)
                )
            }
            return
        }

        val before = _state.value.walletBalance
        if (amount > before) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError("Withdrawal amount exceeds current balance."),
                    systemPopup = SystemPopup.InsufficientBalance(
                        title = "Insufficient Balance",
                        message = "Your current wallet balance (${it.walletDisplay}) is lower than ₹${amount.toInt()}. Add funds or enter a smaller amount.",
                        requiredAmount = amount,
                        currentBalance = before
                    )
                )
            }
            return
        }

        val after = before - amount
        val stamp = currentTimestampLabel()
        val wdrId = "WDR-${System.currentTimeMillis().toString().takeLast(5)}"
        val txnId = "TXN-${System.currentTimeMillis().toString().takeLast(6)}"
        val record = WithdrawalRecord(
            id = wdrId,
            destination = dest,
            amount = amount,
            status = "PENDING",
            timestamp = stamp
        )
        val ledger = PassbookReferenceItem(
            id = txnId,
            title = "Withdrawal Request",
            referenceCode = txnId,
            dateTimeLabel = stamp,
            categoryLabel = "DEBIT",
            transactionType = "WITHDRAWAL",
            gameType = method.ifBlank { "Payout" },
            session = "WALLET",
            numberValue = wdrId,
            isDebit = true,
            amount = amount,
            balanceBefore = before,
            balanceAfter = after
        )
        _state.update { current ->
            val nextDisplay = "₹${formatBalanceRaw(after)}"
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                withdrawals = listOf(record) + current.withdrawals,
                passbookReference = listOf(ledger) + current.passbookReference,
                systemPopup = SystemPopup.Success(
                    badge = "WITHDRAWAL SUBMITTED",
                    title = "Withdrawal Request Submitted",
                    message = "Your withdrawal request $wdrId for ₹${amount.toInt()} has been submitted.",
                    detailLines = listOf(
                        "Request ID" to wdrId,
                        "Destination" to dest,
                        "Amount" to "₹${amount.toInt()}",
                        "Remaining Balance" to nextDisplay
                    )
                )
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordWithdrawal(activeFirebaseUid, after, record, ledger)
                    .onFailure { err ->
                        val apiErr = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync withdrawal"))
                        _state.update {
                            it.copy(
                                activeError = apiErr,
                                systemPopup = apiErrorToPopup(apiErr, "Withdrawal Sync Failed")
                            )
                        }
                    }
            }
        }
        onSuccess()
    }

    private fun startOtpCooldown(contact: String) {
        otpCooldownJob?.cancel()
        _state.update { it.copy(otpCooldownSeconds = 60, otpSentContact = contact) }
        otpCooldownJob = viewModelScope.launch {
            for (sec in 59 downTo 0) {
                delay(1_000L)
                _state.update { it.copy(otpCooldownSeconds = sec) }
            }
        }
    }

    private fun startResetOtpCooldown(contact: String) {
        resetOtpCooldownJob?.cancel()
        _state.update { it.copy(resetOtpCooldownSeconds = 60, resetOtpSentContact = contact) }
        resetOtpCooldownJob = viewModelScope.launch {
            for (sec in 59 downTo 0) {
                delay(1_000L)
                _state.update { it.copy(resetOtpCooldownSeconds = sec) }
            }
        }
    }

    private fun currentTimestampLabel(): String {
        return fullTimestampFormat.get()?.format(Date()).orEmpty()
    }

    private fun formatBalanceRaw(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }

    fun markNotificationPermissionPrompted() {
        viewModelScope.launch {
            preferencesStore.markNotificationPermissionPrompted()
        }
    }

    fun toggleSimulatedOffline(enabled: Boolean) {
        repository.simulateOffline = enabled
        _state.update {
            it.copy(
                simulatedOfflineMode = enabled,
                activeError = if (enabled) ApiError.NetworkOffline else null
            )
        }
    }

    private fun syncSettingsIfConfigured() {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveToken()) return
        viewModelScope.launch {
            repository.syncAccountSettings(uiState.value.preferences)
        }
    }

    private fun forceSessionExpiredLogout(reason: String) {
        dashboardRefreshJob?.cancel()
        dashboardAutoRefreshJob?.cancel()
        adminRefreshJob?.cancel()
        otpCooldownJob?.cancel()
        resetOtpCooldownJob?.cancel()
        stopFirestoreListenersBeforeSignOut()
        NetworkClientFactory.clearAllTokens()
        viewModelScope.launch {
            sessionVault.clearAll()
            preferencesStore.clearSession()
        }
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isAuthenticated = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured,
                activeError = ApiError.Unauthorized(reason)
            )
        }
    }

    fun signOut() {
        val refreshToken = NetworkClientFactory.currentRefreshToken()
        dashboardRefreshJob?.cancel()
        dashboardAutoRefreshJob?.cancel()
        adminRefreshJob?.cancel()
        otpCooldownJob?.cancel()
        resetOtpCooldownJob?.cancel()
        pendingBidRequest = null
        pendingRetryAction = null
        backendFinanceLoaded = false
        stopFirestoreListenersBeforeSignOut()
        NetworkClientFactory.clearAllTokens()
        viewModelScope.launch {
            if (RoyalClubApiConfig.isConfigured) {
                repository.logout(refreshToken)
            }
            sessionVault.clearAll()
            preferencesStore.clearSession()
        }
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isAuthenticated = false,
                hasPersistedUnlockSession = false,
                pendingQuickUnlock = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured,
                systemPopup = SystemPopup.Success(
                    badge = "LOGGED OUT",
                    title = "Logged Out",
                    message = "You have been logged out securely."
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }

    private companion object {
        const val VIEWMODEL_TAG = "MainViewModel"
        const val STARTUP_SESSION_PROBE_TIMEOUT_MS = 2_500L
        val shortTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("hh:mm a", Locale.US)
        }
        val fullTimestampFormat = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale.US)
        }
    }
}
