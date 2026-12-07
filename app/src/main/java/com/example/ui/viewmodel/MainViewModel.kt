package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.fcm.FcmSyncBridge
import com.example.data.fcm.NotificationChannelHelper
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
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PayoutDetails
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserRole
import com.example.domain.model.WithdrawalRecord
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
import java.util.Date
import java.util.Locale

enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    ANNOUNCEMENT("Announcements"),
    SECURITY("Security")
}

data class RoyalClubUiState(
    val isSessionChecking: Boolean = true,
    val isAuthenticated: Boolean = false,
    val hasPersistedUnlockSession: Boolean = false,
    val pendingQuickUnlock: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isOnline: Boolean = true,
    val simulatedOfflineMode: Boolean = false,
    val activeError: ApiError? = null,
    val transientMessage: String? = null,
    val memberProfile: MemberProfile? = null,
    val announcements: List<AnnouncementItem> = emptyList(),
    val markets: List<MarketScheduleItem> = RoyalClubPreviewCatalog.previewMarkets,
    val walletBalance: Double = 0.0,
    val bidsReference: List<BidReferenceItem> = emptyList(),
    val passbookReference: List<PassbookReferenceItem> = emptyList(),
    val deposits: List<DepositRecord> = emptyList(),
    val withdrawals: List<WithdrawalRecord> = emptyList(),
    val payoutDetails: PayoutDetails = PayoutDetails(),
    val notifications: List<NotificationItem> = emptyList(),
    val notificationFilter: NotificationFilter = NotificationFilter.ALL,
    val supportTickets: List<SupportTicket> = emptyList(),
    val faqs: List<FaqItem> = RoyalClubPreviewCatalog.staticFaqs,
    val adminUsers: List<AdminUserRecord> = emptyList(),
    val adminAuditLogs: List<AdminAuditEntry> = emptyList(),
    val preferences: AccountPreferences = AccountPreferences(),
    val lastSyncedLabel: String = "Not synced yet",
    val backendConfigured: Boolean = RoyalClubApiConfig.isConfigured,
    val selectedPlayMarketId: String = RoyalClubPreviewCatalog.previewMarkets.firstOrNull()?.id.orEmpty(),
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
    val mpinLockedOut: Boolean = false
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
    private var otpCooldownJob: Job? = null
    private var resetOtpCooldownJob: Job? = null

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

    init {
        NotificationChannelHelper.ensureChannelsCreated(application)

        NetworkClientFactory.setTokensUpdatedListener { accessToken, refreshToken ->
            viewModelScope.launch {
                runCatching { sessionVault.updateMemberTokens(accessToken, refreshToken) }
            }
        }

        viewModelScope.launch {
            NetworkClientFactory.sessionExpiredEvents.collect { reason ->
                if (_state.value.isAuthenticated || _state.value.hasPersistedUnlockSession) {
                    forceSessionExpiredLogout(reason)
                }
            }
        }

        viewModelScope.launch {
            restorePersistedSession()
        }

        viewModelScope.launch {
            FcmSyncBridge.latestToken.collect { token ->
                try {
                    preferencesStore.updateFcmToken(token)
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

        viewModelScope.launch {
            FcmSyncBridge.incomingNotifications.collect { incoming ->
                try {
                    if (_state.value.isAuthenticated) {
                        _state.update { current ->
                            current.copy(notifications = listOf(incoming) + current.notifications)
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(VIEWMODEL_TAG, "FCM notification receive error: ${t.message}")
                }
            }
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
            val firebaseUser = safeFirebaseUser(getApplication())
            if (RoyalClubApiConfig.isConfigured && (!stored.accessToken.isNullOrBlank() || !stored.refreshToken.isNullOrBlank())) {
                NetworkClientFactory.setAuthToken(stored.accessToken, stored.refreshToken)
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
                                mpinFailedAttempts = stored.mpinFailedAttempts,
                                mpinLockedOut = stored.mpinLockedOut,
                                lastSyncedLabel = "Session Restored"
                            )
                        }
                        if (!hasLock) {
                            refreshDashboardData()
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
        _state.update { it.copy(activeError = null) }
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
        viewModelScope.launch {
            sessionVault.saveMemberSession(
                accessToken = "",
                refreshToken = "",
                authProvider = "GOOGLE_FIREBASE",
                userId = uid,
                member = initialProfile
            )
            preferencesStore.updateLastMemberId(initialProfile.memberId)
        }
        firestoreSyncJob = viewModelScope.launch {
            val initResult = firestoreRepo.ensureUserAccountInitialized(user)
            initResult.onFailure { err ->
                _state.update {
                    it.copy(
                        activeError = ApiError.ServerError(
                            500,
                            err.unwrapFirestoreMessage("Unable to initialize Cloud Firestore account.")
                        )
                    )
                }
            }

            launch {
                firestoreRepo.observeUserAccount(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync account") }
                    .collect { doc ->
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
                    }
            }
            launch {
                firestoreRepo.observeBids(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync bids") }
                    .collect { bids ->
                        _state.update { it.copy(bidsReference = bids) }
                    }
            }
            launch {
                firestoreRepo.observePassbook(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync passbook") }
                    .collect { entries ->
                        _state.update { it.copy(passbookReference = entries) }
                    }
            }
            launch {
                firestoreRepo.observeDeposits(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync deposits") }
                    .collect { items ->
                        _state.update { it.copy(deposits = items) }
                    }
            }
            launch {
                firestoreRepo.observeWithdrawals(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync withdrawals") }
                    .collect { items ->
                        _state.update { it.copy(withdrawals = items) }
                    }
            }
            launch {
                firestoreRepo.observeSupportTickets(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync support tickets") }
                    .collect { items ->
                        _state.update { it.copy(supportTickets = items) }
                    }
            }
            launch {
                firestoreRepo.observeNotifications(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync notifications") }
                    .collect { items ->
                        _state.update { it.copy(notifications = items) }
                    }
            }
            launch {
                firestoreRepo.observeMarkets(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync markets") }
                    .collect { items ->
                        if (items.isNotEmpty()) {
                            _state.update { it.copy(markets = items) }
                        }
                    }
            }
            launch {
                firestoreRepo.observeAnnouncements(uid)
                    .catch { err -> handleFlowFailure(err, "Failed to sync announcements") }
                    .collect { items ->
                        _state.update { it.copy(announcements = items) }
                    }
            }
        }
    }

    private fun handleFlowFailure(error: Throwable, fallback: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (safeFirebaseUser(getApplication()) == null) return
        val root = firestoreError ?: error
        _state.update {
            it.copy(activeError = ApiError.ServerError(500, root.unwrapFirestoreMessage(fallback)))
        }
    }

    fun reportGoogleAuthError(message: String) {
        _state.update {
            it.copy(isLoading = false, activeError = ApiError.Unauthorized(message))
        }
    }

    fun stopFirestoreListenersBeforeSignOut() {
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
    }

    fun signInWithEmail(identifier: String, password: String, onAuthenticated: () -> Unit) {
        val validationError = AuthInputValidator.validateLogin(identifier, password)
        if (validationError != null) {
            _state.update { it.copy(activeError = ApiError.ValidationError(validationError)) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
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
                    onAuthenticated()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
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
        viewModelScope.launch {
            val usersRes = repository.adminFetchUsers()
            val auditRes = repository.adminFetchAuditLogs()
            _state.update { current ->
                current.copy(
                    adminUsers = (usersRes as? ApiResult.Success)?.data ?: current.adminUsers,
                    adminAuditLogs = (auditRes as? ApiResult.Success)?.data ?: current.adminAuditLogs
                )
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
            _state.update { it.copy(activeError = ApiError.ValidationError(errorMsg)) }
            return
        }

        val cleanName = AuthInputValidator.normalizeFullName(fullName)
        val cleanPhone = AuthInputValidator.normalizePhoneForApi(phone)
        val cleanEmail = AuthInputValidator.normalizeOptionalEmail(email).orEmpty()
        val cleanUsername = AuthInputValidator.normalizeOptionalUsername(username).orEmpty()
        val cleanReferral = AuthInputValidator.normalizeOptionalReferralCode(referralCode)
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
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
                    if (session.accessToken.isNotBlank() && !session.requiresOtp) {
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
                                transientMessage = "Account created. Welcome to ROYAL CLUB PRO!"
                            )
                        }
                        refreshDashboardData()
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
                        }
                        startOtpCooldown(cleanPhone)
                        _state.update {
                            it.copy(
                                isLoading = false,
                                memberProfile = session.member,
                                transientMessage = "Account registered. Verify the OTP sent to $cleanPhone."
                            )
                        }
                        onOtpRequired(cleanPhone)
                    }
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestPhoneOtp(countryCode: String, phone: String, onOtpSent: (String) -> Unit) {
        if (_state.value.otpCooldownSeconds > 0) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(
                        "Please wait ${_state.value.otpCooldownSeconds}s before requesting another OTP."
                    )
                )
            }
            return
        }
        val phoneErr = AuthInputValidator.validatePhone(phone)
        if (phoneErr != null) {
            _state.update { it.copy(activeError = ApiError.ValidationError(phoneErr)) }
            return
        }
        val digits = phone.filter(Char::isDigit)
        val fullContact = if (countryCode.isBlank()) phone.trim() else "$countryCode $digits"

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.requestPhoneOtp(countryCode, digits)) {
                is ApiResult.Success -> {
                    startOtpCooldown(fullContact)
                    _state.update {
                        it.copy(isLoading = false, transientMessage = res.data)
                    }
                    onOtpSent(fullContact)
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun verifyOtp(contact: String, otpCode: String, flowType: String, onVerified: () -> Unit) {
        val otpErr = AuthInputValidator.validateOtp(otpCode)
        if (otpErr != null) {
            _state.update { it.copy(activeError = ApiError.ValidationError(otpErr)) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.verifyOtp(contact.trim(), otpCode.trim(), flowType)) {
                is ApiResult.Success -> {
                    val session = res.data
                    otpCooldownJob?.cancel()
                    sessionVault.saveMemberSession(
                        accessToken = session.accessToken,
                        refreshToken = session.refreshToken,
                        authProvider = "BACKEND_OTP",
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
                            otpCooldownSeconds = 0,
                            otpSentContact = null,
                            mpinFailedAttempts = 0,
                            mpinLockedOut = false
                        )
                    }
                    refreshDashboardData()
                    onVerified()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun requestPasswordResetOtp(contact: String) {
        if (_state.value.resetOtpCooldownSeconds > 0) {
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(
                        "Wait ${_state.value.resetOtpCooldownSeconds}s before requesting another reset code."
                    )
                )
            }
            return
        }
        val clean = contact.trim()
        if (AuthInputValidator.validatePhone(clean) != null && !clean.contains("@")) {
            _state.update {
                it.copy(activeError = ApiError.ValidationError("Enter a valid registered phone number or email address."))
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.requestPasswordReset(clean)) {
                is ApiResult.Success -> {
                    startResetOtpCooldown(clean)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpSentContact = clean,
                            transientMessage = res.data
                        )
                    }
                    _authActionSuccessEvent.value = res.data
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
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
            _state.update { it.copy(activeError = ApiError.ValidationError(errorMsg)) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.resetPassword(phoneOrEmail.trim(), otp.trim(), newPassword)) {
                is ApiResult.Success -> {
                    resetOtpCooldownJob?.cancel()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetOtpCooldownSeconds = 0,
                            resetOtpSentContact = null,
                            transientMessage = res.data
                        )
                    }
                    _authActionSuccessEvent.value = res.data
                    onResetSuccess()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun submitMpin(mpin: String, isSetupMode: Boolean, onSuccess: () -> Unit) {
        val mpinErr = AuthInputValidator.validateMpin(mpin)
        if (mpinErr != null) {
            _state.update { it.copy(activeError = ApiError.ValidationError(mpinErr)) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            val stored = sessionVault.readSession()
            val firebaseUser = safeFirebaseUser(getApplication())
            val resolvedUserId = firebaseUser?.uid
                ?: _state.value.memberProfile?.memberId
                ?: stored.sessionUserId

            if (isSetupMode) {
                if (!_state.value.isAuthenticated || resolvedUserId.isNullOrBlank()) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = ApiError.Unauthorized("Sign in with an active account before configuring MPIN.")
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
                                    transientMessage = res.data
                                )
                            }
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            _state.update { it.copy(isLoading = false, activeError = res.error) }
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
                            transientMessage = "4-digit MPIN encrypted & bound to your account."
                        )
                    }
                    onSuccess()
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            activeError = ApiError.BackendNotConfigured(
                                "Live backend URL is required to update MPIN for backend accounts."
                            )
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
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            if (res.error is ApiError.Unauthorized || res.error is ApiError.ValidationError) {
                                handleMpinVerificationFailure(res.error)
                            } else {
                                _state.update { it.copy(isLoading = false, activeError = res.error) }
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
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    activeError = ApiError.ValidationError(
                                        "MPIN is not set for this account yet. Sign in and configure MPIN in Settings."
                                    )
                                )
                            }
                        }
                        is MpinVerifyOutcome.Invalid -> {
                            val used = MpinSecurityHasher.MAX_FAILED_ATTEMPTS - outcome.remainingAttempts
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    mpinFailedAttempts = used,
                                    activeError = ApiError.Unauthorized(
                                        "Incorrect MPIN. ${outcome.remainingAttempts} attempt(s) remaining before lock."
                                    )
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
                _state.update {
                    it.copy(
                        isLoading = false,
                        mpinFailedAttempts = used,
                        activeError = ApiError.Unauthorized(
                            "$baseMsg (${outcome.remainingAttempts} attempt(s) remaining)"
                        )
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
        _state.update {
            RoyalClubUiState(
                isSessionChecking = false,
                isOnline = networkMonitor.isOnline.value,
                backendConfigured = RoyalClubApiConfig.isConfigured,
                mpinFailedAttempts = MpinSecurityHasher.MAX_FAILED_ATTEMPTS,
                mpinLockedOut = true,
                activeError = ApiError.Unauthorized(
                    "MPIN locked after ${MpinSecurityHasher.MAX_FAILED_ATTEMPTS} failed attempts. Please sign in with Password or Phone OTP."
                )
            )
        }
    }

    fun onBiometricHardwareSuccess(onUnlocked: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            val stored = sessionVault.readSession()
            val firebaseUser = safeFirebaseUser(getApplication())
            if (stored.mpinLockedOut || _state.value.mpinLockedOut) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        activeError = ApiError.Unauthorized("Quick unlock is locked. Please sign in with your primary credentials.")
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
                        onUnlocked()
                    }
                    is ApiResult.Error -> {
                        _state.update { it.copy(isLoading = false, activeError = profileRes.error) }
                    }
                    is ApiResult.Loading -> Unit
                }
            } else if (firebaseUser != null) {
                _state.update { it.copy(isLoading = false, pendingQuickUnlock = false) }
                onGoogleFirebaseAuthenticated(firebaseUser, forceUnlock = true)
                onUnlocked()
            } else {
                _state.update {
                    it.copy(
                        isLoading = false,
                        hasPersistedUnlockSession = false,
                        activeError = ApiError.Unauthorized(
                            "No active session is linked on this device. Sign in with Password or Phone OTP first."
                        )
                    )
                }
            }
        }
    }

    fun refreshDashboardData() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, activeError = null) }
            val online = networkMonitor.refreshConnectivity() && !_state.value.simulatedOfflineMode
            if (!online) {
                _state.update {
                    it.copy(isRefreshing = false, activeError = ApiError.NetworkOffline)
                }
                return@launch
            }

            if (!RoyalClubApiConfig.isConfigured) {
                val nowTime = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                _state.update {
                    it.copy(
                        isRefreshing = false,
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

            val profileRes = if (NetworkClientFactory.hasActiveToken()) {
                repository.fetchProfile()
            } else {
                null
            }
            val annRes = repository.fetchAnnouncements()
            val notifRes = repository.fetchNotifications()
            val marketsRes = repository.fetchMarkets()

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
                    is ApiResult.Loading -> current.notifications
                }
                val nextMarkets = when (marketsRes) {
                    is ApiResult.Success -> if (marketsRes.data.isNotEmpty()) marketsRes.data else current.markets
                    is ApiResult.Error -> current.markets
                    is ApiResult.Loading -> current.markets
                }

                current.copy(
                    isRefreshing = false,
                    memberProfile = nextProfile,
                    walletBalance = nextWalletBalance,
                    announcements = nextAnns,
                    notifications = nextNotifs,
                    markets = nextMarkets,
                    activeError = error,
                    lastSyncedLabel = if (error == null) "Live Synced" else current.lastSyncedLabel
                )
            }
        }
    }

    fun updateProfileDetails(fullName: String, email: String, phone: String) {
        if (fullName.isBlank() || (email.isNotBlank() && !email.contains("@"))) {
            _state.update {
                it.copy(activeError = ApiError.ValidationError("Enter a valid name and email address."))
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
                    transientMessage = "Profile synced to Cloud Firestore."
                )
            }
            viewModelScope.launch {
                firestoreRepo.updateProfileDetails(activeFirebaseUid, fullName, email, phone)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to update profile")))
                        }
                    }
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
            when (val res = repository.updateProfile(fullName.trim(), email.trim(), phone.trim())) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            memberProfile = res.data,
                            transientMessage = "Profile saved."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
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
            _state.update {
                it.copy(
                    activeError = ApiError.ValidationError(
                        "Please enter a subject and at least 10 characters describing your request."
                    )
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
                    transientMessage = "Support ticket ${ticket.id} synced to Cloud Firestore."
                )
            }
            viewModelScope.launch {
                firestoreRepo.createSupportTicket(activeFirebaseUid, ticket)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to submit ticket")))
                        }
                    }
            }
            onSubmitted()
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, activeError = null) }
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
                            transientMessage = "Support ticket ${res.data.id} submitted."
                        )
                    }
                    onSubmitted()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, activeError = res.error) }
                }
                is ApiResult.Loading -> Unit
            }
        }
    }

    fun adminUpdateMarketSchedule(marketId: String, resultDisplay: String, isOpen: Boolean) {
        if (!_state.value.isAdminAuthenticated) {
            _state.update {
                it.copy(activeError = ApiError.Forbidden("Administrator login required."))
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.adminUpdateMarket(marketId, resultDisplay, isOpen)) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            markets = current.markets.map { if (it.id == marketId) res.data else it },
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

    fun placeBids(
        market: MarketScheduleItem,
        mode: GameModeInfo,
        session: String,
        bids: List<DraftBidItem>,
        onSuccess: () -> Unit
    ) {
        if (!_state.value.isAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Unauthorized("Sign in to place bids.")) }
            return
        }
        if (!market.isOpen) {
            _state.update { it.copy(activeError = ApiError.ValidationError("${market.marketName} is currently closed.")) }
            return
        }
        if (bids.isEmpty()) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Add at least one number selection before placing a bid.")) }
            return
        }
        val totalCost = bids.sumOf { it.amount }.toDouble()
        val currentBalance = _state.value.walletBalance
        if (totalCost > currentBalance) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Insufficient wallet balance for ₹${totalCost.toInt()} total stake.")) }
            return
        }
        val stamp = currentTimestampLabel()
        var runningBalance = currentBalance
        val newBids = mutableListOf<BidReferenceItem>()
        val newPassbook = mutableListOf<PassbookReferenceItem>()
        bids.forEachIndexed { idx, item ->
            val before = runningBalance
            val after = before - item.amount
            runningBalance = after
            val bidId = "BID-${System.currentTimeMillis().toString().takeLast(6)}$idx"
            val txnId = "TXN-${System.currentTimeMillis().toString().takeLast(6)}$idx"
            newBids += BidReferenceItem(
                id = bidId,
                marketName = market.marketName,
                sessionLabel = session.uppercase(),
                referenceValue = item.number,
                dateLabel = stamp,
                statusLabel = "PLACED",
                gameType = "${mode.name} (${item.typeLabel})",
                numberValue = item.number,
                amount = item.amount.toDouble(),
                multiplier = item.multiplier
            )
            newPassbook += PassbookReferenceItem(
                id = txnId,
                title = "Bid",
                referenceCode = txnId,
                dateTimeLabel = stamp,
                categoryLabel = "DEBIT",
                transactionType = "BID PLACED",
                gameType = mode.name,
                session = session.uppercase(),
                numberValue = item.number,
                isDebit = true,
                amount = item.amount.toDouble(),
                balanceBefore = before,
                balanceAfter = after
            )
        }
        _state.update { current ->
            current.copy(
                walletBalance = runningBalance,
                memberProfile = current.memberProfile?.copy(
                    referenceBadgeValue = formatBalanceRaw(runningBalance)
                ),
                bidsReference = newBids.reversed() + current.bidsReference,
                passbookReference = newPassbook.reversed() + current.passbookReference,
                transientMessage = "${bids.size} bid(s) placed on ${market.marketName} • ₹${totalCost.toInt()}"
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordBidsAndPassbook(activeFirebaseUid, runningBalance, newBids, newPassbook)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync bids")))
                        }
                    }
            }
        }
        onSuccess()
    }

    fun repeatLatestBid() {
        if (!_state.value.isAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Unauthorized("Sign in to repeat bids.")) }
            return
        }
        val latest = _state.value.bidsReference.firstOrNull()
        if (latest == null) {
            _state.update { it.copy(transientMessage = "No previous bid available to repeat.") }
            return
        }
        val currentBalance = _state.value.walletBalance
        if (latest.amount > currentBalance) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Insufficient balance to repeat bid.")) }
            return
        }
        val stamp = currentTimestampLabel()
        val after = currentBalance - latest.amount
        val bidId = "BID-${System.currentTimeMillis().toString().takeLast(7)}"
        val txnId = "TXN-${System.currentTimeMillis().toString().takeLast(7)}"
        val repeated = latest.copy(
            id = bidId,
            dateLabel = stamp,
            statusLabel = "PLACED"
        )
        val ledger = PassbookReferenceItem(
            id = txnId,
            title = "Bid Repeat",
            referenceCode = txnId,
            dateTimeLabel = stamp,
            categoryLabel = "DEBIT",
            transactionType = "BID REPEAT",
            gameType = latest.gameType,
            session = latest.sessionLabel,
            numberValue = latest.numberValue,
            isDebit = true,
            amount = latest.amount,
            balanceBefore = currentBalance,
            balanceAfter = after
        )
        _state.update { current ->
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                bidsReference = listOf(repeated) + current.bidsReference,
                passbookReference = listOf(ledger) + current.passbookReference,
                transientMessage = "Repeated ${latest.marketName} (${latest.numberValue}) • ₹${latest.amount.toInt()}"
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordBidsAndPassbook(activeFirebaseUid, after, listOf(repeated), listOf(ledger))
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync repeated bid")))
                        }
                    }
            }
        }
    }

    fun addFunds(amount: Double, method: String) {
        if (!_state.value.isAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Unauthorized("Sign in to manage funds.")) }
            return
        }
        if (amount < 10.0) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Enter at least ₹10 top-up amount.")) }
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
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                deposits = listOf(dep) + current.deposits,
                passbookReference = listOf(ledger) + current.passbookReference,
                transientMessage = "₹${amount.toInt()} added via $method."
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordDeposit(activeFirebaseUid, after, dep, ledger)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync deposit")))
                        }
                    }
            }
        }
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
            _state.update { it.copy(activeError = ApiError.ValidationError("Provide a UPI ID / mobile number or bank account.")) }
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
                transientMessage = "Payout details saved securely."
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.updatePayoutDetails(activeFirebaseUid, details)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to save payout details")))
                        }
                    }
            }
        }
    }

    fun requestWithdrawal(amount: Double, destination: String) {
        if (!_state.value.isAuthenticated) {
            _state.update { it.copy(activeError = ApiError.Unauthorized("Sign in to request withdrawals.")) }
            return
        }
        if (amount < 100.0) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Minimum withdrawal amount is ₹100.")) }
            return
        }
        val dest = destination.trim().ifBlank { _state.value.payoutDetails.upiIdOrPhone }
        if (dest.isBlank()) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Enter a valid UPI ID, mobile number, or bank account.")) }
            return
        }
        val before = _state.value.walletBalance
        if (amount > before) {
            _state.update { it.copy(activeError = ApiError.ValidationError("Withdrawal amount exceeds current balance.")) }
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
            gameType = "Payout",
            session = "WALLET",
            numberValue = wdrId,
            isDebit = true,
            amount = amount,
            balanceBefore = before,
            balanceAfter = after
        )
        _state.update { current ->
            current.copy(
                walletBalance = after,
                memberProfile = current.memberProfile?.copy(referenceBadgeValue = formatBalanceRaw(after)),
                withdrawals = listOf(record) + current.withdrawals,
                passbookReference = listOf(ledger) + current.passbookReference,
                transientMessage = "Withdrawal request $wdrId submitted for ₹${amount.toInt()}."
            )
        }
        val activeFirebaseUid = safeFirebaseUser(getApplication())?.uid
        if (activeFirebaseUid != null) {
            viewModelScope.launch {
                firestoreRepo.recordWithdrawal(activeFirebaseUid, after, record, ledger)
                    .onFailure { err ->
                        _state.update {
                            it.copy(activeError = ApiError.ServerError(500, err.unwrapFirestoreMessage("Failed to sync withdrawal")))
                        }
                    }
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
        val fmt = SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale.US)
        return fmt.format(Date())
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
        otpCooldownJob?.cancel()
        resetOtpCooldownJob?.cancel()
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
                transientMessage = "Signed out securely."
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
    }
}
