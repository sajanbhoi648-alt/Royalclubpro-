package com.example.data.repository

import android.util.Log
import com.example.data.network.NetworkMonitor
import com.example.data.remote.AdminAnnouncementPatchDto
import com.example.data.remote.AdminAnnouncementRequestDto
import com.example.data.remote.AdminBulkSettleRequestDto
import com.example.data.remote.AdminCreateMarketRequestDto
import com.example.data.remote.AdminLoginRequestDto
import com.example.data.remote.AdminPaymentGatewayPatchDto
import com.example.data.remote.AdminPaymentGatewayRequestDto
import com.example.data.remote.AdminMarketUpdateDto
import com.example.data.remote.AdminNotificationBroadcastDto
import com.example.data.remote.AdminReorderMarketsRequestDto
import com.example.data.remote.AdminReviewFinanceRequestDto
import com.example.data.remote.AdminSettleBidRequestDto
import com.example.data.remote.AdminTicketUpdateRequestDto
import com.example.data.remote.AdminUpdateChartsRequestDto
import com.example.data.remote.AdminUserStatusUpdateDto
import com.example.data.remote.AdminWalletAdjustRequestDto
import com.example.data.remote.ChartRowInputDto
import com.example.data.remote.CreateDepositRequestDto
import com.example.data.remote.CreatePaymentOrderRequestDto
import com.example.data.remote.CreateWithdrawalRequestDto
import com.example.data.remote.EmailLoginRequestDto
import com.example.data.remote.FcmTokenSyncDto
import com.example.data.remote.RenflairSmsConfig
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.OtpAuthRequestDto
import com.example.data.remote.OtpSessionManager
import com.example.data.remote.OtpSessionVerifyResult
import com.example.data.remote.PayoutDetailsDto
import com.example.data.remote.PlaceBidLineDto
import com.example.data.remote.PlaceBidsRequestDto
import com.example.data.remote.RenflairResponseParser
import com.example.data.remote.RenflairSmsClient
import com.example.data.remote.RoyalClubApiService
import com.example.data.remote.SessionActionRequestDto
import com.example.data.remote.SignupRequestDto
import com.example.data.remote.SupportTicketRequestDto
import com.example.domain.model.AccountPreferences
import com.example.domain.model.AdminAuditEntry
import com.example.domain.model.AdminAuthSession
import com.example.domain.model.AdminBidRecord
import com.example.domain.model.AdminBulkSettleResult
import com.example.domain.model.AdminDashboardSummary
import com.example.domain.model.AdminDepositRecord
import com.example.domain.model.AdminPassbookRecord
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminProfile
import com.example.domain.model.AdminReferralOverview
import com.example.domain.model.AdminSupportTicketRecord
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.AdminWalletAdjustmentResult
import com.example.domain.model.AdminWithdrawalRecord
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.ApiError
import com.example.domain.model.ApiResult
import com.example.domain.model.AppRemoteConfig
import com.example.domain.model.AuthInputValidator
import com.example.domain.model.AuthSession
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.DepositRecord
import com.example.domain.model.DraftBidItem
import com.example.domain.model.FaqItem
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberBidPlacementBundle
import com.example.domain.model.MemberProfile
import com.example.domain.model.MemberWithdrawalBundle
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PaymentGatewayInput
import com.example.domain.model.PaymentGatewayOption
import com.example.domain.model.PaymentOrderResult
import com.example.domain.model.PayoutDetails
import com.example.domain.model.ReferralMemberStats
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.domain.model.WithdrawalRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

interface RoyalClubRepository {
    suspend fun loginWithEmail(identifier: String, password: String): ApiResult<AuthSession>
    suspend fun signup(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        referralCode: String?
    ): ApiResult<AuthSession>

    suspend fun requestPhoneOtp(countryCode: String, phoneNumber: String): ApiResult<String>
    suspend fun requestDirectRenflairOtp(phoneNumber: String): ApiResult<String>
    suspend fun verifyOtp(contact: String, otpCode: String, flowType: String): ApiResult<AuthSession>
    suspend fun requestPasswordReset(contact: String): ApiResult<String>
    suspend fun resetPassword(contact: String, otpCode: String, newPassword: String): ApiResult<String>
    suspend fun refreshSession(refreshToken: String): ApiResult<AuthSession>
    suspend fun logout(refreshToken: String?): ApiResult<Unit>
    suspend fun verifyMpin(mpin: String): ApiResult<AuthSession>
    suspend fun updateMpin(mpin: String): ApiResult<String>
    suspend fun fetchProfile(): ApiResult<MemberProfile>
    suspend fun fetchSessionSnapshot(): ApiResult<Pair<AuthSession, PayoutDetails?>>
    suspend fun updateProfile(fullName: String, email: String, phone: String): ApiResult<MemberProfile>
    suspend fun syncAccountSettings(preferences: AccountPreferences): ApiResult<Unit>
    suspend fun fetchAppConfig(): ApiResult<AppRemoteConfig>
    suspend fun savePayoutDetails(details: PayoutDetails): ApiResult<PayoutDetails>
    suspend fun fetchUserBids(): ApiResult<List<BidReferenceItem>>
    suspend fun placeMemberBids(
        marketId: String,
        marketName: String,
        sessionLabel: String,
        bids: List<DraftBidItem>
    ): ApiResult<MemberBidPlacementBundle>
    suspend fun fetchUserDeposits(): ApiResult<List<DepositRecord>>
    suspend fun createMemberDeposit(
        amount: Double,
        method: String,
        referenceCode: String = "",
        proofNote: String = ""
    ): ApiResult<DepositRecord>
    suspend fun fetchUserWithdrawals(): ApiResult<List<WithdrawalRecord>>
    suspend fun createMemberWithdrawal(
        amount: Double,
        method: String,
        destination: String
    ): ApiResult<MemberWithdrawalBundle>
    suspend fun fetchUserPassbook(): ApiResult<List<PassbookReferenceItem>>
    suspend fun fetchUserReferralStats(): ApiResult<ReferralMemberStats>
    suspend fun fetchAnnouncements(): ApiResult<List<AnnouncementItem>>
    suspend fun fetchMarkets(): ApiResult<List<MarketScheduleItem>>
    suspend fun fetchNotifications(): ApiResult<List<NotificationItem>>
    suspend fun markNotificationRead(id: String): ApiResult<Unit>
    suspend fun syncFcmToken(token: String, topics: List<String>): ApiResult<Unit>
    suspend fun submitSupportTicket(
        subject: String,
        category: SupportCategory,
        priority: TicketPriority,
        message: String
    ): ApiResult<SupportTicket>

