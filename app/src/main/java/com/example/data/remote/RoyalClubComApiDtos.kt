package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/*
 * DTOs for the ROYAL CLUB admin API (https://api.royalclubpro.com/api).
 * Field names come from the admin console source (admin/src/api.ts).
 */

@JsonClass(generateAdapter = true)
data class ComLoginRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class ComRefreshRequest(
    @Json(name = "refreshToken") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class ComProfileUpdateRequest(
    @Json(name = "name") val name: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "address") val address: String? = null,
    @Json(name = "pincode") val pincode: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "pan") val pan: String? = null,
    @Json(name = "password") val password: String? = null,
    @Json(name = "referral_code") val referralCode: String? = null,
    // The live PATCH /me route reads the camelCase invite key.
    @Json(name = "referralCode") val referralCodeCamel: String? = null
)

@JsonClass(generateAdapter = true)
data class EmailOtpRequestDto(
    @Json(name = "email") val email: String
)

@JsonClass(generateAdapter = true)
data class EmailVerifyRequestDto(
    @Json(name = "email") val email: String,
    @Json(name = "otp") val otp: String
)

@JsonClass(generateAdapter = true)
data class ComRateDto(
    @Json(name = "numerator") val numerator: Double = 0.0,
    @Json(name = "denominator") val denominator: Double = 1.0
)

@JsonClass(generateAdapter = true)
data class ComLimitsDto(
    @Json(name = "minPaise") val minPaise: Long = 0L,
    @Json(name = "maxPaise") val maxPaise: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ComMarketDto(
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "slug") val slug: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "openTime") val openTime: String? = null,
    @Json(name = "closeTime") val closeTime: String? = null,
    @Json(name = "openBidLastTime") val openBidLastTime: String? = null,
    @Json(name = "closeBidLastTime") val closeBidLastTime: String? = null,
    @Json(name = "active") val active: Boolean = true,
    @Json(name = "saturdayOpen") val saturdayOpen: Boolean? = null,
    @Json(name = "sundayOpen") val sundayOpen: Boolean? = null,
    @Json(name = "jodiChartUrl") val jodiChartUrl: String? = null,
    @Json(name = "pannaChartUrl") val pannaChartUrl: String? = null,
    @Json(name = "limits") val limits: ComLimitsDto? = null,
    @Json(name = "rateCard") val rateCard: Map<String, ComRateDto>? = null,
    @Json(name = "resultDisplay") val resultDisplay: String? = null,
    @Json(name = "openPanna") val openPanna: String? = null,
    @Json(name = "closePanna") val closePanna: String? = null,
    @Json(name = "declaredAt") val declaredAt: String? = null,
    @Json(name = "statusMode") val statusMode: String? = null,
    @Json(name = "playEnabled") val playEnabled: Boolean? = null,
    @Json(name = "openBidsOpen") val openBidsOpen: Boolean? = null,
    @Json(name = "closeBidsOpen") val closeBidsOpen: Boolean? = null,
    @Json(name = "chartRows") val chartRows: List<List<String?>>? = null
)

@JsonClass(generateAdapter = true)
data class ComBannerDto(
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "translations") val translations: Map<String, String>? = null,
    @Json(name = "imageData") val imageData: String? = null,
    @Json(name = "linkUrl") val linkUrl: String? = null,
    @Json(name = "platform") val platform: String? = null,
    @Json(name = "active") val active: Boolean = true,
    @Json(name = "sortOrder") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class ComFaqTranslationDto(
    @Json(name = "q") val question: String? = null,
    @Json(name = "a") val answer: String? = null
)

@JsonClass(generateAdapter = true)
data class ComFaqDto(
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "question") val question: String? = null,
    @Json(name = "answer") val answer: String? = null,
    @Json(name = "translations") val translations: Map<String, ComFaqTranslationDto>? = null,
    @Json(name = "active") val active: Boolean = true,
    @Json(name = "sortOrder") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class ComSettingsDto(
    @Json(name = "minDepositPaise") val minDepositPaise: Long = 0L,
    @Json(name = "minWithdrawalPaise") val minWithdrawalPaise: Long = 0L,
    @Json(name = "maxWithdrawalPaise") val maxWithdrawalPaise: Long = 0L,
    @Json(name = "withdrawalStart") val withdrawalStart: String? = null,
    @Json(name = "withdrawalEnd") val withdrawalEnd: String? = null,
    @Json(name = "firstDepositBonusPercent") val firstDepositBonusPercent: Double = 0.0,
    @Json(name = "referralBonusPaise") val referralBonusPaise: Long = 0L,
    @Json(name = "whatsappNumber") val whatsappNumber: String? = null,
    @Json(name = "telegramLink") val telegramLink: String? = null,
    @Json(name = "withdrawTerms") val withdrawTerms: String? = null,
    @Json(name = "noticeTickerText") val noticeTickerText: String? = null,
    @Json(name = "noticeTickerTranslations") val noticeTickerTranslations: Map<String, String>? = null,
    @Json(name = "noticeBoardHtml") val noticeBoardHtml: String? = null,
    @Json(name = "withdrawEnabled") val withdrawEnabled: Boolean = true,
    @Json(name = "upiWithdrawEnabled") val upiWithdrawEnabled: Boolean = true,
    @Json(name = "whatsappEnabled") val whatsappEnabled: Boolean = true,
    @Json(name = "telegramEnabled") val telegramEnabled: Boolean = true,
    @Json(name = "maintenanceMode") val maintenanceMode: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ComAppReleaseDto(
    @Json(name = "available") val available: Boolean = false,
    @Json(name = "downloadUrl") val downloadUrl: String? = null,
    @Json(name = "versionCode") val versionCode: Int = 0,
    @Json(name = "versionName") val versionName: String? = null,
    @Json(name = "releaseNotes") val releaseNotes: String? = null,
    @Json(name = "forceUpdate") val forceUpdate: Boolean = false,
    @Json(name = "sha256") val sha256: String? = null
)

@JsonClass(generateAdapter = true)
data class ComMeDto(
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "referralCode") val referralCode: String? = null,
    @Json(name = "balancePaise") val balancePaise: Long = 0L,
    @Json(name = "disabled") val disabled: Boolean = false,
    @Json(name = "createdAt") val createdAt: String? = null
)
