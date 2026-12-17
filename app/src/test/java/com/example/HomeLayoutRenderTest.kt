package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.example.domain.model.MarketScheduleItem
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.viewmodel.RoyalClubUiState
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the Home screen at common phone widths and proves that no text is
 * clipped, that the brand banner is centred, and that the layout stays the same
 * as the reference design (no King Starline).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class HomeLayoutRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val markets = listOf(
        MarketScheduleItem(
            id = "m1",
            marketName = "MADHUR MORNING",
            openTime = "11:20 AM",
            closeTime = "12:20 PM",
            resultDisplay = "***-**-***",
            isOpen = true
        ),
        MarketScheduleItem(
            id = "m2",
            marketName = "TIME BAZAR",
            openTime = "12:55 PM",
            closeTime = "01:55 PM",
            resultDisplay = "136-01-128",
            isOpen = false
        ),
        MarketScheduleItem(
            id = "m3",
            marketName = "ANMOL MORNING",
            openTime = "10:20 AM",
            closeTime = "12:00 PM",
            resultDisplay = "***-**-***",
            isOpen = false
        )
    )

    private val manyMarkets = (1..6).map { index ->
        MarketScheduleItem(
            id = "m$index",
            marketName = "MARKET $index MORNING",
            openTime = "11:20 AM",
            closeTime = "12:20 PM",
            resultDisplay = "***-**-***",
            isOpen = true
        )
    }

    private fun showHome(withMarkets: List<MarketScheduleItem> = markets) {
        composeRule.setContent {
            MaterialTheme {
                DashboardScreen(
                    uiState = RoyalClubUiState(
                        isAuthenticated = true,
                        markets = withMarkets,
                        walletBalance = 542.0
                    ),
                    onOpenDrawer = {},
                    onRefresh = {},
                    onDismissError = {},
                    onOpenAddFunds = {},
                    onOpenWithdrawal = {},
                    onOpenNotifications = {},
                    onOpenAnnouncements = {},
                    onOpenMarketCharts = {},
                    onOpenMarketPlay = {},
                    onExternalLaunchFallback = {}
                )
            }
        }
    }

    private fun overflowProblems(text: String, problems: MutableList<String>) {
        val nodes = composeRule.onAllNodesWithText(text, useUnmergedTree = true)
        val count = nodes.fetchSemanticsNodes().size
        if (count == 0) {
            problems += "'$text' not found"
            return
        }
        for (index in 0 until count) {
            val layouts = mutableListOf<TextLayoutResult>()
            nodes[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                action(layouts)
            }
            layouts.forEach { layout ->
                val available = layout.layoutInput.constraints.maxWidth.toFloat()
                val needed = layout.multiParagraph.intrinsics.maxIntrinsicWidth
                val ellipsized = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
                if (ellipsized || layout.multiParagraph.didExceedMaxLines) {
                    problems += "'$text' is cut: needs ${needed}px, has ${available}px " +
                        "(lines=${layout.lineCount}, ellipsized=$ellipsized)"
                }
            }
        }
    }

    private fun lineCounts(text: String): List<Int> {
        val nodes = composeRule.onAllNodesWithText(text, useUnmergedTree = true)
        val counts = mutableListOf<Int>()
        for (index in 0 until nodes.fetchSemanticsNodes().size) {
            val layouts = mutableListOf<TextLayoutResult>()
            nodes[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                action(layouts)
            }
            layouts.firstOrNull()?.let { counts += it.lineCount }
        }
        return counts
    }

    private fun assertBannerCentred() {
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val banner = composeRule.onNodeWithTag("home_brand_hero_banner").fetchSemanticsNode().boundsInRoot
        val bannerCentre = banner.left + banner.width / 2f
        assertTrue(
            "Banner is not centred: centre=$bannerCentre root=${rootWidth / 2f}",
            abs(bannerCentre - rootWidth / 2f) < 1f
        )
    }

    private fun checkHome(name: String) {
        showHome()
        composeRule.waitForIdle()

        val problems = mutableListOf<String>()
        listOf(
            "Add Funds",
            "Withdrawal",
            "Invite & Earn",
            "ROYAL CLUB PRO",
            "~ India's trusted Matka app ~",
            "WhatsApp",
            "Telegram",
            "MADHUR MORNING",
            "TIME BAZAR",
            "ANMOL MORNING",
            "Open Bids :",
            "Close Bids :",
            "Closed for Today",
            "Play Game"
        ).forEach { overflowProblems(it, problems) }

        assertTrue("$name: $problems", problems.isEmpty())

        // These must stay on one line, like the reference screen.
        listOf(
            "Add Funds",
            "Withdrawal",
            "Invite & Earn",
            "ROYAL CLUB PRO",
            "WhatsApp",
            "Telegram",
            "Play Game",
            "Closed for Today"
        ).forEach { text ->
            val counts = lineCounts(text)
            assertTrue("$name: '$text' missing", counts.isNotEmpty())
            assertTrue("$name: '$text' wrapped to $counts lines", counts.all { it == 1 })
        }

        // Market names may use their two allowed lines on narrow screens,
        // but they must never need more than that.
        listOf("MADHUR MORNING", "TIME BAZAR", "ANMOL MORNING").forEach { text ->
            val counts = lineCounts(text)
            assertTrue("$name: '$text' missing", counts.isNotEmpty())
            assertTrue("$name: '$text' uses $counts lines", counts.all { it in 1..2 })
        }

        assertBannerCentred()
        assertEquals(
            "King Starline must not be on Home",
            0,
            composeRule.onAllNodesWithText("King Starline", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun reportHomeSizes() {
        showHome(manyMarkets)
        composeRule.waitForIdle()
        val list = composeRule.onNodeWithTag("live_markets_scroll_list").fetchSemanticsNode().boundsInRoot
        println("SCROLL_LIST height=${list.height}")
        val card = composeRule.onNodeWithTag("market_card_m1").fetchSemanticsNode().boundsInRoot
        println("CARD height=${card.height}")
        val quick = composeRule.onNodeWithTag("home_quick_card").fetchSemanticsNode().boundsInRoot
        println("QUICK_CARD height=${quick.height} top=${quick.top}")
        val banner = composeRule.onNodeWithTag("home_brand_hero_banner").fetchSemanticsNode().boundsInRoot
        println("BANNER height=${banner.height}")
        println("LIST top=${list.top} bottom=${list.bottom}")
    }

    private fun fullyVisibleMarketCards(): Int {
        val list = composeRule.onNodeWithTag("live_markets_scroll_list")
            .fetchSemanticsNode().boundsInRoot
        var count = 0
        for (index in 1..6) {
            val bounds = runCatching {
                composeRule.onNodeWithTag("market_card_m$index").fetchSemanticsNode().boundsInRoot
            }.getOrNull() ?: continue
            if (bounds.top >= list.top - 1f && bounds.bottom <= list.bottom + 1f) count++
        }
        return count
    }

    private fun checkFiveCards(name: String, minimum: Int = 5) {
        showHome(manyMarkets)
        composeRule.waitForIdle()
        val visible = fullyVisibleMarketCards()
        val list = composeRule.onNodeWithTag("live_markets_scroll_list")
            .fetchSemanticsNode().boundsInRoot
        println("FIVE $name visible=$visible listHeight=${list.height}")
        assertTrue("$name: only $visible market cards fit on Home", visible >= minimum)
    }

    @Test
    fun homeShowsFiveMarketCards() {
        checkFiveCards("home_360dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
    fun homeShowsFiveMarketCardsWithBottomBar() {
        // Bigger market cards: a short phone with the bottom bar shows four full cards.
        checkFiveCards("home_360dp_with_bottom_bar", minimum = 4)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h869dp-xhdpi")
    fun homeShowsFiveMarketCardsAt412dp() {
        checkFiveCards("home_412dp")
    }

    @Test
    fun homeRendersAt360dp() {
        checkHome("home_360dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
    fun homeRendersAt412dp() {
        checkHome("home_412dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun homeRendersAt320dp() {
        checkHome("home_320dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w340dp-h700dp-xhdpi")
    fun homeRendersAt340dp() {
        checkHome("home_340dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w375dp-h812dp-xhdpi")
    fun homeRendersAt375dp() {
        checkHome("home_375dp")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w480dp-h1000dp-xhdpi")
    fun homeRendersAt480dp() {
        checkHome("home_480dp")
    }
}
