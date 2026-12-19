package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.biometric.BiometricManager
import java.util.concurrent.atomic.AtomicBoolean
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.fcm.FcmSyncBridge
import com.example.data.fcm.NotificationChannelHelper
import com.example.data.fcm.PushSettingsCache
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
import com.example.data.repository.RoyalClubRepository
import com.example.data.repository.RoyalClubPreviewCatalog
import com.example.domain.model.AccountPreferences
import com.example.domain.model.AccountVerifyInfo
import com.example.domain.model.IfscBranchInfo
import com.example.domain.model.AdminAuditEntry
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminProfile
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.AppUpdateInfo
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
import com.example.ui.i18n.AppLocale
import com.example.ui.i18n.setServerFaqTranslations
import com.example.ui.i18n.setServerTextTranslations
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.ui.i18n.tr

enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    ANNOUNCEMENT("Announcements"),
    SECURITY("Security")
}

enum class ConfirmActionKind {
    LOGOUT,
    OPEN_APP_UPDATE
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
    val isPassbookRefreshing: Boolean = false,
    val deposits: List<DepositRecord> = emptyList(),
    val withdrawals: List<WithdrawalRecord> = emptyList(),
    val payoutDetails: PayoutDetails = PayoutDetails(),
    val notifications: List<NotificationItem> = emptyList(),
    val notificationFilter: NotificationFilter = NotificationFilter.ALL,
    val supportTickets: List<SupportTicket> = emptyList(),
    // User's Idea form: one idea is saved on the backend as a support ticket.
    val ideaSubmitting: Boolean = false,
    val ideaSubmitted: Boolean = false,
    val ideaSubmitError: String? = null,
    val supportChatThreads: List<SupportChatThread> = emptyList(),
    val activeSupportChat: SupportChatThread? = null,
    val isSupportChatLoading: Boolean = false,
    val isSendingSupportChat: Boolean = false,
    val faqs: List<FaqItem> = RoyalClubPreviewCatalog.staticFaqs,
    // Notice strip on Home. The admin panel Settings page controls this text.
    val noticeText: String = "Welcome to our family ★ Stay tuned for new updates ★",
    // Admin panel Settings page: limits, timings, terms, notice board and feature controls.
    val minDepositAmount: Double = 50.0,
    val minWithdrawalAmount: Double = 500.0,
    val maxWithdrawalAmount: Double = 50000.0,
    val withdrawalStart: String = "09:00",
    val withdrawalEnd: String = "23:59",
    val firstDepositBonusPercent: Double = 0.0,
    val withdrawTerms: String = "",
    val noticeBoardHtml: String = "",
    val withdrawEnabled: Boolean = true,
    val upiWithdrawEnabled: Boolean = true,
    val whatsappEnabled: Boolean = true,
    val telegramEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled maintenance in progress. Please try again shortly.",
    val updateDownloadUrl: String = "",
    val updateSha256: String = "",
    // Support links from the admin panel Settings page.
    val supportWhatsappUrl: String = "https://wa.me/919172264511?text=Hello%20Royal%20Club%20Pro",
    val supportTelegramUrl: String = "https://t.me/RoyalClubMatka",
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
    val isAdminBiometricAvailable: Boolean = false,
    val otpCooldownSeconds: Int = 0,
    val otpSentContact: String? = null,
    val resetOtpCooldownSeconds: Int = 0,
    val resetOtpSentContact: String? = null,
    val mpinResetOtpCooldownSeconds: Int = 0,
    val mpinResetOtpSentContact: String? = null,
    val isSendingWithdrawOtp: Boolean = false,
    val isSubmittingWithdrawal: Boolean = false,
    val mpinFailedAttempts: Int = 0,
    val mpinMaxAttempts: Int = MpinSecurityHasher.MAX_FAILED_ATTEMPTS,
    val mpinLockedOut: Boolean = false,
    // False only for an old account that has no MPIN on the server yet.
    val mpinSetOnServer: Boolean = true,
    // True after password login until MPIN verify (or setup) finishes.
    val pendingMpinVerify: Boolean = false,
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

