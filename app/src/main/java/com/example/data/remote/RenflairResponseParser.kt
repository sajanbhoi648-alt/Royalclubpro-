package com.example.data.remote

import com.example.domain.model.AuthSession
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.PayoutDetails
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Resilient parser for `https://renflair.in/` PHP JSON responses across
 * `login.php`, `signup.php`, `session.php`, and `otp_auth.php`.
 *
 * Uses `kotlinx.serialization.json` so it runs cleanly on Android and pure JVM unit tests.
 */
object RenflairResponseParser {
    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    data class MessageOutcome(
        val isSuccess: Boolean,
        val message: String?
    )

    fun isExplicitFailure(rawJson: String): Boolean {
        val root = parseObject(rawJson) ?: return false
        val successFlag = root.bool("success", "ok", "authenticated", "valid")
        if (successFlag == false) return true
        val statusText = root.str("status")?.lowercase()
        if (statusText == "error" || statusText == "fail" || statusText == "failed" || statusText == "unauthorized") {
            return true
        }
        return false
    }

    fun extractMessage(rawJson: String?): String? {
        if (rawJson.isNullOrBlank()) return null
        val root = parseObject(rawJson) ?: return null
        val dataObj = root.nested("data")
        return root.str("message", "msg", "error", "detail")
            ?: dataObj?.str("message", "msg", "error", "detail")
    }

    fun parseMessageOutcome(rawJson: String, defaultMessage: String): MessageOutcome {
        val root = parseObject(rawJson)
        if (root == null) {
            return MessageOutcome(isSuccess = false, message = defaultMessage)
        }
        val failed = isExplicitFailure(rawJson)
        val msg = extractMessage(rawJson) ?: defaultMessage
        return MessageOutcome(isSuccess = !failed, message = msg)
    }

    /**
     * Parses responses from `https://sms.renflair.in/V1.php`.
     * Handles both JSON payloads (e.g., `{"status":"SUCCESS"}` / `{"status":"ERROR","message":"..."}`)
     * and plain-text gateway responses safely.
     */
    fun parseRenflairSmsOutcome(rawBody: String?, httpCode: Int = 200): MessageOutcome {
        if (httpCode !in 200..299) {
            val extracted = extractMessage(rawBody)
                ?: rawBody?.trim()?.takeIf { it.isNotEmpty() && it.length <= 160 }
                ?: "Renflair SMS gateway returned HTTP $httpCode."
            return MessageOutcome(isSuccess = false, message = extracted)
        }

        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return MessageOutcome(isSuccess = false, message = "Empty response from Renflair SMS gateway.")
        }

        val root = parseObject(trimmed)
        if (root != null) {
            val statusText = root.str("status", "Status")?.lowercase().orEmpty()
            val errorText = root.str("error", "Error")
            val msg = root.str("message", "Message", "msg", "response", "Response", "detail")
            val successBool = root.bool("success", "ok")
            val isFailure = successBool == false ||
                statusText in setOf("error", "fail", "failed", "invalid", "false") ||
                !errorText.isNullOrBlank()
            if (isFailure) {
                return MessageOutcome(
                    isSuccess = false,
                    message = msg ?: errorText ?: "Failed to send OTP via Renflair SMS."
                )
            }
            return MessageOutcome(
                isSuccess = true,
                message = msg ?: "OTP sent successfully."
            )
        }

