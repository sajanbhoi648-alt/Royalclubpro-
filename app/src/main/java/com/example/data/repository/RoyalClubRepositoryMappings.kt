package com.example.data.repository

import com.example.data.remote.AdminBidDto
import com.example.data.remote.AdminBulkSettleResponseDto
import com.example.data.remote.AdminDashboardSummaryDto
import com.example.data.remote.AdminDepositDto
import com.example.data.remote.AdminPassbookDto
import com.example.data.remote.AdminReferralOverviewDto
import com.example.data.remote.AdminSupportTicketDto
import com.example.data.remote.AdminUserDto
import com.example.data.remote.AdminWalletAdjustResponseDto
import com.example.data.remote.AdminWithdrawalDto
import com.example.data.remote.AppConfigDto
import com.example.data.remote.ComMarketDto
import com.example.data.remote.MarketScheduleDto
import com.example.data.remote.MemberBidDto
import com.example.data.remote.MemberDepositDto
import com.example.data.remote.MemberPassbookDto
import com.example.data.remote.MemberWithdrawalDto
import com.example.data.remote.PaymentGatewayDto
import com.example.data.remote.PaymentOrderDto
import com.example.data.remote.PayoutDetailsDto
import com.example.data.remote.ReferralMemberStatsDto
import com.example.domain.model.AdminBidRecord
import com.example.domain.model.AdminBulkSettleResult
import com.example.domain.model.AdminDashboardSummary
import com.example.domain.model.AdminDepositRecord
import com.example.domain.model.AdminPassbookRecord
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminReferralEntry
import com.example.domain.model.AdminReferralOverview
import com.example.domain.model.AdminSupportTicketRecord
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.AdminWalletAdjustmentResult
import com.example.domain.model.AdminWithdrawalRecord
import com.example.domain.model.AppRemoteConfig
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.DepositRecord
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PayoutDetails
import com.example.domain.model.PaymentGatewayOption
import com.example.domain.model.PaymentOrder
import com.example.domain.model.ReferralMemberStats
import com.example.domain.model.SupportCategory
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.domain.model.WithdrawalRecord
import kotlin.math.roundToInt

internal fun MarketScheduleDto.toDomain(fallbackIndex: Int = 0): MarketScheduleItem {
    val open = isOpen ?: true
    return MarketDataSanitizer.sanitizeItem(
        MarketScheduleItem(
            id = id.orEmpty(),
            marketName = marketName.orEmpty(),
            openTime = openTime.orEmpty(),
            closeTime = closeTime.orEmpty(),
            resultDisplay = resultDisplay.orEmpty(),
            isOpen = open,
            chartRows = chartRows.orEmpty().mapNotNull { pair ->
                if (pair == null || pair.size < 2) null
                else (pair[0].orEmpty() to pair[1].orEmpty())
            },
            declaredAt = declaredAt.orEmpty(),
            statusMode = statusMode?.takeIf { it.isNotBlank() }
                ?: if (open) "RUNNING_NOW" else "CLOSED_FOR_TODAY",
            playEnabled = playEnabled ?: open,
            sortOrder = sortOrder ?: fallbackIndex
        ),
        fallbackIndex
    )
}

internal fun ComMarketDto.toComDomain(fallbackIndex: Int = 0): MarketScheduleItem {
    // The server closes a market for the day after its result or outside its
    // timing, so follow both the admin switch and the server play flag.
    val open = active && (playEnabled ?: true)
    // Admin panel stores numerator/denominator. The app shows "1 Ka 95"
    // style rates, where 95 is the payout on Rs 10.
    val rates = rateCard.orEmpty().mapNotNull { (key, rate) ->
        if (rate == null || rate.denominator <= 0.0 || rate.numerator <= 0.0) null
        else key to ((rate.numerator * 10.0) / rate.denominator).roundToInt()
    }.toMap()
    return MarketDataSanitizer.sanitizeItem(
        MarketScheduleItem(
            id = (mongoId ?: id ?: slug).orEmpty(),
            marketName = name.orEmpty(),
            openTime = openTime.orEmpty(),
            closeTime = closeTime.orEmpty(),
            resultDisplay = resultDisplay.orEmpty(),
            isOpen = open,
            // Chart rows come from the results declared in the admin panel.
            chartRows = chartRows.orEmpty().mapNotNull { pair ->
                if (pair == null || pair.size < 2) null
                else (pair[0].orEmpty() to pair[1].orEmpty())
            },
            declaredAt = declaredAt.orEmpty(),
            statusMode = statusMode?.takeIf { it.isNotBlank() }
                ?: if (open) "RUNNING_NOW" else "PAUSED",
            playEnabled = playEnabled ?: open,
            openBidsOpen = openBidsOpen ?: open,
            closeBidsOpen = closeBidsOpen ?: open,
            sortOrder = fallbackIndex,
            rateCard = rates,
            minBidPaise = limits?.minPaise?.takeIf { it > 0 } ?: 1000L,
            maxBidPaise = limits?.maxPaise?.takeIf { it > 0 } ?: 100000L
        ),
        fallbackIndex
    )
}

