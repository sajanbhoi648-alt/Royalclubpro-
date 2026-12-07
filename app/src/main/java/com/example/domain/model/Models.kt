package com.example.domain.model

enum class MembershipTier(val label: String) {
    ROYAL_PLATINUM("Royal Platinum"),
    ROYAL_GOLD("Royal Gold"),
    ROYAL_SILVER("Royal Silver")
}

enum class NotificationCategory(val label: String) {
    ANNOUNCEMENT("Announcement"),
    SECURITY("Security Alert"),
    ACCOUNT("Account Update")
}

enum class SupportCategory(val label: String) {
    ACCOUNT_ACCESS("Account & Access"),
    SECURITY_MPIN("MPIN & Biometrics"),
    NOTIFICATIONS("Push Notifications"),
    MEMBERSHIP("Membership Tier"),
    TECHNICAL("Technical Issue")
}

enum class TicketPriority(val label: String) {
    NORMAL("Normal"),
    HIGH("High Priority"),
    URGENT("Urgent")
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved")
}

enum class UserRole {
    MEMBER,
    ADMIN
}

enum class AdminSection(val title: String) {
    OVERVIEW("Overview"),
    USERS("Users"),
    MARKET_RESULTS("Market Results"),
    ANNOUNCEMENTS("Announcements"),
    NOTIFICATIONS("Notifications"),
    SUPPORT("Support"),
    SETTINGS("Settings"),
    AUDIT("Audit"),
    PROFILE("Admin Profile")
}

enum class MarketTimeWindow(val label: String) {
    ALL("ALL MARKETS"),
    MORNING("MORNING"),
    DAY("DAY"),
    NIGHT("NIGHT")
}

enum class MarketBoardFilter(val label: String) {
    ALL("ALL MARKETS"),
    MORNING("MORNING"),
    DAY("DAY"),
    NIGHT("NIGHT"),
    DECLARED_TODAY("DECLARED TODAY")
}

enum class ResultDeclarationStatus(val label: String) {
    DECLARED("DECLARED"),
    OPEN_DECLARED("OPEN DECLARED"),
    PENDING("PENDING")
}

data class LiveMarketResultSummary(
    val openPanna: String,
    val jodi: String,
    val closePanna: String,
    val status: ResultDeclarationStatus,
    val declaredTimestamp: String
) {
    val formattedDisplay: String
        get() = "$openPanna - $jodi - $closePanna"
}

data class AdminProfile(
    val adminId: String,
    val fullName: String,
    val email: String,
    val roleLabel: String,
    val lastLoginAt: String
)

data class AdminAuthSession(
    val accessToken: String,
    val admin: AdminProfile
)

data class MemberProfile(
    val memberId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val tier: MembershipTier,
    val memberSince: String,
    val statusLabel: String,
    val securityScore: Int,
    val isEmailVerified: Boolean,
    val isPhoneVerified: Boolean,
    val role: UserRole = UserRole.MEMBER,
    val referenceBadgeValue: String = "0",
    val localAvatarUri: String? = null
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val member: MemberProfile,
    val requiresOtp: Boolean = false,
    val walletBalance: Double? = null
)

data class MarketChartEntry(
    val dateLabel: String,
    val openPanna: String,
    val jodi: String,
    val closePanna: String
) {
    val fullDisplay: String get() = "$openPanna - $jodi - $closePanna"
}

data class MarketScheduleItem(
    val id: String,
    val marketName: String,
    val openTime: String,
    val closeTime: String,
    val resultDisplay: String,
    val isOpen: Boolean,
    val chartRows: List<Pair<String, String>> = emptyList(),
    val declaredAt: String = ""
) {
    fun parsedChartEntries(): List<MarketChartEntry> {
        return chartRows.map { (date, raw) ->
            val parts = raw.split("-").map { it.trim() }
            MarketChartEntry(
                dateLabel = date,
                openPanna = parts.getOrElse(0) { "***" },
                jodi = parts.getOrElse(1) { "**" },
                closePanna = parts.getOrElse(2) { "***" }
            )
        }
    }

    fun liveResultSummary(
        rawOverride: String? = null,
        timestampOverride: String? = null
    ): LiveMarketResultSummary {
        val raw = (rawOverride ?: resultDisplay).trim()
        val parts = raw.split("-").map { it.trim() }
        val rawOpen = parts.getOrNull(0).orEmpty()
        val rawJodi = parts.getOrNull(1).orEmpty()
        val rawClose = parts.getOrNull(2).orEmpty()

        fun isPlaceholder(token: String): Boolean =
            token.isBlank() || token.all { it == '*' || it == '-' || it == '?' }

        val openPanna = if (isPlaceholder(rawOpen)) "---" else rawOpen
        val jodi = if (isPlaceholder(rawJodi)) "--" else rawJodi
        val closePanna = if (isPlaceholder(rawClose)) "---" else rawClose

        val hasOpenDigits = openPanna.any { it.isDigit() }
        val hasCloseDigits = closePanna.any { it.isDigit() }

        val status = when {
            hasOpenDigits && hasCloseDigits -> ResultDeclarationStatus.DECLARED
            hasOpenDigits -> ResultDeclarationStatus.OPEN_DECLARED
            else -> ResultDeclarationStatus.PENDING
        }

        val resolvedTimestamp = when {
            !timestampOverride.isNullOrBlank() -> timestampOverride
            status == ResultDeclarationStatus.PENDING -> "Awaiting declaration"
            declaredAt.isNotBlank() -> declaredAt
            status == ResultDeclarationStatus.OPEN_DECLARED -> "Open declared • $openTime"
            else -> "Declared • $closeTime"
        }

        return LiveMarketResultSummary(
            openPanna = openPanna,
            jodi = jodi,
            closePanna = closePanna,
            status = status,
            declaredTimestamp = resolvedTimestamp
        )
    }

    fun matchesBoardFilter(filter: MarketBoardFilter): Boolean {
        return when (filter) {
            MarketBoardFilter.ALL -> true
            MarketBoardFilter.MORNING -> inferTimeWindow() == MarketTimeWindow.MORNING
            MarketBoardFilter.DAY -> inferTimeWindow() == MarketTimeWindow.DAY
            MarketBoardFilter.NIGHT -> inferTimeWindow() == MarketTimeWindow.NIGHT
            MarketBoardFilter.DECLARED_TODAY ->
                liveResultSummary().status != ResultDeclarationStatus.PENDING
        }
    }

    fun inferTimeWindow(): MarketTimeWindow {
        val upper = marketName.uppercase()
        val timeUpper = openTime.uppercase()
        return when {
            upper.contains("MORNING") || upper == "SRIDEVI" -> MarketTimeWindow.MORNING
            upper.contains("NIGHT") || upper == "MAIN BAZAR" -> MarketTimeWindow.NIGHT
            timeUpper.contains("AM") -> MarketTimeWindow.MORNING
            else -> MarketTimeWindow.DAY
        }
    }
}

