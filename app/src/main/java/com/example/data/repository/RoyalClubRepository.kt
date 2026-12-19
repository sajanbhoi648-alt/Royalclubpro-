package com.example.data.repository

import android.util.Log
import com.example.data.network.NetworkMonitor
import com.example.data.remote.AdminAnnouncementPatchDto
import com.example.data.remote.VerifyAccountRequestDto
import com.example.data.remote.VerifyUpiRequestDto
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
import com.example.data.remote.WithdrawalOtpResponseDto
import com.example.data.remote.WithdrawalOtpRequestDto
import com.example.data.remote.ComLoginRequest
import com.example.data.remote.ComProfileUpdateRequest
import com.example.data.remote.ComRefreshRequest
import com.example.data.remote.CreateWithdrawalRequestDto
import com.example.data.remote.EmailLoginRequestDto
import com.example.data.remote.FcmTokenSyncDto
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.OtpAuthRequestDto
import com.example.data.remote.EmailVerifyRequestDto
import com.example.data.remote.EmailOtpRequestDto
import com.example.data.remote.PayoutDetailsDto
import com.example.data.remote.RateSupportChatRequestDto
import com.example.data.remote.PlaceBidLineDto
import com.example.data.remote.PlaceBidsRequestDto
import com.example.data.remote.RenflairResponseParser
import com.example.data.remote.RoyalClubApiService
import com.example.data.remote.SessionActionRequestDto
import com.example.data.remote.SendSupportChatMessageRequestDto
import com.example.data.remote.StartSupportChatRequestDto
import com.example.data.remote.SupportChatAttachmentRequestDto
import com.example.data.remote.SupportChatThreadDto
import com.example.data.remote.SupportTicketRequestDto
import com.example.domain.model.AccountPreferences
import com.example.domain.model.AccountVerifyInfo
import com.example.domain.model.IfscBranchInfo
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
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.AppRemoteConfig
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.AuthInputValidator
import com.example.domain.model.AuthSession
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.DepositRecord
import com.example.domain.model.DraftBidItem
import com.example.domain.model.FaqItem
import com.example.domain.model.FaqTranslation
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
import com.example.domain.model.PincodeLocation
import com.example.domain.model.ReferralMemberStats
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportChatAttachment
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatMessage
import com.example.domain.model.SupportChatThread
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
import com.example.ui.i18n.tr