    suspend fun fetchSupportTickets(): ApiResult<List<SupportTicket>>
    suspend fun adminLogin(adminEmail: String, password: String): ApiResult<AdminAuthSession>
    suspend fun adminLogout(): ApiResult<Unit>
    suspend fun adminFetchSummary(): ApiResult<AdminDashboardSummary>
    suspend fun adminFetchConfig(): ApiResult<AppRemoteConfig>
    suspend fun adminUpdateConfig(config: AppRemoteConfig): ApiResult<AppRemoteConfig>
    suspend fun adminFetchUsers(search: String = "", status: String = ""): ApiResult<List<AdminUserRecord>>
    suspend fun adminUpdateUserStatus(userId: String, status: String, reason: String = ""): ApiResult<AdminUserRecord>
    suspend fun adminAdjustUserWallet(userId: String, direction: String, amount: Double, reason: String): ApiResult<AdminWalletAdjustmentResult>
    suspend fun adminCreateMarket(
        marketName: String,
        openTime: String,
        closeTime: String,
        statusMode: String = "RUNNING_NOW",
        playEnabled: Boolean = true,
        isOpen: Boolean = true,
        sortOrder: Int = 99
    ): ApiResult<MarketScheduleItem>
    suspend fun adminReorderMarkets(orderedIds: List<String>): ApiResult<List<MarketScheduleItem>>
    suspend fun adminUpdateMarket(marketId: String, resultDisplay: String, isOpen: Boolean): ApiResult<MarketScheduleItem>
    suspend fun adminUpdateMarketFull(
        marketId: String,
        marketName: String? = null,
        openTime: String? = null,
        closeTime: String? = null,
        resultDisplay: String? = null,
        isOpen: Boolean? = null,
        statusMode: String? = null,
        playEnabled: Boolean? = null,
        sortOrder: Int? = null,
        syncToChart: Boolean? = null
    ): ApiResult<MarketScheduleItem>
    suspend fun adminUpdateMarketCharts(marketId: String, rows: List<Pair<String, String>>): ApiResult<MarketScheduleItem>
    suspend fun adminFetchBids(
        market: String = "",
        date: String = "",
        user: String = "",
        status: String = ""
    ): ApiResult<List<AdminBidRecord>>
    suspend fun adminSettleBid(bidId: String, outcome: String, payoutAmount: Double? = null): ApiResult<AdminBidRecord>
    suspend fun adminBulkSettleMarketBids(
        marketId: String,
        openPanna: String,
        jodi: String,
        closePanna: String,
        session: String = "ALL"
    ): ApiResult<AdminBulkSettleResult>
    suspend fun adminFetchDeposits(status: String = "", search: String = ""): ApiResult<List<AdminDepositRecord>>
    suspend fun adminReviewDeposit(depositId: String, action: String, adminNote: String = ""): ApiResult<AdminDepositRecord>
    suspend fun adminFetchWithdrawals(status: String = "", search: String = ""): ApiResult<List<AdminWithdrawalRecord>>
    suspend fun adminReviewWithdrawal(withdrawalId: String, action: String, adminNote: String = ""): ApiResult<AdminWithdrawalRecord>
    suspend fun adminFetchPassbook(type: String = "", search: String = ""): ApiResult<List<AdminPassbookRecord>>
    suspend fun adminFetchReferrals(): ApiResult<AdminReferralOverview>
    suspend fun adminFetchSupportTickets(): ApiResult<List<AdminSupportTicketRecord>>
    suspend fun adminUpdateSupportTicket(ticketId: String, status: String? = null, adminReply: String? = null): ApiResult<AdminSupportTicketRecord>
    suspend fun adminCreateAnnouncement(title: String, summary: String, badge: String): ApiResult<AnnouncementItem>
    suspend fun adminUpdateAnnouncement(
        announcementId: String,
        isPinned: Boolean? = null,
        title: String? = null,
        summary: String? = null,
        badge: String? = null
    ): ApiResult<AnnouncementItem>
    suspend fun adminDeleteAnnouncement(announcementId: String): ApiResult<Unit>
    suspend fun adminBroadcastNotification(title: String, body: String, category: NotificationCategory): ApiResult<String>
    suspend fun adminFetchAuditLogs(): ApiResult<List<AdminAuditEntry>>

    // UPI payment gateway
    suspend fun fetchPaymentGateways(): ApiResult<List<PaymentGatewayOption>>
    suspend fun createPaymentOrder(amount: Double, gatewayId: String = ""): ApiResult<PaymentOrderResult>
    suspend fun syncPaymentOrder(orderId: String): ApiResult<PaymentOrderResult>
    suspend fun adminFetchPaymentGateways(): ApiResult<List<AdminPaymentGateway>>
    suspend fun adminCreatePaymentGateway(input: PaymentGatewayInput): ApiResult<AdminPaymentGateway>
    suspend fun adminSetPaymentGatewayActive(gatewayId: String, isActive: Boolean): ApiResult<AdminPaymentGateway>
    suspend fun adminDeletePaymentGateway(gatewayId: String): ApiResult<Unit>
}

object HttpErrorMapper {
    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }
    private val htmlTagRegex = Regex("<[^>]+>")
    private val whitespaceRegex = Regex("\\s+")

    fun extractServerMessage(rawErrorBody: String?): String? {
        val trimmed = rawErrorBody?.trim()
        if (trimmed.isNullOrEmpty()) return null
        return try {
            val obj = lenientJson.parseToJsonElement(trimmed).jsonObject
            val primary = listOf("message", "msg", "error", "detail", "reason")
                .firstNotNullOfOrNull { key ->
                    obj[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                }
            val extra = listOf("detail", "hint", "error_description", "error_code", "code")
                .firstNotNullOfOrNull { key ->
                    obj[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf {
                        it.isNotEmpty() && !it.equals(primary, ignoreCase = true)
                    }
                }
            when {
                primary != null && extra != null -> "$primary ($extra)"
                primary != null -> primary
                extra != null -> extra
                else -> null
            }
        } catch (_: Exception) {
            val plain = trimmed
                .replace(htmlTagRegex, " ")
                .replace(whitespaceRegex, " ")
                .trim()
            plain.takeIf { it.isNotEmpty() }?.take(220)
        }
    }

    fun mapHttpFailure(
        code: Int,
        rawErrorBody: String?,
        fallbackMessage: String,
        endpoint: String? = null,
        requestId: String? = null
    ): ApiError {
        val serverMsg = extractServerMessage(rawErrorBody)?.trim()
        val rawSnippet = rawErrorBody
            ?.replace(whitespaceRegex, " ")
            ?.trim()
            ?.take(220)
            ?.takeIf { it.isNotEmpty() }

        return when (code) {
            400, 422 -> ApiError.ValidationError(
                serverMsg ?: "Invalid details submitted. Please review and try again."
            )
            401 -> ApiError.Unauthorized(
                serverMsg ?: "Invalid credentials or expired session."
            )
            403 -> ApiError.Forbidden(
                serverMsg ?: "Access denied. Required permissions are missing."
            )
            409 -> ApiError.ValidationError(
                serverMsg ?: "An account with this phone number, username, or email already exists."
            )
            423 -> ApiError.Unauthorized(
                serverMsg ?: "Account temporarily locked due to repeated failed attempts."
            )
            429 -> ApiError.ServerError(
                429,
                serverMsg ?: "Too many requests. Please wait before trying again."
            )
            else -> {
                val baseMsg = serverMsg ?: fallbackMessage.ifBlank { "Server request failed ($code)." }
                val diagnosticParts = buildList {
                    if (!endpoint.isNullOrBlank()) add(endpoint)
                    add("HTTP $code")
                    if (!requestId.isNullOrBlank()) add("ID: $requestId")
                    if (rawSnippet != null && !rawSnippet.equals(baseMsg, ignoreCase = true)) {
                        add("Body: $rawSnippet")
                    }
                }
                val finalMessage = if (code >= 500 && (!endpoint.isNullOrBlank() || !requestId.isNullOrBlank() || rawSnippet != null)) {
                    "$baseMsg\n[${diagnosticParts.joinToString(" • ")}]"
                } else {
                    baseMsg
                }
                ApiError.ServerError(code, finalMessage)
            }
        }
    }
}

class BackendRoyalClubRepository(
    private val networkMonitor: NetworkMonitor,
    private val apiProvider: () -> RoyalClubApiService? = { NetworkClientFactory.createApiService() },
    private val renflairSmsClient: RenflairSmsClient = RenflairSmsClient(),
    private val otpSessionManager: OtpSessionManager = OtpSessionManager()
) : RoyalClubRepository {

    companion object {
        private const val LOG_TAG = "RoyalClubApi"
    }

    var simulateOffline: Boolean = false

    private fun safeLogDebug(message: String) {
        try {
            Log.d(LOG_TAG, message)
        } catch (_: Throwable) {
            // Ignored on pure JVM unit tests without Android Looper/Log stub
        }
    }

    private fun safeLogError(message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) {
                Log.e(LOG_TAG, message, throwable)
            } else {
                Log.e(LOG_TAG, message)
            }
        } catch (_: Throwable) {
            // Ignored on pure JVM unit tests without Android Looper/Log stub
        }
    }

    private suspend fun <T> executeBackendCall(
        isProtectedEndpoint: Boolean = true,
        call: suspend (RoyalClubApiService) -> Response<T>
    ): ApiResult<T> {
        if (simulateOffline) {
            return ApiResult.Error(ApiError.NetworkOffline)
        }
        // Keep the UI connectivity flag fresh, but never block the request on it: a stale or
        // conservative reading must not turn a working connection into "You appear to be offline".
        // A genuinely unreachable server is mapped to [ApiError.NetworkOffline] below.
        networkMonitor.refreshConnectivity()
        val api = apiProvider()
            ?: return ApiResult.Error(
                ApiError.BackendNotConfigured(
                    "Authentication server URL (ROYAL_CLUB_API_BASE_URL) is not configured."
                )
            )

        return try {
            val response = call(api)
            val rawRequest = response.raw().request
            val endpointLabel = "${rawRequest.method} ${rawRequest.url.encodedPath}"
            val requestId = response.headers()["rndr-id"]
                ?: response.headers()["x-request-id"]
                ?: response.headers()["cf-ray"]

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    safeLogError("HTTP ${response.code()} on $endpointLabel returned empty body")
                    ApiResult.Error(ApiError.ServerError(response.code(), "Empty server response."))
                }
            } else {
            val rawErr = withContext(Dispatchers.IO) {
                try {
                    response.errorBody()?.string()
                } catch (_: Exception) {
                    null
                }
            }
            safeLogError(
                "HTTP ${response.code()} on $endpointLabel | reqId=${requestId ?: "none"} | body=${rawErr ?: "<empty>"}"
            )
            val mapped = withContext(Dispatchers.Default) {
                HttpErrorMapper.mapHttpFailure(
                    code = response.code(),
                    rawErrorBody = rawErr,
                    fallbackMessage = response.message(),
                    endpoint = endpointLabel,
                    requestId = requestId
                )
            }
            if (response.code() == 401 && isProtectedEndpoint) {
                val msg = (mapped as? ApiError.Unauthorized)?.message
                    ?: "Session expired. Please sign in again."
                if (rawRequest.url.encodedPath.contains("/admin/")) {
                    NetworkClientFactory.notifyAdminSessionExpired(msg)
                } else {
                    NetworkClientFactory.notifySessionExpired(msg)
                }
            }
            ApiResult.Error(mapped)
        }
    } catch (e: SocketTimeoutException) {
        safeLogError("Request timed out", e)
        ApiResult.Error(ApiError.ServerError(504, "Server request timed out. Please check your connection and retry."))
    } catch (e: IOException) {
        safeLogError("Network I/O failure", e)
        // Only report "offline" when the device really has no usable network. Otherwise the
        // backend itself could not be reached (cold start, DNS, TLS), which is a different
        // problem and should tell the user to retry instead of blaming their connection.
        if (!networkMonitor.refreshConnectivity()) {
            ApiResult.Error(ApiError.NetworkOffline)
        } else {
            ApiResult.Error(
                ApiError.ServerError(
                    0,
                    "Could not reach the ROYAL CLUB PRO server. Check your internet connection and tap Retry."
                )
            )
        }
    } catch (e: Exception) {
        safeLogError("Unexpected network failure", e)
        ApiResult.Error(ApiError.ServerError(500, e.localizedMessage ?: "Unexpected network error."))
    }
}

