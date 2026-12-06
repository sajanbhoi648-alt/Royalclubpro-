package com.example.domain.model

import java.util.Locale

object AuthInputValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun normalizeFullName(fullName: String): String =
        fullName.trim().replace(Regex("\\s+"), " ")

    /**
     * Strips formatting spaces, dashes, and parentheses while preserving an optional leading '+'.
     * Example: "+91 98765-43210" -> "+919876543210", " 91722 64511 " -> "9172264511".
     */
    fun normalizePhoneForApi(phone: String): String {
        val trimmed = phone.trim()
        if (trimmed.isEmpty()) return ""
        val hasLeadingPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.filter(Char::isDigit)
        if (digitsOnly.isEmpty()) return ""
        return if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
    }

    fun normalizeOptionalUsername(username: String?): String? =
        username?.trim()?.ifBlank { null }

    fun normalizeOptionalEmail(email: String?): String? =
        email?.trim()?.lowercase(Locale.US)?.ifBlank { null }

    fun normalizeOptionalReferralCode(referralCode: String?): String? =
        referralCode?.trim()?.uppercase(Locale.US)?.ifBlank { null }

    fun validateLogin(identifier: String, password: String): String? {
        val cleanId = identifier.trim()
        return when {
            cleanId.length < 3 -> "Enter a valid phone number, email address, or username."
            password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }
    }

    fun validateSignup(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean,
        username: String = ""
    ): String? {
        val normalizedName = normalizeFullName(fullName)
        val digits = phone.filter(Char::isDigit)
        val cleanEmail = normalizeOptionalEmail(email).orEmpty()
        val cleanUsername = normalizeOptionalUsername(username).orEmpty()
        return when {
            normalizedName.length < 2 -> "Please enter your full name."
            digits.length !in 8..15 -> "Please enter a valid mobile number (8 to 15 digits)."
            cleanUsername.isNotEmpty() && (cleanUsername.length < 3 || cleanUsername.any(Char::isWhitespace)) ->
                "Username must be at least 3 characters with no spaces."
            cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail) ->
                "Please enter a valid email address or leave email blank."
            password.length < 6 -> "Password must be at least 6 characters."
            password != confirmPassword -> "Passwords do not match."
            !acceptedTerms -> "Please accept the Terms & Conditions and Privacy Policy."
            else -> null
        }
    }

    fun validatePhone(phone: String): String? {
        val digits = phone.filter(Char::isDigit)
        return if (digits.length !in 7..15) "Enter a valid mobile number." else null
    }

    fun validateOtp(otpCode: String): String? {
        val clean = otpCode.trim()
        return if (clean.length != 6 || clean.any { !it.isDigit() }) {
            "Enter the 6-digit verification code."
        } else {
            null
        }
    }

    fun validatePasswordReset(
        contact: String,
        otpCode: String,
        newPassword: String,
        confirmPassword: String
    ): String? {
        return when {
            validatePhone(contact) != null && !EMAIL_REGEX.matches(contact.trim()) ->
                "Enter a valid registered phone number or email address."
            otpCode.trim().length != 6 || otpCode.trim().any { !it.isDigit() } ->
                "Enter the 6-digit reset verification code."
            newPassword.length < 6 ->
                "New password must be at least 6 characters."
            newPassword != confirmPassword ->
                "New password and confirmation do not match."
            else -> null
        }
    }

    fun validateMpin(mpin: String): String? {
        return if (mpin.length != 4 || mpin.any { !it.isDigit() }) {
            "Enter a 4-digit numeric MPIN."
        } else {
            null
        }
    }
}
