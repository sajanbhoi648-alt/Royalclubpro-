package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AppConfigDto(
    val marqueeText: String = "",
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
    val maintenanceMessage: String = "Scheduled maintenance in progress.",
    val referralEnabled: Boolean = true,
    val referralBonusAmount: Double = 50.0,
    val referralBannerText: String = "Invite friends with your member code.",
    val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class PayoutDetailsDto(
    val upiIdOrPhone: String = "",
    val accountHolderName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = ""
)

@JsonClass(generateAdapter = true)
data class IfscBranchDto(
    val ifsc: String = "",
    val bankName: String = "",
    val branch: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val micr: String = "",
    val upi: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PlaceBidLineDto(
    val gameType: String,
    val number: String,
    val amount: Double,
    val multiplier: Int = 95,
    // OPEN or CLOSE for this bid, so one slip can hold both sides.
    val session: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaceBidsRequestDto(
    val marketId: String,
    val marketName: String,
    val sessionLabel: String,
    val bids: List<PlaceBidLineDto>
)

@JsonClass(generateAdapter = true)
data class MemberBidDto(
    val id: String,
    val marketId: String = "",
    val marketName: String,
    val sessionLabel: String,
    val referenceValue: String,
    val dateLabel: String,
    val statusLabel: String,
    val gameType: String,
    val numberValue: String,
    val amount: Double,
    val multiplier: Int = 95,
    val payoutAmount: Double = 0.0,
    val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MemberPassbookDto(
    val id: String,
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
    val balanceAfter: Double,
    val details: String = ""
)

@JsonClass(generateAdapter = true)
data class PlaceBidsResponseDto(
    val walletBalance: Double,
    val bids: List<MemberBidDto> = emptyList(),
    val passbookEntries: List<MemberPassbookDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateDepositRequestDto(
    val amount: Double,
    val method: String,
    val referenceCode: String = "",
    val proofNote: String = ""
)

@JsonClass(generateAdapter = true)
data class MemberDepositDto(
    val id: String,
    val method: String,
    val amount: Double,
    val status: String,
    val referenceCode: String = "",
    val proofNote: String = "",
    val adminNote: String = "",
    val timestamp: String
)

@JsonClass(generateAdapter = true)
data class CreateWithdrawalRequestDto(
    val amount: Double,
    val method: String,
    val destination: String,
    val otp: String = ""
)

@JsonClass(generateAdapter = true)
data class WithdrawalOtpRequestDto(
    val amount: Double,
    val email: String = ""
)

@JsonClass(generateAdapter = true)
data class WithdrawalOtpResponseDto(
    val sent: Boolean = false,
    val email: String = "",
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class MemberWithdrawalDto(
    val id: String,
    val destination: String,
    val method: String = "UPI",
    val payoutDetails: String = "",
    val amount: Double,
    val status: String,
    val adminNote: String = "",
    val timestamp: String
)

@JsonClass(generateAdapter = true)
data class MemberWithdrawalResponseDto(
    val walletBalance: Double,
    val withdrawal: MemberWithdrawalDto,
    val passbookEntry: MemberPassbookDto
)

@JsonClass(generateAdapter = true)
data class ReferralMemberStatsDto(
    val referralCode: String = "",
    val totalReferred: Int = 0,
    val referralEnabled: Boolean = true,
    val bonusAmount: Double = 50.0,
    val bannerText: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminDashboardSummaryDto(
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

@JsonClass(generateAdapter = true)
data class AdminCreateMarketRequestDto(
    val marketName: String,
    val openTime: String,
    val closeTime: String,
    val statusMode: String = "RUNNING_NOW",
    val playEnabled: Boolean = true,
    val isOpen: Boolean = true,
    val sortOrder: Int = 99
)

@JsonClass(generateAdapter = true)
data class AdminReorderMarketsRequestDto(
    val orderedIds: List<String>
)

@JsonClass(generateAdapter = true)
data class ChartRowInputDto(
    val dateLabel: String,
    val resultDisplay: String
)

@JsonClass(generateAdapter = true)
data class AdminUpdateChartsRequestDto(
    val rows: List<ChartRowInputDto>
)

@JsonClass(generateAdapter = true)
data class AdminBidDto(
    val id: String,
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val marketId: String = "",
    val marketName: String,
    val sessionLabel: String,
    val gameType: String,
    val numberValue: String,
    val amount: Double,
    val multiplier: Int = 95,
    val payoutAmount: Double = 0.0,
    val statusLabel: String,
    val dateLabel: String,
    val settledBy: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminSettleBidRequestDto(
    val outcome: String,
    val payoutAmount: Double? = null
)

@JsonClass(generateAdapter = true)
data class AdminBulkSettleRequestDto(
    val openPanna: String,
    val jodi: String,
    val closePanna: String,
    val session: String = "ALL"
)

@JsonClass(generateAdapter = true)
data class AdminBulkSettleResponseDto(
    val settledCount: Int = 0,
    val wonCount: Int = 0,
    val lostCount: Int = 0,
    val totalPayout: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class AdminDepositDto(
    val id: String,
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val method: String,
    val amount: Double,
    val status: String,
    val referenceCode: String = "",
    val proofNote: String = "",
    val adminNote: String = "",
    val timestamp: String,
    val reviewedBy: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminReviewFinanceRequestDto(
    val action: String,
    val adminNote: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminWithdrawalDto(
    val id: String,
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val method: String = "UPI",
    val destination: String,
    val payoutDetails: String = "",
    val amount: Double,
    val status: String,
    val adminNote: String = "",
    val timestamp: String,
    val reviewedBy: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminWalletAdjustRequestDto(
    val direction: String,
    val amount: Double,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class AdminWalletAdjustResponseDto(
    val walletBalance: Double,
    val passbookEntry: MemberPassbookDto,
    val userId: String,
    val memberId: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminPassbookDto(
    val id: String,
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val userPhone: String = "",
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

@JsonClass(generateAdapter = true)
data class AdminSupportTicketDto(
    val id: String,
    val userId: String = "",
    val memberId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val subject: String,
    val category: String,
    val priority: String,
    val message: String,
    val status: String,
    val adminReply: String = "",
    val createdAt: String
)

@JsonClass(generateAdapter = true)
data class AdminTicketUpdateRequestDto(
    val status: String? = null,
    val adminReply: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminAnnouncementPatchDto(
    val isPinned: Boolean? = null,
    val title: String? = null,
    val summary: String? = null,
    val badge: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminReferralEntryDto(
    val referrerCode: String,
    val referrerName: String,
    val referrerMemberId: String,
    val referredCount: Int,
    val latestJoinedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminReferralOverviewDto(
    val referralEnabled: Boolean = true,
    val referralBonusAmount: Double = 50.0,
    val referralBannerText: String = "",
    val totalReferredUsers: Int = 0,
    val activeReferrersCount: Int = 0,
    val entries: List<AdminReferralEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PaymentGatewayDto(
    val id: String = "",
    val label: String = "",
    val provider: String = "UPI_STATIC",
    val merchantName: String = "",
    val upiId: String = "",
    val keyId: String = "",
    val hasKeySecret: Boolean = false,
    val hasWebhookSecret: Boolean = false,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class PaymentOrderDto(
    val id: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val provider: String = "",
    val providerOrderId: String = "",
    val upiIntent: String = "",
    val checkoutUrl: String = "",
    val gatewayLabel: String = "",
    val merchantName: String = "",
    val upiId: String = "",
    val depositId: String = "",
    val note: String = "",
    val createdAt: String = "",
    val paidAt: String = ""
)

@JsonClass(generateAdapter = true)
data class CreatePaymentOrderRequestDto(
    val amount: Double,
    val gatewayId: String = "",
    val note: String = "Wallet Top-Up"
)

@JsonClass(generateAdapter = true)
data class CreatePaymentOrderResponseDto(
    val order: PaymentOrderDto = PaymentOrderDto(),
    val gateway: PaymentGatewayDto? = null
)

@JsonClass(generateAdapter = true)
data class PaymentOrderStatusResponseDto(
    val order: PaymentOrderDto = PaymentOrderDto(),
    val walletBalance: Double? = null,
    val credited: Boolean = false,
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminPaymentGatewayRequestDto(
    val label: String = "",
    val provider: String = "UPI_STATIC",
    val merchantName: String = "",
    val upiId: String = "",
    val keyId: String = "",
    val keySecret: String = "",
    val webhookSecret: String = "",
    val isActive: Boolean? = null,
    val sortOrder: Int? = null
)

@JsonClass(generateAdapter = true)
data class AdminPaymentGatewayPatchDto(
    val isActive: Boolean
)
