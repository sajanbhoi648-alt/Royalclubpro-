package com.example.data.remote

import com.example.BuildConfig
import com.example.domain.model.ApiError
import com.example.domain.model.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

object RenflairSmsConfig {
    const val ENDPOINT_URL = "https://sms.renflair.in/V1.php"
    const val PLACEHOLDER_API_KEY = "MY_RENFLAIR_API_KEY"

    val apiKey: String
        get() = BuildConfig.RENFLAIR_API_KEY.trim().removeSurrounding("\"")

    fun isApiKeyUsable(key: String): Boolean {
        val clean = key.trim().removeSurrounding("\"")
        return clean.isNotBlank() && clean != PLACEHOLDER_API_KEY
    }

    val isConfigured: Boolean
        get() = isApiKeyUsable(apiKey)
}

sealed interface OtpSessionVerifyResult {
    data class Matched(val phone: String) : OtpSessionVerifyResult
    data object IncorrectOtp : OtpSessionVerifyResult
    data object ExpiredOrMissing : OtpSessionVerifyResult
    data object TooManyAttempts : OtpSessionVerifyResult
}

/**
 * Thread-safe verification session store mirroring the PHP `$_SESSION['OTP']` and
 * `$_SESSION['phone']` send/enter/verify OTP lifecycle with salted SHA-256 verification.
 */
