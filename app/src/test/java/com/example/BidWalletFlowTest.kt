package com.example

import android.app.Application
import com.example.data.network.NetworkMonitor
import com.example.data.remote.MemberBidDto
import com.example.data.remote.MemberPassbookDto
import com.example.data.remote.PlaceBidsRequestDto
import com.example.data.remote.PlaceBidsResponseDto
import com.example.data.remote.RoyalClubApiService
import com.example.data.repository.BackendRoyalClubRepository
import com.example.domain.model.ApiResult
import com.example.domain.model.DraftBidItem
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import retrofit2.Response
import java.lang.reflect.Proxy

/**
 * Sends real draft bids through the real repository and checks the wallet.
 * A fake server holds the wallet, takes the stake off it and returns the new
 * balance, so the test fails if the app sends the wrong total or reads the
 * wrong balance back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BidWalletFlowTest {

    /** Simulated server: owns the wallet and deducts the stake it receives. */
    private class FakeWalletServer(initialBalance: Double) {
        var walletBalance: Double = initialBalance
            private set

        val requests = mutableListOf<Pair<PlaceBidsRequestDto, String?>>()

        fun placeBids(request: PlaceBidsRequestDto, idempotencyKey: String?): Response<PlaceBidsResponseDto> {
            requests += request to idempotencyKey
            val stake = request.bids.sumOf { it.amount }
            if (stake > walletBalance) {
                return Response.error(
                    400,
                    """{"message":"Insufficient wallet balance."}""".toResponseBody("application/json".toMediaType())
                )
            }
            val balanceBefore = walletBalance
            walletBalance -= stake

            val bids = request.bids.mapIndexed { index, line ->
                MemberBidDto(
                    id = "bid-$index",
                    marketId = request.marketId,
                    marketName = request.marketName,
                    sessionLabel = request.sessionLabel,
                    referenceValue = "REF-$index",
                    dateLabel = "Today",
                    statusLabel = "Pending",
                    gameType = line.gameType,
                    numberValue = line.number,
                    amount = line.amount,
                    multiplier = line.multiplier
                )
            }
            val passbook = request.bids.mapIndexed { index, line ->
                MemberPassbookDto(
                    id = "pb-$index",
                    title = "Bid Placed",
                    referenceCode = "REF-$index",
                    dateTimeLabel = "Today",
                    categoryLabel = "Bid",
                    transactionType = "Debit",
                    gameType = line.gameType,
                    session = line.session.orEmpty(),
                    numberValue = line.number,
                    isDebit = true,
                    amount = line.amount,
                    balanceBefore = balanceBefore,
                    balanceAfter = walletBalance
                )
            }
            return Response.success(
                PlaceBidsResponseDto(
                    walletBalance = walletBalance,
                    bids = bids,
                    passbookEntries = passbook
                )
            )
        }
    }

    /** Wires the real repository to the fake server instead of the internet. */
    private fun repositoryFor(server: FakeWalletServer): BackendRoyalClubRepository {
        val api = Proxy.newProxyInstance(
            RoyalClubApiService::class.java.classLoader,
            arrayOf(RoyalClubApiService::class.java)
        ) { _, method, args ->
            when (method.name) {
                "placeMemberBids" -> server.placeBids(
                    args[0] as PlaceBidsRequestDto,
                    args[1] as String?
                )
                "toString" -> "FakeRoyalClubApiService"
                "hashCode" -> 0
                "equals" -> false
                else -> error("Unexpected API call in bid test: ${method.name}")
            }
        } as RoyalClubApiService
        return BackendRoyalClubRepository(
            networkMonitor = NetworkMonitor(RuntimeEnvironment.getApplication() as Application),
            apiProvider = { api }
        )
    }

    private fun draft(
        number: String,
        amount: Int,
        gameKey: String,
        typeLabel: String,
        multiplier: Int,
        session: String = "OPEN"
    ) = DraftBidItem(
        id = "$typeLabel-$number-$session",
        number = number,
        amount = amount,
        typeLabel = typeLabel,
        multiplier = multiplier,
        gameKey = gameKey,
        session = session
    )

    @Test
    fun draftBidsTakeTheirTotalOffTheServerWallet() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val repository = repositoryFor(server)
        val drafts = listOf(
            draft("46", 20, "jodi", "JODI", 950, "CLOSE"),
            draft("7", 10, "single", "SINGLE", 95, "OPEN"),
            draft("128-4", 30, "halfSangam", "HALF SANGAM", 1400, "OPEN")
        )

        val result = runBlockingCall { repository.placeMemberBids("m1", "MADHUR MORNING", "OPEN", drafts) }

        assertTrue("expected success, got $result", result is ApiResult.Success)
        val bundle = (result as ApiResult.Success).data
        assertEquals("server wallet after the bid", 440.0, server.walletBalance, 0.001)
        assertEquals("balance sent back to the app", 440.0, bundle.walletBalance, 0.001)
        assertEquals(3, bundle.bids.size)
        assertEquals(3, bundle.passbookEntries.size)
        assertEquals(440.0, bundle.passbookEntries.last().balanceAfter, 0.001)
        assertTrue(bundle.passbookEntries.all { it.isDebit })

        // The request must carry every draft line exactly as the user made it.
        val (request, idempotencyKey) = server.requests.single()
        assertFalse("idempotency key missing", idempotencyKey.isNullOrBlank())
        assertEquals("m1", request.marketId)
        assertEquals("MADHUR MORNING", request.marketName)
        assertEquals("OPEN", request.sessionLabel)
        assertEquals(listOf("jodi", "single", "halfSangam"), request.bids.map { it.gameType })
        assertEquals(listOf("46", "7", "128-4"), request.bids.map { it.number })
        assertEquals(listOf(20.0, 10.0, 30.0), request.bids.map { it.amount })
        assertEquals(listOf(950, 95, 1400), request.bids.map { it.multiplier })
        assertEquals(listOf("CLOSE", "OPEN", "OPEN"), request.bids.map { it.session })
    }

    @Test
    fun eachNewBidTakesItsStakeOffAgain() {
        val server = FakeWalletServer(initialBalance = 500.0)
        val repository = repositoryFor(server)

        val first = runBlockingCall {
            repository.placeMemberBids("m1", "MADHUR MORNING", "OPEN", listOf(draft("46", 30, "jodi", "JODI", 950)))
        }
        val second = runBlockingCall {
            repository.placeMemberBids("m1", "MADHUR MORNING", "OPEN", listOf(draft("11", 25, "jodi", "JODI", 950)))
        }

        assertTrue(first is ApiResult.Success)
        assertTrue(second is ApiResult.Success)
        assertEquals(470.0, (first as ApiResult.Success).data.walletBalance, 0.001)
        assertEquals(445.0, (second as ApiResult.Success).data.walletBalance, 0.001)
        assertEquals(445.0, server.walletBalance, 0.001)
        assertEquals(2, server.requests.size)
        assertFalse(
            "each tap must send a new idempotency key",
            server.requests[0].second == server.requests[1].second
        )
    }

    @Test
    fun rejectedBidLeavesTheServerWalletUnchanged() {
        val server = FakeWalletServer(initialBalance = 50.0)
        val repository = repositoryFor(server)

        val result = runBlockingCall {
            repository.placeMemberBids("m1", "MADHUR MORNING", "OPEN", listOf(draft("46", 60, "jodi", "JODI", 950)))
        }

        assertTrue("expected error, got $result", result is ApiResult.Error)
        assertEquals(50.0, server.walletBalance, 0.001)
        assertEquals(1, server.requests.size)
    }

    private fun <T> runBlockingCall(block: suspend () -> T): T =
        kotlinx.coroutines.runBlocking { block() }
}
