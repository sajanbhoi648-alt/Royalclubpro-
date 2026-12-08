package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Tag

@JsonClass(generateAdapter = true)
data class EmailLoginRequestDto(
    @Json(name = "login_id") val loginId: String,
    @Json(name = "password") val password: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "username") val username: String? = null
)

@JsonClass(generateAdapter = true)
data class SignupRequestDto(
    @Json(name = "full_name") val fullName: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "username") val username: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "password") val password: String,
    @Json(name = "referral_code") val referralCode: String? = null
)

@JsonClass(generateAdapter = true)
data class OtpAuthRequestDto(
    @Json(name = "action") val action: String,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "contact") val contact: String? = null,
    @Json(name = "otp") val otp: String? = null,
    @Json(name = "flow_type") val flowType: String? = null,
    @Json(name = "new_password") val newPassword: String? = null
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
    val category: String,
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
    val createdAt: String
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
    val lastActive: String
)

@JsonClass(generateAdapter = true)
data class AdminMarketUpdateDto(
    val resultDisplay: String,
    val isOpen: Boolean
)

@JsonClass(generateAdapter = true)
data class AdminUserStatusUpdateDto(
    val status: String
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

interface RoyalClubApiService {
    @POST("login.php")
    suspend fun loginWithEmail(@Body body: EmailLoginRequestDto): Response<ResponseBody>

    @POST("signup.php")
    suspend fun signup(@Body body: SignupRequestDto): Response<ResponseBody>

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

    // Server-authorized Admin endpoints
    @POST("admin/auth/login")
    suspend fun adminLogin(@Body body: AdminLoginRequestDto): Response<AdminAuthResponseDto>

    @POST("admin/auth/logout")
    suspend fun adminLogout(): Response<ApiMessageDto>

    @GET("admin/users")
    suspend fun adminGetUsers(): Response<List<AdminUserDto>>

    @PATCH("admin/users/{id}/status")
    suspend fun adminUpdateUserStatus(
        @Path("id") userId: String,
        @Body body: AdminUserStatusUpdateDto
    ): Response<AdminUserDto>

    @PATCH("admin/markets/{id}")
    suspend fun adminUpdateMarket(
        @Path("id") marketId: String,
        @Body body: AdminMarketUpdateDto
    ): Response<MarketScheduleDto>

    @POST("admin/announcements")
    suspend fun adminCreateAnnouncement(@Body body: AdminAnnouncementRequestDto): Response<AnnouncementDto>

    @POST("admin/notifications/broadcast")
    suspend fun adminBroadcastNotification(@Body body: AdminNotificationBroadcastDto): Response<ApiMessageDto>

    @GET("admin/audit-logs")
    suspend fun adminGetAuditLogs(): Response<List<AdminAuditDto>>
}