class OtpSessionManager(
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val otpTtlMillis: Long = 10 * 60 * 1000L,
    private val maxAttempts: Int = 5
) {
    private data class OtpChallengeEntry(
        val normalizedPhoneKey: String,
        val displayPhone: String,
        val otpHash: ByteArray,
        val salt: ByteArray,
        val expiresAtMillis: Long,
        var failedAttempts: Int = 0
    )

    private val random = SecureRandom()
    private val lock = Any()
    private val activeChallenges = mutableMapOf<String, OtpChallengeEntry>()
    @Volatile
    var lastTargetPhone: String? = null
        private set

    fun normalizePhoneKey(rawPhone: String): String {
        val digits = rawPhone.filter(Char::isDigit)
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun issueOtpForPhone(phone: String): Pair<String, String> {
        val normalizedKey = normalizePhoneKey(phone)
        val displayPhone = phone.trim()
        val otpCode = (100_000 + random.nextInt(900_000)).toString()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashOtp(otpCode, salt)

        synchronized(lock) {
            lastTargetPhone = displayPhone
            activeChallenges[normalizedKey] = OtpChallengeEntry(
                normalizedPhoneKey = normalizedKey,
                displayPhone = displayPhone,
                otpHash = hash,
                salt = salt,
                expiresAtMillis = clockMillis() + otpTtlMillis,
                failedAttempts = 0
            )
        }
        return otpCode to displayPhone
    }

    fun hasActiveChallenge(phone: String): Boolean {
        val key = normalizePhoneKey(phone)
        synchronized(lock) {
            val entry = activeChallenges[key] ?: return false
            return entry.expiresAtMillis > clockMillis()
        }
    }

    fun clearChallenge(phone: String) {
        val key = normalizePhoneKey(phone)
        synchronized(lock) {
            activeChallenges.remove(key)
        }
    }

    fun verifyOtp(phone: String, submittedOtp: String): OtpSessionVerifyResult {
        val key = normalizePhoneKey(phone)
        val cleanOtp = submittedOtp.trim()
        synchronized(lock) {
            val entry = activeChallenges[key] ?: return OtpSessionVerifyResult.ExpiredOrMissing
            if (entry.expiresAtMillis <= clockMillis()) {
                activeChallenges.remove(key)
                return OtpSessionVerifyResult.ExpiredOrMissing
            }
            if (entry.failedAttempts >= maxAttempts) {
                return OtpSessionVerifyResult.TooManyAttempts
            }
            val expectedHash = entry.otpHash
            val candidateHash = hashOtp(cleanOtp, entry.salt)
            return if (MessageDigest.isEqual(expectedHash, candidateHash)) {
                val verifiedPhone = entry.displayPhone
                activeChallenges.remove(key)
                OtpSessionVerifyResult.Matched(verifiedPhone)
            } else {
                entry.failedAttempts += 1
                if (entry.failedAttempts >= maxAttempts) {
                    OtpSessionVerifyResult.TooManyAttempts
                } else {
                    OtpSessionVerifyResult.IncorrectOtp
                }
            }
        }
    }

    private fun hashOtp(otp: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(otp.toByteArray(StandardCharsets.UTF_8))
    }
}

class RenflairSmsClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val apiKeyProvider: () -> String = { RenflairSmsConfig.apiKey }
) {

    companion object {
        fun normalizePhoneForRenflair(rawPhone: String): String {
            val digits = rawPhone.filter(Char::isDigit)
            return when {
                digits.length == 12 && digits.startsWith("91") -> digits.takeLast(10)
                digits.length == 11 && digits.startsWith("0") -> digits.takeLast(10)
                else -> digits
            }
        }

        fun buildEndpointUrl(apiKey: String, phone: String, otp: String): String {
            return RenflairSmsConfig.ENDPOINT_URL.toHttpUrl()
                .newBuilder()
                .addQueryParameter("API", apiKey.trim())
                .addQueryParameter("PHONE", phone.trim())
                .addQueryParameter("OTP", otp.trim())
                .build()
                .toString()
        }
    }

    suspend fun sendOtpSms(phone: String, otp: String): ApiResult<String> {
        val apiKey = apiKeyProvider().trim().removeSurrounding("\"")
        if (!RenflairSmsConfig.isApiKeyUsable(apiKey)) {
            return ApiResult.Error(
                ApiError.BackendNotConfigured(
                    "Renflair SMS API key is not configured. Add RENFLAIR_API_KEY in AI Studio Secrets."
                )
            )
        }

        val smsPhone = normalizePhoneForRenflair(phone)
        if (smsPhone.length !in 7..15) {
            return ApiResult.Error(ApiError.ValidationError("Enter a valid mobile number."))
        }

        val url = buildEndpointUrl(apiKey = apiKey, phone = smsPhone, otp = otp)

        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("Accept", "application/json, text/plain, */*")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val rawBody = try {
                        response.body?.string()
                    } catch (_: Exception) {
                        null
                    }
                    val outcome = RenflairResponseParser.parseRenflairSmsOutcome(
                        rawBody = rawBody,
                        httpCode = response.code
                    )
                    if (outcome.isSuccess) {
                        ApiResult.Success(outcome.message ?: "OTP Sent to : $phone")
                    } else {
                        val sanitized = sanitizeErrorMessage(
                            outcome.message ?: "Unable to send OTP via SMS gateway.",
                            apiKey
                        )
                        ApiResult.Error(
                            if (response.code in 400..499) {
                                ApiError.ValidationError(sanitized)
                            } else {
                                ApiError.ServerError(
                                    code = if (response.code == 200) 502 else response.code,
                                    message = sanitized
                                )
                            }
                        )
                    }
                }
            } catch (_: SocketTimeoutException) {
                ApiResult.Error(
                    ApiError.ServerError(
                        504,
                        "SMS gateway timed out while sending OTP. Please check your connection and retry."
                    )
                )
            } catch (_: IOException) {
                ApiResult.Error(ApiError.NetworkOffline)
            } catch (e: Exception) {
                val safeMsg = sanitizeErrorMessage(
                    e.localizedMessage ?: "Failed to connect to SMS gateway.",
                    apiKey
                )
                ApiResult.Error(ApiError.ServerError(500, safeMsg))
            }
        }
    }

    private fun sanitizeErrorMessage(raw: String, apiKey: String): String {
        return if (apiKey.isNotBlank()) raw.replace(apiKey, "***") else raw
    }
}