interface RoyalClubRepository {
    suspend fun loginWithEmail(identifier: String, password: String): ApiResult<AuthSession>
    suspend fun requestPhoneOtp(
        countryCode: String,
        phoneNumber: String,
        flowType: String = "PHONE_LOGIN"
    ): ApiResult<String>
    suspend fun requestDirectRenflairOtp(phoneNumber: String): ApiResult<String>
    suspend fun verifyOtp(contact: String, otpCode: String, flowType: String): ApiResult<AuthSession>
    suspend fun requestPasswordReset(contact: String): ApiResult<String>
    suspend fun resetPassword(contact: String, otpCode: String, newPassword: String): ApiResult<String>
    suspend fun requestMpinReset(contact: String): ApiResult<String>
    suspend fun resetMpin(contact: String, otpCode: String, newMpin: String): ApiResult<String>
    suspend fun refreshSession(refreshToken: String): ApiResult<AuthSession>
    suspend fun logout(refreshToken: String?): ApiResult<Unit>
    suspend fun verifyMpin(mpin: String): ApiResult<AuthSession>
    suspend fun updateMpin(mpin: String): ApiResult<String>
    suspend fun fetchProfile(): ApiResult<MemberProfile>
    suspend fun fetchSessionSnapshot(): ApiResult<Pair<AuthSession, PayoutDetails?>>
    suspend fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        address: String = "",
        pincode: String = "",
        city: String = "",
        state: String = "",
        pan: String = "",
        password: String = "",
        referralCode: String = ""
    ): ApiResult<MemberProfile>
    suspend fun sendEmailOtp(email: String): ApiResult<String>
    suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<MemberProfile>
    suspend fun syncAccountSettings(preferences: AccountPreferences): ApiResult<Unit>
    suspend fun fetchAppConfig(): ApiResult<AppRemoteConfig>
    suspend fun savePayoutDetails(details: PayoutDetails): ApiResult<PayoutDetails>
    suspend fun fetchUserBids(date: String? = null, offsetMinutes: Int? = null, all: Boolean = false): ApiResult<List<BidReferenceItem>>
    suspend fun placeMemberBids(
        marketId: String,
        marketName: String,
        sessionLabel: String,
        bids: List<DraftBidItem>
    ): ApiResult<MemberBidPlacementBundle>
    suspend fun fetchUserDeposits(): ApiResult<List<DepositRecord>>
    suspend fun lookupIfsc(ifscCode: String): ApiResult<IfscBranchInfo>
    suspend fun verifyUpiHolder(upiId: String): ApiResult<AccountVerifyInfo>
    suspend fun verifyBankHolder(accountNumber: String, ifscCode: String): ApiResult<AccountVerifyInfo>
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
        destination: String,
        otp: String = ""
    ): ApiResult<MemberWithdrawalBundle>

    suspend fun sendWithdrawalOtp(amount: Double, email: String = ""): ApiResult<WithdrawalOtpResponseDto>
    suspend fun fetchUserPassbook(date: String? = null, offsetMinutes: Int? = null, all: Boolean = false): ApiResult<List<PassbookReferenceItem>>
    suspend fun fetchUserReferralStats(): ApiResult<ReferralMemberStats>
    suspend fun fetchAnnouncements(): ApiResult<List<AnnouncementItem>>
    suspend fun fetchFaqs(): ApiResult<List<FaqItem>>
    suspend fun fetchAppUpdate(): ApiResult<AppUpdateInfo?>
    suspend fun lookupPincode(pincode: String): ApiResult<PincodeLocation>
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

    suspend fun fetchSupportChatThreads(): ApiResult<List<SupportChatThread>>
    suspend fun startSupportChat(
        category: SupportCategory,
        reason: String,
        message: String
    ): ApiResult<SupportChatThread>
    suspend fun openSupportChat(threadId: String): ApiResult<SupportChatThread>
    suspend fun sendSupportChatMessage(
        threadId: String,
        body: String,
        attachment: SupportChatDraftAttachment?
    ): ApiResult<SupportChatThread>
    suspend fun closeSupportChat(threadId: String): ApiResult<SupportChatThread>
    suspend fun rateSupportChat(threadId: String, rating: Int): ApiResult<Unit>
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
    suspend fun cancelPaymentOrder(orderId: String): ApiResult<PaymentOrderResult>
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
    private val apiProvider: () -> RoyalClubApiService? = { NetworkClientFactory.createApiService() }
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
            // A wrong email OTP also returns 401, but the login session is still
            // valid. Only a real dead token should close the member's session.
            val isOtpCheckPath = rawRequest.url.encodedPath.endsWith("/me/email/verify")
            if (response.code() == 401 && isProtectedEndpoint && !isOtpCheckPath) {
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
    // The live admin API signs a member in with 10-digit phone + password.
    // A +91 or 0 prefix is removed so the server finds the saved number.
    val phone = AuthInputValidator.normalizeMobile(cleanId)
    if (phone.length < 10) {
        return ApiResult.Error(
            ApiError.ValidationError("Enter the 10-digit mobile number linked to your account.")
        )
    }
    return when (
        val res = executeRawBackendCall(isProtectedEndpoint = false) {
            it.comLogin(ComLoginRequest(phone = phone, password = password))
        }
    ) {
        is ApiResult.Success -> {
            val session = withContext(Dispatchers.Default) {
                RenflairResponseParser.parseAuthSession(res.data, fallbackLoginId = phone)
            }
            if (session != null && session.accessToken.isNotBlank()) {
                NetworkClientFactory.setAuthToken(session.accessToken, session.refreshToken)
                ApiResult.Success(session)
            } else {
                // The API may keep the session in a cookie. Confirm it with GET /me.
                when (val me = fetchSessionSnapshot()) {
                    is ApiResult.Success -> ApiResult.Success(me.data.first)
                    is ApiResult.Error -> {
                        val serverMsg = withContext(Dispatchers.Default) {
                            RenflairResponseParser.extractMessage(res.data)
                        } ?: "Invalid phone number or password."
                        ApiResult.Error(ApiError.Unauthorized(serverMsg))
                    }
                    is ApiResult.Loading -> ApiResult.Loading
                }
            }
        }
        is ApiResult.Error -> res
        is ApiResult.Loading -> ApiResult.Loading
    }
}

    override suspend fun requestDirectRenflairOtp(phoneNumber: String): ApiResult<String> {
        // The OTP must be created by the server. Only the server can verify it and return a
        // real session token; an OTP made on the phone leaves the user signed in without one.
        return requestPhoneOtp("", phoneNumber)
    }

    override suspend fun requestPhoneOtp(countryCode: String, phoneNumber: String, flowType: String): ApiResult<String> {
        val cleanPhone = AuthInputValidator.normalizeMobile(phoneNumber)
        val fullContact = if (countryCode.isBlank()) cleanPhone else "${countryCode.trim()}$cleanPhone"
        val request = OtpAuthRequestDto(
            action = "request_otp",
            countryCode = countryCode.ifBlank { null },
            phone = cleanPhone,
            contact = fullContact,
            flowType = flowType
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    tr("OTP Sent to : {0}", fullContact)
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("OTP Sent to : {0}", fullContact))
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Failed to request OTP."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyOtp(contact: String, otpCode: String, flowType: String): ApiResult<AuthSession> {
        val cleanContact = AuthInputValidator.normalizeMobile(contact)
        val cleanOtp = otpCode.trim()

        // Always verify on the server. A local OTP check cannot create a server session.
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
        val cleanContact = AuthInputValidator.normalizeMobile(contact)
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
                    tr("Reset verification code sent to {0}.", cleanContact)
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("Reset verification code sent."))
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
        val cleanContact = AuthInputValidator.normalizeMobile(contact)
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
                    tr("Password reset complete. Sign in with your new password.")
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("Password updated."))
                } else {
                    ApiResult.Error(ApiError.Unauthorized(outcome.message ?: "Password reset failed."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun requestMpinReset(contact: String): ApiResult<String> {
        val cleanContact = AuthInputValidator.normalizeMobile(contact)
        val request = OtpAuthRequestDto(
            action = "forgot_mpin",
            contact = cleanContact,
            phone = cleanContact,
            flowType = "RESET_MPIN"
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    tr("Verification code sent to {0}.", cleanContact)
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("Verification code sent."))
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Unable to send reset code."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun resetMpin(
        contact: String,
        otpCode: String,
        newMpin: String
    ): ApiResult<String> {
        val cleanContact = AuthInputValidator.normalizeMobile(contact)
        val request = OtpAuthRequestDto(
            action = "reset_mpin",
            contact = cleanContact,
            phone = cleanContact,
            otp = otpCode.trim(),
            newMpin = newMpin,
            flowType = "RESET_MPIN"
        )
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.otpAuthAction(request)
            }
        ) {
            is ApiResult.Success -> {
                val outcome = RenflairResponseParser.parseMessageOutcome(
                    res.data,
                    tr("MPIN changed. Login with your new MPIN.")
                )
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("MPIN changed. Login with your new MPIN."))
                } else {
                    ApiResult.Error(ApiError.Unauthorized(outcome.message ?: "MPIN reset failed."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun refreshSession(refreshToken: String): ApiResult<AuthSession> {
        return when (
            // Live API route: POST /auth/refresh. The old session.php route is gone.
            val res = executeRawBackendCall(isProtectedEndpoint = false) {
                it.comRefresh(ComRefreshRequest(refreshToken))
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
        // Live API route: POST /auth/logout. A failed call must never block
        // signing out on this phone.
        executeRawBackendCall(isProtectedEndpoint = false) { it.comLogout() }
        return ApiResult.Success(Unit)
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
        return when (val res = executeRawBackendCall(isProtectedEndpoint = true) { it.comMe() }) {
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

    override suspend fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        address: String,
        pincode: String,
        city: String,
        state: String,
        pan: String,
        password: String,
        referralCode: String
    ): ApiResult<MemberProfile> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                // Live API route: PATCH /me.
                it.comUpdateProfile(
                    ComProfileUpdateRequest(
                        name = fullName,
                        email = email,
                        phone = phone,
                        address = address.ifBlank { null },
                        pincode = pincode.ifBlank { null },
                        city = city.ifBlank { null },
                        state = state.ifBlank { null },
                        pan = pan.ifBlank { null },
                        password = password.ifBlank { null },
                        referralCode = referralCode.ifBlank { null },
                        referralCodeCamel = referralCode.ifBlank { null }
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

    override suspend fun sendEmailOtp(email: String): ApiResult<String> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                it.comSendEmailOtp(EmailOtpRequestDto(email = email))
            }
        ) {
            is ApiResult.Success -> {
                val outcome = withContext(Dispatchers.Default) {
                    RenflairResponseParser.parseMessageOutcome(res.data, tr("OTP sent to your email."))
                }
                if (outcome.isSuccess) {
                    ApiResult.Success(outcome.message ?: tr("OTP sent to your email."))
                } else {
                    ApiResult.Error(ApiError.ValidationError(outcome.message ?: "Unable to send email OTP."))
                }
            }
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<MemberProfile> {
        return when (
            val res = executeRawBackendCall(isProtectedEndpoint = true) {
                it.comVerifyEmailOtp(EmailVerifyRequestDto(email = email, otp = otp))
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
                    } ?: "Unable to verify email."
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
        // Admin panel: Sliders & Banners page writes GET /banners.
        return when (val res = executeBackendCall { it.comBanners() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    res.data
                        .filter { it.active && it.platform != "website" }
                        .sortedBy { it.sortOrder }
                        .map { dto ->
                            AnnouncementItem(
                                id = dto.mongoId.orEmpty(),
                                title = dto.title.orEmpty(),
                                summary = dto.linkUrl.orEmpty(),
                                fullContent = dto.imageData.orEmpty(),
                                badge = "BANNER",
                                timestamp = "",
                                isPinned = false,
                                translations = dto.translations.orEmpty()
                            )
                        }
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchFaqs(): ApiResult<List<FaqItem>> {
        // Admin panel: Landing FAQs page writes GET /faqs.
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.comFaqs() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    res.data
                        .filter { it.active }
                        .sortedBy { it.sortOrder }
                        .map { dto ->
                            FaqItem(
                                id = dto.mongoId.orEmpty(),
                                category = "General",
                                question = dto.question.orEmpty(),
                                answer = dto.answer.orEmpty(),
                                translations = dto.translations.orEmpty().mapValues { (_, value) ->
                                    FaqTranslation(
                                        question = value.question.orEmpty(),
                                        answer = value.answer.orEmpty()
                                    )
                                }
                            )
                        }
                        .filter { it.question.isNotBlank() && it.answer.isNotBlank() }
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun lookupPincode(pincode: String): ApiResult<PincodeLocation> {
        return when (
            val res = executeBackendCall(isProtectedEndpoint = false) { it.lookupPincode(pincode) }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                PincodeLocation(
                    pincode = res.data.pincode,
                    city = res.data.city,
                    state = res.data.state
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchAppUpdate(): ApiResult<AppUpdateInfo?> {
        // Admin panel: App Update (APK) page feeds GET /app-update/latest.
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.comAppUpdate() }) {
            is ApiResult.Success -> {
                val dto = res.data
                if (!dto.available) {
                    ApiResult.Success(null)
                } else {
                    val raw = dto.downloadUrl.orEmpty()
                    val absolute = if (raw.startsWith("http")) {
                        raw
                    } else {
                        RoyalClubApiConfig.BASE_URL.removeSuffix("api/").removeSuffix("/") + raw
                    }
                    ApiResult.Success(
                        AppUpdateInfo(
                            versionCode = dto.versionCode,
                            versionName = dto.versionName.orEmpty(),
                            releaseNotes = dto.releaseNotes.orEmpty(),
                            downloadUrl = absolute,
                            forceUpdate = dto.forceUpdate,
                            sha256 = dto.sha256.orEmpty()
                        )
                    )
                }
            }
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
                            isRead = dto.isRead,
                            titleTranslations = dto.titleTranslations.orEmpty(),
                            descriptionTranslations = dto.descriptionTranslations.orEmpty(),
                            threadId = dto.threadId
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

    override suspend fun fetchSupportChatThreads(): ApiResult<List<SupportChatThread>> {
        return when (val res = executeBackendCall { it.getSupportChatThreads() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) { res.data.map { dto -> dto.toSupportChatThread() } }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun startSupportChat(
        category: SupportCategory,
        reason: String,
        message: String
    ): ApiResult<SupportChatThread> {
        return when (
            val res = executeBackendCall {
                it.startSupportChat(
                    StartSupportChatRequestDto(
                        category = category.name,
                        reason = reason,
                        message = message
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toSupportChatThread())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun openSupportChat(threadId: String): ApiResult<SupportChatThread> {
        return when (val res = executeBackendCall { it.getSupportChatThread(threadId) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toSupportChatThread())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun sendSupportChatMessage(
        threadId: String,
        body: String,
        attachment: SupportChatDraftAttachment?
    ): ApiResult<SupportChatThread> {
        return when (
            val res = executeBackendCall {
                it.sendSupportChatMessage(
                    threadId,
                    SendSupportChatMessageRequestDto(
                        body = body,
                        attachment = attachment?.let { draft ->
                            SupportChatAttachmentRequestDto(
                                kind = draft.kind,
                                mime = draft.mime,
                                fileName = draft.fileName,
                                dataBase64 = draft.dataBase64
                            )
                        }
                    )
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.toSupportChatThread())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchSessionSnapshot(): ApiResult<Pair<AuthSession, PayoutDetails?>> {
        return when (val res = executeRawBackendCall(isProtectedEndpoint = true) { it.comMe() }) {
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
                            accessToken = NetworkClientFactory.resolveBearerTokenForPath("/me").orEmpty(),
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
        // Admin panel: Settings page writes GET /settings.
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.comSettings() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    val dto = res.data
                    AppRemoteConfig(
                        marqueeText = dto.noticeTickerText?.takeIf { it.isNotBlank() }
                            ?: AppRemoteConfig().marqueeText,
                        marqueeActive = dto.noticeTickerText?.isNotBlank() == true,
                        maintenanceMode = dto.maintenanceMode,
                        referralBonusAmount = dto.referralBonusPaise / 100.0,
                        referralBannerText = AppRemoteConfig().referralBannerText,
                        supportWhatsapp = dto.whatsappNumber?.takeIf { it.isNotBlank() }
                            ?: AppRemoteConfig().supportWhatsapp,
                        supportTelegram = dto.telegramLink?.takeIf { it.isNotBlank() }
                            ?: AppRemoteConfig().supportTelegram,
                        minDepositPaise = dto.minDepositPaise,
                        minWithdrawalPaise = dto.minWithdrawalPaise,
                        maxWithdrawalPaise = dto.maxWithdrawalPaise,
                        withdrawalStart = dto.withdrawalStart.orEmpty(),
                        withdrawalEnd = dto.withdrawalEnd.orEmpty(),
                        firstDepositBonusPercent = dto.firstDepositBonusPercent,
                        withdrawTerms = dto.withdrawTerms.orEmpty(),
                        noticeBoardHtml = dto.noticeBoardHtml.orEmpty(),
                        withdrawEnabled = dto.withdrawEnabled,
                        upiWithdrawEnabled = dto.upiWithdrawEnabled,
                        whatsappEnabled = dto.whatsappEnabled,
                        telegramEnabled = dto.telegramEnabled,
                        noticeTickerTranslations = dto.noticeTickerTranslations.orEmpty()
                    )
                }
            )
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

    override suspend fun fetchUserBids(date: String?, offsetMinutes: Int?, all: Boolean): ApiResult<List<BidReferenceItem>> {
        return when (val res = executeBackendCall { it.getUserBids(date, offsetMinutes, if (all) 1 else null) }) {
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
                    gameType = it.gameKey.ifBlank { it.typeLabel },
                    number = it.number,
                    amount = it.amount.toDouble(),
                    multiplier = it.multiplier,
                    session = it.session
                )
            }
        )
        return when (
            val res = executeBackendCall {
                it.placeMemberBids(req, java.util.UUID.randomUUID().toString())
            }
        ) {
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

    override suspend fun lookupIfsc(ifscCode: String): ApiResult<IfscBranchInfo> {
        return when (val res = executeBackendCall { it.lookupIfsc(ifscCode) }) {
            is ApiResult.Success -> ApiResult.Success(
                IfscBranchInfo(
                    ifsc = res.data.ifsc,
                    bankName = res.data.bankName,
                    branch = res.data.branch,
                    address = res.data.address,
                    city = res.data.city,
                    state = res.data.state,
                    micr = res.data.micr,
                    upi = res.data.upi
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyUpiHolder(upiId: String): ApiResult<AccountVerifyInfo> {
        return when (val res = executeBackendCall { it.verifyUpi(VerifyUpiRequestDto(upiId)) }) {
            is ApiResult.Success -> ApiResult.Success(
                AccountVerifyInfo(
                    verified = res.data.verified,
                    holderName = res.data.holderName,
                    bank = res.data.bank,
                    bankName = res.data.bankName
                )
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun verifyBankHolder(
        accountNumber: String,
        ifscCode: String
    ): ApiResult<AccountVerifyInfo> {
        return when (
            val res = executeBackendCall {
                it.verifyBankAccount(VerifyAccountRequestDto(accountNumber, ifscCode))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                AccountVerifyInfo(
                    verified = res.data.verified,
                    holderName = res.data.holderName,
                    bank = res.data.bank,
                    bankName = res.data.bankName
                )
            )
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
                    ),
                    java.util.UUID.randomUUID().toString()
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
        destination: String,
        otp: String
    ): ApiResult<MemberWithdrawalBundle> {
        return when (
            val res = executeBackendCall {
                it.createMemberWithdrawal(
                    CreateWithdrawalRequestDto(amount = amount, method = method, destination = destination, otp = otp),
                    java.util.UUID.randomUUID().toString()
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

    override suspend fun sendWithdrawalOtp(amount: Double, email: String): ApiResult<WithdrawalOtpResponseDto> {
        return when (val res = executeBackendCall { it.sendWithdrawalOtp(WithdrawalOtpRequestDto(amount = amount, email = email)) }) {
            is ApiResult.Success -> ApiResult.Success(res.data)
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun fetchUserPassbook(date: String?, offsetMinutes: Int?, all: Boolean): ApiResult<List<PassbookReferenceItem>> {
        return when (val res = executeBackendCall { it.getUserPassbook(date, offsetMinutes, if (all) 1 else null) }) {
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
        // Admin panel: Markets page writes GET /markets (_id, name, openTime, closeTime, ...).
        return when (val res = executeBackendCall(isProtectedEndpoint = false) { it.comMarkets() }) {
            is ApiResult.Success -> ApiResult.Success(
                withContext(Dispatchers.Default) {
                    MarketDataSanitizer.sanitizeList(
                        res.data.mapIndexed { idx, dto -> dto.toComDomain(idx) }
                    )
                }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun closeSupportChat(threadId: String): ApiResult<SupportChatThread> {
        return when (val res = executeBackendCall { it.closeSupportChat(threadId) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.toSupportChatThread())
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun rateSupportChat(threadId: String, rating: Int): ApiResult<Unit> {
        return when (val res = executeBackendCall { it.rateSupportChat(threadId, RateSupportChatRequestDto(rating)) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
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
                // Online gateways have no static UPI ID, so only the active flag matters.
                res.data.filter { it.isActive }.map { it.toOption() }
            )
            is ApiResult.Error -> res
            is ApiResult.Loading -> ApiResult.Loading
        }
    }

    override suspend fun createPaymentOrder(amount: Double, gatewayId: String): ApiResult<PaymentOrderResult> {
        return when (
            val res = executeBackendCall {
                it.createPaymentOrder(
                    CreatePaymentOrderRequestDto(amount = amount, gatewayId = gatewayId),
                    java.util.UUID.randomUUID().toString()
                )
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

    override suspend fun cancelPaymentOrder(orderId: String): ApiResult<PaymentOrderResult> {
        return when (val res = executeBackendCall { it.cancelPaymentOrder(orderId) }) {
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
}

private fun SupportChatThreadDto.toSupportChatThread(): SupportChatThread {
    return SupportChatThread(
        id = id,
        category = SupportCategory.entries.firstOrNull { it.name == category } ?: SupportCategory.TECHNICAL,
        reason = reason,
        status = TicketStatus.entries.firstOrNull { it.name == status } ?: TicketStatus.OPEN,
        unread = unread,
        lastMessage = lastMessage,
        lastMessageAt = lastMessageAt,
        createdAt = createdAt,
        messages = messages.map { it.toSupportChatMessage() }
    )
}

private fun com.example.data.remote.SupportChatMessageDto.toSupportChatMessage(): SupportChatMessage {
    return SupportChatMessage(
        id = id,
        isFromAdmin = sender.equals("ADMIN", ignoreCase = true),
        senderName = senderName.ifBlank { if (sender.equals("ADMIN", ignoreCase = true)) "Support Team" else "You" },
        body = body,
        attachment = attachment?.let {
            SupportChatAttachment(
                id = it.id,
                kind = it.kind,
                url = it.url,
                fileName = it.fileName
            )
        },
        createdAt = createdAt
    )
}
