package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.domain.model.DraftBidItem
import com.example.domain.model.getGameModeSafe
import com.example.ui.screens.play.ModeBidInputPanel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Proves that every one of the 18 game modes can add a bid from its own input
 * panel. Each test renders the real panel, performs the same tap or typing a
 * user does, and checks that a valid draft bid lands in the list.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class ModeBidAddAllModesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        modeIndex: Int,
        drafts: MutableList<DraftBidItem>,
        errors: MutableList<String>
    ) {
        val mode = getGameModeSafe(modeIndex)
        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    ModeBidInputPanel(
                        mode = mode,
                        draftBids = drafts,
                        activeSession = "OPEN",
                        openBidsAllowed = true,
                        onAddOrIncrementBid = { num, amt, typeLabel, mult, gameKey, sessionOverride ->
                            val session = sessionOverride ?: "OPEN"
                            val idx = drafts.indexOfFirst {
                                it.number == num && it.gameKey == gameKey && it.session == session
                            }
                            if (idx >= 0) {
                                drafts[idx] = drafts[idx].copy(amount = drafts[idx].amount + amt)
                            } else {
                                drafts += DraftBidItem(
                                    id = "$typeLabel-$num-$session",
                                    number = num,
                                    amount = amt,
                                    typeLabel = typeLabel,
                                    multiplier = mult,
                                    gameKey = gameKey,
                                    session = session
                                )
                            }
                        },
                        onAddBatchBids = { numbers, amt, typeLabel, mult, gameKey, sessionOverride ->
                            val session = sessionOverride ?: "OPEN"
                            numbers.forEach { num ->
                                val idx = drafts.indexOfFirst {
                                    it.number == num && it.gameKey == gameKey && it.session == session
                                }
                                if (idx >= 0) {
                                    drafts[idx] = drafts[idx].copy(amount = drafts[idx].amount + amt)
                                } else {
                                    drafts += DraftBidItem(
                                        id = "$typeLabel-$num-$session",
                                        number = num,
                                        amount = amt,
                                        typeLabel = typeLabel,
                                        multiplier = mult,
                                        gameKey = gameKey,
                                        session = session
                                    )
                                }
                            }
                        },
                        onSetSingleDigitMap = { map ->
                            val kept = drafts.filter { it.session != "OPEN" }
                            val rebuilt = map.entries.sortedBy { it.key }.map { (digit, amt) ->
                                DraftBidItem(
                                    id = "SINGLE-$digit-OPEN",
                                    number = digit.toString(),
                                    amount = amt,
                                    typeLabel = "SINGLE",
                                    multiplier = mode.multiplier,
                                    gameKey = "single",
                                    session = "OPEN"
                                )
                            }
                            drafts.clear()
                            drafts += kept
                            drafts += rebuilt
                        },
                        onShowValidationError = { errors += it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun checkMode(modeIndex: Int, action: () -> Unit) {
        val drafts = mutableStateListOf<DraftBidItem>()
        val errors = mutableListOf<String>()
        render(modeIndex, drafts, errors)

        action()
        composeRule.waitForIdle()

        val modeName = getGameModeSafe(modeIndex).name
        assertTrue("$modeName: validation error $errors", errors.isEmpty())
        assertTrue("$modeName: no bid was added", drafts.isNotEmpty())
        drafts.forEach { bid ->
            assertTrue("$modeName: empty number", bid.number.isNotBlank())
            assertTrue("$modeName: bad amount ${bid.amount}", bid.amount > 0)
            assertTrue("$modeName: bad multiplier ${bid.multiplier}", bid.multiplier > 0)
            assertTrue("$modeName: empty game key", bid.gameKey.isNotBlank())
            assertTrue("$modeName: empty type label", bid.typeLabel.isNotBlank())
        }
    }

    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
    }

    private fun clickText(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun typeIntoField(index: Int, text: String) {
        composeRule.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextInput(text)
    }

    @Test
    fun mode0SingleDigitAddsBids() {
        checkMode(0) { clickText("Even (0,2,4,6,8)") }
    }

    @Test
    fun mode1SingleDigitBulkAddsBid() {
        checkMode(1) { clickTag("bulk_digit_btn_1") }
    }

    @Test
    fun mode2JodiAddsBid() {
        checkMode(2) {
            typeIntoField(0, "46")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode3JodiBulkAddsBids() {
        checkMode(3) { clickText("Twins (00-99)") }
    }

    @Test
    fun mode4SinglePannaAddsBid() {
        checkMode(4) {
            typeIntoField(0, "128")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode5SinglePannaBulkAddsBids() {
        checkMode(5) { clickTag("bulk_digit_btn_1") }
    }

    @Test
    fun mode6DoublePannaAddsBid() {
        checkMode(6) {
            typeIntoField(0, "118")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode7DoublePannaBulkAddsBids() {
        checkMode(7) { clickTag("bulk_digit_btn_1") }
    }

    @Test
    fun mode8TriplePannaAddsBids() {
        checkMode(8) { clickText("Fill All 10 Triple Pannas (000 - 999)") }
    }

    @Test
    fun mode9SpDpTpAddsBids() {
        checkMode(9) { clickTag("add_bid_gold_button") }
    }

    @Test
    fun mode10SpMotorAddsBids() {
        checkMode(10) {
            typeIntoField(0, "1234")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode11DpMotorAddsBids() {
        checkMode(11) {
            typeIntoField(0, "12")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode12RedJodiAddsBids() {
        checkMode(12) { clickText("All 20 Red Jodis") }
    }

    @Test
    fun mode13PannaFamilyAddsBids() {
        checkMode(13) {
            typeIntoField(0, "128")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode14CyclePattiAddsBids() {
        checkMode(14) {
            typeIntoField(0, "14")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode13PannaFamilySendsServerGameTypePerPanna() {
        val drafts = mutableStateListOf<DraftBidItem>()
        val errors = mutableListOf<String>()
        render(13, drafts, errors)
        typeIntoField(0, "112")
        clickTag("add_bid_gold_button")
        composeRule.waitForIdle()
        assertTrue("Panna Family: validation error $errors", errors.isEmpty())
        assertTrue("Panna Family: no bids added", drafts.isNotEmpty())
        drafts.forEach { bid ->
            val expectedKey = when (bid.number.toSet().size) {
                3 -> "sp"
                2 -> "dp"
                else -> "tp"
            }
            assertTrue(
                "Panna Family: ${bid.number} sent as ${bid.gameKey}, expected $expectedKey",
                bid.gameKey == expectedKey
            )
        }
        assertTrue("Panna Family: expected at least one double panna bid", drafts.any { it.gameKey == "dp" })
    }

    @Test
    fun mode14CyclePattiSendsServerGameTypePerPanna() {
        val drafts = mutableStateListOf<DraftBidItem>()
        val errors = mutableListOf<String>()
        render(14, drafts, errors)
        typeIntoField(0, "14")
        clickTag("add_bid_gold_button")
        composeRule.waitForIdle()
        assertTrue("Cycle Patti: validation error $errors", errors.isEmpty())
        assertTrue("Cycle Patti: no bids added", drafts.isNotEmpty())
        drafts.forEach { bid ->
            val expectedKey = when (bid.number.toSet().size) {
                3 -> "sp"
                2 -> "dp"
                else -> "tp"
            }
            assertTrue(
                "Cycle Patti: ${bid.number} sent as ${bid.gameKey}, expected $expectedKey",
                bid.gameKey == expectedKey
            )
        }
        assertTrue("Cycle Patti: expected at least one double panna bid", drafts.any { it.gameKey == "dp" })
    }

    @Test
    fun mode15JodiFamilyAddsBids() {
        checkMode(15) {
            typeIntoField(0, "14")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode16HalfSangamAddsBid() {
        checkMode(16) {
            typeIntoField(0, "128")
            typeIntoField(1, "4")
            clickTag("add_bid_gold_button")
        }
    }

    @Test
    fun mode17FullSangamAddsBid() {
        checkMode(17) {
            typeIntoField(0, "128")
            typeIntoField(1, "359")
            clickTag("add_bid_gold_button")
        }
    }
}