        val lower = trimmed.lowercase()
        val textFailure = lower.contains("invalid api") ||
            lower.contains("unauthorized") ||
            lower.contains("insufficient") ||
            lower.contains("failed") ||
            lower.startsWith("error")
        return if (textFailure) {
            MessageOutcome(isSuccess = false, message = trimmed.take(180))
        } else {
            MessageOutcome(isSuccess = true, message = "OTP sent successfully.")
        }
    }

    fun parseAuthSession(rawJson: String, fallbackLoginId: String = ""): AuthSession? {
        val root = parseObject(rawJson) ?: return null
        if (isExplicitFailure(rawJson)) return null

        val dataObj = root.nested("data")
        val requiresOtp = root.bool("requires_otp", "otp_required", "requiresOtp")
            ?: dataObj?.bool("requires_otp", "otp_required", "requiresOtp")
            ?: false

        val token = root.str("token", "access_token", "accessToken", "session_token", "auth_token", "jwt")
            ?: dataObj?.str("token", "access_token", "accessToken", "session_token", "auth_token", "jwt")
            ?: ""

        if (token.isBlank() && !requiresOtp) {
            return null
        }

        val refreshToken = root.str("refresh_token", "refreshToken")
            ?: dataObj?.str("refresh_token", "refreshToken")
            ?: ""

        val userObj = root.nested("user")
            ?: root.nested("member")
            ?: root.nested("profile")
            ?: dataObj?.nested("user")
            ?: dataObj?.nested("member")
            ?: dataObj?.nested("profile")
            ?: dataObj
            ?: root

        val member = extractMemberProfile(userObj, fallbackLoginId)
        val walletBalance = walletRupees(userObj)
            ?: dataObj?.let { walletRupees(it) }
            ?: walletRupees(root)

        val mpinLocked = userObj.bool("mpinLocked", "mpin_locked")
            ?: root.bool("mpinLocked", "mpin_locked")
            ?: dataObj?.bool("mpinLocked", "mpin_locked")
            ?: false
        val mpinLockedUntil = userObj.str("mpinLockedUntil", "mpin_locked_until")
            ?: root.str("mpinLockedUntil", "mpin_locked_until")
            ?: dataObj?.str("mpinLockedUntil", "mpin_locked_until")
        val mpinSet = userObj.bool("mpinSet", "mpin_set")
            ?: root.bool("mpinSet", "mpin_set")
            ?: dataObj?.bool("mpinSet", "mpin_set")
            ?: true

        return AuthSession(
            accessToken = token,
            refreshToken = refreshToken,
            member = member,
            requiresOtp = requiresOtp,
            walletBalance = walletBalance,
            mpinLocked = mpinLocked,
            mpinLockedUntil = mpinLockedUntil,
            mpinSet = mpinSet
        )
    }

    fun parseSessionProfile(rawJson: String): Pair<MemberProfile, Double?>? {
        val root = parseObject(rawJson) ?: return null
        if (isExplicitFailure(rawJson)) return null

        val dataObj = root.nested("data")
        val userObj = root.nested("user")
            ?: root.nested("member")
            ?: root.nested("profile")
            ?: dataObj?.nested("user")
            ?: dataObj?.nested("member")
            ?: dataObj?.nested("profile")
            ?: dataObj
            ?: root

        val hasIdentity = userObj.str(
            "member_id", "memberId", "user_id", "userId", "id", "uid",
            "phone", "mobile", "username", "email", "full_name", "fullName", "name"
        ) != null
        if (!hasIdentity) return null

        val profile = extractMemberProfile(userObj)
        val walletBalance = walletRupees(userObj)
            ?: dataObj?.let { walletRupees(it) }
            ?: walletRupees(root)
        return profile to walletBalance
    }

    fun parsePayoutDetails(rawJson: String): PayoutDetails? {
        val root = parseObject(rawJson) ?: return null
        val dataObj = root.nested("data")
        val userObj = root.nested("user")
            ?: root.nested("member")
            ?: dataObj?.nested("user")
            ?: root
        return payoutFrom(userObj) ?: dataObj?.let { payoutFrom(it) } ?: payoutFrom(root)
    }

    /** Reads the saved bank / UPI details from a user object. */
    private fun payoutFrom(obj: JsonObject): PayoutDetails? {
        val payoutObj = obj.nested("payout_details")
            ?: obj.nested("payoutDetails")
            ?: obj.nested("bankDetails")
            ?: obj.nested("bank_details")
            ?: return null
        val details = PayoutDetails(
            upiIdOrPhone = payoutObj.str("upi_id_or_phone", "upiIdOrPhone", "upiId", "upi_id").orEmpty(),
            accountHolderName = payoutObj.str(
                "account_holder_name", "accountHolderName", "accountHolder", "holderName", "upiName"
            ).orEmpty(),
            bankAccountNumber = payoutObj.str(
                "bank_account_number", "bankAccountNumber", "accountNumber", "account_number"
            ).orEmpty(),
            ifscCode = payoutObj.str("ifsc_code", "ifscCode", "bankIfsc").orEmpty(),
            bankName = payoutObj.str("bank_name", "bankName").orEmpty()
        )
        val hasAny = details.upiIdOrPhone.isNotBlank() ||
            details.accountHolderName.isNotBlank() ||
            details.bankAccountNumber.isNotBlank() ||
            details.ifscCode.isNotBlank() ||
            details.bankName.isNotBlank()
        return if (hasAny) details else null
    }

    /** Rupees from a rupee field, or paise divided by 100 for API rows. */
    private fun walletRupees(obj: JsonObject): Double? =
        obj.dbl("wallet_balance", "walletBalance", "balance")
            ?: obj.dbl("balance_paise", "balancePaise")?.let { it / 100.0 }

    private fun extractMemberProfile(obj: JsonObject, fallbackIdentifier: String = ""): MemberProfile {
        val rawId = obj.str("member_id", "memberId", "rcp_id", "user_id", "userId", "id", "uid")
            ?: fallbackIdentifier.ifBlank { "MEMBER" }
        val phone = obj.str("phone", "mobile", "phone_number") ?: ""
        val email = obj.str("email") ?: ""
        val username = obj.str("username", "login_id") ?: ""
        val fullName = obj.str("full_name", "fullName", "name")
            ?: username.ifBlank { null }
            ?: phone.ifBlank { null }
            ?: fallbackIdentifier.ifBlank { "Royal Member" }

        val tierRaw = (obj.str("tier", "membership_tier") ?: "ROYAL_GOLD").uppercase()
        val tier = MembershipTier.entries.firstOrNull { it.name == tierRaw } ?: MembershipTier.ROYAL_GOLD
        val walletVal = walletRupees(obj)

        return MemberProfile(
            memberId = rawId,
            fullName = fullName,
            email = email.ifBlank { username.takeIf { it.contains("@") }.orEmpty() },
            phone = phone,
            tier = tier,
            memberSince = obj.str("member_since", "memberSince", "created_at") ?: "Verified Member",
            statusLabel = obj.str("status_label", "statusLabel", "account_status") ?: "Active Membership",
            securityScore = obj.intVal("security_score", "securityScore") ?: 85,
            isEmailVerified = obj.bool("is_email_verified", "email_verified", "isEmailVerified", "emailVerified") ?: false,
            isPhoneVerified = obj.bool("is_phone_verified", "phone_verified", "isPhoneVerified") ?: phone.isNotBlank(),
            referenceBadgeValue = walletVal?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "0",
            payoutDetails = payoutFrom(obj)
        )
    }

    private fun parseObject(rawJson: String): JsonObject? {
        return try {
            lenientJson.parseToJsonElement(rawJson).jsonObject
        } catch (_: Exception) {
            null
        }
    }

    private fun JsonObject.nested(key: String): JsonObject? {
        val el = this[key] ?: return null
        return try {
            el.jsonObject
        } catch (_: Exception) {
            null
        }
    }

    private fun JsonObject.str(vararg keys: String): String? {
        for (key in keys) {
            val v = try {
                this[key]?.jsonPrimitive?.contentOrNull?.trim()
            } catch (_: Exception) {
                null
            }
            if (!v.isNullOrBlank()) return v
        }
        return null
    }

    private fun JsonObject.bool(vararg keys: String): Boolean? {
        for (key in keys) {
            val v = try {
                this[key]?.jsonPrimitive?.booleanOrNull
            } catch (_: Exception) {
                null
            }
            if (v != null) return v
        }
        return null
    }

    private fun JsonObject.intVal(vararg keys: String): Int? {
        for (key in keys) {
            val v = try {
                this[key]?.jsonPrimitive?.intOrNull
            } catch (_: Exception) {
                null
            }
            if (v != null) return v
        }
        return null
    }

    private fun JsonObject.dbl(vararg keys: String): Double? {
        for (key in keys) {
            val v = try {
                this[key]?.jsonPrimitive?.doubleOrNull
            } catch (_: Exception) {
                null
            }
            if (v != null) return v
        }
        return null
    }
}
