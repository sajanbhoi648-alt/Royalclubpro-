package com.example.domain.model

import com.example.ui.i18n.tr

import java.util.Locale

object AuthInputValidator {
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

    fun validateLogin(identifier: String, password: String): String? {
        val cleanId = identifier.trim()
        return when {
            cleanId.length < 3 -> tr("Enter a valid phone number, email address, or username.")
            password.length < 6 -> tr("Password must be at least 6 characters.")
            else -> null
        }
    }

    fun validatePhone(phone: String): String? {
        val digits = phone.filter(Char::isDigit)
        return if (digits.length !in 7..15) tr("Enter a valid mobile number.") else null
    }

    /** Last 10 digits of an Indian mobile number; drops a +91 / 0 prefix. */
    fun normalizeMobile(phone: String): String {
        val digits = phone.filter(Char::isDigit)
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.takeLast(10)
            digits.length == 11 && digits.startsWith("0") -> digits.takeLast(10)
            else -> digits
        }
    }

    /** The server keeps member phones as 10 digits. */
    fun validateMobile(phone: String): String? {
        return if (normalizeMobile(phone).length != 10) {
            tr("Enter a valid 10-digit mobile number.")
        } else {
            null
        }
    }

    fun validateOtp(otpCode: String): String? {
        val clean = otpCode.trim()
        return if (clean.length != 6 || clean.any { !it.isDigit() }) {
            tr("Enter the 6-digit verification code.")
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
            validateMobile(contact) != null ->
                tr("Enter a valid registered mobile number.")
            otpCode.trim().length != 6 || otpCode.trim().any { !it.isDigit() } ->
                tr("Enter the 6-digit reset verification code.")
            newPassword.length < 6 ->
                tr("New password must be at least 6 characters.")
            newPassword != confirmPassword ->
                tr("New password and confirmation do not match.")
            else -> null
        }
    }

    fun validateMpin(mpin: String): String? {
        return if (mpin.length != 4 || mpin.any { !it.isDigit() }) {
            tr("Enter a 4-digit numeric MPIN.")
        } else {
            null
        }
    }

    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val UPI_REGEX = Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z][A-Za-z0-9-]*[A-Za-z0-9]$")

    private fun formatRupees(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    }

    fun validateAddFundsAmount(
        amount: Double,
        minAmount: Double = 50.0,
        maxAmount: Double = 500_000.0
    ): String? {
        return when {
            amount <= 0.0 -> tr("Please enter a deposit amount.")
            amount < minAmount -> tr("Minimum deposit amount is ₹{0}.", formatRupees(minAmount))
            amount > maxAmount -> tr("Maximum single deposit is ₹{0}.", formatRupees(maxAmount))
            else -> null
        }
    }

    fun validateWithdrawalAmount(
        amount: Double,
        minAmount: Double = 500.0,
        maxAmount: Double = 50_000.0
    ): String? {
        return when {
            amount <= 0.0 -> tr("Please enter a withdrawal amount.")
            amount < minAmount -> tr("Minimum withdrawal amount is ₹{0}.", formatRupees(minAmount))
            amount > maxAmount -> tr("Maximum withdrawal is ₹{0}. For higher amounts, contact WhatsApp support.", formatRupees(maxAmount))
            else -> null
        }
    }

    /** Minutes from midnight for a "HH:mm" or "h:mm AM/PM" time. */
    fun minutesOfDay(value: String?): Int? {
        val text = value?.trim().orEmpty()
        if (text.isEmpty()) return null
        val amPm = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$", RegexOption.IGNORE_CASE).matchEntire(text)
        if (amPm != null) {
            var hour = amPm.groupValues[1].toInt() % 12
            if (amPm.groupValues[3].equals("PM", ignoreCase = true)) hour += 12
            return hour * 60 + amPm.groupValues[2].toInt()
        }
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(text) ?: return null
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun isWithinWithdrawalWindow(minutesOfDay: Int, start: String, end: String): Boolean {
        val startMinutes = minutesOfDay(start) ?: (9 * 60)
        val endMinutes = minutesOfDay(end) ?: (23 * 60 + 59)
        return if (startMinutes <= endMinutes) {
            minutesOfDay in startMinutes..endMinutes
        } else {
            // Window crosses midnight, for example 09:00 PM to 02:00 AM.
            minutesOfDay >= startMinutes || minutesOfDay <= endMinutes
        }
    }

    fun isWithinWithdrawalHours(hourOfDay: Int): Boolean = hourOfDay in 9..23

    fun formatTimeLabel(value: String): String {
        val minutes = minutesOfDay(value) ?: return value
        val hour24 = (minutes / 60) % 24
        val minute = minutes % 60
        val suffix = if (hour24 < 12) "AM" else "PM"
        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, suffix)
    }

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
            cleanAcc.isEmpty() -> tr("Please enter your bank account number.")
            cleanAcc.any { !it.isDigit() } || cleanAcc.length !in 9..18 ->
                tr("Enter a valid bank account number (9 to 18 digits).")
            cleanHolder.count { it.isLetter() } < 2 -> tr("Please enter the account holder name.")
            cleanHolder.any { it.isDigit() } -> tr("Enter the account holder name as per bank.")
            cleanBank.length < 2 -> tr("Please enter the bank name.")
            cleanBank.any { it.isDigit() } -> tr("Please enter a valid bank name.")
            cleanIfsc.isEmpty() -> tr("Please enter your bank IFSC code.")
            !IFSC_REGEX.matches(cleanIfsc) ->
                tr("Enter a valid 11-character IFSC code (e.g. SBIN0001234).")
            else -> null
        }
    }

    fun validateUpiDetails(holderName: String, upiId: String): String? {
        val cleanHolder = normalizeFullName(holderName)
        val cleanUpi = upiId.trim()
        return when {
            cleanHolder.count { it.isLetter() } < 2 -> tr("Please enter the UPI holder name.")
            cleanHolder.any { it.isDigit() } -> tr("Enter the holder name as per bank.")
            cleanUpi.isEmpty() -> tr("Please enter your UPI ID.")
            cleanUpi.any(Char::isWhitespace) || !UPI_REGEX.matches(cleanUpi) ->
                tr("Enter a valid UPI ID (e.g. name@okaxis or 9876543210@paytm).")
            else -> null
        }
    }

    fun validateChangePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): String? {
        return when {
            currentPassword.length < 6 -> tr("Enter your current password (at least 6 characters).")
            newPassword.length < 6 -> tr("New password must be at least 6 characters.")
            newPassword == currentPassword -> tr("New password must be different from your current password.")
            newPassword != confirmPassword -> tr("New password and confirm password do not match.")
            else -> null
        }
    }
}