private suspend fun executeRawBackendCall(
    isProtectedEndpoint: Boolean = true,
    call: suspend (RoyalClubApiService) -> Response<ResponseBody>
): ApiResult<String> {
    return when (val res = executeBackendCall(isProtectedEndpoint = isProtectedEndpoint, call = call)) {
        is ApiResult.Success -> {
            val raw = withContext(Dispatchers.IO) {
                try {
                    res.data.string()
                } catch (_: Exception) {
                    ""
                }
            }
            ApiResult.Success(raw)
        }
        is ApiResult.Error -> res
        is ApiResult.Loading -> ApiResult.Loading
    }
}

override suspend fun loginWithEmail(identifier: String, password: String): ApiResult<AuthSession> {
    val cleanId = identifier.trim()
    val request = EmailLoginRequestDto(
        loginId = cleanId,
        password = password,
        phone = cleanId,
        username = cleanId
    )
    return when (
        val res = executeRawBackendCall(isProtectedEndpoint = false) {
            it.loginWithEmail(request)
        }
    ) {
        is ApiResult.Success -> {
            val session = withContext(Dispatchers.Default) {
                RenflairResponseParser.parseAuthSession(res.data, fallbackLoginId = cleanId)
            }
            if (session != null && session.accessToken.isNotBlank()) {
                NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                ApiResult.Success(session)
            } else {
                val serverMsg = withContext(Dispatchers.Default) {
                    RenflairResponseParser.extractMessage(res.data)
                } ?: "Authentication failed. Check your Login ID and password."
                ApiResult.Error(ApiError.Unauthorized(serverMsg))
            }
        }
        is ApiResult.Error -> res
        is ApiResult.Loading -> ApiResult.Loading
    }
}

