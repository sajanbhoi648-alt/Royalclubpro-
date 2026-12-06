package com.example.domain.model

object AuthInputValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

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
        val digits = phone.filter(Char::isDigit)
        val cleanEmail = email.trim()
        val cleanUsername = username.trim()
        return when {
            fullName.trim().length < 2 -> "Please enter your full name."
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