internal fun AppConfigDto.toDomain() = AppRemoteConfig(
    marqueeText = marqueeText,
    marqueeActive = marqueeActive,
    homeBannerTitle = homeBannerTitle,
    homeBannerSubtitle = homeBannerSubtitle,
    appVersion = appVersion,
    supportPhone = supportPhone,
    supportWhatsapp = supportWhatsapp,
    supportTelegram = supportTelegram,
    supportEmail = supportEmail,
    supportHours = supportHours,
    minBid = minBid,
    maxBid = maxBid,
    maintenanceMode = maintenanceMode,
    maintenanceMessage = maintenanceMessage,
    referralEnabled = referralEnabled,
    referralBonusAmount = referralBonusAmount,
    referralBannerText = referralBannerText,
    updatedAt = updatedAt
)

internal fun AppRemoteConfig.toDto() = AppConfigDto(
    marqueeText = marqueeText,
    marqueeActive = marqueeActive,
    homeBannerTitle = homeBannerTitle,
    homeBannerSubtitle = homeBannerSubtitle,
    appVersion = appVersion,
    supportPhone = supportPhone,
    supportWhatsapp = supportWhatsapp,
    supportTelegram = supportTelegram,
    supportEmail = supportEmail,
    supportHours = supportHours,
    minBid = minBid,
    maxBid = maxBid,
    maintenanceMode = maintenanceMode,
    maintenanceMessage = maintenanceMessage,
    referralEnabled = referralEnabled,
    referralBonusAmount = referralBonusAmount,
    referralBannerText = referralBannerText,
    updatedAt = updatedAt
)

internal fun PayoutDetailsDto.toDomain() = PayoutDetails(
    upiIdOrPhone = upiIdOrPhone,
    accountHolderName = accountHolderName,
    bankAccountNumber = bankAccountNumber,
    ifscCode = ifscCode,
    bankName = bankName
)

internal fun AdminUserDto.toDomain() = AdminUserRecord(
    id = id,
    fullName = fullName,
    phone = phone,
    tier = tier,
    status = status,
    lastActive = lastActive,
    memberId = memberId,
    email = email,
    walletBalance = walletBalance,
    totalBidsCount = totalBidsCount,
    totalBidAmount = totalBidAmount,
    referralCode = referralCode,
    blockedReason = blockedReason
)

internal fun MemberBidDto.toDomain() = BidReferenceItem(
    id = id,
    marketName = marketName,
    sessionLabel = sessionLabel,
    referenceValue = referenceValue,
    dateLabel = dateLabel,
    statusLabel = statusLabel,
    gameType = gameType,
    numberValue = numberValue,
    amount = amount,
    multiplier = multiplier,
    payoutAmount = payoutAmount,
    createdAt = createdAt
)

internal fun MemberPassbookDto.toDomain() = PassbookReferenceItem(
    id = id,
    title = title,
    referenceCode = referenceCode,
    dateTimeLabel = dateTimeLabel,
    categoryLabel = categoryLabel,
    transactionType = transactionType,
    gameType = gameType,
    session = session,
    numberValue = numberValue,
    isDebit = isDebit,
    amount = amount,
    balanceBefore = balanceBefore,
    balanceAfter = balanceAfter,
    details = details
)

internal fun MemberDepositDto.toDomain() = DepositRecord(
    id = id,
    method = method,
    amount = amount,
    status = status,
    timestamp = timestamp,
    referenceCode = referenceCode,
    proofNote = proofNote,
    adminNote = adminNote
)

internal fun MemberWithdrawalDto.toDomain() = WithdrawalRecord(
    id = id,
    destination = destination,
    amount = amount,
    status = status,
    timestamp = timestamp,
    method = method,
    payoutDetails = payoutDetails,
    adminNote = adminNote
)

internal fun ReferralMemberStatsDto.toDomain() = ReferralMemberStats(
    referralCode = referralCode,
    totalReferred = totalReferred,
    referralEnabled = referralEnabled,
    bonusAmount = bonusAmount,
    bannerText = bannerText
)

internal fun AdminDashboardSummaryDto.toDomain() = AdminDashboardSummary(
    totalUsers = totalUsers,
    activeUsers = activeUsers,
    totalWalletBalance = totalWalletBalance,
    pendingDepositsCount = pendingDepositsCount,
    pendingDepositsAmount = pendingDepositsAmount,
    pendingWithdrawalsCount = pendingWithdrawalsCount,
    pendingWithdrawalsAmount = pendingWithdrawalsAmount,
    todayBidsCount = todayBidsCount,
    todayBidsAmount = todayBidsAmount,
    liveMarketsCount = liveMarketsCount,
    totalMarketsCount = totalMarketsCount,
    openSupportTicketsCount = openSupportTicketsCount
)

