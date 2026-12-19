package com.example.domain.model

import com.example.ui.i18n.tr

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
    val localAvatarUri: String? = null,
    val payoutDetails: PayoutDetails? = null
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val member: MemberProfile,
    val requiresOtp: Boolean = false,
    val walletBalance: Double? = null,
    val mpinLocked: Boolean = false,
    val mpinLockedUntil: String? = null,
    val mpinSet: Boolean = true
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
    val declaredAt: String = "",
    val statusMode: String = if (isOpen) "RUNNING_NOW" else "CLOSED_FOR_TODAY",
    val playEnabled: Boolean = isOpen,
    // Server flags: after the open result only close bids can be placed.
    val openBidsOpen: Boolean = isOpen,
    val closeBidsOpen: Boolean = isOpen,
    val sortOrder: Int = 0,
    // Admin panel market rates: payout for Rs 10 (for example 95 = 1 Ka 95).
    val rateCard: Map<String, Int> = emptyMap(),
    // Admin panel market bid limits in paise (₹10 = 1000, ₹1000 = 100000).
    val minBidPaise: Long = 1000L,
    val maxBidPaise: Long = 100000L
) {
    val canAcceptBids: Boolean
        get() = isOpen && playEnabled && statusMode != "PAUSED" && statusMode != "CLOSED_FOR_TODAY"
    fun parsedChartEntries(): List<MarketChartEntry> {
        return runCatching {
            val safeRows: List<Pair<String, String>> = chartRows.orEmpty()
            safeRows.mapNotNull { row ->
                val rawDate = (row.first as String?)?.trim().orEmpty()
                val rawVal = (row.second as String?)?.trim().orEmpty()
                if (rawDate.isBlank() && rawVal.isBlank()) {
                    null
                } else {
                    val parts = rawVal.split("-").map { it.trim() }
                    MarketChartEntry(
                        dateLabel = rawDate.ifBlank { "--" },
                        openPanna = parts.getOrElse(0) { "***" }.ifBlank { "***" },
                        jodi = parts.getOrElse(1) { "**" }.ifBlank { "**" },
                        closePanna = parts.getOrElse(2) { "***" }.ifBlank { "***" }
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun liveResultSummary(
        rawOverride: String? = null,
        timestampOverride: String? = null
    ): LiveMarketResultSummary {
        return runCatching {
            val safeResult = (resultDisplay as String?).orEmpty()
            val safeOpenTime = (openTime as String?).orEmpty().ifBlank { "--:--" }
            val safeCloseTime = (closeTime as String?).orEmpty().ifBlank { "--:--" }
            val safeDeclaredAt = (declaredAt as String?).orEmpty()

            val raw = (rawOverride ?: safeResult).trim()
            val parts = raw.split("-").map { it.trim() }
            val rawOpen = parts.getOrNull(0).orEmpty()
            val rawJodi = parts.getOrNull(1).orEmpty()
            val rawClose = parts.getOrNull(2).orEmpty()

            fun isPlaceholder(token: String): Boolean =
                token.isBlank() || token.all { it == '*' || it == '-' || it == '?' }

            val openPanna = if (isPlaceholder(rawOpen)) "***" else rawOpen
            val jodi = if (isPlaceholder(rawJodi)) "**" else rawJodi
            val closePanna = if (isPlaceholder(rawClose)) "***" else rawClose

            val hasOpenDigits = openPanna.any { it.isDigit() }
            val hasCloseDigits = closePanna.any { it.isDigit() }

            val status = when {
                hasOpenDigits && hasCloseDigits -> ResultDeclarationStatus.DECLARED
                hasOpenDigits -> ResultDeclarationStatus.OPEN_DECLARED
                else -> ResultDeclarationStatus.PENDING
            }

            val resolvedTimestamp = when {
                !timestampOverride.isNullOrBlank() -> timestampOverride
                status == ResultDeclarationStatus.PENDING -> tr("Awaiting declaration")
                safeDeclaredAt.isNotBlank() -> safeDeclaredAt
                status == ResultDeclarationStatus.OPEN_DECLARED -> tr("Open declared • {0}", safeOpenTime)
                else -> tr("Declared • {0}", safeCloseTime)
            }

            LiveMarketResultSummary(
                openPanna = openPanna,
                jodi = jodi,
                closePanna = closePanna,
                status = status,
                declaredTimestamp = resolvedTimestamp
            )
        }.getOrElse {
            LiveMarketResultSummary(
                openPanna = "***",
                jodi = "**",
                closePanna = "***",
                status = ResultDeclarationStatus.PENDING,
                declaredTimestamp = "Awaiting declaration"
            )
        }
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
        val upper = (marketName as String?).orEmpty().uppercase()
        val timeUpper = (openTime as String?).orEmpty().uppercase()
        return when {
            upper.contains("MORNING") || upper == "SRIDEVI" -> MarketTimeWindow.MORNING
            upper.contains("NIGHT") || upper == "MAIN BAZAR" -> MarketTimeWindow.NIGHT
            timeUpper.contains("AM") -> MarketTimeWindow.MORNING
            else -> MarketTimeWindow.DAY
        }
    }
}

object MarketDataSanitizer {
    fun sanitizeItem(raw: MarketScheduleItem, fallbackIndex: Int = 0): MarketScheduleItem {
        val safeId = (raw.id as String?).orEmpty().trim().ifBlank { "mkt-fallback-$fallbackIndex" }
        val safeName = (raw.marketName as String?).orEmpty().trim().ifBlank { "MARKET ${fallbackIndex + 1}" }
        val rawOpen = (raw.openTime as String?).orEmpty().trim()
        val rawClose = (raw.closeTime as String?).orEmpty().trim()
        val safeOpen = if (rawOpen.isBlank()) "--:--" else MarketLiveClock.displayTime(rawOpen, rawOpen)
        val safeClose = if (rawClose.isBlank()) "--:--" else MarketLiveClock.displayTime(rawClose, rawClose)
        val safeResult = (raw.resultDisplay as String?).orEmpty().trim().ifBlank { "*** - ** - ***" }
        val safeDeclaredAt = (raw.declaredAt as String?).orEmpty().trim()
        val rawRows: List<Pair<String, String>> = (raw.chartRows as List<Pair<String, String>>?).orEmpty()
        val safeRows = rawRows.mapNotNull { entry ->
            val d = (entry.first as String?)?.trim().orEmpty()
            val v = (entry.second as String?)?.trim().orEmpty()
            if (d.isBlank() && v.isBlank()) null else d to v
        }
        val safeStatusMode = (raw.statusMode as String?).orEmpty().trim()
            .ifBlank { if (raw.isOpen) "RUNNING_NOW" else "CLOSED_FOR_TODAY" }
        return MarketScheduleItem(
            id = safeId,
            marketName = safeName,
            openTime = safeOpen,
            closeTime = safeClose,
            resultDisplay = safeResult,
            isOpen = raw.isOpen,
            chartRows = safeRows,
            declaredAt = safeDeclaredAt,
            statusMode = safeStatusMode,
            playEnabled = raw.playEnabled,
            openBidsOpen = raw.openBidsOpen,
            closeBidsOpen = raw.closeBidsOpen,
            sortOrder = raw.sortOrder,
            rateCard = raw.rateCard,
            minBidPaise = raw.minBidPaise,
            maxBidPaise = raw.maxBidPaise
        )
    }

    fun sanitizeList(items: List<MarketScheduleItem>?): List<MarketScheduleItem> {
        if (items.isNullOrEmpty()) return emptyList()
        val seenIds = HashSet<String>(items.size)
        val result = ArrayList<MarketScheduleItem>(items.size)
        items.forEachIndexed { idx, raw ->
            val clean = sanitizeItem(raw, idx)
            if (seenIds.add(clean.id)) {
                result.add(clean)
            }
        }
        return result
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
    val multiplier: Int = 95,
    val payoutAmount: Double = 0.0,
    val createdAt: String = ""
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
    val balanceAfter: Double = 0.0,
    // Extra text from the server, for example "ANMOL MORNING open bid".
    val details: String = ""
)

data class DraftBidItem(
    val id: String,
    val number: String,
    val amount: Int,
    val typeLabel: String,
    val multiplier: Int,
    // Server game key: single, jodi, sp, dp, tp, halfSangam or fullSangam.
    val gameKey: String = "",
    // Bidding side of this bid: OPEN or CLOSE.
    val session: String = "OPEN"
)

data class DepositRecord(
    val id: String,
    val method: String,
    val amount: Double,
    val status: String,
    val timestamp: String,
    val referenceCode: String = "",
    val proofNote: String = "",
    val adminNote: String = ""
)

data class WithdrawalRecord(
    val id: String,
    val destination: String,
    val amount: Double,
    val status: String,
    val timestamp: String,
    val method: String = if (destination.contains("@")) "UPI" else "Bank",
    val payoutDetails: String = "",
    val adminNote: String = ""
)

data class PayoutDetails(
    val upiIdOrPhone: String = "",
    val accountHolderName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = ""
)

/** Bank branch details fetched for an IFSC code. */
data class IfscBranchInfo(
    val ifsc: String = "",
    val bankName: String = "",
    val branch: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val micr: String = "",
    val upi: Boolean = false
)

/** Holder name confirmed by the bank or UPI verification service. */
data class AccountVerifyInfo(
    val verified: Boolean = false,
    val holderName: String = "",
    val bank: String = "",
    val bankName: String = ""
)

data class AdminUserRecord(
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
    val isPinned: Boolean = false,
    val translations: Map<String, String> = emptyMap()
)

data class NotificationItem(
    val id: String,
    val title: String,
    val description: String,
    val category: NotificationCategory,
    val dateLabel: String,
    val timeLabel: String,
    val isRead: Boolean,
    val titleTranslations: Map<String, String> = emptyMap(),
    val descriptionTranslations: Map<String, String> = emptyMap(),
    /** Support chat thread to open when this notification is tapped. */
    val threadId: String = ""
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

data class SupportChatAttachment(
    val id: String = "",
    val kind: String = "",
    val url: String = "",
    val fileName: String = ""
)

data class SupportChatMessage(
    val id: String,
    val isFromAdmin: Boolean,
    val senderName: String = "",
    val body: String = "",
    val attachment: SupportChatAttachment? = null,
    val createdAt: String = ""
)

data class SupportChatThread(
    val id: String,
    val category: SupportCategory,
    val reason: String = "",
    val status: TicketStatus = TicketStatus.OPEN,
    val unread: Int = 0,
    val lastMessage: String = "",
    val lastMessageAt: String = "",
    val createdAt: String = "",
    val messages: List<SupportChatMessage> = emptyList()
)

/** A file the member picked to send with the next chat message. */
data class SupportChatDraftAttachment(
    val kind: String,
    val mime: String,
    val fileName: String,
    val dataBase64: String
)

data class FaqTranslation(
    val question: String = "",
    val answer: String = ""
)

data class FaqItem(
    val id: String,
    val category: String,
    val question: String,
    val answer: String,
    val translations: Map<String, FaqTranslation> = emptyMap()
)

/** One APK build that the admin panel published under App Update. */
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val forceUpdate: Boolean,
    val sha256: String = ""
)

data class AccountPreferences(
    val biometricEnabled: Boolean = false,
    val mpinConfigured: Boolean = false,
    // Saved across app restarts: true between password login and MPIN verify.
    val mpinVerifyPending: Boolean = false,
    // Server MPIN status for the pending verify/setup screen after a restart.
    val mpinSetOnServer: Boolean = true,
    val announcementsPushEnabled: Boolean = true,
    val securityAlertsPushEnabled: Boolean = true,
    val compactDashboardMode: Boolean = false,
    val marketPushEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val notificationPermissionPrompted: Boolean = false,
    val appLanguage: String = "English",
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

/** A merchant UPI account connected from the Admin Panel. */
data class PaymentGatewayOption(
    val id: String,
    val label: String,
    val provider: String,
    val merchantName: String,
    val upiId: String
)

/** A UPI payment order created for a wallet top-up. */
data class PaymentOrder(
    val id: String,
    val amount: Double,
    val status: String,
    val provider: String,
    val upiIntent: String,
    val checkoutUrl: String = "",
    val gatewayLabel: String = "",
    val merchantName: String = "",
    val upiId: String = "",
    val depositId: String = "",
    val note: String = "",
    val createdAt: String = "",
    val paidAt: String = ""
) {
    val isPaid: Boolean get() = status.equals("PAID", ignoreCase = true)
    val isFailed: Boolean get() = status.equals("FAILED", ignoreCase = true)
}

data class PaymentOrderResult(
    val order: PaymentOrder,
    val walletBalance: Double? = null,
    val credited: Boolean = false,
    val message: String = ""
)

/** Admin view of a connected merchant account (secrets never returned). */
data class AdminPaymentGateway(
    val id: String,
    val label: String,
    val provider: String,
    val merchantName: String,
    val upiId: String,
    val keyId: String = "",
    val hasKeySecret: Boolean = false,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: String = ""
)

data class PaymentGatewayInput(
    val label: String,
    val provider: String,
    val merchantName: String = "",
    val upiId: String,
    val keyId: String = "",
    val keySecret: String = "",
    val webhookSecret: String = "",
    val isActive: Boolean = true
)
