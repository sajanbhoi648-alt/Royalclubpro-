package com.example

import android.app.Application
import android.os.Looper
import com.example.data.network.NetworkMonitor
import com.example.data.remote.NetworkClientFactory
import com.example.data.repository.BackendRoyalClubRepository
import com.example.domain.model.DraftBidItem
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MembershipTier
import com.example.domain.model.MemberProfile
import com.example.domain.model.UserRole
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.viewmodel.SystemPopup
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
 * Places bids through the real MainViewModel against the fake server wallet.
 * Checks the wallet balance and the popup the member sees after a bid.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BidViewModelWalletTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun viewModelFor(server: FakeWalletServer): MainViewModel {
        NetworkClientFactory.clearAllTokens()
        val repository = BackendRoyalClubRepository(
            networkMonitor = NetworkMonitor(app),
            apiProvider = { server.api() }
        )
        return MainViewModel(app, repository)
    }

    /** Reads the private state holder and marks the member as signed in. */
    private fun signedInState(viewModel: MainViewModel, balance: Double): MutableStateFlow<RoyalClubUiState> {
        val field = MainViewModel::class.java.getDeclaredField("_state")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val state = field.get(viewModel) as MutableStateFlow<RoyalClubUiState>
        state.value = state.value.copy(
            isAuthenticated = true,
            walletBalance = balance,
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

    private fun market() = MarketScheduleItem(
        id = "m1",
        marketName = "MADHUR MORNING",
        // No clock window, so the bid is not blocked by the test run time.
        openTime = "--:--",
        closeTime = "--:--",
        resultDisplay = "***-**-***",
        isOpen = true,
        openBidsOpen = true,
        closeBidsOpen = true
    )

    private fun draft(number: String, amount: Int, gameKey: String, typeLabel: String, multiplier: Int) =
        DraftBidItem(
            id = "$typeLabel-$number-OPEN",
            number = number,
            amount = amount,
            typeLabel = typeLabel,
            multiplier = multiplier,
            gameKey = gameKey,
            session = "OPEN"
        )

    private fun idleMain() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** The error path reads the response body on an IO thread, so wait for it. */
    private fun waitForPopup(state: MutableStateFlow<RoyalClubUiState>, timeoutMs: Long = 3000): SystemPopup? {
        val end = System.currentTimeMillis() + timeoutMs
        while (state.value.systemPopup == null && System.currentTimeMillis() < end) {
            idleMain()
            Thread.sleep(10)
        }
        idleMain()
        return state.value.systemPopup
    }

    @Test
    fun placedBidUpdatesWalletBalanceAndShowsSuccessPopup() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val viewModel = viewModelFor(server)
        val state = signedInState(viewModel, balance = 500.0)

        val drafts = listOf(
            draft("46", 20, "jodi", "JODI", 950),
            draft("7", 10, "single", "SINGLE", 95),
            draft("128-4", 30, "halfSangam", "HALF SANGAM", 1400)
        )
        var successCalled = false

        viewModel.placeBids(market(), GameModeDirectory.GAME_MODES[2], "OPEN", drafts) {
            successCalled = true
        }
        idleMain()

        // Server and app must show the same new balance.
        assertEquals("server wallet", 440.0, server.walletBalance, 0.001)
        assertEquals("app wallet", 440.0, state.value.walletBalance, 0.001)
        assertEquals("₹440", state.value.walletDisplay)
        assertEquals("440", state.value.memberProfile?.referenceBadgeValue)
        assertTrue("success callback not called", successCalled)
        assertEquals(3, state.value.bidsReference.size)
        assertEquals(3, state.value.passbookReference.size)

        val popup = state.value.systemPopup
        assertTrue("expected success popup, got $popup", popup is SystemPopup.Success)
        popup as SystemPopup.Success
        assertEquals("BID PLACED", popup.badge)
        assertEquals("Bid Placed Successfully", popup.title)
        assertEquals("3 bid(s) placed on MADHUR MORNING.", popup.message)
        assertTrue(
            "popup details were ${popup.detailLines}",
            popup.detailLines.contains("Remaining Balance" to "₹440")
        )
        assertTrue(popup.detailLines.contains("Total Stake" to "₹60"))
    }

    @Test
    fun rejectedBidKeepsWalletBalanceAndShowsBalancePopup() {
        val server = FakeWalletServer(initialBalance = 50.0)
        val viewModel = viewModelFor(server)
        val state = signedInState(viewModel, balance = 50.0)

        var successCalled = false
        viewModel.placeBids(
            market(),
            GameModeDirectory.GAME_MODES[2],
            "OPEN",
            listOf(draft("46", 60, "jodi", "JODI", 950))
        ) {
            successCalled = true
        }
        val popup = waitForPopup(state)

        assertEquals(50.0, server.walletBalance, 0.001)
        assertEquals(50.0, state.value.walletBalance, 0.001)
        assertEquals("₹50", state.value.walletDisplay)
        assertFalse("success callback must not run", successCalled)
        assertTrue(state.value.bidsReference.isEmpty())
        assertTrue(state.value.passbookReference.isEmpty())

        assertTrue("expected balance popup, got $popup", popup is SystemPopup.InsufficientBalance)
        popup as SystemPopup.InsufficientBalance
        assertEquals(60.0, popup.requiredAmount, 0.001)
        assertEquals(50.0, popup.currentBalance, 0.001)
    }
}