internal fun AdminBidDto.toDomain() = AdminBidRecord(
    id = id,
    userId = userId,
    memberId = memberId,
    userName = userName,
    userPhone = userPhone,
    marketId = marketId,
    marketName = marketName,
    sessionLabel = sessionLabel,
    gameType = gameType,
    numberValue = numberValue,
    amount = amount,
    multiplier = multiplier,
    payoutAmount = payoutAmount,
    statusLabel = statusLabel,
    dateLabel = dateLabel,
    settledBy = settledBy
)

internal fun AdminBulkSettleResponseDto.toDomain() = AdminBulkSettleResult(
    settledCount = settledCount,
    wonCount = wonCount,
    lostCount = lostCount,
    totalPayout = totalPayout
)

internal fun AdminDepositDto.toDomain() = AdminDepositRecord(
    id = id,
    userId = userId,
    memberId = memberId,
    userName = userName,
    userPhone = userPhone,
    method = method,
    amount = amount,
    status = status,
    referenceCode = referenceCode,
    proofNote = proofNote,
    adminNote = adminNote,
    timestamp = timestamp,
    reviewedBy = reviewedBy
)

internal fun AdminWithdrawalDto.toDomain() = AdminWithdrawalRecord(
    id = id,
    userId = userId,
    memberId = memberId,
    userName = userName,
    userPhone = userPhone,
    method = method,
    destination = destination,
    payoutDetails = payoutDetails,
    amount = amount,
    status = status,
    adminNote = adminNote,
    timestamp = timestamp,
    reviewedBy = reviewedBy
)

internal fun AdminWalletAdjustResponseDto.toDomain() = AdminWalletAdjustmentResult(
    walletBalance = walletBalance,
    passbookEntry = passbookEntry.toDomain(),
    userId = userId,
    memberId = memberId
)

internal fun AdminPassbookDto.toDomain() = AdminPassbookRecord(
    id = id,
    userId = userId,
    memberId = memberId,
    userName = userName,
    userPhone = userPhone,
    title = title,
    referenceCode = referenceCode,
    dateTimeLabel = dateTimeLabel,
    categoryLabel = categoryLabel,
    transactionType = transactionType,
    gameType = gameType,
    session = session,
    numberValue = numberValue,
    isDebit = isDebit,
    amount = amount,
    balanceBefore = balanceBefore,
    balanceAfter = balanceAfter
)

internal fun AdminSupportTicketDto.toDomain() = AdminSupportTicketRecord(
    id = id,
    userId = userId,
    memberId = memberId,
    userName = userName,
    userPhone = userPhone,
    subject = subject,
    category = SupportCategory.entries.firstOrNull { it.name == category } ?: SupportCategory.ACCOUNT_ACCESS,
    priority = TicketPriority.entries.firstOrNull { it.name == priority } ?: TicketPriority.NORMAL,
    message = message,
    status = TicketStatus.entries.firstOrNull { it.name == status } ?: TicketStatus.OPEN,
    adminReply = adminReply,
    createdAt = createdAt
)

internal fun AdminReferralOverviewDto.toDomain() = AdminReferralOverview(
    referralEnabled = referralEnabled,
    referralBonusAmount = referralBonusAmount,
    referralBannerText = referralBannerText,
    totalReferredUsers = totalReferredUsers,
    activeReferrersCount = activeReferrersCount,
    entries = entries.map {
        AdminReferralEntry(
            referrerCode = it.referrerCode,
            referrerName = it.referrerName,
            referrerMemberId = it.referrerMemberId,
            referredCount = it.referredCount,
            latestJoinedAt = it.latestJoinedAt
        )
    }
)

internal fun PaymentGatewayDto.toOption() = PaymentGatewayOption(
    id = id,
    label = label.ifBlank { provider },
    provider = provider,
    merchantName = merchantName,
    upiId = upiId
)

internal fun PaymentGatewayDto.toAdmin() = AdminPaymentGateway(
    id = id,
    label = label,
    provider = provider,
    merchantName = merchantName,
    upiId = upiId,
    keyId = keyId,
    hasKeySecret = hasKeySecret,
    isActive = isActive,
    sortOrder = sortOrder,
    updatedAt = updatedAt
)

internal fun PaymentOrderDto.toDomain() = PaymentOrder(
    id = id,
    amount = amount,
    status = status,
    provider = provider,
    upiIntent = upiIntent,
    checkoutUrl = checkoutUrl,
    gatewayLabel = gatewayLabel,
    merchantName = merchantName,
    upiId = upiId,
    depositId = depositId,
    note = note,
    createdAt = createdAt,
    paidAt = paidAt
)
