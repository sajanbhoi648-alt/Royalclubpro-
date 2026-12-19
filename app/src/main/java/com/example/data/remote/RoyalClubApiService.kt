package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

@JsonClass(generateAdapter = true)
data class EmailLoginRequestDto(
    @Json(name = "login_id") val loginId: String,
    @Json(name = "password") val password: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "username") val username: String? = null
)

@JsonClass(generateAdapter = true)
data class OtpAuthRequestDto(
    @Json(name = "action") val action: String,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "contact") val contact: String? = null,
    @Json(name = "otp") val otp: String? = null,
    @Json(name = "flow_type") val flowType: String? = null,
    @Json(name = "new_password") val newPassword: String? = null,
    @Json(name = "new_mpin") val newMpin: String? = null
)

@JsonClass(generateAdapter = true)
data class SessionActionRequestDto(
    @Json(name = "action") val action: String,
    @Json(name = "mpin") val mpin: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "biometric_enabled") val biometricEnabled: Boolean? = null,
    @Json(name = "announcements_push_enabled") val announcementsPushEnabled: Boolean? = null,
    @Json(name = "security_alerts_push_enabled") val securityAlertsPushEnabled: Boolean? = null,
    @Json(name = "compact_dashboard_mode") val compactDashboardMode: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val member: MemberProfileDto
)

@JsonClass(generateAdapter = true)
data class MemberProfileDto(
    val memberId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val tier: String,
    val memberSince: String,
    val statusLabel: String,
    val securityScore: Int,
    val isEmailVerified: Boolean,
    val isPhoneVerified: Boolean
)

@JsonClass(generateAdapter = true)
data class AccountSettingsDto(
    val biometricEnabled: Boolean,
    val announcementsPushEnabled: Boolean,
    val securityAlertsPushEnabled: Boolean,
    val compactDashboardMode: Boolean
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    val id: String,
    val title: String,
    val summary: String,
    val fullContent: String,
    val badge: String,
    val timestamp: String,
    val isPinned: Boolean
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: String,
    val title: String,
    val description: String,
    @Json(name = "titleTranslations") val titleTranslations: Map<String, String>? = null,
    @Json(name = "descriptionTranslations") val descriptionTranslations: Map<String, String>? = null,
    val category: String,
    val threadId: String = "",
    val dateLabel: String,
    val timeLabel: String,
    val isRead: Boolean
)

@JsonClass(generateAdapter = true)
data class FcmTokenSyncDto(
    val token: String,
    val platform: String = "android",
    val topics: List<String>
)

