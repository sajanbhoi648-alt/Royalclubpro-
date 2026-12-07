package com.example

import com.example.data.firebase.safeFirebaseAuth
import com.example.data.firebase.safeFirebaseUser
import com.example.data.local.InMemorySessionVault
import com.example.data.local.MpinSecurityHasher
import com.example.data.local.MpinVerifyOutcome
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.OtpSessionManager
import com.example.data.remote.OtpSessionVerifyResult
import com.example.data.remote.RenflairResponseParser
import com.example.data.remote.RenflairSmsClient
import com.example.data.remote.RenflairSmsConfig
import com.example.data.remote.RoyalClubApiConfig
import com.example.data.remote.SignupRequestDto
import com.example.data.repository.HttpErrorMapper
import com.example.domain.model.ApiError
import com.example.domain.model.AuthInputValidator
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.UserRole
import com.example.ui.screens.auth.SplashTarget
import com.example.ui.screens.auth.resolveSplashTarget
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RealAuthSessionTest {

    @Test
    fun unauthenticatedStateContainsNoMockUserOrLedgerData() {
        val state = RoyalClubUiState()
        assertFalse(state.isAuthenticated)
        assertFalse(state.hasPersistedUnlockSession)
        assertFalse(state.pendingQuickUnlock)
        assertFalse(state.isAdminAuthenticated)
        assertNull(state.memberProfile)
        assertNull(state.adminProfile)
        assertEquals(0.0, state.walletBalance, 0.001)
        assertTrue(state.bidsReference.isEmpty())
        assertTrue(state.passbookReference.isEmpty())
        assertTrue(state.deposits.isEmpty())
        assertTrue(state.withdrawals.isEmpty())
        assertTrue(state.notifications.isEmpty())
        assertTrue(state.announcements.isEmpty())
        assertTrue(state.supportTickets.isEmpty())
    }

    @Test
    fun apiConfigDefaultsDirectlyToRenderBackend() {
        assertEquals("https://royal-club-pro1.onrender.com/", RoyalClubApiConfig.BASE_URL)
        assertTrue(RoyalClubApiConfig.isConfigured)
    }

    @Test
    fun authInputValidatorEnforcesRealSignupAndResetRules() {
        assertNotNull(AuthInputValidator.validateLogin("ab", "123456"))
        assertNotNull(AuthInputValidator.validateLogin("member@example.com", "123"))
        assertNull(AuthInputValidator.validateLogin("9876543210", "StrongPass1"))

        assertNotNull(AuthInputValidator.validateSignup("A", "", "9876543210", "123456", "123456", true))
        assertNotNull(AuthInputValidator.validateSignup("Rahul", "bad-email", "9876543210", "123456", "123456", true))
        assertNotNull(AuthInputValidator.validateSignup("Rahul", "", "1234", "123456", "123456", true))
        assertNotNull(AuthInputValidator.validateSignup("Rahul", "", "9876543210", "123456", "654321", true))
        assertNotNull(AuthInputValidator.validateSignup("Rahul", "", "9876543210", "123456", "123456", false))
        assertNotNull(AuthInputValidator.validateSignup("Rahul", "", "9876543210", "123456", "123456", true, username = "a b"))
        assertNull(AuthInputValidator.validateSignup("Rahul", "rahul@example.com", "9876543210", "123456", "123456", true, username = "rahul99"))

        assertNotNull(AuthInputValidator.validateOtp("12345"))
        assertNull(AuthInputValidator.validateOtp("492018"))

        assertNotNull(AuthInputValidator.validatePasswordReset("9876543210", "492018", "newpass1", "mismatch"))
        assertNull(AuthInputValidator.validatePasswordReset("9876543210", "492018", "newpass1", "newpass1"))
    }

    @Test
    fun mpinHashIsSaltedAndLocksOutAfterFiveFailedAttempts() = runBlocking {
        val vault = InMemorySessionVault()
        val member = MemberProfile(
            memberId = "RCP-9001",
            fullName = "Test Member",
            email = "test@example.com",
            phone = "+919876543210",
            tier = MembershipTier.ROYAL_GOLD,
            memberSince = "2026",
            statusLabel = "Active",
            securityScore = 90,
            isEmailVerified = true,
            isPhoneVerified = true,
            role = UserRole.MEMBER
        )
        vault.saveMemberSession("access-1", "refresh-1", "BACKEND", "user-1", member)
        vault.saveMpinForUser("user-1", "2580")

        val hashA = MpinSecurityHasher.hashMpin("2580", "user-1")
        val hashB = MpinSecurityHasher.hashMpin("2580", "user-1")
        assertNotEquals(hashA, hashB)
        assertTrue(MpinSecurityHasher.verifyMpin("2580", "user-1", hashA))
        assertFalse(MpinSecurityHasher.verifyMpin("1234", "user-1", hashA))
        assertFalse(MpinSecurityHasher.verifyMpin("2580", "user-2", hashA))

        val wrongUserOutcome = vault.verifyStoredMpin("user-2", "2580")
        assertTrue(wrongUserOutcome is MpinVerifyOutcome.NotConfigured)

        for (attempt in 1..4) {
            val outcome = vault.verifyStoredMpin("user-1", "9999")
            assertEquals(MpinVerifyOutcome.Invalid(5 - attempt), outcome)
        }

        assertEquals(MpinVerifyOutcome.Verified, vault.verifyStoredMpin("user-1", "2580"))
        assertEquals(0, vault.readSession().mpinFailedAttempts)

        for (attempt in 1..4) {
            val outcome = vault.verifyStoredMpin("user-1", "1111")
            assertEquals(MpinVerifyOutcome.Invalid(5 - attempt), outcome)
        }
        assertEquals(MpinVerifyOutcome.LockedOut, vault.verifyStoredMpin("user-1", "1111"))

        val lockedRecord = vault.readSession()
        assertTrue(lockedRecord.mpinLockedOut)
        assertNull(lockedRecord.accessToken)
        assertNull(lockedRecord.refreshToken)
        assertNull(lockedRecord.saltedMpinHash)
    }

    @Test
    fun bearerTokenResolutionIsolatesRenflairPhpAuthAndSessionEndpoints() {
        NetworkClientFactory.setAuthToken("member-jwt", "member-refresh")
        NetworkClientFactory.setAdminToken("admin-jwt")

        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/login.php"))
        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/signup.php"))
        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/otp_auth.php"))
        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/admin/auth/login"))

        assertFalse(NetworkClientFactory.isProtectedPath("/login.php"))
        assertFalse(NetworkClientFactory.isProtectedPath("/signup.php"))
        assertFalse(NetworkClientFactory.isProtectedPath("/otp_auth.php"))
        assertTrue(NetworkClientFactory.isProtectedPath("/session.php"))

        assertEquals("member-jwt", NetworkClientFactory.resolveBearerTokenForPath("/session.php"))
        assertEquals("member-jwt", NetworkClientFactory.resolveBearerTokenForPath("/member/profile"))
        assertEquals("admin-jwt", NetworkClientFactory.resolveBearerTokenForPath("/admin/users"))

        NetworkClientFactory.clearAllTokens()
        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/session.php"))
        assertNull(NetworkClientFactory.resolveBearerTokenForPath("/admin/users"))
    }

    @Test
    fun renflairResponseParserHandlesPhpLoginSignupAndFailurePayloads() {
        val directLoginJson = """
            {
              "success": true,
              "token": "tok_live_987",
              "user": {
                "id": "USR-42",
                "full_name": "Karan Singh",
                "phone": "9876543210",
                "wallet_balance": 2500.0
              }
            }
        """.trimIndent()
        val parsedLogin = RenflairResponseParser.parseAuthSession(directLoginJson, "9876543210")
        assertNotNull(parsedLogin)
        assertEquals("tok_live_987", parsedLogin!!.accessToken)
        assertEquals("USR-42", parsedLogin.member.memberId)
        assertEquals("Karan Singh", parsedLogin.member.fullName)
        assertEquals(2500.0, parsedLogin.walletBalance ?: 0.0, 0.001)

        val softFailureJson = """{"success":false,"message":"Invalid password"}"""
        assertNull(RenflairResponseParser.parseAuthSession(softFailureJson, "9876543210"))
        assertEquals("Invalid password", RenflairResponseParser.extractMessage(softFailureJson))

        val missingTokenJson = """{"success":true,"message":"OK"}"""
        assertNull(RenflairResponseParser.parseAuthSession(missingTokenJson))

        val unauthenticatedSession = """{"authenticated":false,"message":"Expired"}"""
        assertNull(RenflairResponseParser.parseSessionProfile(unauthenticatedSession))
    }

    @Test
    fun httpErrorMapperTranslatesAuthLockRateLimitAndValidationCodes() {
        val conflict = HttpErrorMapper.mapHttpFailure(
            409,
            """{"message":"Phone number already exists"}""",
            "Signup failed"
        )
        assertTrue(conflict is ApiError.ValidationError)
        assertEquals("Phone number already exists", (conflict as ApiError.ValidationError).message)

        val locked = HttpErrorMapper.mapHttpFailure(423, null, "Login failed")
        assertTrue(locked is ApiError.Unauthorized)

        val rateLimited = HttpErrorMapper.mapHttpFailure(429, null, "OTP request failed")
        assertTrue(rateLimited is ApiError.ServerError)
        assertEquals(429, (rateLimited as ApiError.ServerError).code)

        val invalidCreds = HttpErrorMapper.mapHttpFailure(
            401,
            """{"error":"Invalid phone or password"}""",
            "Sign in failed"
        )
        assertTrue(invalidCreds is ApiError.Unauthorized)
        assertEquals("Invalid phone or password", (invalidCreds as ApiError.Unauthorized).message)

        val server500 = HttpErrorMapper.mapHttpFailure(
            code = 500,
            rawErrorBody = """{"success":false,"message":"Internal server error."}""",
            fallbackMessage = "Server Error",
            endpoint = "POST /signup.php",
            requestId = "90749650-6c22-4fcb"
        )
        assertTrue(server500 is ApiError.ServerError)
        val msg500 = (server500 as ApiError.ServerError).message
        assertTrue(msg500.contains("Internal server error."))
        assertTrue(msg500.contains("POST /signup.php"))
        assertTrue(msg500.contains("HTTP 500"))
        assertTrue(msg500.contains("90749650-6c22-4fcb"))

        val html500 = HttpErrorMapper.mapHttpFailure(
            code = 502,
            rawErrorBody = "<html><body><h1>502 Bad Gateway</h1></body></html>",
            fallbackMessage = "Bad Gateway",
            endpoint = "POST /signup.php"
        )
        assertTrue(html500 is ApiError.ServerError)
        assertTrue((html500 as ApiError.ServerError).message.contains("502 Bad Gateway"))
    }

    @Test
    fun signupNormalizationAndMoshiPayloadOmitBlankOptionalFieldsCleanly() {
        assertEquals("+919876543210", AuthInputValidator.normalizePhoneForApi(" +91 98765-43210 "))
        assertEquals("9172264511", AuthInputValidator.normalizePhoneForApi(" 91722 64511 "))
        assertEquals("Sitaram Bhavandhole", AuthInputValidator.normalizeFullName("  Sitaram   Bhavandhole "))
        assertNull(AuthInputValidator.normalizeOptionalUsername("   "))
        assertEquals("sitaram", AuthInputValidator.normalizeOptionalUsername(" sitaram "))
        assertNull(AuthInputValidator.normalizeOptionalEmail(" "))
        assertEquals("user@example.com", AuthInputValidator.normalizeOptionalEmail("  User@Example.COM "))

        val adapter = NetworkClientFactory.moshi.adapter(SignupRequestDto::class.java)

        val blankOptionalJson = adapter.toJson(
            SignupRequestDto(
                fullName = "Sitaram",
                phone = "9172264511",
                username = null,
                email = null,
                password = "Password123",
                referralCode = null
            )
        )
        assertFalse(blankOptionalJson.contains("\"username\""))
        assertFalse(blankOptionalJson.contains("\"email\""))
        assertFalse(blankOptionalJson.contains("\"referral_code\""))
        assertTrue(blankOptionalJson.contains("\"full_name\":\"Sitaram\""))
        assertTrue(blankOptionalJson.contains("\"phone\":\"9172264511\""))

        val filledOptionalJson = adapter.toJson(
            SignupRequestDto(
                fullName = "Sitaram",
                phone = "+919172264511",
                username = "sitaram",
                email = "sitaram@example.com",
                password = "Password123",
                referralCode = "VIP100"
            )
        )
        assertTrue(filledOptionalJson.contains("\"username\":\"sitaram\""))
        assertTrue(filledOptionalJson.contains("\"email\":\"sitaram@example.com\""))
        assertTrue(filledOptionalJson.contains("\"referral_code\":\"VIP100\""))
    }

    @Test
    fun startupHelpersDoNotThrowWithoutFirebaseAndResolveSplashDeterministically() {
        assertNull(safeFirebaseAuth(null))
        assertNull(safeFirebaseUser(null))

        assertEquals(
            SplashTarget.LOGIN,
            resolveSplashTarget(
                isSessionChecking = true,
                isAuthenticated = true,
                pendingQuickUnlock = false,
                preferBiometricUnlock = false
            )
        )
        assertEquals(
            SplashTarget.DASHBOARD,
            resolveSplashTarget(
                isSessionChecking = false,
                isAuthenticated = true,
                pendingQuickUnlock = false,
                preferBiometricUnlock = false
            )
        )
        assertEquals(
            SplashTarget.MPIN_UNLOCK,
            resolveSplashTarget(
                isSessionChecking = false,
                isAuthenticated = false,
                pendingQuickUnlock = true,
                preferBiometricUnlock = false
            )
        )
        assertEquals(
            SplashTarget.BIOMETRIC_UNLOCK,
            resolveSplashTarget(
                isSessionChecking = false,
                isAuthenticated = false,
                pendingQuickUnlock = true,
                preferBiometricUnlock = true
            )
        )
        assertEquals(
            SplashTarget.LOGIN,
            resolveSplashTarget(
                isSessionChecking = false,
                isAuthenticated = false,
                pendingQuickUnlock = false,
                preferBiometricUnlock = false
            )
        )
    }

    @Test
    fun fundBankUpiAndPasswordChangeValidatorsEnforceExactLimits() {
        assertNull(RoyalClubUiState().systemPopup)

        assertNotNull(AuthInputValidator.validateAddFundsAmount(0.0))
        assertNotNull(AuthInputValidator.validateAddFundsAmount(49.0))
        assertNull(AuthInputValidator.validateAddFundsAmount(50.0))
        assertNull(AuthInputValidator.validateAddFundsAmount(2000.0))
        assertNotNull(AuthInputValidator.validateAddFundsAmount(500_001.0))

        assertNotNull(AuthInputValidator.validateWithdrawalAmount(0.0))
        assertNotNull(AuthInputValidator.validateWithdrawalAmount(499.0))
        assertNull(AuthInputValidator.validateWithdrawalAmount(500.0))
        assertNull(AuthInputValidator.validateWithdrawalAmount(50_000.0))
        assertNotNull(AuthInputValidator.validateWithdrawalAmount(50_001.0))

        assertFalse(AuthInputValidator.isWithinWithdrawalHours(8))
        assertTrue(AuthInputValidator.isWithinWithdrawalHours(9))
        assertTrue(AuthInputValidator.isWithinWithdrawalHours(23))

        assertNotNull(AuthInputValidator.validateBankDetails("12345", "Sitaram Dhole", "SBI", "SBIN0001234"))
        assertNotNull(AuthInputValidator.validateBankDetails("123456789012", "S", "SBI", "SBIN0001234"))
        assertNotNull(AuthInputValidator.validateBankDetails("123456789012", "Sitaram Dhole", "S", "SBIN0001234"))
        assertNotNull(AuthInputValidator.validateBankDetails("123456789012", "Sitaram Dhole", "SBI", "INVALID123"))
        assertNull(AuthInputValidator.validateBankDetails("123456789012", "Sitaram Dhole", "State Bank", "sbin0001234"))

        assertNotNull(AuthInputValidator.validateUpiDetails("A", "name@okaxis"))
        assertNotNull(AuthInputValidator.validateUpiDetails("Sitaram", "badupi"))
        assertNotNull(AuthInputValidator.validateUpiDetails("Sitaram", "na me@okaxis"))
        assertNull(AuthInputValidator.validateUpiDetails("Sitaram", "9172264511@paytm"))

        assertNotNull(AuthInputValidator.validateChangePassword("123", "newpass1", "newpass1"))
        assertNotNull(AuthInputValidator.validateChangePassword("oldpass1", "oldpass1", "oldpass1"))
        assertNotNull(AuthInputValidator.validateChangePassword("oldpass1", "newpass1", "mismatch"))
        assertNull(AuthInputValidator.validateChangePassword("oldpass1", "newpass1", "newpass1"))
    }

    @Test
    fun renflairSmsClientBuildsSafeUrlParsesGatewayOutcomesAndVerifiesOtpSession() {
        assertFalse(RenflairSmsConfig.isApiKeyUsable(""))
        assertFalse(RenflairSmsConfig.isApiKeyUsable("MY_RENFLAIR_API_KEY"))
        assertTrue(RenflairSmsConfig.isApiKeyUsable("rf_live_key_123"))

        assertEquals("9876543210", RenflairSmsClient.normalizePhoneForRenflair("+91 98765-43210"))
        assertEquals("9876543210", RenflairSmsClient.normalizePhoneForRenflair("09876543210"))

        val url = RenflairSmsClient.buildEndpointUrl("test_key", "9876543210", "654321")
        assertTrue(url.startsWith("https://sms.renflair.in/V1.php?"))
        assertTrue(url.contains("API=test_key"))
        assertTrue(url.contains("PHONE=9876543210"))
        assertTrue(url.contains("OTP=654321"))

        assertTrue(RenflairResponseParser.parseRenflairSmsOutcome("""{"status":"SUCCESS","message":"Sent"}""", 200).isSuccess)
        assertFalse(RenflairResponseParser.parseRenflairSmsOutcome("""{"status":"ERROR","message":"Invalid API"}""", 200).isSuccess)
        assertFalse(RenflairResponseParser.parseRenflairSmsOutcome("Invalid API Key", 200).isSuccess)
        assertFalse(RenflairResponseParser.parseRenflairSmsOutcome("", 200).isSuccess)
        assertFalse(RenflairResponseParser.parseRenflairSmsOutcome("Gateway error", 502).isSuccess)

        var nowMillis = 1_000_000L
        val sessionManager = OtpSessionManager(clockMillis = { nowMillis })
        val (issuedOtp, targetPhone) = sessionManager.issueOtpForPhone("+919876543210")
        assertEquals(6, issuedOtp.length)
        assertTrue(issuedOtp.all(Char::isDigit))
        assertEquals("+919876543210", targetPhone)
        assertTrue(sessionManager.hasActiveChallenge("+919876543210"))

        assertEquals(
            OtpSessionVerifyResult.IncorrectOtp,
            sessionManager.verifyOtp("9876543210", if (issuedOtp == "000000") "111111" else "000000")
        )
        assertEquals(
            OtpSessionVerifyResult.Matched("+919876543210"),
            sessionManager.verifyOtp("9876543210", issuedOtp)
        )
        assertFalse(sessionManager.hasActiveChallenge("+919876543210"))
        assertEquals(
            OtpSessionVerifyResult.ExpiredOrMissing,
            sessionManager.verifyOtp("+919876543210", issuedOtp)
        )
    }
}
