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

    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val UPI_REGEX = Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z0-9.-]{2,}$")

    fun validateAddFundsAmount(amount: Double): String? {
        return when {
            amount <= 0.0 -> "Please enter a deposit amount."
            amount < 50.0 -> "Minimum deposit amount is ₹50."
            amount > 500_000.0 -> "Maximum single deposit is ₹5,00,000."
            else -> null
        }
    }

    fun validateWithdrawalAmount(amount: Double): String? {
        return when {
            amount <= 0.0 -> "Please enter a withdrawal amount."
            amount < 500.0 -> "Minimum withdrawal amount is ₹500."
            amount > 50_000.0 -> "Maximum withdrawal is ₹50,000. For higher amounts, contact WhatsApp support."
            else -> null
        }
    }

    fun isWithinWithdrawalHours(hourOfDay: Int): Boolean = hourOfDay in 9..23

    fun validateBankDetails(
        accountNumber: String,
        holderName: String,
        bankName: String,
        ifscCode: String
    ): String? {
        val cleanAcc = accountNumber.trim()
        val cleanHolder = normalizeFullName(holderName)
        val cleanBank = normalizeFullName(bankName)
        val cleanIfsc = ifscCode.trim().uppercase(Locale.US)
        return when {
            cleanAcc.isEmpty() -> "Please enter your bank account number."
            cleanAcc.any { !it.isDigit() } || cleanAcc.length !in 9..18 ->
                "Enter a valid bank account number (9 to 18 digits)."
            cleanHolder.length < 2 -> "Please enter the account holder name."
            cleanBank.length < 2 -> "Please enter the bank name."
            cleanIfsc.isEmpty() -> "Please enter your bank IFSC code."
            !IFSC_REGEX.matches(cleanIfsc) ->
                "Enter a valid 11-character IFSC code (e.g. SBIN0001234)."
            else -> null
        }
    }

    fun validateUpiDetails(holderName: String, upiId: String): String? {
        val cleanHolder = normalizeFullName(holderName)
        val cleanUpi = upiId.trim()
        return when {
            cleanHolder.length < 2 -> "Please enter the UPI holder name."
            cleanUpi.isEmpty() -> "Please enter your UPI ID."
            cleanUpi.any(Char::isWhitespace) || !UPI_REGEX.matches(cleanUpi) ->
                "Enter a valid UPI ID (e.g. name@okaxis or 9876543210@paytm)."
            else -> null
        }
    }

    fun validateChangePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): String? {
        return when {
            currentPassword.length < 6 -> "Enter your current password (at least 6 characters)."
            newPassword.length < 6 -> "New password must be at least 6 characters."
            newPassword == currentPassword -> "New password must be different from your current password."
            newPassword != confirmPassword -> "New password and confirm password do not match."
            else -> null
        }
    }
}