    /** Unread support replies across all chat threads (shown on the Support tab badge). */
    val unreadSupportCount: Int
        get() = supportChatThreads.sumOf { it.unread }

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

class MainViewModel @JvmOverloads constructor(
    application: Application,
    // Tests pass their own repository. The app keeps the live backend one.
    injectedRepository: RoyalClubRepository? = null
) : AndroidViewModel(application) {

    private val networkMonitor = NetworkMonitor(application)
    private val preferencesStore = SessionPreferencesStore(application)
    private val sessionVault: SessionVault = AndroidKeystoreSessionVault(application)
    private val repository: RoyalClubRepository =
        injectedRepository ?: BackendRoyalClubRepository(networkMonitor)
    private val firestoreRepo = FirebaseFirestoreRepository(application)
    private var firestoreSyncJob: Job? = null
    private var dashboardRefreshJob: Job? = null
    // The App Update popup comes from the admin panel once per app run.
    private var updatePromptShown = false
    private var pendingUpdateInfo: AppUpdateInfo? = null
    private var dashboardAutoRefreshJob: Job? = null
    private var supportUnreadPollJob: Job? = null
    private var passbookRefreshJob: Job? = null
    // Auto refresh stays silent after the first load. The ring shows only when
    // the server sends new data (for example an admin change) or on first load.
    private var autoSyncDoneOnce = false
    private var autoSyncRingJob: Job? = null
    private var lastStaticSyncAt = 0L

    /* Live alerts: admin notices, announcements and new results. */
    private val pendingLiveAlerts = ArrayDeque<LiveAlert>()
    private val seenNotificationIds = HashSet<String>()
    private val seenAnnouncementIds = HashSet<String>()
    private val lastMarketResults = HashMap<String, String>()
    private var liveAlertsPrimed = false
    private var adminRefreshJob: Job? = null
    private var otpCooldownJob: Job? = null
    private var resetOtpCooldownJob: Job? = null
    private var mpinResetOtpCooldownJob: Job? = null
    // Guards so a fast double tap sends only one OTP request.
    private val otpSendInFlight = AtomicBoolean(false)
    private val withdrawOtpInFlight = AtomicBoolean(false)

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
            NetworkClientFactory.adminSessionExpiredEvents.collect {
                runCatching {
                    lockAdminSession(clearStoredSession = true)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(VIEWMODEL_TAG, "adminSessionExpiredEvents collect error: ${err.message}")
                }
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            restorePersistedSession()
        }

        // Keeps the push switch copy used by the FCM service in sync.
        viewModelScope.launch(safeCoroutineHandler) {
            preferencesStore.preferencesFlow.collect { prefs ->
                PushSettingsCache.sync(
                    getApplication(),
                    main = prefs.announcementsPushEnabled,
                    market = prefs.marketPushEnabled
                )
            }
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
                    WinCelebrationStore.setActiveUser(getApplication(), winUserId())
                    showPendingWinCelebrations()
                }
                wasAuthenticated = snapshot.isAuthenticated
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            FcmSyncBridge.winCelebrations.collect { celebration ->
                try {
                    WinCelebrationStore.enqueue(getApplication(), celebration, userId = winUserId())
                    showPendingWinCelebrations()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "Win celebration receive error: ${t.message}")
                }
            }
        }

        viewModelScope.launch(safeCoroutineHandler) {
            FcmSyncBridge.supportReplies.collect { threadId ->
                try {
                    if (_state.value.isAuthenticated) {
                        val active = _state.value.activeSupportChat
                        if (active != null && active.id == threadId) {
                            refreshActiveSupportChat()
                        } else if (threadId.isNotEmpty()) {
                            loadSupportChats()
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "Support reply refresh error: ${t.message}")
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
    @Suppress("DEPRECATION")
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
                        // The cached balance can be out of date or made up by an
                        // old build, so only the API may set the wallet.
                        walletBalance = current.walletBalance
                    )
                }
            }

            // Never auto-login as admin. Keep the encrypted admin session only for a
            // fresh biometric unlock; otherwise clear it and require admin login.
            NetworkClientFactory.clearAdminToken()
            if (RoyalClubApiConfig.isConfigured &&
                !stored.adminToken.isNullOrBlank() &&
                stored.adminProfile != null &&
                isDeviceBiometricReady()
            ) {
                _state.update {
                    it.copy(
                        isAdminAuthenticated = false,
                        adminProfile = null,
                        isAdminBiometricAvailable = true
                    )
                }
            } else {
                if (!stored.adminToken.isNullOrBlank()) {
                    sessionVault.clearAdminSession()
                }
                _state.update { it.copy(isAdminBiometricAvailable = false) }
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
                            val verifyPending = prefs.mpinVerifyPending
                            val hasLock = (prefs.mpinConfigured || prefs.biometricEnabled) && !stored.mpinLockedOut && !verifyPending
                            _state.update {
                                it.copy(
                                    isSessionChecking = false,
                                    isAuthenticated = !hasLock,
                                    hasPersistedUnlockSession = true,
                                    pendingQuickUnlock = hasLock,
                                    pendingMpinVerify = verifyPending,
                                    mpinSetOnServer = prefs.mpinSetOnServer,
                                    memberProfile = profileRes.data,
                                    walletBalance = parseBalanceValue(profileRes.data.referenceBadgeValue) ?: it.walletBalance,
                                    mpinFailedAttempts = stored.mpinFailedAttempts,
                                    mpinLockedOut = stored.mpinLockedOut,
                                    lastSyncedLabel = "Session Restored"
                                )
                            }
                            if (!hasLock && !verifyPending) {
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
        val verifyPending = prefs.mpinVerifyPending
        val hasLock = hasValidSnapshot && (prefs.mpinConfigured || prefs.biometricEnabled) && !stored.mpinLockedOut && !verifyPending
        _state.update {
            it.copy(
                isSessionChecking = false,
                isAuthenticated = hasValidSnapshot && !hasLock,
                hasPersistedUnlockSession = hasValidSnapshot,
                pendingQuickUnlock = hasLock,
                pendingMpinVerify = hasValidSnapshot && verifyPending,
                mpinSetOnServer = prefs.mpinSetOnServer,
                memberProfile = cachedMember,
                mpinFailedAttempts = stored.mpinFailedAttempts,
                mpinLockedOut = stored.mpinLockedOut,
                lastSyncedLabel = if (hasValidSnapshot) "Syncing live session..." else it.lastSyncedLabel
            )
        }
        if (triggerBackgroundRefresh && hasValidSnapshot && !hasLock && !verifyPending) {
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
        if (prefs.marketPushEnabled) add(RoyalClubApiConfig.TOPIC_MARKET_UPDATES)
    }

    /** Registers server notification translations so tr() shows them in the chosen language. */
    private fun registerNotificationTranslations(items: List<NotificationItem>) {
        for (item in items) {
            if (item.title.isNotBlank()) setServerTextTranslations(item.title, item.titleTranslations)
            if (item.description.isNotBlank()) setServerTextTranslations(item.description, item.descriptionTranslations)
        }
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
        pendingRetryAction = null
        // The popup already showed this error, so clear the inline banner state with it
        // instead of leaving a duplicate error card on the screen behind it.
        _state.update { it.copy(systemPopup = null, activeError = null) }
        // An update prompt may have waited behind the popup that just closed.
        val pending = takeUpdatePopup()
        if (pending != null) _state.update { it.copy(systemPopup = pending) }
    }

    /** Builds the App Update prompt once per app run, or null when nothing is pending. */
    private fun takeUpdatePopup(): SystemPopup? {
        if (updatePromptShown) return null
        val info = pendingUpdateInfo ?: return null
        updatePromptShown = true
        pendingUpdateInfo = null
        return SystemPopup.ConfirmAction(
            badge = tr("APP UPDATE"),
            title = tr("Update to v{0}", info.versionName.ifBlank { tr("latest") }),
            message = info.releaseNotes.ifBlank {
                tr("A new version of ROYAL CLUB PRO is ready to install.")
            },
            confirmText = if (info.forceUpdate) "Update now" else "Update",
            cancelText = tr("Later"),
            kind = ConfirmActionKind.OPEN_APP_UPDATE
        )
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
            tr("{0} is closed for today.\nOpen: {1} • Close: {2}", market.marketName, market.openTime, market.closeTime)
        } else {
            tr("{0} is not taking bids right now.\n{1}", market.marketName, tr(status.label))
        }
        _state.update {
            it.copy(
                systemPopup = SystemPopup.MarketClosed(
                    title = tr("Market Closed"),
                    message = message,
                    badge = tr("CLOSED FOR TODAY")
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
        val wantsClose = sessionLabel.uppercase().contains("CLOSE")
        when {
            status.phase == MarketLivePhase.CLOSED -> {
                title = tr("Market Closed")
                message = tr("{0} closed at {1} for today.\nOpens again at {2}.", market.marketName, market.closeTime, market.openTime)
                badge = tr("CLOSED FOR TODAY")
            }

            wantsClose && !market.closeBidsOpen -> {
                title = tr("Close Bid Closed")
                message = tr("Close bids for {0} are closed right now.", market.marketName)
                badge = tr("CLOSE BID CLOSED")
            }

            !wantsClose && !market.openBidsOpen -> {
                title = tr("Open Bid Closed")
                message = tr("Open bids for {0} closed at {1}.\nClose bids run now until {2}.", market.marketName, market.openTime, market.closeTime)
                badge = tr("OPEN BID CLOSED")
            }

            status.session == MarketBidSession.CLOSE -> {
                title = tr("Open Bid Closed")
                message = tr("Open bids for {0} closed at {1}.\nClose bids run now until {2}.", market.marketName, market.openTime, market.closeTime)
                badge = tr("OPEN BID CLOSED")
            }

            else -> {
                title = tr("Close Bid Closed")
                message = tr("Close bids for {0} closed at {1}.\nThe market is closed for today. Opens at {2}.", market.marketName, market.closeTime, market.openTime)
                badge = tr("CLOSE BID CLOSED")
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
                    badge = tr("LOGOUT"),
                    title = tr("Confirm Logout"),
                    message = tr("Are you sure you want to log out of your ROYAL CLUB PRO account?"),
                    confirmText = tr("Logout"),
                    cancelText = tr("Stay Logged In"),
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
        pendingRetryAction = retryAction
        return when (error) {
            is ApiError.NetworkOffline -> SystemPopup.NetworkError(
                badge = tr("OFFLINE"),
                title = titleOverride ?: "No Internet Connection",
                message = tr("You appear to be offline. Check your Wi-Fi or mobile data and try again."),
                canRetry = retryAction != null
            )
            is ApiError.BackendNotConfigured -> SystemPopup.NetworkError(
                badge = tr("SYSTEM NOTICE"),
                title = titleOverride ?: "Service Unavailable",
                message = error.message,
                canRetry = false
            )
            is ApiError.ServerError -> SystemPopup.NetworkError(
                badge = tr("SERVER ERROR"),
                title = titleOverride ?: "Server Error",
                message = error.message,
                canRetry = retryAction != null
            )
            is ApiError.Unauthorized -> SystemPopup.ValidationError(
                title = titleOverride ?: "Authentication Failed",
                message = error.message,
                badge = tr("AUTH ERROR")
            )
            is ApiError.Forbidden -> SystemPopup.ValidationError(
                title = titleOverride ?: "Access Restricted",
                message = error.message,
                badge = tr("RESTRICTED")
            )
            is ApiError.ValidationError -> SystemPopup.ValidationError(
                title = titleOverride ?: "Check Input",
                message = error.message,
                badge = tr("VALIDATION")
            )
        }
    }

    /** 401 on an OTP prompt means a wrong code, not a dead login session. */
    private fun ApiError.asVerificationError(): ApiError =
        if (this is ApiError.Unauthorized) ApiError.ValidationError(message) else this

    /** Saves the signup session after the profile and MPIN steps are complete. */
    private suspend fun persistCompletedSignupSession(userId: String) {
        val member = _state.value.memberProfile ?: return
        val accessToken = NetworkClientFactory.currentAccessToken().orEmpty()
        if (accessToken.isBlank()) return
        sessionVault.saveMemberSession(
            accessToken = accessToken,
            refreshToken = NetworkClientFactory.currentRefreshToken().orEmpty(),
            authProvider = "BACKEND",
            userId = userId,
            member = member
        )
        preferencesStore.updateLastMemberId(userId)
    }

    private fun apiErrorMessage(error: ApiError): String = when (error) {
        is ApiError.Unauthorized -> error.message
        is ApiError.ValidationError -> error.message
        is ApiError.Forbidden -> error.message
        is ApiError.ServerError -> error.message
        is ApiError.BackendNotConfigured -> error.message
        ApiError.NetworkOffline -> ""
    }

    private fun isMpinLockedMessage(message: String): Boolean =
        message.contains("MPIN is locked", ignoreCase = true) ||
            message.contains("MPIN locked", ignoreCase = true)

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
                                    // Money comes from the API wallet only. Firestore is a
                                    // one-way mirror, so its old balance must never win.
                                    current.copy(
                                        memberProfile = profile.copy(
                                            referenceBadgeValue = formatBalanceRaw(current.walletBalance)
                                        ),
                                        // Saved bank / UPI details come from the server. Firestore
                                        // only fills them when nothing is saved on this phone yet.
                                        payoutDetails = current.payoutDetails.takeIf { saved ->
                                            saved.upiIdOrPhone.isNotBlank() ||
                                                saved.accountHolderName.isNotBlank() ||
                                                saved.bankAccountNumber.isNotBlank() ||
                                                saved.ifscCode.isNotBlank() ||
                                                saved.bankName.isNotBlank()
                                        } ?: doc.toPayoutDetails(),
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
                                // The language picked on this phone is the source of truth. Never
                                // let an older server copy switch it back while the app is open.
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
                        registerNotificationTranslations(items)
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
                    val currentPrefs = runCatching { preferencesStore.preferencesFlow.first() }
                        .getOrNull() ?: _state.value.preferences
                    // No MPIN on the server means there is nothing to verify yet.
                    val pendingVerify = !currentPrefs.mpinConfigured && !session.mpinLocked && session.mpinSet
                    // Save the gate on disk before the screen opens, so a kill or
                    // crash cannot bypass MPIN verify and open the dashboard.
                    preferencesStore.setMpinVerifyPending(pendingVerify)
                    preferencesStore.setMpinSetOnServer(session.mpinSet)
                    _state.update {
                        it.copy(
                            isAuthenticated = true,
                            hasPersistedUnlockSession = true,
                            pendingQuickUnlock = false,
                            isLoading = false,
                            memberProfile = session.member,
                            payoutDetails = session.member.payoutDetails ?: it.payoutDetails,
                            walletBalance = session.walletBalance ?: it.walletBalance,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = session.mpinLocked,
                            mpinSetOnServer = session.mpinSet,
                            pendingMpinVerify = pendingVerify,
                            transientMessage = if (session.mpinLocked) {
                                tr("MPIN is locked for a short time. You are signed in with password.")
                            } else {
                                it.transientMessage
                            },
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
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(validationError),
                    systemPopup = SystemPopup.ValidationError("Invalid Admin Login", validationError)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.adminLogin(adminEmail.trim(), password)) {
                is ApiResult.Success -> {
                    val bioReady = isDeviceBiometricReady()
                    if (bioReady) {
                        sessionVault.saveAdminSession(res.data.accessToken, res.data.admin)
                    } else {
                        sessionVault.clearAdminSession()
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isAdminAuthenticated = true,
                            adminProfile = res.data.admin,
                            isAdminBiometricAvailable = bioReady,
                            transientMessage = tr("Admin session authorized.")
                        )
                    }
                    refreshAdminConsoleData()
                    onAuthenticated()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Admin Login Failed") {
                                signInAsAdmin(adminEmail, password, onAuthenticated)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /**
     * Loads the saved admin session only after a fresh biometric prompt.
     * The token is never restored automatically on app start.
     */
    fun unlockAdminWithBiometric(onAuthenticated: () -> Unit) {
        viewModelScope.launch {
            val stored = runCatching { sessionVault.readSession() }.getOrNull()
            val token = stored?.adminToken
            val profile = stored?.adminProfile?.toDomain()
            if (stored == null || token.isNullOrBlank() || profile == null || !isDeviceBiometricReady()) {
                lockAdminSession(clearStoredSession = true)
                _state.update {
                    it.copy(
                        activeError = ApiError.Unauthorized(
                            tr("Admin session expired. Sign in with your admin password.")
                        )
                    )
                }
                return@launch
            }
            NetworkClientFactory.setAdminToken(token)
            _state.update {
                it.copy(
                    isAdminAuthenticated = true,
                    adminProfile = profile,
                    isAdminBiometricAvailable = true,
                    activeError = null
                )
            }
            refreshAdminConsoleData()
            onAuthenticated()
        }
    }

    /** Drops admin access from memory when the admin leaves the panel or the app goes to background. */
    fun lockAdminSession(clearStoredSession: Boolean = false) {
        adminRefreshJob?.cancel()
        adminRefreshJob = null
        NetworkClientFactory.clearAdminToken()
        if (clearStoredSession) {
            viewModelScope.launch(safeCoroutineHandler) {
                runCatching { sessionVault.clearAdminSession() }
            }
        }
        _state.update {
            it.copy(
                isAdminAuthenticated = false,
                adminProfile = null,
                adminUsers = emptyList(),
                adminAuditLogs = emptyList(),
                adminPaymentGateways = emptyList(),
                isAdminBiometricAvailable = if (clearStoredSession) false else it.isAdminBiometricAvailable
            )
        }
    }

    private fun isDeviceBiometricReady(): Boolean {
        return try {
            val manager = BiometricManager.from(getApplication())
            manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Throwable) {
            false
        }
    }

    fun adminSignOut() {
        adminRefreshJob?.cancel()
        adminRefreshJob = null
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
                adminPaymentGateways = emptyList(),
                isAdminBiometricAvailable = false,
                transientMessage = tr("Signed out of Admin Console.")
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

    fun sendSignupEmailOtp(email: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.sendEmailOtp(email.trim())) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            systemPopup = SystemPopup.Success(
                                badge = tr("OTP SENT"),
                                title = tr("Check your email"),
                                message = res.data,
                                detailLines = listOf("OTP valid for" to "10 minutes")
                            )
                        )
                    }
                    onSent()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Email OTP Failed")
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun verifySignupEmailOtp(email: String, otp: String, onVerified: () -> Unit) {
        if (otp.trim().length != 6) {
            _state.update {
                it.copy(activeError = ApiError.ValidationError(tr("Enter the 6-digit verification code.")))
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.verifyEmailOtp(email.trim(), otp.trim())) {
                is ApiResult.Success -> {
                    val profile = res.data
                    _state.update { current ->
                        current.copy(
                            isLoading = false,
                            memberProfile = current.memberProfile?.copy(
                                email = profile.email,
                                isEmailVerified = true
                            ) ?: profile
                        )
                    }
                    onVerified()
                }
                is ApiResult.Error -> {
                    val err = res.error.asVerificationError()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = err,
                            systemPopup = apiErrorToPopup(err, "Email Verification Failed")
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestPhoneOtp(countryCode: String, phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            val msg = tr("Please wait {0}s before requesting another OTP.", _state.value.otpCooldownSeconds)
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

        if (!otpSendInFlight.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestPhoneOtp(countryCode, digits)) {
                is ApiResult.Success -> {
                    startOtpCooldown(fullContact)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            systemPopup = SystemPopup.Success(
                                badge = tr("OTP SENT"),
                                title = tr("OTP Sent"),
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
            } finally {
                otpSendInFlight.set(false)
            }
        }
    }

    /** Fills city and state in signup from the PIN code. Failure stays silent. */
    fun lookupPincode(pincode: String, onFound: (city: String, state: String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.lookupPincode(pincode)) {
                is ApiResult.Success -> onFound(res.data.city, res.data.state)
                is ApiResult.Error -> Unit
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Step 1 of the fast signup flow: send the OTP to a new mobile number. */
    fun requestSignupOtp(phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            val msg = tr("Please wait {0}s before requesting another OTP.", _state.value.otpCooldownSeconds)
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
        val digits = phone.filter(Char::isDigit).takeLast(10)
        val fullContact = "+91$digits"

        if (!otpSendInFlight.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
                when (val res = repository.requestPhoneOtp("+91", digits, "SIGNUP")) {
                    is ApiResult.Success -> {
                        startOtpCooldown(fullContact)
                        _state.update {
                            it.copy(
                                isLoading = false,
                                otpSentContact = fullContact,
                                systemPopup = null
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
                                    requestSignupOtp(phone, onOtpSent)
                                }
                            )
                        }
                    }
                    is ApiResult.Loading -> Unit
                }
            } finally {
                otpSendInFlight.set(false)
            }
        }
    }

    fun requestMemberPhoneVerificationOtp(phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            val msg = tr("Please wait {0}s before requesting another OTP.", _state.value.otpCooldownSeconds)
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
        if (!otpSendInFlight.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestDirectRenflairOtp(cleanContact)) {
                is ApiResult.Success -> {
                    startOtpCooldown(cleanContact)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            systemPopup = SystemPopup.Success(
                                badge = tr("OTP SENT"),
                                title = tr("OTP Sent"),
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
            } finally {
                otpSendInFlight.set(false)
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
                    // Signup is not finished yet. The new session is saved only after
                    // the profile and MPIN are done, so a closed signup never auto-logs in.
                    if (flowType != "SIGNUP") {
                        sessionVault.saveMemberSession(
                            accessToken = resolvedAccessToken,
                            refreshToken = resolvedRefreshToken,
                            authProvider = stored.authProvider ?: "BACKEND_OTP",
                            userId = mergedProfile.memberId,
                            member = mergedProfile
                        )
                        preferencesStore.updateLastMemberId(mergedProfile.memberId)
                    }

                    val isVerifyOnly = flowType == "VERIFY_PHONE" && _state.value.isAuthenticated
                    _state.update {
                        it.copy(
                            isAuthenticated = true,
                            // Signup saves the session only after the MPIN step.
                            hasPersistedUnlockSession = flowType != "SIGNUP",
                            pendingQuickUnlock = false,
                            isLoading = false,
                            memberProfile = mergedProfile,
                            walletBalance = session.walletBalance ?: it.walletBalance,
                            otpCooldownSeconds = 0,
                            otpSentContact = null,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            // Signup continues to the profile step, so no popup now.
                            systemPopup = if (flowType == "SIGNUP") null else SystemPopup.Success(
                                badge = tr("VERIFIED"),
                                title = tr("Phone Verified"),
                                message = if (isVerifyOnly) {
                                    tr("Your mobile number ({0}) has been verified.", contact.trim())
                                } else {
                                    tr("OTP verified for {0}. Welcome to ROYAL CLUB PRO!", contact.trim())
                                }
                            )
                        )
                    }
                    if (!isVerifyOnly && flowType != "SIGNUP") {
                        refreshDashboardData()
                        startDashboardAutoRefresh()
                    }
                    onVerified()
                }
                is ApiResult.Error -> {
                    val err = res.error.asVerificationError()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = err,
                            systemPopup = apiErrorToPopup(err, "OTP Verification Failed") {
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
            val msg = tr("Wait {0}s before requesting another reset code.", _state.value.resetOtpCooldownSeconds)
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("OTP Cooldown", msg)
                )
            }
            return
        }
        val clean = AuthInputValidator.normalizeMobile(contact)
        if (AuthInputValidator.validateMobile(clean) != null) {
            val msg = tr("Enter a valid registered mobile number.")
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Invalid Mobile", msg)
                )
            }
            return
        }

        if (!otpSendInFlight.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.requestPasswordReset(clean)) {
                is ApiResult.Success -> {
                    startResetOtpCooldown(clean)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpSentContact = clean,
                            systemPopup = SystemPopup.Success(
                                badge = tr("OTP SENT"),
                                title = tr("Reset Code Sent"),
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
            } finally {
                otpSendInFlight.set(false)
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
            when (val res = repository.resetPassword(AuthInputValidator.normalizeMobile(phoneOrEmail), otp.trim(), newPassword)) {
                is ApiResult.Success -> {
                    resetOtpCooldownJob?.cancel()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpCooldownSeconds = 0,
                            resetOtpSentContact = null,
                            systemPopup = SystemPopup.Success(
                                badge = tr("PASSWORD CHANGED"),
                                title = tr("Password Changed"),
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

    fun clearMpinResetOtpState() {
        mpinResetOtpCooldownJob?.cancel()
        _state.update { it.copy(mpinResetOtpCooldownSeconds = 0, mpinResetOtpSentContact = null) }
    }

    /** Sends an OTP to the registered mobile so the member can set a new MPIN. */
    fun requestMpinResetOtp(contact: String) {
        if (_state.value.mpinResetOtpCooldownSeconds > 0) {
            val msg = tr("Wait {0}s before requesting another reset code.", _state.value.mpinResetOtpCooldownSeconds)
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("OTP Cooldown", msg)
                )
            }
            return
        }
        val clean = AuthInputValidator.normalizeMobile(contact)
        if (AuthInputValidator.validateMobile(clean) != null) {
            val msg = tr("Enter a valid registered mobile number.")
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Invalid Mobile", msg)
                )
            }
            return
        }
        if (!otpSendInFlight.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
                when (val res = repository.requestMpinReset(clean)) {
                    is ApiResult.Success -> {
                        startMpinResetOtpCooldown(clean)
                        _state.update {
                            it.copy(
                                isLoading = false,
                                mpinResetOtpSentContact = clean,
                                systemPopup = SystemPopup.Success(
                                    badge = tr("OTP SENT"),
                                    title = tr("MPIN Reset Code Sent"),
                                    message = res.data
                                )
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                activeError = res.error,
                                systemPopup = apiErrorToPopup(res.error, "Reset Request Failed") {
                                    requestMpinResetOtp(contact)
                                }
                            )
                        }
                    }
                    is ApiResult.Loading -> Unit
                }
            } finally {
                otpSendInFlight.set(false)
            }
        }
    }

    /** Verifies the OTP on the server, saves the new MPIN there, and updates this phone. */
    fun resetMpinWithOtp(
        phone: String,
        otp: String,
        newMpin: String,
        confirmMpin: String,
        onResetSuccess: () -> Unit
    ) {
        val cleanPhone = AuthInputValidator.normalizeMobile(phone)
        val errorMsg = when {
            AuthInputValidator.validateMobile(cleanPhone) != null ->
                tr("Enter a valid registered mobile number.")
            otp.trim().length != 6 || otp.trim().any { !it.isDigit() } ->
                tr("Enter the 6-digit verification code.")
            AuthInputValidator.validateMpin(newMpin) != null ->
                tr("Enter a 4-digit numeric MPIN.")
            isEasyMpinForReset(newMpin) ->
                tr("This MPIN is too easy to guess. Avoid 1234, 1111 and similar.")
            newMpin != confirmMpin ->
                tr("New MPIN and confirmation do not match.")
            else -> null
        }
        if (errorMsg != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(errorMsg),
                    systemPopup = SystemPopup.ValidationError("Invalid MPIN Reset", errorMsg)
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (val res = repository.resetMpin(cleanPhone, otp.trim(), newMpin)) {
                is ApiResult.Success -> {
                    mpinResetOtpCooldownJob?.cancel()
                    val stored = sessionVault.readSession()
                    val uid = stored.sessionUserId
                        ?: _state.value.memberProfile?.memberId
                        ?: safeFirebaseUser(getApplication())?.uid
                    if (!uid.isNullOrBlank()) {
                        sessionVault.saveMpinForUser(uid, newMpin)
                        preferencesStore.setMpinConfigured(true)
                        preferencesStore.setMpinSetOnServer(true)
                        sessionVault.resetMpinFailures()
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            mpinResetOtpCooldownSeconds = 0,
                            mpinResetOtpSentContact = null,
                            activeError = null,
                            systemPopup = SystemPopup.Success(
                                badge = tr("MPIN CHANGED"),
                                title = tr("MPIN Changed"),
                                message = res.data
                            )
                        )
                    }
                    onResetSuccess()
                }
                is ApiResult.Error -> {
                    val err = res.error.asVerificationError()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = err,
                            systemPopup = apiErrorToPopup(err, "MPIN Reset Failed") {
                                resetMpinWithOtp(phone, otp, newMpin, confirmMpin, onResetSuccess)
                            }
                        )
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    private fun isEasyMpinForReset(mpin: String): Boolean {
        if (!Regex("^\\d{4}$").matches(mpin)) return false
        if (mpin.toSet().size == 1) return true
        val digits = mpin.map { it.digitToInt() }
        val ascending = digits.withIndex().all { (i, d) -> i == 0 || d == digits[i - 1] + 1 }
        val descending = digits.withIndex().all { (i, d) -> i == 0 || d == digits[i - 1] - 1 }
        return ascending || descending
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
                            preferencesStore.setMpinVerifyPending(false)
                            preferencesStore.setMpinSetOnServer(true)
                            persistCompletedSignupSession(resolvedUserId)
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    mpinFailedAttempts = 0,
                                    mpinLockedOut = false,
                                    pendingMpinVerify = false,
                                    systemPopup = SystemPopup.Success(
                                        badge = tr("PASSWORD / PIN UPDATED"),
                                        title = tr("Security PIN Updated"),
                                        message = res.data
                                    )
                                )
                            }
                            refreshDashboardData()
                            startDashboardAutoRefresh()
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            val serverMsg = when (val err = res.error) {
                                is ApiError.Unauthorized -> err.message
                                is ApiError.ValidationError -> err.message
                                is ApiError.Forbidden -> err.message
                                is ApiError.ServerError -> err.message
                                is ApiError.BackendNotConfigured -> err.message
                                ApiError.NetworkOffline -> ""
                            }
                            if (serverMsg.contains("MPIN is locked", ignoreCase = true) ||
                                serverMsg.contains("MPIN locked", ignoreCase = true)
                            ) {
                                // The server lock cannot be replaced by setting a new MPIN.
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        mpinLockedOut = true,
                                        activeError = res.error,
                                        systemPopup = apiErrorToPopup(res.error, "MPIN Locked")
                                    )
                                }
                            } else if (res.error is ApiError.NetworkOffline) {
                                // Offline: keep the PIN on this phone and sync it on the next login.
                                sessionVault.saveMpinForUser(resolvedUserId, mpin)
                                preferencesStore.setMpinConfigured(true)
                                preferencesStore.setMpinVerifyPending(false)
                                persistCompletedSignupSession(resolvedUserId)
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        mpinFailedAttempts = 0,
                                        mpinLockedOut = false,
                                        pendingMpinVerify = false,
                                        systemPopup = SystemPopup.Success(
                                            badge = tr("PASSWORD / PIN UPDATED"),
                                            title = tr("Security PIN Updated"),
                                            message = tr("4-digit MPIN saved on this phone.")
                                        )
                                    )
                                }
                                onSuccess()
                            } else {
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        activeError = res.error,
                                        systemPopup = apiErrorToPopup(res.error, "MPIN Setup Failed")
                                    )
                                }
                            }
                        }
                        is ApiResult.Loading -> Unit
                    }
                } else if (firebaseUser != null) {
                    sessionVault.saveMpinForUser(firebaseUser.uid, mpin)
                    preferencesStore.setMpinConfigured(true)
                    preferencesStore.setMpinVerifyPending(false)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false,
                            pendingMpinVerify = false,
                            systemPopup = SystemPopup.Success(
                                badge = tr("PASSWORD / PIN UPDATED"),
                                title = tr("Security PIN Updated"),
                                message = tr("4-digit MPIN encrypted & bound to your account.")
                            )
                        )
                    }
                    onSuccess()
                } else {
                    val err = ApiError.BackendNotConfigured(
                        tr("Live backend URL is required to update MPIN for backend accounts.")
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
                                tr("MPIN is locked after {0} failed attempts. Sign in with Password or Phone OTP.", MpinSecurityHasher.MAX_FAILED_ATTEMPTS)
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
                                tr("No active session is linked on this device. Please sign in first.")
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
                            // Save the verified MPIN on this phone so the next app
                            // open can quick-unlock with MPIN or fingerprint.
                            val localUser = resolvedUserId ?: session.member.memberId
                            sessionVault.saveMpinForUser(localUser, mpin)
                            preferencesStore.setMpinConfigured(true)
                            preferencesStore.setMpinVerifyPending(false)
                            preferencesStore.setMpinSetOnServer(true)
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
                                    mpinLockedOut = false,
                                    mpinSetOnServer = true,
                                    pendingMpinVerify = false
                                )
                            }
                            refreshDashboardData()
                            startDashboardAutoRefresh()
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            val serverMsg = when (val err = res.error) {
                                is ApiError.Unauthorized -> err.message
                                is ApiError.ValidationError -> err.message
                                is ApiError.Forbidden -> err.message
                                is ApiError.ServerError -> err.message
                                is ApiError.BackendNotConfigured -> err.message
                                ApiError.NetworkOffline -> ""
                            }
                            // The server saves the MPIN lock too. Follow its lock at once.
                            if (serverMsg.contains("MPIN is locked", ignoreCase = true) ||
                                serverMsg.contains("MPIN locked", ignoreCase = true)
                            ) {
                                forceLockoutOnMpinExhaustion()
                                return@launch
                            }
                            if (serverMsg.contains("Incorrect MPIN", ignoreCase = true)) {
                                handleMpinVerificationFailure(res.error)
                                return@launch
                            }
                            // Offline or an account without a server MPIN yet:
                            // check the PIN saved on this phone.
                            val localUser = resolvedUserId ?: stored.sessionUserId.orEmpty()
                            when (val local = sessionVault.verifyStoredMpin(localUser, mpin)) {
                                MpinVerifyOutcome.Verified -> {
                                    val member = stored.member?.toDomain()
                                    if (member != null) {
                                        // First login after this update: copy the phone MPIN to the server.
                                        if (serverMsg.contains("MPIN is not set", ignoreCase = true)) {
                                            repository.updateMpin(mpin)
                                        }
                                        sessionVault.resetMpinFailures()
                                        preferencesStore.setMpinVerifyPending(false)
                                        preferencesStore.setMpinSetOnServer(true)
                                        _state.update {
                                            it.copy(
                                                isAuthenticated = true,
                                                hasPersistedUnlockSession = true,
                                                pendingQuickUnlock = false,
                                                isLoading = false,
                                                memberProfile = member,
                                                mpinFailedAttempts = 0,
                                                mpinLockedOut = false,
                                                pendingMpinVerify = false
                                            )
                                        }
                                        refreshDashboardData()
                                        startDashboardAutoRefresh()
                                        onSuccess()
                                    } else {
                                        handleMpinVerificationFailure(res.error)
                                    }
                                }
                                is MpinVerifyOutcome.Invalid -> handleMpinVerificationFailure(res.error)
                                MpinVerifyOutcome.LockedOut -> handleMpinVerificationFailure(res.error)
                                MpinVerifyOutcome.NotConfigured -> {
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
                        }
                        is ApiResult.Loading -> Unit
                    }
                } else if (firebaseUser != null) {
                    when (val outcome = sessionVault.verifyStoredMpin(firebaseUser.uid, mpin)) {
                        MpinVerifyOutcome.Verified -> {
                            preferencesStore.setMpinVerifyPending(false)
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    pendingQuickUnlock = false,
                                    mpinFailedAttempts = 0,
                                    mpinLockedOut = false,
                                    pendingMpinVerify = false
                                )
                            }
                            onGoogleFirebaseAuthenticated(firebaseUser, forceUnlock = true)
                            onSuccess()
                        }
                        MpinVerifyOutcome.NotConfigured -> {
                            val msg = tr("MPIN is not set for this account yet. Sign in and configure MPIN in Settings.")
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
                            val msg = tr("Incorrect MPIN. {0} attempt(s) remaining before lock.", outcome.remainingAttempts)
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    mpinFailedAttempts = used,
                                    activeError = ApiError.Unauthorized(msg),
                                    systemPopup = SystemPopup.ValidationError("Incorrect MPIN", msg, badge = tr("AUTH ERROR"))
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
                // The server message already carries the remaining count.
                val hasCount = baseMsg.contains("attempt", ignoreCase = true) &&
                    baseMsg.contains("remaining", ignoreCase = true)
                val fullMsg = if (hasCount) {
                    tr(baseMsg)
                } else {
                    tr("{0} ({1} attempt(s) remaining)", tr(baseMsg), outcome.remainingAttempts)
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        mpinFailedAttempts = used,
                        activeError = ApiError.ValidationError(fullMsg),
                        systemPopup = SystemPopup.ValidationError("Incorrect MPIN", fullMsg, badge = tr("SECURITY PIN"))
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
        val msg = tr("MPIN locked after {0} failed attempts. Please sign in with Password or Phone OTP.", MpinSecurityHasher.MAX_FAILED_ATTEMPTS)
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured,
                mpinFailedAttempts = MpinSecurityHasher.MAX_FAILED_ATTEMPTS,
                mpinLockedOut = true,
                activeError = ApiError.Unauthorized(msg),
                systemPopup = SystemPopup.ValidationError("MPIN Locked", msg, badge = tr("SECURITY LOCK"))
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
                        systemPopup = SystemPopup.ValidationError("Quick Unlock Locked", msg, badge = tr("SECURITY LOCK"))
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
                                transientMessage = tr("Biometric identity verified.")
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
                        systemPopup = SystemPopup.ValidationError("No Active Session", msg, badge = tr("AUTH ERROR"))
                    )
                }
            }
        }
    }

    /** Loads the passbook again while the Passbook screen is open. Fails soft, with no popup. */
    fun refreshPassbook() {
        if (passbookRefreshJob?.isActive == true) return
        passbookRefreshJob = viewModelScope.launch(safeCoroutineHandler) {
            try {
                val current = _state.value
                if (!current.isAuthenticated || !RoyalClubApiConfig.isConfigured) return@launch
                if (!NetworkClientFactory.hasActiveToken()) return@launch
                _state.update { it.copy(isPassbookRefreshing = true) }
                when (val res = repository.fetchUserPassbook()) {
                    is ApiResult.Success -> {
                        backendFinanceLoaded = true
                        _state.update { state ->
                            state.copy(
                                passbookReference = mergeHistory(res.data, state.passbookReference) { row -> row.id },
                                isPassbookRefreshing = false
                            )
                        }
                    }
                    is ApiResult.Error -> _state.update { it.copy(isPassbookRefreshing = false) }
                    ApiResult.Loading -> _state.update { it.copy(isPassbookRefreshing = false) }
                }
            } catch (ce: CancellationException) {
                _state.update { it.copy(isPassbookRefreshing = false) }
                throw ce
            } catch (_: Throwable) {
                _state.update { it.copy(isPassbookRefreshing = false) }
            }
        }
    }

    private fun deviceOffsetMinutes(): Int =
        java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60000

    /** Loads every bid of one selected date, so older history also shows up. Fails soft. */
    fun loadBidHistoryForDate(date: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            try {
                val current = _state.value
                if (!current.isAuthenticated || !RoyalClubApiConfig.isConfigured) return@launch
                if (!NetworkClientFactory.hasActiveToken()) return@launch
                val res = repository.fetchUserBids(date, deviceOffsetMinutes())
                if (res is ApiResult.Success) {
                    _state.update { state ->
                        state.copy(
                            bidsReference = mergeHistory(res.data, state.bidsReference) { bid -> bid.id }
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    /** Loads every passbook entry of one selected date. Fails soft. */
    fun loadPassbookHistoryForDate(date: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            try {
                val current = _state.value
                if (!current.isAuthenticated || !RoyalClubApiConfig.isConfigured) return@launch
                if (!NetworkClientFactory.hasActiveToken()) return@launch
                val res = repository.fetchUserPassbook(date, deviceOffsetMinutes())
                if (res is ApiResult.Success) {
                    _state.update { state ->
                        state.copy(
                            passbookReference = mergeHistory(res.data, state.passbookReference) { row -> row.id }
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Loads the complete bid list for a PDF: all history when date is null, else that whole date.
     * Returns null rows with a clear message when the full list cannot be loaded, so the screen
     * never falls back to the short local list without telling the user.
     */
    fun fetchBidsForHistoryPdf(date: String?, onDone: (List<BidReferenceItem>?, String?) -> Unit) {
        viewModelScope.launch(safeCoroutineHandler) {
            val current = _state.value
            var rows: List<BidReferenceItem>? = null
            var error: String? = null
            try {
                if (!current.isAuthenticated || !RoyalClubApiConfig.isConfigured ||
                    !NetworkClientFactory.hasActiveToken()
                ) {
                    error = "Please sign in again, then download the PDF."
                } else {
                    when (val res = repository.fetchUserBids(date, deviceOffsetMinutes(), all = date == null)) {
                        is ApiResult.Success -> rows = res.data
                        else -> error = "Could not load the full history from the server. Check your internet and try again."
                    }
                }
            } catch (_: Throwable) {
                error = "Could not load the full history from the server. Check your internet and try again."
            }
            withContext(Dispatchers.Main.immediate) { onDone(rows, error) }
        }
    }

    /**
     * Loads the complete passbook for a PDF: all history when date is null, else that whole date.
     * Returns null rows with a clear message when the full list cannot be loaded.
     */
    fun fetchPassbookForHistoryPdf(date: String?, onDone: (List<PassbookReferenceItem>?, String?) -> Unit) {
        viewModelScope.launch(safeCoroutineHandler) {
            val current = _state.value
            var rows: List<PassbookReferenceItem>? = null
            var error: String? = null
            try {
                if (!current.isAuthenticated || !RoyalClubApiConfig.isConfigured ||
                    !NetworkClientFactory.hasActiveToken()
                ) {
                    error = "Please sign in again, then download the PDF."
                } else {
                    when (val res = repository.fetchUserPassbook(date, deviceOffsetMinutes(), all = date == null)) {
                        is ApiResult.Success -> rows = res.data
                        else -> error = "Could not load the full history from the server. Check your internet and try again."
                    }
                }
            } catch (_: Throwable) {
                error = "Could not load the full history from the server. Check your internet and try again."
            }
            withContext(Dispatchers.Main.immediate) { onDone(rows, error) }
        }
    }

    fun refreshDashboardData(automatic: Boolean = false) {
        if (dashboardRefreshJob?.isActive == true) return
        dashboardRefreshJob = viewModelScope.launch(safeCoroutineHandler) {
            try {
                // Quiet auto refresh: the ring shows only on the first auto load
                // after sign in. Manual refresh and other actions never show it.
                val showRingNow = automatic && !autoSyncDoneOnce
                _state.update {
                    // Quiet 15 second polls must not flip the global refreshing flag,
                    // or every screen with a loading state redraws on each poll.
                    it.copy(
                        isRefreshing = !automatic || showRingNow,
                        isAutoSyncing = showRingNow,
                        activeError = null
                    )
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
                                tr("Firestore Synced • {0}", nowTime)
                            } else {
                                tr("Market Schedule • {0}", nowTime)
                            },
                            transientMessage = tr("Latest market schedule synced.")
                        )
                    }
                    return@launch
                }

                val hasToken = NetworkClientFactory.hasActiveToken()
                // Static content (announcements, FAQs, app config, update check) is
                // fetched at most once a minute during the quiet auto sync. A manual
                // refresh always fetches everything. This cuts the poll traffic.
                val nowMs = System.currentTimeMillis()
                val fetchStatic = !automatic || nowMs - lastStaticSyncAt >= STATIC_SYNC_INTERVAL_MS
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
                    val annDeferred = if (fetchStatic) async { repository.fetchAnnouncements() } else null
                    val notifDeferred = if (hasToken) async { repository.fetchNotifications() } else null
                    val marketsDeferred = async { repository.fetchMarkets() }
                    DashboardFetchBundle(
                        profile = profileDeferred?.await(),
                        announcements = annDeferred?.await() ?: ApiResult.Loading,
                        notifications = notifDeferred?.await(),
                        markets = marketsDeferred.await()
                    )
                }

                val (faqRes, configRes, updateRes) = if (fetchStatic) {
                    coroutineScope {
                        val faqDeferred = async { repository.fetchFaqs() }
                        val configDeferred = async { repository.fetchAppConfig() }
                        val updateDeferred = async { repository.fetchAppUpdate() }
                        Triple(faqDeferred.await(), configDeferred.await(), updateDeferred.await())
                    }
                } else {
                    Triple(null, null, null)
                }
                if (fetchStatic) lastStaticSyncAt = nowMs

                var updatedMarketsForCache: List<MarketScheduleItem> = emptyList()
                var updatedAnnouncementsForCache: List<AnnouncementItem> = emptyList()
                var updatedNotificationsForCache: List<NotificationItem> = emptyList()
                var updatedBalanceForCache: Double? = null
                var updatedUserIdForCache: String? = null
                var autoDataChanged = false
                var autoSyncOk = false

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
                    // The server wallet is the only truth, even when it reads zero.
                    val nextWalletBalance = (profileRes as? ApiResult.Success)
                        ?.data?.referenceBadgeValue
                        ?.let { parseBalanceValue(it) }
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
                        is ApiResult.Success -> notifRes.data.also { registerNotificationTranslations(it) }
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
                    // Admin panel Landing FAQs replace the built-in help list.
                    val nextFaqs = (faqRes as? ApiResult.Success)?.data
                        ?.takeIf { it.isNotEmpty() }
                        ?: current.faqs
                    setServerFaqTranslations(nextFaqs)
                    for (ann in nextAnns) {
                        setServerTextTranslations(ann.title, ann.translations)
                    }
                    val remoteConfig = (configRes as? ApiResult.Success)?.data
                    val nextNotice = remoteConfig
                        ?.takeIf { it.marqueeActive && it.marqueeText.isNotBlank() }
                        ?.marqueeText
                        ?: current.noticeText
                    if (remoteConfig != null && remoteConfig.marqueeActive && remoteConfig.marqueeText.isNotBlank()) {
                        setServerTextTranslations(remoteConfig.marqueeText, remoteConfig.noticeTickerTranslations)
                    }
                    // Admin panel App Update page feeds the update prompt.
                    val whatsappDigits = remoteConfig?.supportWhatsapp
                        ?.filter { it.isDigit() }
                        ?.takeIf { it.length >= 10 }
                    val nextWhatsappUrl = if (whatsappDigits != null) {
                        "https://wa.me/$whatsappDigits?text=Hello%20Royal%20Club%20Pro"
                    } else {
                        current.supportWhatsappUrl
                    }
                    val nextTelegramUrl = remoteConfig?.supportTelegram
                        ?.takeIf { it.isNotBlank() }
                        ?: current.supportTelegramUrl
                    val nextMinDeposit = remoteConfig?.minDepositPaise
                        ?.takeIf { it > 0L }?.let { it / 100.0 } ?: current.minDepositAmount
                    val nextMinWithdrawal = remoteConfig?.minWithdrawalPaise
                        ?.takeIf { it > 0L }?.let { it / 100.0 } ?: current.minWithdrawalAmount
                    val nextMaxWithdrawal = remoteConfig?.maxWithdrawalPaise
                        ?.takeIf { it > 0L }?.let { it / 100.0 } ?: current.maxWithdrawalAmount
                    val nextWithdrawalStart = remoteConfig?.withdrawalStart
                        ?.takeIf { it.isNotBlank() } ?: current.withdrawalStart
                    val nextWithdrawalEnd = remoteConfig?.withdrawalEnd
                        ?.takeIf { it.isNotBlank() } ?: current.withdrawalEnd
                    val updateInfo = (updateRes as? ApiResult.Success)?.data
                    val newerBuild = updateInfo != null &&
                        updateInfo.versionCode > BuildConfig.VERSION_CODE &&
                        !updatePromptShown
                    // Hold the prompt until no other popup is open. A welcome
                    // or error popup must not swallow it.
                    if (newerBuild) pendingUpdateInfo = updateInfo
                    // A failed background sync stays silent: the ring loader handles
                    // loading, and the next sync retries by itself. No popup.
                    if (error is ApiError.Unauthorized) markSessionExpired()
                    val openPopup = current.systemPopup
                    val updatePopup = if (openPopup == null) takeUpdatePopup() else null

                    // Server history wins, and records only held on the phone are
                    // kept. A failed call never empties a list.
                    val serverBids = (financeBundle?.bids as? ApiResult.Success)?.data
                    val nextBids = serverBids
                        ?.let { mergeHistory(it, current.bidsReference) { bid -> bid.id } }
                        ?: current.bidsReference
                    val serverPassbook = (financeBundle?.passbook as? ApiResult.Success)?.data
                    val nextPassbook = serverPassbook
                        ?.let { mergeHistory(it, current.passbookReference) { row -> row.id } }
                        ?: current.passbookReference
                    val serverDeposits = (financeBundle?.deposits as? ApiResult.Success)?.data
                    val nextDeposits = serverDeposits
                        ?.let { mergeHistory(it, current.deposits) { row -> row.id } }
                        ?: current.deposits
                    val serverWithdrawals = (financeBundle?.withdrawals as? ApiResult.Success)?.data
                    val nextWithdrawals = serverWithdrawals
                        ?.let { mergeHistory(it, current.withdrawals) { row -> row.id } }
                        ?: current.withdrawals

                    updatedMarketsForCache = nextMarkets
                    updatedAnnouncementsForCache = nextAnns
                    updatedNotificationsForCache = nextNotifs
                    updatedBalanceForCache = nextWalletBalance
                    updatedUserIdForCache = nextProfile?.memberId ?: current.firebaseUserId

                    // Did an admin change reach the server since the last sync?
                    autoDataChanged = nextMarkets != current.markets ||
                        nextAnns != current.announcements ||
                        nextNotifs != current.notifications ||
                        nextProfile != current.memberProfile ||
                        nextWalletBalance != current.walletBalance ||
                        nextBids != current.bidsReference ||
                        nextPassbook != current.passbookReference ||
                        nextDeposits != current.deposits ||
                        nextWithdrawals != current.withdrawals ||
                        nextFaqs != current.faqs ||
                        nextNotice != current.noticeText ||
                        nextWhatsappUrl != current.supportWhatsappUrl ||
                        nextTelegramUrl != current.supportTelegramUrl ||
                        (remoteConfig?.maintenanceMode != null && remoteConfig.maintenanceMode != current.maintenanceMode) ||
                        (remoteConfig?.noticeBoardHtml != null && remoteConfig.noticeBoardHtml != current.noticeBoardHtml) ||
                        (remoteConfig?.withdrawTerms != null && remoteConfig.withdrawTerms != current.withdrawTerms) ||
                        (updateInfo?.downloadUrl != null && updateInfo.downloadUrl != current.updateDownloadUrl) ||
                        (updateInfo?.sha256 != null && updateInfo.sha256 != current.updateSha256)
                    autoSyncOk = error == null

                    current.copy(
                        isRefreshing = false,
                        isAutoSyncing = false,
                        memberProfile = nextProfile,
                        payoutDetails = nextProfile?.payoutDetails ?: current.payoutDetails,
                        walletBalance = nextWalletBalance,
                        announcements = nextAnns,
                        notifications = nextNotifs,
                        markets = nextMarkets,
                        bidsReference = nextBids,
                        passbookReference = nextPassbook,
                        deposits = nextDeposits,
                        withdrawals = nextWithdrawals,
                        faqs = nextFaqs,
                        noticeText = nextNotice,
                        minDepositAmount = nextMinDeposit,
                        minWithdrawalAmount = nextMinWithdrawal,
                        maxWithdrawalAmount = nextMaxWithdrawal,
                        withdrawalStart = nextWithdrawalStart,
                        withdrawalEnd = nextWithdrawalEnd,
                        firstDepositBonusPercent = remoteConfig?.firstDepositBonusPercent ?: current.firstDepositBonusPercent,
                        withdrawTerms = remoteConfig?.withdrawTerms ?: current.withdrawTerms,
                        noticeBoardHtml = remoteConfig?.noticeBoardHtml ?: current.noticeBoardHtml,
                        withdrawEnabled = remoteConfig?.withdrawEnabled ?: current.withdrawEnabled,
                        upiWithdrawEnabled = remoteConfig?.upiWithdrawEnabled ?: current.upiWithdrawEnabled,
                        whatsappEnabled = remoteConfig?.whatsappEnabled ?: current.whatsappEnabled,
                        telegramEnabled = remoteConfig?.telegramEnabled ?: current.telegramEnabled,
                        maintenanceMode = remoteConfig?.maintenanceMode ?: current.maintenanceMode,
                        maintenanceMessage = remoteConfig?.maintenanceMessage ?: current.maintenanceMessage,
                        updateDownloadUrl = updateInfo?.downloadUrl ?: current.updateDownloadUrl,
                        updateSha256 = updateInfo?.sha256 ?: current.updateSha256,
                        supportWhatsappUrl = nextWhatsappUrl,
                        supportTelegramUrl = nextTelegramUrl,
                        activeError = error,
                        systemPopup = openPopup ?: updatePopup,
                        lastSyncedLabel = if (error == null) "Live Synced" else current.lastSyncedLabel
                    )
                }

                if (automatic && autoSyncOk) {
                    if (autoSyncDoneOnce && autoDataChanged) {
                        // The admin changed something on the server. Show the ring
                        // for a moment so the member sees fresh data is coming.
                        autoSyncRingJob?.cancel()
                        _state.update { it.copy(isRefreshing = true, isAutoSyncing = true) }
                        autoSyncRingJob = viewModelScope.launch(safeCoroutineHandler) {
                            delay(1200)
                            _state.update { it.copy(isRefreshing = false, isAutoSyncing = false) }
                        }
                    }
                    autoSyncDoneOnce = true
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

    /** The signed-in member that owns the win popups. */
    private fun winUserId(): String? =
        _state.value.firebaseUserId?.takeIf { it.isNotBlank() }
            ?: _state.value.memberProfile?.memberId?.takeIf { it.isNotBlank() }

    /** Shows the first win that is still waiting for the member to see it. */
    private fun showPendingWinCelebrations() {
        val userId = winUserId() ?: return
        val pending = WinCelebrationStore.pending(getApplication(), userId)
        if (pending.isEmpty()) return
        _state.update { current ->
            if (current.winCelebration != null) current
            else current.copy(winCelebration = pending.first())
        }
    }

    /** Called by the congratulations popup when the member closes it. */
    fun dismissWinCelebration() {
        val currentId = _state.value.winCelebration?.id
        if (currentId != null) {
            WinCelebrationStore.dismiss(getApplication(), currentId, userId = winUserId())
        }
        _state.update { current -> current.copy(winCelebration = null) }
        showPendingWinCelebrations()
    }

    /**
     * A bid that turns WON in the member's own history raises one
     * congratulations popup for that win. The win waits in the store until the
     * member closes the popup, so a win that came while the app was closed still
     * shows on the next open. Wins already closed stay quiet.
     */
    private fun detectWinCelebrations(bids: List<BidReferenceItem>) {
        val won = bids.filter {
            it.statusLabel.contains("WON", ignoreCase = true) ||
                it.statusLabel.contains("WIN", ignoreCase = true)
        }
        val userId = winUserId() ?: return
        val seen = WinCelebrationStore.seenBidIds(getApplication(), userId)
        if (seen == null) {
            // First run for this member: old history wins stay quiet.
            WinCelebrationStore.initSeenBidIds(getApplication(), won.map { it.id }, userId)
            return
        }
        val fresh = won
            .filterNot { it.id in seen }
            .sortedBy { it.createdAt.ifBlank { it.dateLabel } }
        if (fresh.isEmpty()) return
        WinCelebrationStore.addSeenBidIds(getApplication(), fresh.map { it.id }, userId)
        if (!_state.value.isAuthenticated) return
        fresh.forEach { bid ->
            WinCelebrationStore.enqueue(getApplication(), celebrationForBid(bid), userId)
        }
        showPendingWinCelebrations()
    }

    /** One win: market, session, game type, number and the amount paid. */
    private fun celebrationForBid(bid: BidReferenceItem): WinCelebration {
        val payout = if (bid.payoutAmount > 0.0) {
            bid.payoutAmount
        } else {
            bid.amount * bid.multiplier / 10.0
        }
        val session = bid.sessionLabel.trim().uppercase()
        val typeLabel = when (bid.gameType.trim().lowercase().replace(" ", "").replace("_", "")) {
            "single", "singleank", "ank" -> "SINGLE"
            "jodi" -> "JODI"
            "sp", "singlepanna" -> "SINGLE PANNA"
            "dp", "doublepanna" -> "DOUBLE PANNA"
            "tp", "triplepanna" -> "TRIPLE PANNA"
            "halfsangam" -> "HALF SANGAM"
            "fullsangam" -> "FULL SANGAM"
            else -> bid.gameType.trim().uppercase()
        }
        val chips = listOf(session, typeLabel).filter { it.isNotBlank() }.joinToString(" • ")
        return WinCelebration(
            id = "bid-${bid.id}",
            marketName = bid.marketName,
            numbers = bid.numberValue,
            winAmount = payout,
            winCount = 1,
            gameType = chips
        )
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
        // Support tab badge: poll chat threads every few seconds so a new admin
        // reply raises the counter right away, even when the chat is not open.
        supportUnreadPollJob?.cancel()
        supportUnreadPollJob = viewModelScope.launch(safeCoroutineHandler) {
            while (true) {
                if (_state.value.isAuthenticated && RoyalClubApiConfig.isConfigured &&
                    NetworkClientFactory.hasActiveToken()
                ) {
                    refreshSupportUnread()
                }
                delay(5_000)
            }
        }
    }

    /** Silent refresh of chat threads; updates the Support badge and thread previews. */
    private suspend fun refreshSupportUnread() {
        when (val res = repository.fetchSupportChatThreads()) {
            is ApiResult.Success -> _state.update { current ->
                val activeId = current.activeSupportChat?.id
                current.copy(
                    supportChatThreads = res.data.map { t ->
                        if (activeId != null && t.id == activeId) t.copy(unread = 0) else t
                    }
                )
            }
            is ApiResult.Error, is ApiResult.Loading -> Unit
        }
    }

    private fun stopDashboardAutoRefresh() {
        dashboardAutoRefreshJob?.cancel()
        dashboardAutoRefreshJob = null
        supportUnreadPollJob?.cancel()
        supportUnreadPollJob = null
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
                        badge = tr("PROFILE SAVED"),
                        title = tr("Profile Updated"),
                        message = tr("Your personal profile details have been updated.")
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
                                badge = tr("PROFILE SAVED"),
                                title = tr("Profile Updated"),
                                message = tr("Your personal profile details have been saved.")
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

    /** Step 3 of the fast signup flow: save the full profile on the verified account. */
    fun saveSignupProfile(
        fullName: String,
        email: String,
        phone: String,
        address: String,
        pincode: String,
        city: String,
        state: String,
        inviteCode: String,
        password: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null, systemPopup = null) }
            when (
                val res = repository.updateProfile(
                    fullName = fullName.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    pincode = pincode.trim(),
                    city = city.trim(),
                    state = state.trim(),
                    pan = "",
                    password = password,
                    referralCode = inviteCode.trim().uppercase()
                )
            ) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            memberProfile = res.data.copy(
                                fullName = fullName.trim().ifBlank { res.data.fullName },
                                email = email.trim().ifBlank { res.data.email },
                                phone = phone.trim().ifBlank { res.data.phone },
                                isPhoneVerified = true
                            )
                        )
                    }
                    onSaved()
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Profile Save Failed")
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
            _state.update { it.copy(transientMessage = tr("Profile photo updated.")) }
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

    /**
     * Opens the Notifications page: pulls the latest list from the server, then
     * marks every unread item as read on the server so the badge clears for good.
     */
    fun openNotifications() {
        viewModelScope.launch {
            val serverOnline = RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()
            if (serverOnline) {
                when (val res = repository.fetchNotifications()) {
                    is ApiResult.Success -> _state.update { current ->
                        current.copy(notifications = res.data)
                    }
                    else -> Unit
                }
            }
            val unreadIds = _state.value.notifications.filter { !it.isRead }.map { it.id }
            if (unreadIds.isEmpty()) return@launch
            _state.update { current ->
                current.copy(notifications = current.notifications.map { it.copy(isRead = true) })
            }
            val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
            if (activeFirebaseUid != null) {
                unreadIds.forEach { firestoreRepo.markNotificationRead(activeFirebaseUid, it) }
            }
            if (serverOnline) {
                unreadIds.forEach { repository.markNotificationRead(it) }
            }
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _state.value.notifications.filter { !it.isRead }.map { it.id }
        _state.update { current ->
            current.copy(
                notifications = current.notifications.map { it.copy(isRead = true) },
                transientMessage = tr("All notifications marked as read.")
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
                        badge = tr("TICKET CREATED"),
                        title = tr("Support Request Submitted"),
                        message = tr("Ticket {0} has been logged with our support desk.", ticket.id)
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
                                badge = tr("TICKET CREATED"),
                                title = tr("Support Request Submitted"),
                                message = tr("Ticket {0} submitted successfully.", res.data.id)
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

    /** Saves a User's Idea on the backend so the team can read it in the admin panel. */
    fun submitUserIdea(topic: String, message: String) {
        val clean = message.trim()
        if (clean.isBlank()) {
            _state.update {
                it.copy(ideaSubmitted = false, ideaSubmitError = tr("Write your idea first."))
            }
            return
        }
        if (clean.length < 10) {
            _state.update {
                it.copy(
                    ideaSubmitted = false,
                    ideaSubmitError = tr("Please write at least 10 characters.")
                )
            }
            return
        }
        val subject = "User Idea - " + topic.ifBlank { "Other" }
        viewModelScope.launch {
            _state.update {
                it.copy(ideaSubmitting = true, ideaSubmitted = false, ideaSubmitError = null)
            }
            when (
                val res = repository.submitSupportTicket(
                    subject = subject,
                    category = SupportCategory.TECHNICAL,
                    priority = TicketPriority.NORMAL,
                    message = clean
                )
            ) {
                is ApiResult.Success -> _state.update {
                    it.copy(ideaSubmitting = false, ideaSubmitted = true, ideaSubmitError = null)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(ideaSubmitting = false, ideaSubmitError = userIdeaErrorMessage(res.error))
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Clears the success or error card when the member edits the idea again. */
    fun clearUserIdeaState() {
        _state.update { it.copy(ideaSubmitted = false, ideaSubmitError = null) }
    }

    private fun userIdeaErrorMessage(error: ApiError): String = when (error) {
        is ApiError.NetworkOffline ->
            tr("You appear to be offline. Check your internet and try again.")
        is ApiError.BackendNotConfigured -> error.message
        is ApiError.ServerError ->
            error.message.ifBlank { tr("Could not save your idea. Please try again.") }
        is ApiError.ValidationError -> error.message
        is ApiError.Unauthorized ->
            tr("Your session expired. Sign in again to send your idea.")
        is ApiError.Forbidden ->
            error.message.ifBlank { tr("You cannot send an idea right now.") }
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
                    it.copy(
                        isSupportChatLoading = false,
                        activeSupportChat = res.data,
                        supportChatThreads = it.supportChatThreads.map { t ->
                            if (t.id == res.data.id) t.copy(unread = 0) else t
                        }
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        isSupportChatLoading = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Chat Open Failed")
                    )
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
        if (reason.isBlank()) {
            val msg = "Choose a topic to start the chat."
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
                    val missing = (res.error as? ApiError.ServerError)?.code == 404
                    if (missing) {
                        it.copy(
                            isSupportChatLoading = false,
                            systemPopup = SystemPopup.ValidationError(
                                title = tr("Live Chat Unavailable"),
                                message = tr("Live chat is not open right now. Send a support ticket or use WhatsApp."),
                                badge = tr("CHAT CLOSED")
                            )
                        )
                    } else {
                        it.copy(
                            isSupportChatLoading = false,
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Chat Not Started")
                        )
                    }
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
                                if (it.id == res.data.id) res.data.copy(unread = 0) else it
                            }
                        )
                    }
                    onSent()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        isSendingSupportChat = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Message Not Sent") {
                            sendSupportChatMessage(body, attachment, onSent)
                        }
                    )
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
                        current.copy(
                            activeSupportChat = res.data,
                            supportChatThreads = current.supportChatThreads.map { t ->
                                if (t.id == threadId) t.copy(unread = 0) else t
                            }
                        )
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

    /** Ends the open chat from the member side; the rating sheet opens next. */
    fun closeSupportChat(onClosed: () -> Unit = {}) {
        val threadId = _state.value.activeSupportChat?.id ?: return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.closeSupportChat(threadId)) {
                is ApiResult.Success -> _state.update { current ->
                    if (current.activeSupportChat?.id == threadId) {
                        current.copy(
                            activeSupportChat = res.data,
                            supportChatThreads = current.supportChatThreads.map { t ->
                                if (t.id == res.data.id) res.data else t
                            }
                        )
                    } else {
                        current
                    }
                }
                is ApiResult.Error -> _state.update { current ->
                    val active = current.activeSupportChat
                    if (active?.id == threadId) {
                        current.copy(activeSupportChat = active.copy(status = TicketStatus.RESOLVED))
                    } else {
                        current
                    }
                }
                is ApiResult.Loading -> Unit
            }
            withContext(Dispatchers.Main.immediate) { onClosed() }
        }
    }

    /** Saves the chat rating and goes back to the support home. */
    fun rateSupportChat(rating: Int, onDone: () -> Unit = {}) {
        val threadId = _state.value.activeSupportChat?.id
        viewModelScope.launch(safeCoroutineHandler) {
            if (threadId != null && rating in 1..5) {
                repository.rateSupportChat(threadId, rating)
            }
            _state.update { it.copy(activeSupportChat = null, isSendingSupportChat = false) }
            withContext(Dispatchers.Main.immediate) { onDone() }
        }
    }

    fun adminUpdateMarketSchedule(marketId: String, resultDisplay: String, isOpen: Boolean) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "Market Update Failed"))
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
                            transientMessage = tr("Market display updated on server.")
                        )
                    }
                    refreshAdminConsoleData()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Market Update Failed") {
                            adminUpdateMarketSchedule(marketId, resultDisplay, isOpen)
                        }
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminToggleUserStatus(userId: String) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "User Status Update Failed"))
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
                            transientMessage = tr("Member status updated to {0}.", nextStatus)
                        )
                    }
                    refreshAdminConsoleData()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "User Status Update Failed") {
                            adminToggleUserStatus(userId)
                        }
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminAddAnnouncement(title: String, summary: String, badge: String) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "Announcement Failed"))
            }
            return
        }
        if (title.isBlank() || summary.isBlank()) {
            val msg = "Enter both an announcement title and summary."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Announcement Failed", msg)
                )
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.adminCreateAnnouncement(title.trim(), summary.trim(), badge.ifBlank { "ADMIN" })) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            announcements = listOf(res.data) + current.announcements,
                            transientMessage = tr("Announcement published on server.")
                        )
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Announcement Failed") {
                            adminAddAnnouncement(title, summary, badge)
                        }
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminBroadcastNotification(title: String, body: String, category: NotificationCategory) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "Notification Failed"))
            }
            return
        }
        if (title.isBlank() || body.isBlank()) {
            val msg = "Enter both a notification title and message body."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Notification Failed", msg)
                )
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.adminBroadcastNotification(title.trim(), body.trim(), category)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(transientMessage = res.data) }
                    refreshDashboardData()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Notification Failed") {
                            adminBroadcastNotification(title, body, category)
                        }
                    )
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminAdvanceTicketStatus(ticketId: String) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "Ticket Update Failed"))
            }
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
                transientMessage = tr("Ticket status updated.")
            )
        }
    }

    fun adminReplyToTicket(ticketId: String, reply: String) {
        if (!_state.value.isAdminAuthenticated) {
            val err = ApiError.Forbidden("Administrator login required.")
            _state.update {
                it.copy(activeError = err, systemPopup = apiErrorToPopup(err, "Reply Not Sent"))
            }
            return
        }
        val cleanReply = reply.trim()
        if (cleanReply.isBlank()) {
            val msg = "Enter a response before sending."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("Reply Not Sent", msg)
                )
            }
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
                transientMessage = tr("Reply saved to ticket {0}.", ticketId)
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
        if (enabled) {
            val manager = androidx.biometric.BiometricManager.from(getApplication())
            val canUseBiometric = manager.canAuthenticate(
                androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
            if (!canUseBiometric) {
                val msg = "Set up a fingerprint or screen lock in your phone settings first."
                _state.update {
                    it.copy(
                        activeError = ApiError.ValidationError(msg),
                        systemPopup = SystemPopup.ValidationError("Biometric Unavailable", msg)
                    )
                }
                return
            }
        }
        val nextPrefs = uiState.value.preferences.copy(biometricEnabled = enabled)
        viewModelScope.launch {
            preferencesStore.setBiometricEnabled(enabled)
            syncSettingsIfConfigured(nextPrefs)
        }
    }

    fun setAnnouncementsPush(enabled: Boolean) {
        val nextPrefs = uiState.value.preferences.copy(announcementsPushEnabled = enabled)
        viewModelScope.launch {
            preferencesStore.setAnnouncementsPush(enabled)
            PushSettingsCache.update(getApplication(), main = enabled)
            applyPushTopic(RoyalClubApiConfig.TOPIC_GENERAL_ANNOUNCEMENTS, enabled)
            syncPushTokenTopics(nextPrefs)
            syncSettingsIfConfigured(nextPrefs)
        }
    }

    fun setSecurityAlertsPush(enabled: Boolean) {
        val nextPrefs = uiState.value.preferences.copy(securityAlertsPushEnabled = enabled)
        viewModelScope.launch {
            preferencesStore.setSecurityAlertsPush(enabled)
            applyPushTopic(RoyalClubApiConfig.TOPIC_SECURITY_ALERTS, enabled)
            syncPushTokenTopics(nextPrefs)
            syncSettingsIfConfigured(nextPrefs)
        }
    }

    fun setCompactDashboard(enabled: Boolean) {
        val nextPrefs = uiState.value.preferences.copy(compactDashboardMode = enabled)
        viewModelScope.launch {
            preferencesStore.setCompactDashboard(enabled)
            syncSettingsIfConfigured(nextPrefs)
        }
    }

    fun setAppLanguage(language: String) {
        // Apply right away so every screen redraws in the new language without a wait.
        AppLocale.language = language
        viewModelScope.launch {
            preferencesStore.setAppLanguage(language)
            val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
            if (activeFirebaseUid != null) {
                firestoreRepo.updateAppLanguage(activeFirebaseUid, language)
            }
            _state.update { it.copy(transientMessage = tr("Language updated to {0}.", language)) }
        }
    }

    fun setMarketPush(enabled: Boolean) {
        val nextPrefs = uiState.value.preferences.copy(marketPushEnabled = enabled)
        viewModelScope.launch {
            preferencesStore.setMarketPush(enabled)
            PushSettingsCache.update(getApplication(), market = enabled)
            applyPushTopic(RoyalClubApiConfig.TOPIC_MARKET_UPDATES, enabled)
            syncPushTokenTopics(nextPrefs)
            syncSettingsIfConfigured(nextPrefs)
        }
    }

    /** Subscribes or unsubscribes one FCM topic right away, without a restart. */
    private fun applyPushTopic(topic: String, enabled: Boolean) {
        runCatching {
            val messaging = com.google.firebase.messaging.FirebaseMessaging.getInstance()
            if (enabled) messaging.subscribeToTopic(topic) else messaging.unsubscribeFromTopic(topic)
        }.onFailure { err ->
            Log.w(VIEWMODEL_TAG, "FCM topic update error: ${err.message}")
        }
    }

    /** Sends the current device token and selected topics to the server again. */
    @Suppress("DEPRECATION")
    private fun syncPushTokenTopics(prefs: AccountPreferences) {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveToken()) return
        runCatching {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    val token = if (task.isSuccessful) task.result else null
                    if (token.isNullOrBlank()) return@addOnCompleteListener
                    viewModelScope.launch(safeCoroutineHandler) {
                        runCatching { repository.syncFcmToken(token, buildSelectedTopics(prefs)) }
                    }
                }
        }.onFailure { err ->
            Log.w(VIEWMODEL_TAG, "FCM token sync error: ${err.message}")
        }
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
                        tr("Same MPIN"),
                        tr("New MPIN must be different from the old MPIN.")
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

            val hasBackendSession = RoyalClubApiConfig.isConfigured && !stored.accessToken.isNullOrBlank()
            if (hasBackendSession) {
                NetworkClientFactory.setAuthToken(stored.accessToken, stored.refreshToken)
                when (val res = repository.verifyMpin(oldMpin)) {
                    is ApiResult.Success -> {
                        val session = res.data
                        sessionVault.updateMemberTokens(
                            session.accessToken.ifBlank { stored.accessToken.orEmpty() },
                            session.refreshToken.ifBlank { stored.refreshToken.orEmpty() }
                        )
                        saveNewMpinOnServerAndPhone(newMpin, resolvedUserId, onSuccess)
                    }
                    is ApiResult.Error -> {
                        val msg = apiErrorMessage(res.error)
                        when {
                            isMpinLockedMessage(msg) -> {
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        mpinLockedOut = true,
                                        activeError = res.error,
                                        systemPopup = SystemPopup.ValidationError(
                                            title = tr("MPIN Locked"),
                                            message = msg,
                                            badge = tr("LOCKED")
                                        )
                                    )
                                }
                            }
                            msg.contains("Incorrect MPIN", ignoreCase = true) -> {
                                when (val outcome = sessionVault.recordExternalMpinFailure()) {
                                    is MpinVerifyOutcome.Invalid -> {
                                        val used = MpinSecurityHasher.MAX_FAILED_ATTEMPTS - outcome.remainingAttempts
                                        _state.update {
                                            it.copy(
                                                isLoading = false,
                                                mpinFailedAttempts = used,
                                                activeError = res.error,
                                                systemPopup = SystemPopup.ValidationError(
                                                    title = tr("Old MPIN Is Wrong"),
                                                    message = msg,
                                                    badge = tr("WRONG MPIN")
                                                )
                                            )
                                        }
                                    }
                                    MpinVerifyOutcome.LockedOut -> {
                                        _state.update {
                                            it.copy(
                                                isLoading = false,
                                                mpinLockedOut = true,
                                                activeError = res.error,
                                                systemPopup = SystemPopup.ValidationError(
                                                    title = tr("MPIN Locked"),
                                                    message = msg,
                                                    badge = tr("LOCKED")
                                                )
                                            )
                                        }
                                    }
                                    else -> {
                                        _state.update {
                                            it.copy(
                                                isLoading = false,
                                                activeError = res.error,
                                                systemPopup = SystemPopup.ValidationError(
                                                    title = tr("Old MPIN Is Wrong"),
                                                    message = msg,
                                                    badge = tr("WRONG MPIN")
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            msg.contains("MPIN is not set", ignoreCase = true) -> {
                                // No MPIN on the server yet: check the old PIN saved on this phone.
                                when (val outcome = sessionVault.verifyStoredMpin(resolvedUserId, oldMpin)) {
                                    is MpinVerifyOutcome.Verified,
                                    MpinVerifyOutcome.NotConfigured -> {
                                        saveNewMpinOnServerAndPhone(newMpin, resolvedUserId, onSuccess)
                                    }
                                    is MpinVerifyOutcome.Invalid -> {
                                        _state.update {
                                            it.copy(
                                                isLoading = false,
                                                mpinFailedAttempts = outcome.remainingAttempts,
                                                systemPopup = SystemPopup.ValidationError(
                                                    title = tr("Old MPIN Is Wrong"),
                                                    message = tr("{0} attempt(s) left before the MPIN locks.", outcome.remainingAttempts),
                                                    badge = tr("WRONG MPIN")
                                                )
                                            )
                                        }
                                    }
                                    MpinVerifyOutcome.LockedOut -> {
                                        _state.update {
                                            it.copy(
                                                isLoading = false,
                                                mpinLockedOut = true,
                                                systemPopup = SystemPopup.ValidationError(
                                                    title = tr("MPIN Locked"),
                                                    message = tr("Too many wrong attempts. Sign in again with phone OTP."),
                                                    badge = tr("LOCKED")
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        activeError = res.error,
                                        systemPopup = apiErrorToPopup(res.error, "MPIN Change Failed")
                                    )
                                }
                            }
                        }
                    }
                    is ApiResult.Loading -> Unit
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
                                badge = tr("MPIN UPDATED"),
                                title = tr("MPIN Changed"),
                                message = tr("Your new 4-digit MPIN is active for this account.")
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
                                title = tr("Old MPIN Is Wrong"),
                                message = tr("{0} attempt(s) left before the MPIN locks.", outcome.remainingAttempts),
                                badge = tr("WRONG MPIN")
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
                                title = tr("MPIN Locked"),
                                message = tr("Too many wrong attempts. Sign in again with phone OTP."),
                                badge = tr("LOCKED")
                            )
                        )
                    }
                }
            }
        }
    }

    /** Saves the new MPIN on the server first, then on this phone. */
    private suspend fun saveNewMpinOnServerAndPhone(
        newMpin: String,
        userId: String,
        onSuccess: () -> Unit
    ) {
        when (val save = repository.updateMpin(newMpin)) {
            is ApiResult.Success -> {
                sessionVault.saveMpinForUser(userId, newMpin)
                preferencesStore.setMpinConfigured(true)
                _state.update {
                    it.copy(
                        isLoading = false,
                        mpinFailedAttempts = 0,
                        mpinLockedOut = false,
                        activeError = null,
                        systemPopup = SystemPopup.Success(
                            badge = tr("MPIN UPDATED"),
                            title = tr("MPIN Changed"),
                            message = tr("Your new 4-digit MPIN is active for this account.")
                        )
                    )
                }
                onSuccess()
            }
            is ApiResult.Error -> {
                val msg = apiErrorMessage(save.error)
                val locked = isMpinLockedMessage(msg)
                _state.update {
                    it.copy(
                        isLoading = false,
                        mpinLockedOut = it.mpinLockedOut || locked,
                        activeError = save.error,
                        systemPopup = if (locked) {
                            SystemPopup.ValidationError(
                                title = tr("MPIN Locked"),
                                message = msg,
                                badge = tr("LOCKED")
                            )
                        } else {
                            apiErrorToPopup(save.error, "MPIN Update Failed")
                        }
                    )
                }
            }
            is ApiResult.Loading -> Unit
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
        if (!status.accepts(sessionLabel)) return false
        return when (sessionLabel.trim().uppercase()) {
            "OPEN" -> market.openBidsOpen
            "CLOSE" -> market.closeBidsOpen
            "FULL" -> market.openBidsOpen || market.closeBidsOpen
            else -> false
        }
    }

    /** First bid whose own session cannot take a bid right now, if any. */
    private fun closedBidFor(market: MarketScheduleItem, bids: List<DraftBidItem>): DraftBidItem? {
        return bids.firstOrNull { !bettingWindowOpen(market, it.session) }
    }

    /** One bid request is in flight at a time, so a tap cannot post twice. */
    private var bidsInFlight = false

    /** One withdrawal request is in flight at a time, so a tap cannot post twice. */
    private var withdrawalInFlight = false

    /** One deposit request is in flight at a time, so a tap cannot post twice. */
    private var depositInFlight = false

    /** One payment order is in flight at a time, so a tap cannot create two orders. */
    private var paymentOrderInFlight = false

    private sealed interface BidCheck {
        data class Invalid(val message: String) : BidCheck
    }

    /** Rule set for a new bid. */
    private fun bidCheck(bids: List<DraftBidItem>, market: MarketScheduleItem? = null): BidCheck? {
        if (bids.isEmpty()) {
            return BidCheck.Invalid("Add at least one number selection before placing a bid.")
        }
        // The market limits come from the admin panel, like the server ones.
        val minBid = ((market?.minBidPaise ?: 1000L) / 100).toInt().coerceAtLeast(1)
        val maxBid = ((market?.maxBidPaise ?: 100000L) / 100).toInt().coerceAtLeast(minBid)
        if (bids.minOf { it.amount } < minBid) {
            return BidCheck.Invalid(tr("Minimum bid amount is ₹{0}.", minBid))
        }
        if (bids.maxOf { it.amount } > maxBid) {
            return BidCheck.Invalid(tr("Maximum bid amount per selection is ₹{0}.", maxBid))
        }
        // The wallet check stays on the server, so an old balance in the app
        // can never stop a bid that the server would accept.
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
        }
    }

    /** A second tap while a bid is on the way must say so, not stay silent. */
    private fun showBidInProgress() {
        _state.update {
            it.copy(
                systemPopup = SystemPopup.ValidationError(
                    title = tr("Bid In Progress"),
                    message = tr("Your last bid is still being sent. Wait a moment, then try again."),
                    badge = tr("PLEASE WAIT")
                )
            )
        }
    }

    /** True when the server said the wallet does not cover the stake. */
    private fun isBalanceError(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("balance") &&
            (lower.contains("low") || lower.contains("insufficient") || lower.contains("not enough"))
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
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to place bids.", badge = tr("AUTH ERROR"))
                )
            }
            return
        }
        val closedBid = closedBidFor(market, bids)
        if (closedBid != null) {
            showBidWindowClosedPopup(market, closedBid.session)
            return
        }
        if (bidsInFlight) {
            showBidInProgress()
            return
        }
        val totalCost = bids.sumOf { it.amount }.toDouble()
        bidCheck(bids, market)?.let { issue ->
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
                                badge = tr("BID PLACED"),
                                title = tr("Bid Placed Successfully"),
                                message = tr("{0} bid(s) placed on {1}.", bids.size, market.marketName),
                                detailLines = listOf(
                                    "Market" to market.marketName,
                                    "Mode / Session" to "${tr(mode.name)} ($session)",
                                    "Total Stake" to "₹$totalCost",
                                    "Remaining Balance" to "₹$balance"
                                )
                            )
                        },
                        onDone = onSuccess
                    )

                    is ApiResult.Error -> reportBidFailure(
                        error = result.error,
                        requiredAmount = totalCost.toDouble()
                    ) {
                        placeBids(market, mode, session, bids, onSuccess)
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

    /** One error popup for a failed bid, with a retry action. */
    private fun reportBidFailure(
        error: ApiError,
        requiredAmount: Double = 0.0,
        retry: () -> Unit
    ) {
        val text = (error as? ApiError.ValidationError)?.message.orEmpty()
        _state.update { current ->
            if (text.isNotBlank() && isBalanceError(text)) {
                // Show the wallet amount with an Add Funds button, not a vague error.
                current.copy(
                    activeError = error,
                    systemPopup = SystemPopup.InsufficientBalance(
                        title = tr("Insufficient Balance"),
                        message = if (requiredAmount > 0.0) {
                            tr("Your wallet balance ({0}) is lower than the bid stake of ₹{1}. Add funds to continue.", current.walletDisplay, requiredAmount.toInt())
                        } else {
                            tr("Your wallet balance ({0}) is lower than the bid stake. Add funds to continue.", current.walletDisplay)
                        },
                        requiredAmount = requiredAmount,
                        currentBalance = current.walletBalance
                    )
                )
            } else {
                current.copy(
                    activeError = error,
                    systemPopup = apiErrorToPopup(error, "Bid Failed", retry)
                )
            }
        }
    }

    fun addFunds(amount: Double, method: String, onSuccess: () -> Unit = {}) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    activeError = ApiError.Unauthorized("Sign in to manage funds."),
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to manage funds.", badge = tr("AUTH ERROR"))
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
        // One open request per amount, so a second tap cannot create a copy.
        val alreadyPending = _state.value.deposits.any {
            it.amount == amount && it.status.equals("processing", ignoreCase = true)
        }
        if (alreadyPending) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        title = tr("Request Already Sent"),
                        message = tr("Your ₹{0} deposit request is still waiting for admin approval.", amount.toInt()),
                        badge = tr("PLEASE WAIT")
                    )
                )
            }
            return
        }
        // One deposit request is in flight at a time, so a double tap cannot
        // send the same request twice.
        if (depositInFlight) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        title = tr("Deposit In Progress"),
                        message = tr("Your deposit request is still being sent. Wait a moment, then check your deposits."),
                        badge = tr("PLEASE WAIT")
                    )
                )
            }
            return
        }
        depositInFlight = true
        // The wallet lives on the server. The app only sends a deposit request,
        // so a bid can never fail because of a balance that was made up here.
        viewModelScope.launch(safeCoroutineHandler) {
            try {
            _state.update { it.copy(isPaymentProcessing = true) }
            when (val res = repository.createMemberDeposit(amount, method)) {
                is ApiResult.Success -> {
                    val dep = res.data
                    _state.update { current ->
                        current.copy(
                            isPaymentProcessing = false,
                            deposits = listOf(dep) + current.deposits,
                            systemPopup = SystemPopup.Success(
                                badge = tr("DEPOSIT REQUEST"),
                                title = tr("Deposit Request Sent"),
                                message = tr("Your ₹{0} deposit request is with the admin. The wallet updates after the admin approves the payment.", amount.toInt()),
                                detailLines = listOf(
                                    "Deposit ID" to dep.id,
                                    "Payment Mode" to method,
                                    "Amount" to "₹${amount.toInt()}",
                                    "Status" to tr("Waiting for approval")
                                )
                            )
                        )
                    }
                    onSuccess()
                }

                is ApiResult.Error -> _state.update {
                    it.copy(
                        isPaymentProcessing = false,
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Deposit Request Failed")
                    )
                }

                ApiResult.Loading -> Unit
            }
            } finally {
                depositInFlight = false
            }
        }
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
                        badge = tr("AUTH ERROR")
                    )
                )
            }
            return
        }
        // One payment order at a time: a second tap never creates another
        // order on the gateway.
        if (paymentOrderInFlight) return
        if (_state.value.isPaymentProcessing) return
        if (_state.value.activePaymentOrder != null) return
        val amountErr = AuthInputValidator.validateAddFundsAmount(amount, _state.value.minDepositAmount)
        if (amountErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(amountErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Deposit Amount", amountErr)
                )
            }
            return
        }
        paymentOrderInFlight = true
        _state.update { it.copy(isPaymentProcessing = true, activeError = null) }
        viewModelScope.launch(safeCoroutineHandler) {
            try {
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
                    ApiResult.Loading -> Unit
                }
            } finally {
                paymentOrderInFlight = false
            }
        }
    }

    /**
     * Checks the UPI order in the background. A pending order stays quiet,
     * so the auto check after the payment page does not nag the user.
     */
    fun autoCheckUpiPaymentStatus() = checkUpiPaymentStatus(silent = true)

    /** Asks the server to confirm the UPI payment and credit the wallet. */
    fun checkUpiPaymentStatus(silent: Boolean = false) {
        val order = _state.value.activePaymentOrder ?: return
        if (silent && _state.value.isPaymentProcessing) return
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
                                    badge = tr("PAYMENT RECEIVED"),
                                    title = tr("Wallet Credited"),
                                    message = tr("₹{0} was added to your wallet.", result.order.amount.toInt()),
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
                    } else if (result.order.isFailed) {
                        // The payment was closed as not done. Clear it so the member
                        // can start a new payment; history shows it as Failed.
                        _state.update {
                            it.copy(
                                isPaymentProcessing = false,
                                activePaymentOrder = null,
                                systemPopup = if (silent) it.systemPopup else SystemPopup.ValidationError(
                                    title = tr("Payment Failed"),
                                    message = result.message.ifBlank {
                                        tr("Payment was not completed. Please start a new payment.")
                                    },
                                    badge = tr("FAILED")
                                )
                            )
                        }
                        refreshDashboardData()
                    } else {
                        _state.update {
                            it.copy(
                                isPaymentProcessing = false,
                                activePaymentOrder = result.order,
                                systemPopup = if (silent) it.systemPopup else SystemPopup.ValidationError(
                                    title = tr("Payment Pending"),
                                    message = result.message.ifBlank {
                                        tr("The merchant account has not confirmed this payment yet. Try again in a minute.")
                                    },
                                    badge = tr("PENDING")
                                )
                            )
                        }
                    }
                }
                is ApiResult.Error -> {
                    if (silent) {
                        _state.update { it.copy(isPaymentProcessing = false) }
                    } else {
                        _state.update {
                            it.copy(
                                isPaymentProcessing = false,
                                activeError = res.error,
                                systemPopup = apiErrorToPopup(res.error, "Status Check Failed")
                            )
                        }
                    }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /**
     * The member closed the payment page or tapped Cancel. The order is cleared
     * here and the server asks the gateway one last time: a payment that already
     * went through is credited, anything else is closed as Failed (never Pending).
     */
    fun cancelUpiPayment() {
        val order = _state.value.activePaymentOrder
        _state.update { it.copy(activePaymentOrder = null, isPaymentProcessing = false) }
        if (order == null || order.isPaid) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.cancelPaymentOrder(order.id)) {
                is ApiResult.Success -> {
                    val result = res.data
                    if (result.credited) {
                        _state.update { current ->
                            val balance = result.walletBalance ?: current.walletBalance
                            current.copy(
                                walletBalance = balance,
                                memberProfile = current.memberProfile?.copy(
                                    referenceBadgeValue = formatBalanceRaw(balance)
                                ),
                                systemPopup = SystemPopup.Success(
                                    badge = tr("PAYMENT RECEIVED"),
                                    title = tr("Wallet Credited"),
                                    message = tr("₹{0} was added to your wallet.", result.order.amount.toInt()),
                                    detailLines = listOf(
                                        "Payment ID" to result.order.id,
                                        "Merchant" to result.order.gatewayLabel.ifBlank { result.order.provider },
                                        "Amount" to "₹${result.order.amount.toInt()}",
                                        "New Balance" to "₹${formatBalanceRaw(balance)}"
                                    )
                                )
                            )
                        }
                    }
                    refreshDashboardData()
                }
                else -> Unit
            }
        }
    }

    fun adminLoadPaymentGateways() {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveAdminToken()) return
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.adminFetchPaymentGateways()) {
                is ApiResult.Success -> _state.update { it.copy(adminPaymentGateways = res.data) }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "Gateways Not Loaded")
                    )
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
                        badge = tr("AUTH ERROR")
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
                            badge = tr("GATEWAY CONNECTED"),
                            title = tr("Merchant Account Connected"),
                            message = tr("{0} is now available for UPI deposits.", res.data.label),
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
                        transientMessage = if (isActive) tr("Gateway enabled.") else tr("Gateway disabled.")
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
                        transientMessage = tr("Merchant account removed.")
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(activeError = res.error, systemPopup = apiErrorToPopup(res.error, "Delete Failed"))
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    /** Fetches bank name and branch for an IFSC code typed in the bank form. */
    fun lookupIfsc(ifscCode: String, onResult: (IfscBranchInfo?) -> Unit) {
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.lookupIfsc(ifscCode)) {
                is ApiResult.Success -> onResult(res.data)
                else -> onResult(null)
            }
        }
    }

    /** Asks the bank for the holder name of a UPI ID. Null means the check is not available. */
    fun verifyUpiHolder(upiId: String, onResult: (AccountVerifyInfo?) -> Unit) {
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.verifyUpiHolder(upiId)) {
                is ApiResult.Success -> onResult(res.data)
                else -> onResult(null)
            }
        }
    }

    /** Asks the bank for the holder name of an account number + IFSC. */
    fun verifyBankHolder(accountNumber: String, ifscCode: String, onResult: (AccountVerifyInfo?) -> Unit) {
        viewModelScope.launch(safeCoroutineHandler) {
            when (val res = repository.verifyBankHolder(accountNumber, ifscCode)) {
                is ApiResult.Success -> onResult(res.data)
                else -> onResult(null)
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
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to update bank details.", badge = tr("AUTH ERROR"))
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
                    badge = tr("BANK UPDATED"),
                    title = tr("Bank Details Updated"),
                    message = tr("Your withdrawal bank account details have been saved securely."),
                    detailLines = listOf(
                        "Bank Name" to cleanBank,
                        "Account" to "••••${cleanAcc.takeLast(4)}",
                        "IFSC Code" to cleanIfsc
                    )
                )
            )
        }
        persistPayoutDetails(updated, current, "Bank Update Failed") {
            saveBankDetails(accountNumber, holderName, bankName, ifscCode, onSuccess)
        }
        onSuccess()
    }

    /**
     * Saves the payout details on the server (the source of truth), then mirrors
     * them to Firestore when a Firebase user is signed in. Never wipes details
     * after a while: the next sign-in or refresh restores them from the server.
     */
    private fun persistPayoutDetails(
        details: PayoutDetails,
        previous: PayoutDetails,
        failureTitle: String,
        retry: () -> Unit
    ) {
        viewModelScope.launch(safeCoroutineHandler) {
            val uid = safeFirebaseUser(getApplication())?.uid
            if (RoyalClubApiConfig.isConfigured && NetworkClientFactory.hasActiveToken()) {
                when (val res = repository.savePayoutDetails(details)) {
                    is ApiResult.Success -> {
                        _state.update { it.copy(payoutDetails = res.data, activeError = null) }
                        if (uid != null) {
                            runCatching { firestoreRepo.updatePayoutDetails(uid, res.data) }
                        }
                    }
                    is ApiResult.Error -> {
                        _state.update {
                            it.copy(
                                payoutDetails = previous,
                                activeError = res.error,
                                systemPopup = apiErrorToPopup(res.error, failureTitle) { retry() }
                            )
                        }
                    }
                    is ApiResult.Loading -> Unit
                }
            } else if (uid != null) {
                // Google / Firebase-only session: no server token yet.
                runCatching { firestoreRepo.updatePayoutDetails(uid, details) }
            }
        }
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
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to update UPI details.", badge = tr("AUTH ERROR"))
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
                    badge = tr("UPI UPDATED"),
                    title = tr("UPI Details Updated"),
                    message = tr("Your UPI ID has been saved for instant payouts."),
                    detailLines = listOf(
                        "Account Holder" to cleanHolder,
                        "UPI ID" to cleanUpi
                    )
                )
            )
        }
        persistPayoutDetails(updated, current, "UPI Update Failed") {
            saveUpiDetails(holderName, upiId, onSuccess)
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
        val previous = _state.value.payoutDetails
        _state.update { current ->
            current.copy(
                payoutDetails = details,
                systemPopup = SystemPopup.Success(
                    badge = tr("PAYOUT SAVED"),
                    title = tr("Payout Details Updated"),
                    message = tr("Payout details saved securely.")
                )
            )
        }
        persistPayoutDetails(details, previous, "Payout Update Failed") {
            savePayoutDetails(upiIdOrPhone, accountHolderName, bankAccountNumber, ifscCode, bankName)
        }
    }

    /** Current time in India as minutes from midnight. */
    private fun currentIstMinuteOfDay(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /** Message when withdrawals are paused or outside the admin-set hours. */
    private fun withdrawalTimingError(): String? {
        val state = _state.value
        if (!state.withdrawEnabled) return tr("Withdrawals are paused right now. Please try again later.")
        if (!AuthInputValidator.isWithinWithdrawalWindow(
                currentIstMinuteOfDay(),
                state.withdrawalStart,
                state.withdrawalEnd
            )
        ) {
            val start = AuthInputValidator.formatTimeLabel(state.withdrawalStart)
            val end = AuthInputValidator.formatTimeLabel(state.withdrawalEnd)
            return tr("Withdrawal requests are accepted between {0} and {1}. Please try again during active hours.", start, end)
        }
        return null
    }

    private fun withdrawalAmountError(amount: Double): String? {
        val state = _state.value
        return AuthInputValidator.validateWithdrawalAmount(
            amount,
            state.minWithdrawalAmount,
            state.maxWithdrawalAmount
        )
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
                    systemPopup = SystemPopup.ValidationError("Sign In Required", "Sign in to request withdrawals.", badge = tr("AUTH ERROR"))
                )
            }
            return
        }
        val timingErr = withdrawalTimingError()
        if (timingErr != null) {
            val paused = !_state.value.withdrawEnabled
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(timingErr),
                    systemPopup = SystemPopup.MarketClosed(
                        title = if (paused) "Withdrawals Paused" else "Outside Withdrawal Hours",
                        message = timingErr,
                        badge = if (paused) "PAUSED" else "TIMING RESTRICTION"
                    )
                )
            }
            return
        }

        val amountErr = withdrawalAmountError(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(amountErr),
                    systemPopup = SystemPopup.ValidationError("Invalid Withdrawal Amount", amountErr)
                )
            }
            return
        }
        if (method.equals("UPI", ignoreCase = true) && !_state.value.upiWithdrawEnabled) {
            val msg = "UPI withdrawal is currently unavailable. Please choose Bank."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("UPI Withdrawal Paused", msg)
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
            val msg = tr("Please add your {0} details in Funds before requesting a withdrawal.", targetLabel)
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
                        title = tr("Insufficient Balance"),
                        message = tr("Your current wallet balance ({0}) is lower than ₹{1}. Add funds or enter a smaller amount.", it.walletDisplay, amount.toInt()),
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
            title = tr("Withdrawal Request"),
            referenceCode = wdrId,
            dateTimeLabel = stamp,
            categoryLabel = "WITHDRAWAL",
            transactionType = "WITHDRAWAL",
            gameType = "",
            session = "",
            numberValue = "",
            isDebit = true,
            amount = amount,
            balanceBefore = before,
            balanceAfter = after,
            details = listOf(
                tr("Withdrawal pending review"),
                method.ifBlank { "UPI" },
                dest
            ).filter { it.isNotBlank() }.joinToString("\n")
        )
        _state.update { current ->
            val nextDisplay = "₹${formatBalanceRaw(after)}"
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                withdrawals = listOf(record) + current.withdrawals,
                passbookReference = listOf(ledger) + current.passbookReference,
                systemPopup = SystemPopup.Success(
                    badge = tr("WITHDRAWAL SUBMITTED"),
                    title = tr("Withdrawal Request Submitted"),
                    message = tr("Your withdrawal request {0} for ₹{1} has been submitted.", wdrId, amount.toInt()),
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
                        // Firestore is only a mirror. The withdrawal is already saved on the
                        // server, and client ledger writes are blocked by Firestore rules.
                        Log.w("RoyalClubWithdraw", "Firestore mirror failed: ${err.message}")
                    }
            }
        }
        onSuccess()
    }

    /** Sends the withdrawal OTP to the member's email address. */
    fun sendWithdrawOtp(amount: Double, email: String = "") {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        "Sign In Required",
                        "Sign in to request withdrawals.",
                        badge = tr("AUTH ERROR")
                    )
                )
            }
            return
        }
        val timingErr = withdrawalTimingError()
        if (timingErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(timingErr),
                    systemPopup = SystemPopup.ValidationError("Withdrawal Unavailable", timingErr)
                )
            }
            return
        }
        val amountErr = withdrawalAmountError(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(systemPopup = SystemPopup.ValidationError("Invalid Withdrawal Amount", amountErr))
            }
            return
        }
        val profile = _state.value.memberProfile
        val target = profile?.email.orEmpty().trim()
        if (profile?.isEmailVerified != true || target.isBlank()) {
            _state.update {
                it.copy(systemPopup = SystemPopup.ValidationError(
                    "Email Verification Required",
                    "Verify your email first. Only admin can change your withdrawal email."
                ))
            }
            return
        }
        if (!withdrawOtpInFlight.compareAndSet(false, true)) return
        _state.update { it.copy(isSendingWithdrawOtp = true) }
        viewModelScope.launch {
            try {
            when (val res = repository.sendWithdrawalOtp(amount, target)) {
                is ApiResult.Success -> {
                    // The server saves this address on the account for the next time.
                    _state.update { current ->
                        current.copy(memberProfile = current.memberProfile?.copy(email = target))
                    }
                    val text = res.data.message.ifBlank { tr("OTP sent to {0}", res.data.email) }
                    _state.update {
                        it.copy(systemPopup = SystemPopup.Success(
                            badge = tr("OTP SENT"),
                            title = tr("Check your email"),
                            message = text,
                            detailLines = listOf("OTP valid for" to "10 minutes")
                        ))
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        activeError = res.error,
                        systemPopup = apiErrorToPopup(res.error, "OTP Failed")
                    )
                }
                is ApiResult.Loading -> Unit
            }
            } finally {
                withdrawOtpInFlight.set(false)
                _state.update { it.copy(isSendingWithdrawOtp = false) }
            }
        }
    }

    /** Sends the withdrawal request to the server. The email OTP is checked there. */
    fun submitWithdrawal(
        amount: Double,
        destination: String,
        method: String = "",
        otp: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        "Sign In Required",
                        "Sign in to request withdrawals.",
                        badge = tr("AUTH ERROR")
                    )
                )
            }
            return
        }
        val timingErr = withdrawalTimingError()
        if (timingErr != null) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(timingErr),
                    systemPopup = SystemPopup.ValidationError("Withdrawal Unavailable", timingErr)
                )
            }
            return
        }
        val amountErr = withdrawalAmountError(amount)
        if (amountErr != null) {
            _state.update {
                it.copy(systemPopup = SystemPopup.ValidationError("Invalid Withdrawal Amount", amountErr))
            }
            return
        }
        val normalizedMethod = if (method.equals("Bank", ignoreCase = true)) "bank" else "upi"
        if (normalizedMethod == "upi" && !_state.value.upiWithdrawEnabled) {
            val msg = "UPI withdrawal is currently unavailable. Please choose Bank."
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(msg),
                    systemPopup = SystemPopup.ValidationError("UPI Withdrawal Paused", msg)
                )
            }
            return
        }
        if (otp.isBlank()) {
            val msg = "Press SEND OTP and enter the code sent to your email."
            _state.update {
                it.copy(systemPopup = SystemPopup.ValidationError("OTP Required", msg))
            }
            return
        }
        val dest = destination.trim()
        if (dest.isBlank()) {
            val msg = "Please add your payout details in Funds before requesting a withdrawal."
            _state.update {
                it.copy(systemPopup = SystemPopup.ValidationError("Payout Details Required", msg))
            }
            return
        }
        // One withdrawal request is in flight at a time, so a double tap
        // cannot send the same request twice.
        if (withdrawalInFlight) {
            _state.update {
                it.copy(
                    systemPopup = SystemPopup.ValidationError(
                        title = tr("Withdrawal In Progress"),
                        message = tr("Your withdrawal request is still being sent. Wait a moment, then check your requests."),
                        badge = tr("PLEASE WAIT")
                    )
                )
            }
            return
        }
        withdrawalInFlight = true
        _state.update { it.copy(isSubmittingWithdrawal = true) }
        viewModelScope.launch {
            try {
                when (val res = repository.createMemberWithdrawal(amount, normalizedMethod, dest, otp.trim())) {
                    is ApiResult.Success -> {
                        val bundle = res.data
                        _state.update { current ->
                            current.copy(
                                walletBalance = bundle.walletBalance,
                                memberProfile = current.memberProfile?.copy(
                                    referenceBadgeValue = formatBalanceRaw(bundle.walletBalance)
                                ),
                                withdrawals = listOf(bundle.withdrawal) + current.withdrawals,
                                passbookReference = listOf(bundle.passbookEntry) + current.passbookReference,
                                systemPopup = SystemPopup.Success(
                                    badge = tr("WITHDRAWAL SUBMITTED"),
                                    title = tr("Withdrawal Request Submitted"),
                                    message = tr("Your withdrawal request for ₹{0} has been submitted.", amount.toInt()),
                                    detailLines = listOf(
                                        "Request ID" to bundle.withdrawal.id,
                                        "Destination" to bundle.withdrawal.destination,
                                        "Amount" to "₹${amount.toInt()}",
                                        "Remaining Balance" to "₹${formatBalanceRaw(bundle.walletBalance)}"
                                    )
                                )
                            )
                        }
                        onSuccess()
                    }
                    is ApiResult.Error -> _state.update {
                        it.copy(
                            activeError = res.error,
                            systemPopup = apiErrorToPopup(res.error, "Withdrawal Failed")
                        )
                    }
                    is ApiResult.Loading -> Unit
                }
            } finally {
                withdrawalInFlight = false
                _state.update { it.copy(isSubmittingWithdrawal = false) }
            }
        }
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

    private fun startMpinResetOtpCooldown(contact: String) {
        mpinResetOtpCooldownJob?.cancel()
        _state.update { it.copy(mpinResetOtpCooldownSeconds = 60, mpinResetOtpSentContact = contact) }
        mpinResetOtpCooldownJob = viewModelScope.launch {
            for (sec in 59 downTo 0) {
                delay(1_000L)
                _state.update { it.copy(mpinResetOtpCooldownSeconds = sec) }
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

    /** "₹1,250.5" or "1250" to 1250.5, so a formatted badge cannot hide the balance. */
    private fun parseBalanceValue(raw: String?): Double? {
        val clean = (raw ?: return null)
            .replace("₹", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        return clean.toDoubleOrNull()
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
        (repository as? BackendRoyalClubRepository)?.simulateOffline = enabled
        _state.update {
            it.copy(
                simulatedOfflineMode = enabled,
                activeError = if (enabled) ApiError.NetworkOffline else null
            )
        }
    }

    private fun syncSettingsIfConfigured(prefsOverride: AccountPreferences? = null) {
        if (!RoyalClubApiConfig.isConfigured || !NetworkClientFactory.hasActiveToken()) return
        val prefs = prefsOverride ?: uiState.value.preferences
        viewModelScope.launch {
            repository.syncAccountSettings(prefs)
        }
    }

    private fun forceSessionExpiredLogout(reason: String) {
        dashboardRefreshJob?.cancel()
        dashboardAutoRefreshJob?.cancel()
        supportUnreadPollJob?.cancel()
        autoSyncRingJob?.cancel()
        autoSyncDoneOnce = false
        adminRefreshJob?.cancel()
        otpCooldownJob?.cancel()
        resetOtpCooldownJob?.cancel()
        mpinResetOtpCooldownJob?.cancel()
        stopFirestoreListenersBeforeSignOut()
        NetworkClientFactory.clearAllTokens()
        WinCelebrationStore.setActiveUser(getApplication(), null)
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

    /** Leaves the pending MPIN verify screen: the password session is dropped, so a fresh password login is needed. */
    fun cancelPendingMpinVerification() {
        val refreshToken = NetworkClientFactory.currentRefreshToken()
        val accessToken = NetworkClientFactory.currentAccessToken()
        dashboardRefreshJob?.cancel()
        dashboardAutoRefreshJob?.cancel()
        supportUnreadPollJob?.cancel()
        autoSyncRingJob?.cancel()
        autoSyncDoneOnce = false
        pendingRetryAction = null
        backendFinanceLoaded = false
        mpinResetOtpCooldownJob?.cancel()
        stopFirestoreListenersBeforeSignOut()
        WinCelebrationStore.setActiveUser(getApplication(), null)
        viewModelScope.launch {
            // Keep the in-memory token until the server logout call has used it.
            runCatching { sessionVault.clearAll() }
            runCatching { preferencesStore.clearSession() }
            if (RoyalClubApiConfig.isConfigured) {
                runCatching { repository.logout(refreshToken) }
            }
            if (NetworkClientFactory.currentAccessToken() == accessToken) {
                NetworkClientFactory.clearAllTokens()
            }
        }
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isAuthenticated = false,
                hasPersistedUnlockSession = false,
                pendingQuickUnlock = false,
                pendingMpinVerify = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured
            )
        }
    }

    fun signOut() {
        val refreshToken = NetworkClientFactory.currentRefreshToken()
        val accessToken = NetworkClientFactory.currentAccessToken()
        dashboardRefreshJob?.cancel()
        dashboardAutoRefreshJob?.cancel()
        supportUnreadPollJob?.cancel()
        autoSyncRingJob?.cancel()
        autoSyncDoneOnce = false
        adminRefreshJob?.cancel()
        otpCooldownJob?.cancel()
        resetOtpCooldownJob?.cancel()
        mpinResetOtpCooldownJob?.cancel()
        pendingRetryAction = null
        backendFinanceLoaded = false
        stopFirestoreListenersBeforeSignOut()
        WinCelebrationStore.setActiveUser(getApplication(), null)
        viewModelScope.launch {
            // Local session goes first; the in-memory token stays only until the
            // server logout call has revoked the session there.
            runCatching { sessionVault.clearAll() }
            runCatching { preferencesStore.clearSession() }
            if (RoyalClubApiConfig.isConfigured) {
                runCatching { repository.logout(refreshToken) }
            }
            if (NetworkClientFactory.currentAccessToken() == accessToken) {
                NetworkClientFactory.clearAllTokens()
            }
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
                    badge = tr("LOGGED OUT"),
                    title = tr("Logged Out"),
                    message = tr("You have been logged out securely.")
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
        const val STATIC_SYNC_INTERVAL_MS = 60_000L
        const val STARTUP_SESSION_PROBE_TIMEOUT_MS = 2_500L
        val shortTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("hh:mm a", Locale.US)
        }
        val fullTimestampFormat = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale.US)
        }
    }
}
