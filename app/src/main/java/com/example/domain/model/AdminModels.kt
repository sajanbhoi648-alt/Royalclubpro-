package com.example.domain.model

enum class MarketStatusMode(val label: String) {
    RUNNING_NOW("Running Now"),
    RUNNING_FOR_CLOSE("Running for Close"),
    CLOSED_FOR_TODAY("Closed for Today"),
    PAUSED("Paused");

    companion object {
        fun fromWire(value: String?): MarketStatusMode {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: RUNNING_NOW
        }
    }
}

data class AppRemoteConfig(
    val marqueeText: String = "Minimum Bid ₹10 • Maximum Bid ₹10000 • Welcome to ROYAL CLUB PRO",
    val marqueeActive: Boolean = true,
    val homeBannerTitle: String = "ROYAL CLUB Pro",
    val homeBannerSubtitle: String = "Welcome to Success",
    val appVersion: String = "v1.0.0",
    val supportPhone: String = "+91 9172264511",
    val supportWhatsapp: String = "+91 9172264511",
    val supportTelegram: String = "https://t.me/RoyalClubMatka",
    val supportEmail: String = "support@royalclubpro.com",
    val supportHours: String = "Mon – Sun • 08:00 AM – 11:30 PM IST (24/7 Priority Desk)",
    val minBid: Int = 10,
    val maxBid: Int = 10000,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled maintenance in progress. Please try again shortly.",
    val referralEnabled: Boolean = true,
    val referralBonusAmount: Double = 50.0,
    val referralBannerText: String = "Invite friends with your member code and earn referral rewards.",
    val minDepositPaise: Long = 10000L,
    val minWithdrawalPaise: Long = 5000L,
    val maxWithdrawalPaise: Long = 5000000L,
    val withdrawalStart: String = "09:00",
    val withdrawalEnd: String = "23:59",
    val firstDepositBonusPercent: Double = 0.0,
    val withdrawTerms: String = "",
    val noticeBoardHtml: String = "",
    val withdrawEnabled: Boolean = true,
    val upiWithdrawEnabled: Boolean = true,
    val whatsappEnabled: Boolean = true,
    val telegramEnabled: Boolean = true,
    val updatedAt: String = "",
    val noticeTickerTranslations: Map<String, String> = emptyMap()
)

data class AdminDashboardSummary(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val totalWalletBalance: Double = 0.0,
    val pendingDepositsCount: Int = 0,
    val pendingDepositsAmount: Double = 0.0,
    val pendingWithdrawalsCount: Int = 0,
    val pendingWithdrawalsAmount: Double = 0.0,
    val todayBidsCount: Int = 0,
    val todayBidsAmount: Double = 0.0,
    val liveMarketsCount: Int = 0,
    val totalMarketsCount: Int = 0,
    val openSupportTicketsCount: Int = 0
)

data class AdminBidRecord(
    val id: String,
    val userId: String,
    val memberId: String,
    val userName: String,
    val userPhone: String,
    val marketId: String,
    val marketName: String,
    val sessionLabel: String,
    val gameType: String,
    val numberValue: String,
    val amount: Double,
    val multiplier: Int,
    val payoutAmount: Double,
    val statusLabel: String,
    val dateLabel: String,
    val settledBy: String = ""
)

data class AdminDepositRecord(
    val id: String,
    val userId: String,
    val memberId: String,
    val userName: String,
    val userPhone: String,
    val method: String,
    val amount: Double,
    val status: String,
    val referenceCode: String,
    val proofNote: String,
    val adminNote: String,
    val timestamp: String,
    val reviewedBy: String = ""
)

data class AdminWithdrawalRecord(
    val id: String,
    val userId: String,
    val memberId: String,
    val userName: String,
    val userPhone: String,
    val method: String,
    val destination: String,
    val payoutDetails: String,
    val amount: Double,
    val status: String,
    val adminNote: String,
    val timestamp: String,
    val reviewedBy: String = ""
)

data class AdminPassbookRecord(
    val id: String,
    val userId: String,
    val memberId: String,
    val userName: String,
    val userPhone: String,
    val title: String,
    val referenceCode: String,
    val dateTimeLabel: String,
    val categoryLabel: String,
    val transactionType: String,
    val gameType: String,
    val session: String,
    val numberValue: String,
    val isDebit: Boolean,
    val amount: Double,
    val balanceBefore: Double,
    val balanceAfter: Double
)

data class AdminSupportTicketRecord(
    val id: String,
    val userId: String,
    val memberId: String,
    val userName: String,
    val userPhone: String,
    val subject: String,
    val category: SupportCategory,
    val priority: TicketPriority,
    val message: String,
    val status: TicketStatus,
    val adminReply: String,
    val createdAt: String
)

data class AdminReferralEntry(
    val referrerCode: String,
    val referrerName: String,
    val referrerMemberId: String,
    val referredCount: Int,
    val latestJoinedAt: String
)

data class AdminReferralOverview(
    val referralEnabled: Boolean = true,
    val referralBonusAmount: Double = 50.0,
    val referralBannerText: String = "",
    val totalReferredUsers: Int = 0,
    val activeReferrersCount: Int = 0,
    val entries: List<AdminReferralEntry> = emptyList()
)

data class ReferralMemberStats(
    val referralCode: String,
    val totalReferred: Int,
    val referralEnabled: Boolean,
    val bonusAmount: Double,
    val bannerText: String
)

data class AdminBulkSettleResult(
    val settledCount: Int,
    val wonCount: Int,
    val lostCount: Int,
    val totalPayout: Double
)

data class AdminWalletAdjustmentResult(
    val walletBalance: Double,
    val passbookEntry: PassbookReferenceItem,
    val userId: String,
    val memberId: String
)

data class MemberBidPlacementBundle(
    val walletBalance: Double,
    val bids: List<BidReferenceItem>,
    val passbookEntries: List<PassbookReferenceItem>
)

data class MemberWithdrawalBundle(
    val walletBalance: Double,
    val withdrawal: WithdrawalRecord,
    val passbookEntry: PassbookReferenceItem
)
