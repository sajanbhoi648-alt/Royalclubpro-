package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.getGameModeSafe
import com.example.ui.screens.play.buildDedicatedModeDetailScreen
import com.example.ui.viewmodel.RoyalClubUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the play page (mode detail screen) at common phone widths and proves
 * that the game name and the main labels are not cut off. A cut label is the
 * bug the 2.57 to 2.59 builds kept hitting, so this test guards it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class PlayPageLayoutRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val modeIndexState = mutableIntStateOf(0)
    private val marketNameState = mutableStateOf("MADHUR MORNING")
    private var contentSet = false

    private fun market(name: String) = MarketScheduleItem(
        id = "m1",
        marketName = name,
        openTime = "11:20 AM",
        closeTime = "12:20 PM",
        resultDisplay = "***-**-***",
        isOpen = true
    )

    /** Shows the play page for one mode. The first call sets the content. */
    private fun show(modeIndex: Int, marketName: String = "MADHUR MORNING") {
        if (!contentSet) {
            composeRule.setContent {
                MaterialTheme {
                    buildDedicatedModeDetailScreen(
                        uiState = RoyalClubUiState(
                            isAuthenticated = true,
                            markets = listOf(market(marketNameState.value)),
                            walletBalance = 542.0
                        ),
                        marketId = "m1",
                        initialModeIndex = modeIndexState.intValue,
                        onModeChanged = {},
                        onBack = {}
                    )
                }
            }
            contentSet = true
        }
        modeIndexState.intValue = modeIndex
        marketNameState.value = marketName
        composeRule.waitForIdle()
    }

    /** Collects every text node that is ellipsized or runs past its line limit. */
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

    private fun assertNotCut(name: String, texts: List<String>) {
        val problems = mutableListOf<String>()
        texts.forEach { overflowProblems(it, problems) }
        assertTrue("$name: $problems", problems.isEmpty())
    }

    private fun commonTexts(modeIndex: Int): List<String> {
        val modeName = getGameModeSafe(modeIndex).name.uppercase()
        // Single Digit uses stake pills instead of the AMOUNT row.
        val amountTexts = if (modeIndex == 0) emptyList() else listOf("AMOUNT")
        return listOf(
            modeName,
            "MADHUR MORNING • PLACE BET",
            "Bids",
            "Points",
            "SUBMIT",
            "SELECTED BIDS (0)"
        ) + amountTexts
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun playPageRendersAt320dp() {
        show(2)
        assertNotCut(
            "play_320dp_jodi",
            commonTexts(2) + listOf("Quick Picks", "ADD BID", "Enter 2-Digit Jodi (00-99)")
        )
    }

    @Test
    fun playPageRendersAt360dp() {
        show(3)
        assertNotCut(
            "play_360dp_jodi_bulk",
            commonTexts(3) + listOf("Twins (00-99)", "Red Jodis (20)", "Search Jodi (00-99)")
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
    fun playPageRendersAt412dp() {
        show(0)
        assertNotCut(
            "play_412dp_single_digit",
            commonTexts(0) + listOf("Fill All (0-9)", "Odd (1,3,5,7,9)")
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun playPageRendersBulkAndSangamPanelsAt320dp() {
        show(5)
        assertNotCut("play_320dp_sp_bulk", commonTexts(5) + listOf("Tap an Ank (0–9) to add all Single Pannas summing to it:"))

        show(16)
        assertNotCut(
            "play_320dp_half_sangam",
            commonTexts(16) + listOf("Panna + Ank", "Ank + Panna", "Open Panna", "Close Ank", "ADD BID")
        )
    }

    @Test
    fun playPageRendersRedJodiAndMotorPanelsAt360dp() {
        show(12)
        assertNotCut(
            "play_360dp_red_jodi",
            commonTexts(12) + listOf("All 20 Red Jodis", "Twins (10)", "Cut Pairs (10)")
        )

        show(10)
        assertNotCut(
            "play_360dp_sp_motor",
            commonTexts(10) + listOf("Source Digits (e.g. 1234)", "ADD BID")
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun playPageRendersFullSangamAt320dp() {
        show(17)
        assertNotCut(
            "play_320dp_full_sangam",
            commonTexts(17) + listOf("Open Panna", "Close Panna", "ADD BID")
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun everyModeNameFitsOnASmallScreen() {
        for (index in 0 until 18) {
            show(index)
            assertNotCut("mode_name_$index", listOf(getGameModeSafe(index).name.uppercase()))
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun longMarketNameKeepsTheModeNameWhole() {
        show(6, marketName = "SHRI KRISHNA MORNING BAZAR")
        assertNotCut("long_market_name", listOf("DOUBLE PANNA", "SUBMIT", "AMOUNT"))
    }
}