@JsonClass(generateAdapter = true)
data class SupportTicketRequestDto(
    val subject: String,
    val category: String,
    val priority: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class SupportTicketDto(
    val id: String,
    val subject: String,
    val category: String,
    val priority: String,
    val message: String,
    val status: String,
    val adminReply: String = "",
    val createdAt: String
)

@JsonClass(generateAdapter = true)
data class SupportChatAttachmentRequestDto(
    val kind: String,
    val mime: String,
    val fileName: String,
    val dataBase64: String
)

@JsonClass(generateAdapter = true)
data class SupportChatAttachmentDto(
    val id: String = "",
    val kind: String = "",
    val url: String = "",
    val fileName: String = ""
)

@JsonClass(generateAdapter = true)
data class SupportChatMessageDto(
    val id: String,
    val sender: String = "USER",
    val senderName: String = "",
    val body: String = "",
    val attachment: SupportChatAttachmentDto? = null,
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class SupportChatThreadDto(
    val id: String,
    val category: String = "TECHNICAL",
    val reason: String = "",
    val status: String = "OPEN",
    val unread: Int = 0,
    val lastMessage: String = "",
    val lastMessageAt: String = "",
    val createdAt: String = "",
    val messages: List<SupportChatMessageDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StartSupportChatRequestDto(
    val category: String,
    val reason: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class SendSupportChatMessageRequestDto(
    val body: String,
    val attachment: SupportChatAttachmentRequestDto? = null
)

@JsonClass(generateAdapter = true)
data class RateSupportChatRequestDto(
    val rating: Int
)

@JsonClass(generateAdapter = true)
data class ApiMessageDto(
    val message: String
)

@JsonClass(generateAdapter = true)
data class MarketScheduleDto(
    val id: String? = null,
    val marketName: String? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val resultDisplay: String? = null,
    val isOpen: Boolean? = null,
    val statusMode: String? = null,
    val playEnabled: Boolean? = null,
    val sortOrder: Int? = null,
    val declaredAt: String? = null,
    val chartRows: List<List<String?>?>? = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminLoginRequestDto(
    val adminEmail: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AdminProfileDto(
    val adminId: String,
    val fullName: String,
    val email: String,
    val roleLabel: String,
    val lastLoginAt: String
)

@JsonClass(generateAdapter = true)
data class AdminAuthResponseDto(
    val accessToken: String,
    val admin: AdminProfileDto
)

@JsonClass(generateAdapter = true)
data class AdminUserDto(
    val id: String,
    val fullName: String,
    val phone: String,
    val tier: String,
    val status: String,
    val lastActive: String,
    val memberId: String = "",
    val email: String = "",
    val walletBalance: Double = 0.0,
    val totalBidsCount: Int = 0,
    val totalBidAmount: Double = 0.0,
    val referralCode: String = "",
    val blockedReason: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminMarketUpdateDto(
    val resultDisplay: String? = null,
    val isOpen: Boolean? = null,
    val marketName: String? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val statusMode: String? = null,
    val playEnabled: Boolean? = null,
    val sortOrder: Int? = null,
    val syncToChart: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class AdminUserStatusUpdateDto(
    val status: String,
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminAnnouncementRequestDto(
    val title: String,
    val summary: String,
    val badge: String
)

@JsonClass(generateAdapter = true)
data class AdminNotificationBroadcastDto(
    val title: String,
    val body: String,
    val category: String
)

@JsonClass(generateAdapter = true)
data class AdminAuditDto(
    val id: String,
    val actor: String,
    val action: String,
    val target: String,
    val timestamp: String
)

@JsonClass(generateAdapter = true)
data class PincodeLocationDto(
    val pincode: String,
    val city: String,
    val state: String
)

interface RoyalClubApiService {
    // --- Live admin API (api.royalclubpro.com/api) ---------------------------
    @POST("auth/login")
    suspend fun comLogin(@Body body: ComLoginRequest): Response<ResponseBody>

    @POST("auth/refresh")
    suspend fun comRefresh(@Body body: ComRefreshRequest): Response<ResponseBody>

    @POST("auth/logout")
    suspend fun comLogout(): Response<ResponseBody>

    @GET("me")
    suspend fun comMe(): Response<ResponseBody>

    @PATCH("me")
    suspend fun comUpdateProfile(@Body body: ComProfileUpdateRequest): Response<ResponseBody>

    @POST("me/email/otp")
    suspend fun comSendEmailOtp(@Body body: EmailOtpRequestDto): Response<ResponseBody>

    @POST("me/email/verify")
    suspend fun comVerifyEmailOtp(@Body body: EmailVerifyRequestDto): Response<ResponseBody>

    @GET("markets")
    suspend fun comMarkets(): Response<List<ComMarketDto>>

    @GET("banners")
    suspend fun comBanners(@Query("platform") platform: String = "app"): Response<List<ComBannerDto>>

    @GET("faqs")
    suspend fun comFaqs(): Response<List<ComFaqDto>>

    @GET("settings")
    suspend fun comSettings(): Response<ComSettingsDto>

    @GET("pincode/{pin}")
    suspend fun lookupPincode(@Path("pin") pin: String): Response<PincodeLocationDto>
    // ------------------------------------------------------------------------

    @POST("login.php")
    suspend fun loginWithEmail(@Body body: EmailLoginRequestDto): Response<ResponseBody>

    @POST("otp_auth.php")
    suspend fun otpAuthAction(@Body body: OtpAuthRequestDto): Response<ResponseBody>

    @GET("session.php")
    suspend fun getSessionProfile(): Response<ResponseBody>

    @POST("session.php")
    suspend fun postSessionAction(
        @Body body: SessionActionRequestDto,
        @Tag actionTag: String? = null
    ): Response<ResponseBody>

    @GET("markets")
    suspend fun getMarkets(): Response<List<MarketScheduleDto>>

    @GET("announcements")
    suspend fun getAnnouncements(): Response<List<AnnouncementDto>>

    @GET("notifications")
    suspend fun getNotifications(): Response<List<NotificationDto>>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: String): Response<ApiMessageDto>

    @POST("notifications/fcm-token")
    suspend fun syncFcmToken(@Body body: FcmTokenSyncDto): Response<ApiMessageDto>

    @GET("support/tickets")
    suspend fun getSupportTickets(): Response<List<SupportTicketDto>>

    @POST("support/tickets")
    suspend fun submitSupportTicket(@Body body: SupportTicketRequestDto): Response<SupportTicketDto>

    @GET("support/chat/threads")
    suspend fun getSupportChatThreads(): Response<List<SupportChatThreadDto>>

    @POST("support/chat/threads")
    suspend fun startSupportChat(@Body body: StartSupportChatRequestDto): Response<SupportChatThreadDto>

    @GET("support/chat/threads/{id}")
    suspend fun getSupportChatThread(@Path("id") threadId: String): Response<SupportChatThreadDto>

    @POST("support/chat/threads/{id}/messages")
    suspend fun sendSupportChatMessage(
        @Path("id") threadId: String,
        @Body body: SendSupportChatMessageRequestDto
    ): Response<SupportChatThreadDto>

    @POST("support/chat/threads/{id}/close")
    suspend fun closeSupportChat(@Path("id") threadId: String): Response<SupportChatThreadDto>

    @POST("support/chat/threads/{id}/rating")
    suspend fun rateSupportChat(
        @Path("id") threadId: String,
        @Body body: RateSupportChatRequestDto
    ): Response<ApiMessageDto>

    @GET("app-config")
    suspend fun getAppConfig(): Response<AppConfigDto>

    @GET("app-update/latest")
    suspend fun comAppUpdate(): Response<ComAppReleaseDto>

    @PUT("session/payout-details")
    suspend fun updatePayoutDetails(@Body body: PayoutDetailsDto): Response<PayoutDetailsDto>

    @GET("bids")
    suspend fun getUserBids(
        @Query("date") date: String? = null,
        @Query("offsetMinutes") offsetMinutes: Int? = null,
        @Query("all") all: Int? = null
    ): Response<List<MemberBidDto>>

    @POST("bids")
    suspend fun placeMemberBids(
        @Body body: PlaceBidsRequestDto,
        // One key per tap, so a double tap cannot charge twice (app spec 15).
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<PlaceBidsResponseDto>

    @GET("deposits")
    suspend fun getUserDeposits(): Response<List<MemberDepositDto>>

    @POST("deposits")
    suspend fun createMemberDeposit(
        @Body body: CreateDepositRequestDto,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<MemberDepositDto>

    @GET("withdrawals")
    suspend fun getUserWithdrawals(): Response<List<MemberWithdrawalDto>>

    @POST("withdrawals/otp")
    suspend fun sendWithdrawalOtp(
        @Body body: WithdrawalOtpRequestDto
    ): Response<WithdrawalOtpResponseDto>

    @POST("withdrawals")
    suspend fun createMemberWithdrawal(
        @Body body: CreateWithdrawalRequestDto,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<MemberWithdrawalResponseDto>

    @GET("passbook")
    suspend fun getUserPassbook(
        @Query("date") date: String? = null,
        @Query("offsetMinutes") offsetMinutes: Int? = null,
        @Query("all") all: Int? = null
    ): Response<List<MemberPassbookDto>>

    @GET("referrals/stats")
    suspend fun getUserReferralStats(): Response<ReferralMemberStatsDto>

    // Server-authorized Admin endpoints
    @POST("admin/auth/login")
    suspend fun adminLogin(@Body body: AdminLoginRequestDto): Response<AdminAuthResponseDto>

    @POST("admin/auth/logout")
    suspend fun adminLogout(): Response<ApiMessageDto>

    @GET("admin/summary")
    suspend fun adminGetSummary(): Response<AdminDashboardSummaryDto>

    @GET("admin/config")
    suspend fun adminGetConfig(): Response<AppConfigDto>

    @PUT("admin/config")
    suspend fun adminUpdateConfig(@Body body: AppConfigDto): Response<AppConfigDto>

    @GET("admin/users")
    suspend fun adminGetUsers(
        @Query("search") search: String = "",
        @Query("status") status: String = ""
    ): Response<List<AdminUserDto>>

    @PATCH("admin/users/{id}/status")
    suspend fun adminUpdateUserStatus(
        @Path("id") userId: String,
        @Body body: AdminUserStatusUpdateDto
    ): Response<AdminUserDto>

    @POST("admin/users/{id}/wallet-adjust")
    suspend fun adminAdjustUserWallet(
        @Path("id") userId: String,
        @Body body: AdminWalletAdjustRequestDto
    ): Response<AdminWalletAdjustResponseDto>

    @GET("admin/markets")
    suspend fun adminGetMarkets(): Response<List<MarketScheduleDto>>

    @POST("admin/markets")
    suspend fun adminCreateMarket(@Body body: AdminCreateMarketRequestDto): Response<MarketScheduleDto>

    @PATCH("admin/markets/reorder")
    suspend fun adminReorderMarkets(@Body body: AdminReorderMarketsRequestDto): Response<List<MarketScheduleDto>>

    @PATCH("admin/markets/{id}")
    suspend fun adminUpdateMarket(
        @Path("id") marketId: String,
        @Body body: AdminMarketUpdateDto
    ): Response<MarketScheduleDto>

    @PUT("admin/markets/{id}/charts")
    suspend fun adminUpdateMarketCharts(
        @Path("id") marketId: String,
        @Body body: AdminUpdateChartsRequestDto
    ): Response<MarketScheduleDto>

    @GET("admin/bids")
    suspend fun adminGetBids(
        @Query("market") market: String = "",
        @Query("date") date: String = "",
        @Query("user") user: String = "",
        @Query("status") status: String = ""
    ): Response<List<AdminBidDto>>

    @PATCH("admin/bids/{id}/settle")
    suspend fun adminSettleBid(
        @Path("id") bidId: String,
        @Body body: AdminSettleBidRequestDto
    ): Response<AdminBidDto>

    @POST("admin/markets/{id}/settle-bids")
    suspend fun adminBulkSettleMarketBids(
        @Path("id") marketId: String,
        @Body body: AdminBulkSettleRequestDto
    ): Response<AdminBulkSettleResponseDto>

    @GET("admin/deposits")
    suspend fun adminGetDeposits(
        @Query("status") status: String = "",
        @Query("search") search: String = ""
    ): Response<List<AdminDepositDto>>

    @PATCH("admin/deposits/{id}/review")
    suspend fun adminReviewDeposit(
        @Path("id") depositId: String,
        @Body body: AdminReviewFinanceRequestDto
    ): Response<AdminDepositDto>

    @GET("admin/withdrawals")
    suspend fun adminGetWithdrawals(
        @Query("status") status: String = "",
        @Query("search") search: String = ""
    ): Response<List<AdminWithdrawalDto>>

    @PATCH("admin/withdrawals/{id}/review")
    suspend fun adminReviewWithdrawal(
        @Path("id") withdrawalId: String,
        @Body body: AdminReviewFinanceRequestDto
    ): Response<AdminWithdrawalDto>

    @GET("admin/passbook")
    suspend fun adminGetPassbook(
        @Query("type") type: String = "",
        @Query("search") search: String = ""
    ): Response<List<AdminPassbookDto>>

    @GET("admin/referrals")
    suspend fun adminGetReferrals(): Response<AdminReferralOverviewDto>

    @GET("admin/support/tickets")
    suspend fun adminGetSupportTickets(): Response<List<AdminSupportTicketDto>>

    @PATCH("admin/support/tickets/{id}")
    suspend fun adminUpdateSupportTicket(
        @Path("id") ticketId: String,
        @Body body: AdminTicketUpdateRequestDto
    ): Response<AdminSupportTicketDto>

    @GET("admin/announcements")
    suspend fun adminGetAnnouncements(): Response<List<AnnouncementDto>>

    @POST("admin/announcements")
    suspend fun adminCreateAnnouncement(@Body body: AdminAnnouncementRequestDto): Response<AnnouncementDto>

    @PATCH("admin/announcements/{id}")
    suspend fun adminUpdateAnnouncement(
        @Path("id") announcementId: String,
        @Body body: AdminAnnouncementPatchDto
    ): Response<AnnouncementDto>

    @DELETE("admin/announcements/{id}")
    suspend fun adminDeleteAnnouncement(@Path("id") announcementId: String): Response<ApiMessageDto>

    @POST("admin/notifications/broadcast")
    suspend fun adminBroadcastNotification(@Body body: AdminNotificationBroadcastDto): Response<ApiMessageDto>

    @GET("admin/audit-logs")
    suspend fun adminGetAuditLogs(): Response<List<AdminAuditDto>>

    // Bank branch lookup for the withdrawal bank form.
    @GET("bank/ifsc/{ifsc}")
    suspend fun lookupIfsc(
        @Path("ifsc") ifsc: String
    ): Response<IfscBranchDto>

    // Holder name check for the withdrawal bank and UPI forms.
    @POST("bank/verify-upi")
    suspend fun verifyUpi(
        @Body body: VerifyUpiRequestDto
    ): Response<AccountVerifyDto>

    @POST("bank/verify-account")
    suspend fun verifyBankAccount(
        @Body body: VerifyAccountRequestDto
    ): Response<AccountVerifyDto>

    // UPI payment gateway
    @GET("payments/gateways")
    suspend fun getPaymentGateways(): Response<List<PaymentGatewayDto>>

    @POST("payments/orders")
    suspend fun createPaymentOrder(
        @Body body: CreatePaymentOrderRequestDto,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<CreatePaymentOrderResponseDto>

    @POST("payments/orders/{id}/sync")
    suspend fun syncPaymentOrder(
        @Path("id") orderId: String
    ): Response<PaymentOrderStatusResponseDto>

    @POST("payments/orders/{id}/cancel")
    suspend fun cancelPaymentOrder(
        @Path("id") orderId: String
    ): Response<PaymentOrderStatusResponseDto>

    @GET("admin/payment-gateways")
    suspend fun adminGetPaymentGateways(): Response<List<PaymentGatewayDto>>

    @POST("admin/payment-gateways")
    suspend fun adminCreatePaymentGateway(
        @Body body: AdminPaymentGatewayRequestDto
    ): Response<PaymentGatewayDto>

    @PATCH("admin/payment-gateways/{id}")
    suspend fun adminUpdatePaymentGateway(
        @Path("id") gatewayId: String,
        @Body body: AdminPaymentGatewayPatchDto
    ): Response<PaymentGatewayDto>

    @DELETE("admin/payment-gateways/{id}")
    suspend fun adminDeletePaymentGateway(
        @Path("id") gatewayId: String
    ): Response<ApiMessageDto>
}
