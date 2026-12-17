package com.example

import android.app.Application
import android.os.Looper
import com.example.data.network.NetworkMonitor
import com.example.data.remote.NetworkClientFactory
import com.example.data.repository.BackendRoyalClubRepository
import com.example.data.repository.RoyalClubRepository
import com.example.domain.model.ApiResult
import com.example.domain.model.DepositRecord
import com.example.domain.model.DraftBidItem
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberBidPlacementBundle
import com.example.domain.model.MemberProfile
import com.example.domain.model.MemberWithdrawalBundle
import com.example.domain.model.MembershipTier
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PaymentOrder
import com.example.domain.model.PaymentOrderResult
import com.example.domain.model.UserRole
import com.example.domain.model.WithdrawalRecord
import com.example.data.remote.WithdrawalOtpResponseDto
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.viewmodel.SystemPopup
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A second tap while the first request is still on its way must not reach the
 * server. One test covers bids, one covers withdrawals.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DoubleTapGuardTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun liveRepository(server: FakeWalletServer): BackendRoyalClubRepository {
        NetworkClientFactory.clearAllTokens()
        return BackendRoyalClubRepository(
            networkMonitor = NetworkMonitor(app),
            apiProvider = { server.api() }
        )
    }

    private fun stateOf(viewModel: MainViewModel): MutableStateFlow<RoyalClubUiState> {
        val field = MainViewModel::class.java.getDeclaredField("_state")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return field.get(viewModel) as MutableStateFlow<RoyalClubUiState>
    }

    private fun signIn(viewModel: MainViewModel, balance: Double): MutableStateFlow<RoyalClubUiState> {
        val state = stateOf(viewModel)
        state.value = state.value.copy(
            isAuthenticated = true,
            walletBalance = balance,
            withdrawEnabled = true,
            upiWithdrawEnabled = true,
            withdrawalStart = "00:00",
            withdrawalEnd = "23:59",
            memberProfile = MemberProfile(
                memberId = "RCP-1",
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
        )
        idleMain()
        return state
    }

    private fun idleMain() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun waitUntil(timeoutMs: Long = 3000, check: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (!check() && System.currentTimeMillis() < end) {
            idleMain()
            Thread.sleep(10)
        }
        idleMain()
        return check()
    }

    private fun market() = MarketScheduleItem(
        id = "m1",
        marketName = "MADHUR MORNING",
        openTime = "--:--",
        closeTime = "--:--",
        resultDisplay = "***-**-***",
        isOpen = true,
        openBidsOpen = true,
        closeBidsOpen = true
    )

    private fun draft() = DraftBidItem(
        id = "JODI-46-OPEN",
        number = "46",
        amount = 20,
        typeLabel = "JODI",
        multiplier = 950,
        gameKey = "jodi",
        session = "OPEN"
    )

    @Test
    fun secondBidTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        val repository = object : RoyalClubRepository by live {
            override suspend fun placeMemberBids(
                marketId: String,
                marketName: String,
                sessionLabel: String,
                bids: List<DraftBidItem>
            ): ApiResult<MemberBidPlacementBundle> {
                gate.await()
                return live.placeMemberBids(marketId, marketName, sessionLabel, bids)
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = signIn(viewModel, balance = 500.0)

        var firstSuccess = false
        var secondSuccess = false
        viewModel.placeBids(market(), GameModeDirectory.GAME_MODES[2], "OPEN", listOf(draft())) {
            firstSuccess = true
        }
        idleMain()
        // Second tap while the first bid is still on its way.
        viewModel.placeBids(market(), GameModeDirectory.GAME_MODES[2], "OPEN", listOf(draft())) {
            secondSuccess = true
        }
        idleMain()

        assertEquals(0, server.requests.size)
        assertEquals("Bid In Progress", (state.value.systemPopup as? SystemPopup.ValidationError)?.title)
        assertFalse(secondSuccess)

        gate.complete(Unit)
        assertTrue(
            "first bid did not finish",
            waitUntil { state.value.walletBalance == 480.0 }
        )
        assertEquals("only one bid request may reach the server", 1, server.requests.size)
        assertEquals(480.0, server.walletBalance, 0.001)
        assertTrue(firstSuccess)
        assertFalse(secondSuccess)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }

    @Test
    fun secondWithdrawalTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var withdrawalCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun createMemberWithdrawal(
                amount: Double,
                method: String,
                destination: String,
                otp: String
            ): ApiResult<MemberWithdrawalBundle> {
                withdrawalCalls++
                gate.await()
                return ApiResult.Success(
                    MemberWithdrawalBundle(
                        walletBalance = 450.0,
                        withdrawal = WithdrawalRecord(
                            id = "wd-1",
                            destination = "UPI",
                            amount = 500.0,
                            status = "pending",
                            timestamp = "Today"
                        ),
                        passbookEntry = PassbookReferenceItem(
                            id = "wd-1",
                            title = "Withdrawal request",
                            referenceCode = "wd-1",
                            dateTimeLabel = "Today",
                            categoryLabel = "withdrawal",
                            amount = 500.0,
                            balanceBefore = 950.0,
                            balanceAfter = 950.0
                        )
                    )
                )
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = signIn(viewModel, balance = 5000.0)

        var firstSuccess = false
        var secondSuccess = false
        viewModel.submitWithdrawal(500.0, "test@upi", "UPI", "123456") { firstSuccess = true }
        idleMain()
        assertEquals(1, withdrawalCalls)
        // Second tap while the first request is still on its way.
        viewModel.submitWithdrawal(500.0, "test@upi", "UPI", "123456") { secondSuccess = true }
        idleMain()

        assertEquals("second tap must not start another request", 1, withdrawalCalls)
        assertEquals(
            "Withdrawal In Progress",
            (state.value.systemPopup as? SystemPopup.ValidationError)?.title
        )
        assertFalse(secondSuccess)

        gate.complete(Unit)
        assertTrue(
            "first withdrawal did not finish",
            waitUntil { state.value.walletBalance == 450.0 }
        )
        assertEquals("only one withdrawal request may reach the server", 1, withdrawalCalls)
        assertEquals(1, state.value.withdrawals.size)
        assertTrue(firstSuccess)
        assertFalse(secondSuccess)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }

    @Test
    fun secondDepositTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var depositCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun createMemberDeposit(
                amount: Double,
                method: String,
                referenceCode: String,
                proofNote: String
            ): ApiResult<DepositRecord> {
                depositCalls++
                gate.await()
                return ApiResult.Success(
                    DepositRecord(
                        id = "dep-1",
                        method = "UPI",
                        amount = amount,
                        status = "processing",
                        timestamp = "Today"
                    )
                )
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = signIn(viewModel, balance = 500.0)

        var firstSuccess = false
        var secondSuccess = false
        viewModel.addFunds(100.0, "UPI") { firstSuccess = true }
        idleMain()
        assertEquals(1, depositCalls)
        // Second tap while the first deposit request is still on its way.
        viewModel.addFunds(100.0, "UPI") { secondSuccess = true }
        idleMain()

        assertEquals("second tap must not start another request", 1, depositCalls)
        assertEquals(
            "Deposit In Progress",
            (state.value.systemPopup as? SystemPopup.ValidationError)?.title
        )
        assertFalse(secondSuccess)

        gate.complete(Unit)
        assertTrue(
            "first deposit request did not finish",
            waitUntil { state.value.deposits.size == 1 }
        )
        assertEquals("only one deposit request may reach the server", 1, depositCalls)
        assertTrue(firstSuccess)
        assertFalse(secondSuccess)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }

    @Test
    fun secondUpiPayTapWhileSendingDoesNotCreateTwoOrders() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var orderCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun createPaymentOrder(
                amount: Double,
                gatewayId: String
            ): ApiResult<PaymentOrderResult> {
                orderCalls++
                gate.await()
                return ApiResult.Success(
                    PaymentOrderResult(
                        order = PaymentOrder(
                            id = "ord-1",
                            amount = amount,
                            status = "PENDING",
                            provider = "pay0",
                            upiIntent = "upi://pay"
                        )
                    )
                )
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = signIn(viewModel, balance = 500.0)

        viewModel.startUpiPayment(100.0, "pay0")
        idleMain()
        assertEquals(1, orderCalls)
        // Second tap while the first order is still being created.
        viewModel.startUpiPayment(100.0, "pay0")
        idleMain()
        assertEquals("second tap must not create another order", 1, orderCalls)

        gate.complete(Unit)
        assertTrue(
            "first payment order did not finish",
            waitUntil { state.value.activePaymentOrder?.id == "ord-1" }
        )
        assertEquals("only one payment order may reach the server", 1, orderCalls)
        assertFalse(state.value.isPaymentProcessing)
    }

    @Test
    fun secondLoginOtpTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 0.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var otpCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun requestPhoneOtp(
                countryCode: String,
                phoneNumber: String,
                flowType: String
            ): ApiResult<String> {
                otpCalls++
                gate.await()
                return ApiResult.Success("OTP Sent to : 9876543210")
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = stateOf(viewModel)

        var firstSent = false
        var secondSent = false
        viewModel.requestPhoneOtp("+91", "9876543210") { firstSent = true }
        idleMain()
        viewModel.requestPhoneOtp("+91", "9876543210") { secondSent = true }
        idleMain()
        assertEquals("second tap must not send another login OTP", 1, otpCalls)
        assertTrue(state.value.isLoading)

        gate.complete(Unit)
        assertTrue("first OTP request did not finish", waitUntil { state.value.otpCooldownSeconds > 0 })
        assertEquals("only one login OTP request may reach the server", 1, otpCalls)
        assertTrue(firstSent)
        assertFalse(secondSent)
        assertFalse(state.value.isLoading)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }

    @Test
    fun secondResetOtpTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 0.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var resetCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun requestPasswordReset(contact: String): ApiResult<String> {
                resetCalls++
                gate.await()
                return ApiResult.Success("Reset OTP Sent")
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = stateOf(viewModel)

        viewModel.requestPasswordResetOtp("9876543210")
        idleMain()
        viewModel.requestPasswordResetOtp("9876543210")
        idleMain()
        assertEquals("second tap must not send another reset OTP", 1, resetCalls)

        gate.complete(Unit)
        assertTrue("first reset request did not finish", waitUntil { state.value.resetOtpCooldownSeconds > 0 })
        assertEquals("only one reset OTP request may reach the server", 1, resetCalls)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }

    @Test
    fun secondWithdrawOtpTapWhileSendingDoesNotReachTheServer() {
        val server = FakeWalletServer(initialBalance = 5000.0)
        val gate = CompletableDeferred<Unit>()
        val live = liveRepository(server)
        var otpCalls = 0
        val repository = object : RoyalClubRepository by live {
            override suspend fun sendWithdrawalOtp(amount: Double, email: String): ApiResult<WithdrawalOtpResponseDto> {
                otpCalls++
                gate.await()
                return ApiResult.Success(WithdrawalOtpResponseDto(sent = true, email = "tes****@example.com", message = "OTP sent to tes****@example.com"))
            }
        }
        val viewModel = MainViewModel(app, repository)
        val state = signIn(viewModel, balance = 5000.0)

        viewModel.sendWithdrawOtp(500.0, "test@example.com")
        idleMain()
        assertTrue(state.value.isSendingWithdrawOtp)
        viewModel.sendWithdrawOtp(500.0, "test@example.com")
        idleMain()
        assertEquals("second tap must not send another withdrawal OTP", 1, otpCalls)

        gate.complete(Unit)
        assertTrue("first withdrawal OTP request did not finish", waitUntil { !state.value.isSendingWithdrawOtp })
        assertEquals("only one withdrawal OTP request may reach the server", 1, otpCalls)
        assertTrue(state.value.systemPopup is SystemPopup.Success)
    }
}