data class BidReferenceItem(
    val id: String,
    val marketName: String,
    val sessionLabel: String,
    val referenceValue: String,
    val dateLabel: String,
    val statusLabel: String,
    val gameType: String = "Single Digit",
    val numberValue: String = "5",
    val amount: Double = 10.0,
    val multiplier: Int = 95
)

data class PassbookReferenceItem(
    val id: String,
    val title: String,
    val referenceCode: String,
    val dateTimeLabel: String,
    val categoryLabel: String,
    val transactionType: String = "BID",
    val gameType: String = "Single Digit",
    val session: String = "OPEN",
    val numberValue: String = "-",
    val isDebit: Boolean = true,
    val amount: Double = 0.0,
    val balanceBefore: Double = 0.0,
    val balanceAfter: Double = 0.0
)

data class DraftBidItem(
    val id: String,
    val number: String,
    val amount: Int,
    val typeLabel: String,
    val multiplier: Int
)

data class DepositRecord(
    val id: String,
    val method: String,
    val amount: Double,
    val status: String,
    val timestamp: String
)

data class WithdrawalRecord(
    val id: String,
    val destination: String,
    val amount: Double,
    val status: String,
    val timestamp: String
)

data class PayoutDetails(
    val upiIdOrPhone: String = "",
    val accountHolderName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = ""
)

data class AdminUserRecord(
    val id: String,
    val fullName: String,
    val phone: String,
    val tier: String,
    val status: String,
    val lastActive: String
)

data class AdminAuditEntry(
    val id: String,
    val actor: String,
    val action: String,
    val target: String,
    val timestamp: String
)

data class AnnouncementItem(
    val id: String,
    val title: String,
    val summary: String,
    val fullContent: String,
    val badge: String,
    val timestamp: String,
    val isPinned: Boolean = false
)

data class NotificationItem(
    val id: String,
    val title: String,
    val description: String,
    val category: NotificationCategory,
    val dateLabel: String,
    val timeLabel: String,
    val isRead: Boolean
)

data class SupportTicket(
    val id: String,
    val subject: String,
    val category: SupportCategory,
    val priority: TicketPriority,
    val message: String,
    val status: TicketStatus,
    val createdAt: String,
    val adminReply: String = ""
)

data class FaqItem(
    val id: String,
    val category: String,
    val question: String,
    val answer: String
)

data class AccountPreferences(
    val biometricEnabled: Boolean = false,
    val mpinConfigured: Boolean = false,
    val announcementsPushEnabled: Boolean = true,
    val securityAlertsPushEnabled: Boolean = true,
    val compactDashboardMode: Boolean = false,
    val notificationPermissionPrompted: Boolean = false,
    val appLanguage: String = "हिन्दी",
    val fcmTokenPreview: String = "Pending FCM Registration",
    val localAvatarUri: String? = null,
    val lastMemberId: String? = null
)

sealed interface ApiError {
    data object NetworkOffline : ApiError
    data class BackendNotConfigured(val message: String) : ApiError
    data class ServerError(val code: Int, val message: String) : ApiError
    data class ValidationError(val message: String) : ApiError
    data class Unauthorized(val message: String) : ApiError
    data class Forbidden(val message: String) : ApiError
}

sealed interface ApiResult<out T> {
    data object Loading : ApiResult<Nothing>
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val error: ApiError) : ApiResult<Nothing>
}