override suspend fun signup(
    fullName: String,
    username: String,
    email: String,
    phone: String,
    password: String,
    referralCode: String?
): ApiResult<AuthSession> {
    val cleanName = AuthInputValidator.normalizeFullName(fullName)
    val cleanPhone = AuthInputValidator.normalizePhoneForApi(phone)
    val cleanUsername = AuthInputValidator.normalizeOptionalUsername(username)
    val cleanEmail = AuthInputValidator.normalizeOptionalEmail(email)
    val cleanReferral = AuthInputValidator.normalizeOptionalReferralCode(referralCode)

    val request = SignupRequestDto(
        fullName = cleanName,
        phone = cleanPhone,
        username = cleanUsername,
        email = cleanEmail,
        password = password,
        referralCode = cleanReferral
    )
    safeLogDebug(
        "POST signup.php | name_len=${cleanName.length}, phone=$cleanPhone, username=${cleanUsername ?: "<omitted>"}, email=${cleanEmail ?: "<omitted>"}, referral=${cleanReferral ?: "<omitted>"}"
    )
    return when (
        val res = executeRawBackendCall(isProtectedEndpoint = false) {
            it.signup(request)
        }
    ) {
        is ApiResult.Success -> {
            val session = withContext(Dispatchers.Default) {
                RenflairResponseParser.parseAuthSession(
                    res.data,
                    fallbackLoginId = cleanUsername ?: cleanPhone
                )
            }
            when {
                session != null && session.accessToken.isNotBlank() && !session.requiresOtp -> {
                    NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                    ApiResult.Success(session)
                }
                session != null && session.requiresOtp -> {
                    if (session.accessToken.isNotBlank()) {
                        NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                    }
                    ApiResult.Success(session)
                }
                else -> {
                    safeLogError("POST signup.php 2xx unparseable auth payload: ${res.data.take(300)}")
                    val serverMsg = withContext(Dispatchers.Default) {
                        RenflairResponseParser.extractMessage(res.data)
                    } ?: "Unable to create account with the provided details."
                    ApiResult.Error(ApiError.ValidationError(serverMsg))
                }
            }
        }
        is ApiResult.Error -> res
        is ApiResult.Loading -> ApiResult.Loading
    }
}

    private suspend fun sendViaRenflairDirect(phoneNumber: String): ApiResult<String> {
        if (simulateOffline) {
            return ApiResult.Error(ApiError.NetworkOffline)
        }
        // Keep the UI connectivity flag fresh, but never block the request on it: a stale or
        // conservative reading must not turn a working connection into "You appear to be offline".
        // A genuinely unreachable server is mapped to [ApiError.NetworkOffline] below.
        networkMonitor.refreshConnectivity()
        val cleanPhone = phoneNumber.trim()
        val (otp, targetPhone) = otpSessionManager.issueOtpForPhone(cleanPhone)
        return when (val sendRes = renflairSmsClient.sendOtpSms(phone = targetPhone, otp = otp)) {
            is ApiResult.Success -> ApiResult.Success("OTP Sent to : $targetPhone")
            is ApiResult.Error -> {
                otpSessionManager.clearChallenge(targetPhone)
                sendRes
            }
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun requestDirectRenflairOtp(phoneNumber: String): ApiResult<String> {
        return if (RenflairSmsConfig.isConfigured) {
            sendViaRenflairDirect(phoneNumber)
        } else {
            requestPhoneOtp("", phoneNumber)
        }
    }

    override suspend fun requestPhoneOtp(countryCode: String, phoneNumber: String): ApiResult<String> {
        val cleanPhone = phoneNumber.trim()
        val fullContact = if (countryCode.isBlank()) cleanPhone else "${countryCode.trim()}$cleanPhone"
        val request = OtpAuthRequestDto(
            action = "request_otp",
            countryCode = countryCode.ifBlank { null },
            phone = cleanPhone,
            contact = fullContact,
            flowType = "PHONE_LOGIN"
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    "OTP Sent to : $fullContact"
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: "OTP Sent to : $fullContact")
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Failed to request OTP."))
                }
            }
            is ApiResult.Error -> {
                val err = res.error
                val shouldTryDirectRenflair = err is ApiError.BackendNotConfigured ||
                    (err is ApiError.ServerError && (err.code == 503 || err.code == 404))
                if (shouldTryDirectRenflair && RenflairSmsConfig.isConfigured) {
                    sendViaRenflairDirect(fullContact)
                } else if (err is ApiError.ServerError && err.code == 503 && !RenflairSmsConfig.isConfigured) {
                    ApiResult.Error(
                        ApiError.BackendNotConfigured(
                            "SMS OTP delivery is not configured. Add RENFLAIR_API_KEY in AI Studio Secrets or enable OTP_PROVIDER=renflair on the backend."
                        )
                    )
                } else {
                    res
                }
            }
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyOtp(contact: String, otpCode: String, flowType: String): ApiResult<AuthSession> {
        val cleanContact = contact.trim()
        val cleanOtp = otpCode.trim()

        if (otpSessionManager.hasActiveChallenge(cleanContact)) {
            return when (val outcome = otpSessionManager.verifyOtp(cleanContact, cleanOtp)) {
                is OtpSessionVerifyResult.Matched -> {
                    val existingMember = if (NetworkClientFactory.hasActiveToken()) {
                        (fetchProfile() as? ApiResult.Success)?.data
                    } else {
                        null
                    }
                    val verifiedMember = (existingMember ?: MemberProfile(
                        memberId = "RCP-${outcome.phone.filter(Char::isDigit).takeLast(4).ifBlank { "OTP" }}",
                        fullName = "Verified Member",
                        email = "",
                        phone = outcome.phone,
                        tier = com.example.domain.model.MembershipTier.ROYAL_GOLD,
                        memberSince = "2026",
                        statusLabel = "Active Membership",
                        securityScore = 90,
                        isEmailVerified = false,
                        isPhoneVerified = true
                    )).copy(
                        phone = existingMember?.phone?.ifBlank { outcome.phone } ?: outcome.phone,
                        isPhoneVerified = true
                    )
                    ApiResult.Success(
                        AuthSession(
                            accessToken = "",
                            refreshToken = NetworkClientFactory.currentRefreshToken().orEmpty(),
                            member = verifiedMember,
                            requiresOtp = false
                        )
                    )
                }
                OtpSessionVerifyResult.IncorrectOtp ->
                    ApiResult.Error(ApiError.Unauthorized("Incorrect OTP Entered"))
                OtpSessionVerifyResult.ExpiredOrMissing ->
                    ApiResult.Error(ApiError.Unauthorized("OTP session expired. Please request a new OTP."))
                OtpSessionVerifyResult.TooManyAttempts ->
                    ApiResult.Error(
                        ApiError.ServerError(
                            429,
                            "Too many incorrect OTP attempts. Please request a new OTP."
                        )
                    )
            }
        }

        val request = OtpAuthRequestDto(
            action = "verify_otp",
            phone = cleanContact,
            contact = cleanContact,
            otp = cleanOtp,
            flowType = flowType
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val session = RenflairResponseParser.parseAuthSession(res.data, fallbackLoginId = cleanContact)
                if (session != null && session.accessToken.isNotBlank()) {
                    NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                    ApiResult.Success(
                        session.copy(
                            member = session.member.copy(isPhoneVerified = true)
                        )
                    )
                } else {
                    val serverMsg = RenflairResponseParser.extractMessage(res.data)
                        ?: "Incorrect OTP Entered"
                    ApiResult.Error(ApiError.Unauthorized(serverMsg))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun requestPasswordReset(contact: String): ApiResult<String> {
        val cleanContact = contact.trim()
        val request = OtpAuthRequestDto(
            action = "forgot_password",
            contact = cleanContact,
            phone = cleanContact,
            flowType = "RESET_PASSWORD"
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    "Reset verification code sent to $cleanContact."
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: "Reset verification code sent.")
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Unable to send reset code."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun resetPassword(
        contact: String,
        otpCode: String,
        newPassword: String
    ): ApiResult<String> {
        val cleanContact = contact.trim()
        val request = OtpAuthRequestDto(
            action = "reset_password",
            contact = cleanContact,
            phone = cleanContact,
            otp = otpCode.trim(),
            newPassword = newPassword,
            flowType = "RESET_PASSWORD"
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    "Password reset complete. Sign in with your new password."
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: "Password updated.")
                } else {
                    ApiResult.Error(ApiError.Unauthorized(outcome.message ?: "Password reset failed."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun refreshSession(refreshToken: String): ApiResult<AuthSession> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.postSessionAction(
                    SessionActionRequestDto(action = "refresh", refreshToken = refreshToken)
                )
            }
        ) {
            is ApiResult.Success -> {
                val session = RenflairResponseParser.parseAuthSession(res.data)
                if (session != null && session.accessToken.isNotBlank()) {
                    NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                    ApiResult.Success(session)
                } else {
                    ApiResult.Error(ApiError.Unauthorized("Session refresh rejected by server."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun logout(refreshToken: String?): ApiResult<Unit> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.postSessionAction(
                    SessionActionRequestDto(action = "logout", refreshToken = refreshToken)
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyMpin(mpin: String): ApiResult<AuthSession> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.postSessionAction(
                    body = SessionActionRequestDto(action = "verify_mpin", mpin = mpin),
                    actionTag = "verify_mpin"
                )
            }
        ) {
            is ApiResult.Success -> {
                val session = RenflairResponseParser.parseAuthSession(res.data)
                if (session != null && session.accessToken.isNotBlank()) {
                    NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                    ApiResult.Success(session)
                } else {
                    val profilePair = RenflairResponseParser.parseSessionProfile(res.data)
                    if (profilePair != null && !RenflairResponseParser.isExplicitFailure(res.data)) {
                        val existingToken = NetworkClientFactory.resolveBearerTokenForPath("/session.php").orEmpty()
                        if (existingToken.isNotBlank()) {
                            ApiResult.Success(
                                AuthSession(
                                    accessToken = existingToken,
                                    refreshToken = NetworkClientFactory.currentRefreshToken().orEmpty(),
                                    member = profilePair.first,
                                    walletBalance = profilePair.second
                                )
                            )
                        } else {
                            ApiResult.Error(ApiError.Unauthorized("Active session token required."))
                        }
                    } else {
                        val msg = RenflairResponseParser.extractMessage(res.data) ?: "Invalid MPIN."
                        ApiResult.Error(ApiError.Unauthorized(msg))
                    }
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun updateMpin(mpin: String): ApiResult<String> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                it.postSessionAction(SessionActionRequestDto(action = "set_mpin", mpin = mpin))
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(res.data, "4-digit MPIN saved.")
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: "4-digit MPIN saved.")
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Failed to save MPIN."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchProfile(): ApiResult<MemberProfile> {
        return when (val res = executeRawBackendCall(isProtectedEndpoint = true) { it.getSessionProfile() }) {
            is ApiResult.Success -> {
                val parsed = withContext(Dispatchers.Default) {
                    RenflairResponseParser.parseSessionProfile(res.data)
                }
                if (parsed != null) {
                    ApiResult.Success(parsed.first)
                } else {
                    val msg = withContext(Dispatchers.Default) {
                        RenflairResponseParser.extractMessage(res.data)
                    } ?: "Session expired or unauthorized."
                    ApiResult.Error(ApiError.Unauthorized(msg))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun updateProfile(fullName: String, email: String, phone: String): ApiResult<MemberProfile> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                it.postSessionAction(
                    SessionActionRequestDto(
                        action = "update_profile",
                        fullName = fullName,
                        email = email,
                        phone = phone
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                val parsed = withContext(Dispatchers.Default) {
                    RenflairResponseParser.parseSessionProfile(res.data)
                }
                if (parsed != null) {
                    ApiResult.Success(parsed.first)
                } else {
                    val msg = withContext(Dispatchers.Default) {
                        RenflairResponseParser.extractMessage(res.data)
                    } ?: "Unable to update profile."
                    ApiResult.Error(ApiError.ValidationError(msg))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun syncAccountSettings(preferences: AccountPreferences): ApiResult<Unit> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                it.postSessionAction(
                    SessionActionRequestDto(
                        action = "update_settings",
                        biometricEnabled = preferences.biometricEnabled,
                        announcementsPushEnabled = preferences.announcementsPushEnabled,
                        securityAlertsPushEnabled = preferences.securityAlertsPushEnabled,
                        compactDashboardMode = preferences.compactDashboardMode
                    )
                )
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(res.data, "Settings saved.")
                if (outcome.isSuccess) ApiResult.Success(Unit)
                else ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Settings sync failed."))
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchAnnouncements(): ApiResult<List<AnnouncementItem>> {
        return when (val res = executeBackendCall { it.getAnnouncements() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    res.data.map { dto ->
                        AnnouncementItem(
                            id = dto.id,
                            title = dto.title,
                            summary = dto.summary,
                            fullContent = dto.fullContent,
                            badge = dto.badge,
                            timestamp = dto.timestamp,
                            isPinned = dto.isPinned
                        )
                    }
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchNotifications(): ApiResult<List<NotificationItem>> {
        return when (val res = executeBackendCall { it.getNotifications() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    res.data.map { dto ->
                        NotificationItem(
                            id = dto.id,
                            title = dto.title,
                            description = dto.description,
                            category = when (dto.category.uppercase()) {
                                "SECURITY" -> NotificationCategory.SECURITY
                                "ACCOUNT" -> NotificationCategory.ACCOUNT
                                else -> NotificationCategory.ANNOUNCEMENT
                            },
                            dateLabel = dto.dateLabel,
                            timeLabel = dto.timeLabel,
                            isRead = dto.isRead
                        )
                    }
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun markNotificationRead(id: String): ApiResult<Unit> {
        return when (val res = executeBackendCall { it.markNotificationRead(id) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun syncFcmToken(token: String, topics: List<String>): ApiResult<Unit> {
        return when (val res = executeBackendCall { it.syncFcmToken(FcmTokenSyncDto(token, "android", topics)) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun submitSupportTicket(
        subject: String,
        category: SupportCategory,
        priority: TicketPriority,
        message: String
    ): ApiResult<SupportTicket> {
        return when (
            val res = executeBackendCall {
                it.submitSupportTicket(
                    SupportTicketRequestDto(
                        subject = subject,
                        category = category.name,
                        priority = priority.name,
                        message = message
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                SupportTicket(
                    id = res.data.id,
                    subject = res.data.subject,
                    category = SupportCategory.entries.firstOrNull { it.name == res.data.category }
                        ?: SupportCategory.ACCOUNT_ACCESS,
                    priority = TicketPriority.entries.firstOrNull { it.name == res.data.priority }
                        ?: TicketPriority.NORMAL,
                    message = res.data.message,
                    status = TicketStatus.entries.firstOrNull { it.name == res.data.status }
                        ?: TicketStatus.OPEN,
                    createdAt = res.data.createdAt,
                    adminReply = res.data.adminReply
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchSupportTickets(): ApiResult<List<SupportTicket>> {
        return when (val res = executeBackendCall { it.getSupportTickets() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    res.data.map { dto ->
                        SupportTicket(
                            id = dto.id,
                            subject = dto.subject,
                            category = SupportCategory.entries.firstOrNull { it.name == dto.category }
                                ?: SupportCategory.ACCOUNT_ACCESS,
                            priority = TicketPriority.entries.firstOrNull { it.name == dto.priority }
                                ?: TicketPriority.NORMAL,
                            message = dto.message,
                            status = TicketStatus.entries.firstOrNull { it.name == dto.status }
                                ?: TicketStatus.OPEN,
                            createdAt = dto.createdAt,
                            adminReply = dto.adminReply
                        )
                    }
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchSessionSnapshot(): ApiResult<Pair<AuthSession, PayoutDetails?>> {
        return when (val res = executeRawBackendCall(isProtectedEndpoint = true) { it.getSessionProfile() }) {
            is ApiResult.Success -> {
                val parsed = withContext(Dispatchers.Default) {
                    val profilePair = RenflairResponseParser.parseSessionProfile(res.data)
                    val payout = RenflairResponseParser.parsePayoutDetails(res.data)
                    profilePair?.let { it to payout }
                }
                if (parsed != null) {
                    val (profilePair, payout) = parsed
                    ApiResult.Success(
                        AuthSession(
                            accessToken = NetworkClientFactory.resolveBearerTokenForPath("/session.php").orEmpty(),
                            refreshToken = NetworkClientFactory.currentRefreshToken().orEmpty(),
                            member = profilePair.first,
                            walletBalance = profilePair.second
                        ) to payout
                    )
                } else {
                    ApiResult.Error(ApiError.Unauthorized("Session expired or unauthorized."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchAppConfig(): ApiResult<AppRemoteConfig> {
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.getAppConfig() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun savePayoutDetails(details: PayoutDetails): ApiResult<PayoutDetails> {
        return when (
            val res = executeBackendCall {
                it.updatePayoutDetails(
                    PayoutDetailsDto(
                        upiIdOrPhone = details.upiIdOrPhone,
                        accountHolderName = details.accountHolderName,
                        bankAccountNumber = details.bankAccountNumber,
                        ifscCode = details.ifscCode,
                        bankName = details.bankName
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserBids(): ApiResult<List<BidReferenceItem>> {
        return when (val res = executeBackendCall { it.getUserBids() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun placeMemberBids(
        marketId: String,
        marketName: String,
        sessionLabel: String,
        bids: List<DraftBidItem>
    ): ApiResult<MemberBidPlacementBundle> {
        val req = PlaceBidsRequestDto(
            marketId = marketId,
            marketName = marketName,
            sessionLabel = sessionLabel,
            bids = bids.map {
                PlaceBidLineDto(
                    gameType = it.typeLabel,
                    number = it.number,
                    amount = it.amount.toDouble(),
                    multiplier = it.multiplier
                )
            }
        )
        return when (val res = executeBackendCall { it.placeMemberBids(req) }) {
            is ApiResult.Success -> ApiResult.Success(
                MemberBidPlacementBundle(
                    walletBalance = res.data.walletBalance,
                    bids = res.data.bids.map { it.toDomain() },
                    passbookEntries = res.data.passbookEntries.map { it.toDomain() }
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserDeposits(): ApiResult<List<DepositRecord>> {
        return when (val res = executeBackendCall { it.getUserDeposits() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun createMemberDeposit(
        amount: Double,
        method: String,
        referenceCode: String,
        proofNote: String
    ): ApiResult<DepositRecord> {
        return when (
            val res = executeBackendCall {
                it.createMemberDeposit(
                    CreateDepositRequestDto(
                        amount = amount,
                        method = method,
                        referenceCode = referenceCode,
                        proofNote = proofNote
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserWithdrawals(): ApiResult<List<WithdrawalRecord>> {
        return when (val res = executeBackendCall { it.getUserWithdrawals() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun createMemberWithdrawal(
        amount: Double,
        method: String,
        destination: String
    ): ApiResult<MemberWithdrawalBundle> {
        return when (
            val res = executeBackendCall {
                it.createMemberWithdrawal(
                    CreateWithdrawalRequestDto(amount = amount, method = method, destination = destination)
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                MemberWithdrawalBundle(
                    walletBalance = res.data.walletBalance,
                    withdrawal = res.data.withdrawal.toDomain(),
                    passbookEntry = res.data.passbookEntry.toDomain()
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserPassbook(): ApiResult<List<PassbookReferenceItem>> {
        return when (val res = executeBackendCall { it.getUserPassbook() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserReferralStats(): ApiResult<ReferralMemberStats> {
        return when (val res = executeBackendCall { it.getUserReferralStats() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchMarkets(): ApiResult<List<MarketScheduleItem>> {
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.getMarkets() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    MarketDataSanitizer.sanitizeList(res.data.mapIndexed { idx, dto -> dto.toDomain(idx) })
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminLogin(adminEmail: String, password: String): ApiResult<AdminAuthSession> {
        return when (
            val res = executeBackendCall(isProtectedEndpoint = false) {
                it.adminLogin(AdminLoginRequestDto(adminEmail, password))
            }
        ) {
            is ApiResult.Success -> {
                NetworkClientFactory.setAdminToken(res.data.accessToken)
                val a = res.data.admin
                ApiResult.Success(
                    AdminAuthSession(
                        accessToken = res.data.accessToken,
                        admin = AdminProfile(
                            adminId = a.adminId,
                            fullName = a.fullName,
                            email = a.email,
                            roleLabel = a.roleLabel,
                            lastLoginAt = a.lastLoginAt
                        )
                    )
                )
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminLogout(): ApiResult<Unit> {
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.adminLogout() }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchSummary(): ApiResult<AdminDashboardSummary> {
        return when (val res = executeBackendCall { it.adminGetSummary() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchConfig(): ApiResult<AppRemoteConfig> {
        return when (val res = executeBackendCall { it.adminGetConfig() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateConfig(config: AppRemoteConfig): ApiResult<AppRemoteConfig> {
        return when (val res = executeBackendCall { it.adminUpdateConfig(config.toDto()) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchUsers(search: String, status: String): ApiResult<List<AdminUserRecord>> {
        return when (val res = executeBackendCall { it.adminGetUsers(search = search, status = status) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateUserStatus(userId: String, status: String, reason: String): ApiResult<AdminUserRecord> {
        return when (
            val res = executeBackendCall {
                it.adminUpdateUserStatus(userId, AdminUserStatusUpdateDto(status = status, reason = reason))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminAdjustUserWallet(
        userId: String,
        direction: String,
        amount: Double,
        reason: String
    ): ApiResult<AdminWalletAdjustmentResult> {
        return when (
            val res = executeBackendCall {
                it.adminAdjustUserWallet(
                    userId,
                    AdminWalletAdjustRequestDto(direction = direction, amount = amount, reason = reason)
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminCreateMarket(
        marketName: String,
        openTime: String,
        closeTime: String,
        statusMode: String,
        playEnabled: Boolean,
        isOpen: Boolean,
        sortOrder: Int
    ): ApiResult<MarketScheduleItem> {
        return when (
            val res = executeBackendCall {
                it.adminCreateMarket(
                    AdminCreateMarketRequestDto(
                        marketName = marketName,
                        openTime = openTime,
                        closeTime = closeTime,
                        statusMode = statusMode,
                        playEnabled = playEnabled,
                        isOpen = isOpen,
                        sortOrder = sortOrder
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminReorderMarkets(orderedIds: List<String>): ApiResult<List<MarketScheduleItem>> {
        return when (val res = executeBackendCall { it.adminReorderMarkets(AdminReorderMarketsRequestDto(orderedIds)) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.mapIndexed { i, dto -> dto.toDomain(i) })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateMarket(marketId: String, resultDisplay: String, isOpen: Boolean): ApiResult<MarketScheduleItem> {
        return adminUpdateMarketFull(marketId = marketId, resultDisplay = resultDisplay, isOpen = isOpen)
    }

    override suspend fun adminUpdateMarketFull(
        marketId: String,
        marketName: String?,
        openTime: String?,
        closeTime: String?,
        resultDisplay: String?,
        isOpen: Boolean?,
        statusMode: String?,
        playEnabled: Boolean?,
        sortOrder: Int?,
        syncToChart: Boolean?
    ): ApiResult<MarketScheduleItem> {
        return when (
            val res = executeBackendCall {
                it.adminUpdateMarket(
                    marketId,
                    AdminMarketUpdateDto(
                        resultDisplay = resultDisplay,
                        isOpen = isOpen,
                        marketName = marketName,
                        openTime = openTime,
                        closeTime = closeTime,
                        statusMode = statusMode,
                        playEnabled = playEnabled,
                        sortOrder = sortOrder,
                        syncToChart = syncToChart
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateMarketCharts(
        marketId: String,
        rows: List<Pair<String, String>>
    ): ApiResult<MarketScheduleItem> {
        val req = AdminUpdateChartsRequestDto(
            rows = rows.map { ChartRowInputDto(dateLabel = it.first, resultDisplay = it.second) }
        )
        return when (val res = executeBackendCall { it.adminUpdateMarketCharts(marketId, req) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchBids(
        market: String,
        date: String,
        user: String,
        status: String
    ): ApiResult<List<AdminBidRecord>> {
        return when (val res = executeBackendCall { it.adminGetBids(market, date, user, status) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminSettleBid(bidId: String, outcome: String, payoutAmount: Double?): ApiResult<AdminBidRecord> {
        return when (
            val res = executeBackendCall {
                it.adminSettleBid(bidId, AdminSettleBidRequestDto(outcome = outcome, payoutAmount = payoutAmount))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminBulkSettleMarketBids(
        marketId: String,
        openPanna: String,
        jodi: String,
        closePanna: String,
        session: String
    ): ApiResult<AdminBulkSettleResult> {
        return when (
            val res = executeBackendCall {
                it.adminBulkSettleMarketBids(
                    marketId,
                    AdminBulkSettleRequestDto(openPanna, jodi, closePanna, session)
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchDeposits(status: String, search: String): ApiResult<List<AdminDepositRecord>> {
        return when (val res = executeBackendCall { it.adminGetDeposits(status, search) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminReviewDeposit(
        depositId: String,
        action: String,
        adminNote: String
    ): ApiResult<AdminDepositRecord> {
        return when (
            val res = executeBackendCall {
                it.adminReviewDeposit(depositId, AdminReviewFinanceRequestDto(action, adminNote))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchWithdrawals(status: String, search: String): ApiResult<List<AdminWithdrawalRecord>> {
        return when (val res = executeBackendCall { it.adminGetWithdrawals(status, search) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminReviewWithdrawal(
        withdrawalId: String,
        action: String,
        adminNote: String
    ): ApiResult<AdminWithdrawalRecord> {
        return when (
            val res = executeBackendCall {
                it.adminReviewWithdrawal(withdrawalId, AdminReviewFinanceRequestDto(action, adminNote))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchPassbook(type: String, search: String): ApiResult<List<AdminPassbookRecord>> {
        return when (val res = executeBackendCall { it.adminGetPassbook(type, search) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchReferrals(): ApiResult<AdminReferralOverview> {
        return when (val res = executeBackendCall { it.adminGetReferrals() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchSupportTickets(): ApiResult<List<AdminSupportTicketRecord>> {
        return when (val res = executeBackendCall { it.adminGetSupportTickets() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toDomain() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateSupportTicket(
        ticketId: String,
        status: String?,
        adminReply: String?
    ): ApiResult<AdminSupportTicketRecord> {
        return when (
            val res = executeBackendCall {
                it.adminUpdateSupportTicket(ticketId, AdminTicketUpdateRequestDto(status, adminReply))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toDomain())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminCreateAnnouncement(title: String, summary: String, badge: String): ApiResult<AnnouncementItem> {
        return when (val res = executeBackendCall { it.adminCreateAnnouncement(AdminAnnouncementRequestDto(title, summary, badge)) }) {
            is ApiResult.Success -> {
                val dto = res.data
                ApiResult.Success(
                    AnnouncementItem(dto.id, dto.title, dto.summary, dto.fullContent, dto.badge, dto.timestamp, dto.isPinned)
                )
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminUpdateAnnouncement(
        announcementId: String,
        isPinned: Boolean?,
        title: String?,
        summary: String?,
        badge: String?
    ): ApiResult<AnnouncementItem> {
        return when (
            val res = executeBackendCall {
                it.adminUpdateAnnouncement(announcementId, AdminAnnouncementPatchDto(isPinned, title, summary, badge))
            }
        ) {
            is ApiResult.Success -> {
                val dto = res.data
                ApiResult.Success(
                    AnnouncementItem(dto.id, dto.title, dto.summary, dto.fullContent, dto.badge, dto.timestamp, dto.isPinned)
                )
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminDeleteAnnouncement(announcementId: String): ApiResult<Unit> {
        return when (val res = executeBackendCall { it.adminDeleteAnnouncement(announcementId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminBroadcastNotification(title: String, body: String, category: NotificationCategory): ApiResult<String> {
        return when (val res = executeBackendCall {
            it.adminBroadcastNotification(AdminNotificationBroadcastDto(title, body, category.name))
        }) {
            is ApiResult.Success -> ApiResult.Success(res.data.message)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchAuditLogs(): ApiResult<List<AdminAuditEntry>> {
        return when (val res = executeBackendCall { it.adminGetAuditLogs() }) {
            is ApiResult.Success -> ApiResult.Success(
                res.data.map { AdminAuditEntry(it.id, it.actor, it.action, it.target, it.timestamp) }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchPaymentGateways(): ApiResult<List<PaymentGatewayOption>> {
        return when (val res = executeBackendCall { it.getPaymentGateways() }) {
            is ApiResult.Success -> ApiResult.Success(
                res.data.filter { it.isActive && it.upiId.isNotBlank() }.map { it.toOption() }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun createPaymentOrder(amount: Double, gatewayId: String): ApiResult<PaymentOrderResult> {
        return when (
            val res = executeBackendCall {
                it.createPaymentOrder(CreatePaymentOrderRequestDto(amount = amount, gatewayId = gatewayId))
            }
        ) {
            is ApiResult.Success -> {
                val order = res.data.order.toDomain()
                val gateway = res.data.gateway
                ApiResult.Success(
                    PaymentOrderResult(
                        order = order.copy(
                            upiIntent = order.upiIntent.ifBlank { "" },
                            gatewayLabel = order.gatewayLabel.ifBlank { gateway?.label.orEmpty() },
                            merchantName = order.merchantName.ifBlank { gateway?.merchantName.orEmpty() },
                            upiId = order.upiId.ifBlank { gateway?.upiId.orEmpty() }
                        )
                    )
                )
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun syncPaymentOrder(orderId: String): ApiResult<PaymentOrderResult> {
        return when (val res = executeBackendCall { it.syncPaymentOrder(orderId) }) {
            is ApiResult.Success -> ApiResult.Success(
                PaymentOrderResult(
                    order = res.data.order.toDomain(),
                    walletBalance = res.data.walletBalance,
                    credited = res.data.credited,
                    message = res.data.message
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminFetchPaymentGateways(): ApiResult<List<AdminPaymentGateway>> {
        return when (val res = executeBackendCall { it.adminGetPaymentGateways() }) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.toAdmin() })
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminCreatePaymentGateway(input: PaymentGatewayInput): ApiResult<AdminPaymentGateway> {
        return when (
            val res = executeBackendCall {
                it.adminCreatePaymentGateway(
                    AdminPaymentGatewayRequestDto(
                        label = input.label,
                        provider = input.provider,
                        merchantName = input.merchantName,
                        upiId = input.upiId,
                        keyId = input.keyId,
                        keySecret = input.keySecret,
                        webhookSecret = input.webhookSecret,
                        isActive = input.isActive
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toAdmin())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminSetPaymentGatewayActive(
        gatewayId: String,
        isActive: Boolean
    ): ApiResult<AdminPaymentGateway> {
        return when (
            val res = executeBackendCall {
                it.adminUpdatePaymentGateway(gatewayId, AdminPaymentGatewayPatchDto(isActive = isActive))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toAdmin())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun adminDeletePaymentGateway(gatewayId: String): ApiResult<Unit> {
        return when (val res = executeBackendCall { it.adminDeletePaymentGateway(gatewayId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }
}

/**
 * Public informational market schedule and help FAQ directory (contains zero user/admin/auth fixtures).
 */
object RoyalClubPreviewCatalog {

    val staticFaqs = listOf(
        FaqItem(
            id = "faq-1",
            category = "Account",
            question = "How do I switch between Password, Phone OTP, and MPIN login?",
            answer = "From the Login screen, sign in with your Login ID & Password or Phone OTP. Once signed in, you can configure a 4-digit MPIN and Fingerprint unlock inside Profile or Settings."
        ),
        FaqItem(
            id = "faq-2",
            category = "Security",
            question = "How does Fingerprint Authentication work on ROYAL CLUB PRO?",
            answer = "ROYAL CLUB PRO uses Android's native BiometricPrompt API bound to your encrypted authenticated session. Enable or disable biometric unlock anytime inside Settings."
        ),
        FaqItem(
            id = "faq-3",
            category = "Notifications",
            question = "Why am I asked for Notification permission on first launch?",
            answer = "Android 13+ requires explicit permission to show push notifications. Granting it ensures you receive critical account-security alerts and official club announcements."
        ),
        FaqItem(
            id = "faq-4",
            category = "Membership",
            question = "How can I reach official WhatsApp or Telegram concierge support?",
            answer = "Direct verified links to our WhatsApp and Telegram concierge desks are available on both the Home Dashboard and the Customer Support screen, alongside in-app ticket submission."
        ),
        FaqItem(
            id = "faq-5",
            category = "Security",
            question = "What happens if I forget my MPIN or password?",
            answer = "Tap Forgot Password on the Login screen to request a verification code for your registered phone number and set a new password, or sign out and sign back in with your credentials."
        )
    )

    private fun recentDateLabel(daysAgo: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
        return java.text.SimpleDateFormat("MMM dd", java.util.Locale.US).format(cal.time)
    }

    val resultDateLabels: List<String> by lazy {
        listOf(
            recentDateLabel(0),
            recentDateLabel(1),
            recentDateLabel(2),
            recentDateLabel(3)
        )
    }

    val previewMarkets: List<MarketScheduleItem> by lazy {
        val d0 = resultDateLabels[0]
        val d1 = resultDateLabels[1]
        val d2 = resultDateLabels[2]
        val d3 = resultDateLabels[3]

        listOf(
            MarketScheduleItem(
                id = "mkt-1",
                marketName = "ANMOL MORNING",
                openTime = "10:20 AM",
                closeTime = "12:00 PM",
                resultDisplay = "128 - 49 - 359",
                isOpen = false,
                declaredAt = "$d0 • 12:05 PM",
                chartRows = listOf(d0 to "128 - 49 - 359", d1 to "248 - 46 - 150", d2 to "139 - 38 - 459", d3 to "560 - 12 - 390")
            ),
            MarketScheduleItem(
                id = "mkt-2",
                marketName = "MADHUR MORNING",
                openTime = "11:30 AM",
                closeTime = "12:30 PM",
                resultDisplay = "137 - 15 - 249",
                isOpen = false,
                declaredAt = "$d0 • 12:34 PM",
                chartRows = listOf(d0 to "137 - 15 - 249", d1 to "236 - 12 - 480", d2 to "450 - 93 - 670", d3 to "148 - 31 - 588")
            ),
            MarketScheduleItem(
                id = "mkt-3",
                marketName = "SRIDEVI",
                openTime = "11:35 AM",
                closeTime = "12:35 PM",
                resultDisplay = "359 - 78 - 170",
                isOpen = false,
                declaredAt = "$d0 • 12:38 PM",
                chartRows = listOf(d0 to "359 - 78 - 170", d1 to "450 - 93 - 670", d2 to "278 - 70 - 550", d3 to "129 - 24 - 680")
            ),
            MarketScheduleItem(
                id = "mkt-4",
                marketName = "TIME BAZAAR",
                openTime = "01:00 PM",
                closeTime = "03:00 PM",
                resultDisplay = "480 - 2* - ---",
                isOpen = true,
                declaredAt = "Open declared • 01:08 PM",
                chartRows = listOf(d0 to "480 - 2* - ---", d1 to "480 - 24 - 130", d2 to "257 - 49 - 360", d3 to "349 - 67 - 160")
            ),
            MarketScheduleItem(
                id = "mkt-5",
                marketName = "MADHUR DAY",
                openTime = "01:30 PM",
                closeTime = "02:30 PM",
                resultDisplay = "248 - 4* - ---",
                isOpen = true,
                declaredAt = "Open declared • 01:36 PM",
                chartRows = listOf(d0 to "248 - 4* - ---", d1 to "128 - 14 - 347", d2 to "290 - 11 - 560", d3 to "468 - 82 - 147")
            ),
            MarketScheduleItem(
                id = "mkt-6",
                marketName = "MILAN DAY",
                openTime = "03:00 PM",
                closeTime = "05:00 PM",
                resultDisplay = "478 - 91 - 380",
                isOpen = true,
                declaredAt = "$d0 • 05:04 PM",
                chartRows = listOf(d0 to "478 - 91 - 380", d1 to "340 - 74 - 167", d2 to "139 - 35 - 780", d3 to "269 - 78 - 350")
            ),
            MarketScheduleItem(
                id = "mkt-7",
                marketName = "RAJDHANI DAY",
                openTime = "03:10 PM",
                closeTime = "05:10 PM",
                resultDisplay = "239 - 4* - ---",
                isOpen = true,
                declaredAt = "Open declared • 03:18 PM",
                chartRows = listOf(d0 to "239 - 4* - ---", d1 to "239 - 48 - 189", d2 to "678 - 10 - 280", d3 to "145 - 03 - 670")
            ),
            MarketScheduleItem(
                id = "mkt-8",
                marketName = "KALYAN",
                openTime = "04:10 PM",
                closeTime = "06:10 PM",
                resultDisplay = "357 - 58 - 260",
                isOpen = true,
                declaredAt = "$d0 • 06:14 PM",
                chartRows = listOf(d0 to "357 - 58 - 260", d1 to "128 - 17 - 449", d2 to "230 - 50 - 550", d3 to "149 - 49 - 270")
            ),
            MarketScheduleItem(
                id = "mkt-9",
                marketName = "SRIDEVI NIGHT",
                openTime = "07:00 PM",
                closeTime = "08:00 PM",
                resultDisplay = "569 - 04 - 130",
                isOpen = true,
                declaredAt = "$d0 • 08:04 PM",
                chartRows = listOf(d0 to "569 - 04 - 130", d1 to "245 - 12 - 570", d2 to "339 - 57 - 250", d3 to "125 - 81 - 380")
            ),
            MarketScheduleItem(
                id = "mkt-10",
                marketName = "MADHUR NIGHT",
                openTime = "08:30 PM",
                closeTime = "10:30 PM",
                resultDisplay = "149 - 47 - 340",
                isOpen = true,
                declaredAt = "$d0 • 10:35 PM",
                chartRows = listOf(d0 to "149 - 47 - 340", d1 to "112 - 48 - 260", d2 to "238 - 39 - 450", d3 to "367 - 60 - 550")
            ),
            MarketScheduleItem(
                id = "mkt-11",
                marketName = "MILAN NIGHT",
                openTime = "09:00 PM",
                closeTime = "11:00 PM",
                resultDisplay = "389 - 05 - 140",
                isOpen = true,
                declaredAt = "$d0 • 11:06 PM",
                chartRows = listOf(d0 to "389 - 05 - 140", d1 to "467 - 73 - 670", d2 to "127 - 08 - 350", d3 to "249 - 54 - 770")
            ),
            MarketScheduleItem(
                id = "mkt-12",
                marketName = "KALYAN NIGHT",
                openTime = "09:20 PM",
                closeTime = "11:25 PM",
                resultDisplay = "--- - -- - ---",
                isOpen = true,
                declaredAt = "",
                chartRows = listOf(d0 to "--- - -- - ---", d1 to "279 - 83 - 157", d2 to "248 - 41 - 560", d3 to "135 - 92 - 480")
            ),
            MarketScheduleItem(
                id = "mkt-13",
                marketName = "RAJDHANI NIGHT",
                openTime = "09:30 PM",
                closeTime = "11:45 PM",
                resultDisplay = "--- - -- - ---",
                isOpen = false,
                declaredAt = "",
                chartRows = listOf(d0 to "--- - -- - ---", d1 to "158 - 40 - 280", d2 to "245 - 19 - 360", d3 to "178 - 63 - 490")
            ),
            MarketScheduleItem(
                id = "mkt-14",
                marketName = "MAIN BAZAR",
                openTime = "09:45 PM",
                closeTime = "12:05 AM",
                resultDisplay = "--- - -- - ---",
                isOpen = false,
                declaredAt = "",
                chartRows = listOf(d0 to "--- - -- - ---", d1 to "689 - 35 - 177", d2 to "147 - 26 - 240", d3 to "368 - 79 - 180")
            )
        )
    }
}
