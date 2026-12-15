package com.example

import com.example.data.remote.MemberBidDto
import com.example.data.remote.MemberPassbookDto
import com.example.data.remote.PlaceBidsRequestDto
import com.example.data.remote.PlaceBidsResponseDto
import com.example.data.remote.RoyalClubApiService
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.lang.reflect.Proxy

/**
 * Simulated server for bid tests. It owns the wallet, takes the stake off it
 * and returns the new balance, so a wrong total or a wrong read fails the test.
 */
internal class FakeWalletServer(initialBalance: Double) {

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

    /** Fake API service. Only the bid call works; any other call fails loudly. */
    fun api(): RoyalClubApiService = Proxy.newProxyInstance(
        RoyalClubApiService::class.java.classLoader,
        arrayOf(RoyalClubApiService::class.java)
    ) { _, method, args ->
        when (method.name) {
            "placeMemberBids" -> placeBids(
                args[0] as PlaceBidsRequestDto,
                args[1] as String?
            )
            "toString" -> "FakeRoyalClubApiService"
            "hashCode" -> 0
            "equals" -> false
            else -> error("Unexpected API call in bid test: ${method.name}")
        }
    } as RoyalClubApiService
}
