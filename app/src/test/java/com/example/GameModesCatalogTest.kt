package com.example

import com.example.domain.model.GameModeCategory
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.SCREEN_MARKET_PLAY
import com.example.domain.model.SCREEN_MODE_DETAIL
import com.example.domain.model.clampModeIndex
import com.example.domain.model.getGameModeColorSafe
import com.example.domain.model.getGameModeSafe
import com.example.domain.model.getModeCategoryKey
import com.example.ui.screens.play.BidCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameModesCatalogTest {

    @Test
    fun screenIdentifiersMatchOriginalSpec() {
        assertEquals(20, SCREEN_MARKET_PLAY)
        assertEquals(21, SCREEN_MODE_DETAIL)
    }

    @Test
    fun allEighteenOriginalGameModesArePreserved() {
        val expectedLabels = listOf(
            "Single Digit",
            "Single Digit Bulk",
            "Jodi",
            "Jodi Bulk",
            "Single Panna",
            "Single Panna Bulk",
            "Double Panna",
            "Double Panna Bulk",
            "Triple Panna",
            "SP DP TP",
            "SP Motor",
            "DP Motor",
            "Red Jodi",
            "Panna Family",
            "Cycle Patti",
            "Jodi Family",
            "Half Sangam",
            "Full Sangam"
        )
        assertEquals(18, GameModeDirectory.GAME_MODES.size)
        assertEquals(expectedLabels, GameModeDirectory.GAME_MODES.map { it.name })
    }

    @Test
    fun clampAndSafeHelpersHandleOutOfBoundsIndices() {
        assertEquals(0, clampModeIndex(-5))
        assertEquals(17, clampModeIndex(999))
        assertEquals("Single Digit", getGameModeSafe(-1).name)
        assertEquals("Full Sangam", getGameModeSafe(50).name)

        for (i in 0 until 18) {
            val mode = getGameModeSafe(i)
            val color = getGameModeColorSafe(i)
            val categoryKey = getModeCategoryKey(i)
            assertEquals(i, mode.index)
            assertNotEquals(GameModeCategory.ALL.key, categoryKey)
            assertEquals(categoryKey, getModeCategoryKey(mode.name))
            assertNotEquals(0UL, color.value)
        }
    }

    @Test
    fun bidCalculatorsGenerateValidMatkaSets() {
        assertEquals(120, BidCalculators.allSinglePannas().size)
        assertEquals(90, BidCalculators.allDoublePannas().size)
        assertEquals(10, BidCalculators.allTriplePannas().size)
        assertEquals(100, BidCalculators.allHundredJodis().size)
        assertEquals(20, GameModeDirectory.RED_JODIS.size)

        val spMotor = BidCalculators.spMotorPannas("1234")
        assertEquals(listOf("123", "124", "134", "234"), spMotor)

        val dpMotor = BidCalculators.dpMotorPannas("12")
        assertEquals(2, dpMotor.size)
        assertTrue(dpMotor.containsAll(listOf("112", "122")))

        val family = BidCalculators.pannaFamily("128")
        assertTrue(family.contains("128"))
        assertTrue(family.contains("670") || family.contains("367"))
        assertTrue(family.isNotEmpty())

        val cycle = BidCalculators.cyclePatti("14")
        assertEquals(10, cycle.size)
        assertTrue(cycle.contains("140"))

        val jodiFam = BidCalculators.jodiFamily("14")
        assertTrue(jodiFam.containsAll(listOf("14", "19", "64", "69", "41", "46", "91", "96")))
    }
}
