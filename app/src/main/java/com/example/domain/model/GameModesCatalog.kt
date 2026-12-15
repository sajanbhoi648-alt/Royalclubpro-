package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BulkEnd
import com.example.ui.theme.BulkStart
import com.example.ui.theme.ClassicEnd
import com.example.ui.theme.ClassicStart
import com.example.ui.theme.MotorEnd
import com.example.ui.theme.MotorStart
import com.example.ui.theme.SangamEnd
import com.example.ui.theme.SangamStart
import com.example.ui.theme.SpecialEnd
import com.example.ui.theme.SpecialStart

const val SCREEN_MARKET_PLAY = 20
const val SCREEN_MODE_DETAIL = 21

enum class GameModeCategory(val key: String, val label: String) {
    ALL("ALL", "ALL"),
    DIGIT("DIGIT", "Digit"),
    JODI("JODI", "Jodi"),
    PANNA("PANNA", "Panna"),
    MOTOR("MOTOR", "Motor & Family"),
    SANGAM("SANGAM", "Sangam")
}

enum class MarketHubTab(val label: String) {
    ALL("All"),
    SINGLE("Single"),
    JODI("Jodi"),
    PANNA("Panna"),
    SANGAM("Sangam")
}

enum class ModeVisualStyle(
    val badgeLabel: String,
    val gradientStart: Color,
    val gradientEnd: Color
) {
    CLASSIC("CLASSIC", ClassicStart, ClassicEnd),
    BULK("BULK", BulkStart, BulkEnd),
    MOTOR("MOTOR", MotorStart, MotorEnd),
    SPECIAL("SPECIAL", SpecialStart, SpecialEnd),
    SANGAM("SANGAM", SangamStart, SangamEnd)
}

data class GameModeInfo(
    val index: Int,
    val name: String,
    val category: GameModeCategory,
    val subtitle: String,
    val formatExample: String,
    val description: String,
    val sessionScope: String,
    val visualStyle: ModeVisualStyle,
    val multiplier: Int,
    val typeTag: String,
    val rateLabel: String,
    val hubTab: MarketHubTab,
    // Market rates from the admin panel, keyed by server game key.
    val rateCard: Map<String, Int> = emptyMap()
) {
    fun multiplierFor(rateKey: String, fallback: Int): Int =
        rateCard[rateKey]?.takeIf { it > 0 } ?: fallback
}

object GameModeDirectory {

    val RED_JODIS = listOf(
        "00", "05", "11", "16", "22",
        "27", "33", "38", "44", "49",
        "50", "55", "61", "66", "72",
        "77", "83", "88", "94", "99"
    )

    val TWINS_JODIS = listOf("00", "11", "22", "33", "44", "55", "66", "77", "88", "99")
    val CUT_JODIS = listOf("05", "16", "27", "38", "49", "50", "61", "72", "83", "94")

    val GAME_MODES: List<GameModeInfo> = listOf(
        GameModeInfo(
            index = 0,
            name = "Single Digit",
            category = GameModeCategory.DIGIT,
            subtitle = "Single Numeral (0–9)",
            formatExample = "Format: 0, 1, 2, 3, 4, 5, 6, 7, 8, 9",
            description = "Select individual numerals from 0 to 9 across Open or Close sessions with quick stake presets.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 95,
            typeTag = "SINGLE",
            rateLabel = "1 Ka 95",
            hubTab = MarketHubTab.SINGLE
        ),
        GameModeInfo(
            index = 1,
            name = "Single Digit Bulk",
            category = GameModeCategory.DIGIT,
            subtitle = "Grouped Single Digits",
            formatExample = "Format: Multi-digit 0–9 quick tap grid",
            description = "Tap any digit 1–0 to rapidly add or increment stakes for multiple single-digit selections.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.BULK,
            multiplier = 95,
            typeTag = "SINGLE",
            rateLabel = "1 Ka 95",
            hubTab = MarketHubTab.SINGLE
        ),
        GameModeInfo(
            index = 2,
            name = "Jodi",
            category = GameModeCategory.JODI,
            subtitle = "Two-Digit Pair (00–99)",
            formatExample = "Format: 00 – 99 (e.g., 46)",
            description = "Full market cycle two-digit pair combining the opening digit and closing digit.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 950,
            typeTag = "JODI",
            rateLabel = "1 Ka 950",
            hubTab = MarketHubTab.JODI
        ),
        GameModeInfo(
            index = 3,
            name = "Jodi Bulk",
            category = GameModeCategory.JODI,
            subtitle = "Interactive 00–99 Matrix",
            formatExample = "Format: Multi-pair 00–99 grid",
            description = "Interactive 100-number Jodi grid supporting Twins (00-99) and Red Jodis (20) bulk selections.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.BULK,
            multiplier = 950,
            typeTag = "JODI",
            rateLabel = "1 Ka 950",
            hubTab = MarketHubTab.JODI
        ),
        GameModeInfo(
            index = 4,
            name = "Single Panna",
            category = GameModeCategory.PANNA,
            subtitle = "3 Distinct Digits",
            formatExample = "Format: 3 unique digits (e.g., 128, 248)",
            description = "Three-digit panna in which all three numerals are unique.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 5,
            name = "Single Panna Bulk",
            category = GameModeCategory.PANNA,
            subtitle = "Ank-Grouped Single Panna",
            formatExample = "Format: Digit-linked Single Panna group",
            description = "Tap any Ank 1–0 to populate Single Panna combinations summed to that terminal digit.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.BULK,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 6,
            name = "Double Panna",
            category = GameModeCategory.PANNA,
            subtitle = "3 Digits with One Pair",
            formatExample = "Format: 1 repeated digit (e.g., 118, 244)",
            description = "Three-digit panna classification where two digits repeat.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 2800,
            typeTag = "PANNA",
            rateLabel = "1 Ka 2800",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 7,
            name = "Double Panna Bulk",
            category = GameModeCategory.PANNA,
            subtitle = "Ank-Grouped Double Panna",
            formatExample = "Format: Digit-linked Double Panna group",
            description = "Tap any Ank 1–0 to add Double Panna combinations linked to that digit sum.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.BULK,
            multiplier = 2800,
            typeTag = "PANNA",
            rateLabel = "1 Ka 2800",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 8,
            name = "Triple Panna",
            category = GameModeCategory.PANNA,
            subtitle = "3 Identical Digits",
            formatExample = "Format: 000, 111, 222 ... 999",
            description = "Special three-digit panna where all three digits are identical.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 6000,
            typeTag = "PANNA",
            rateLabel = "1 Ka 6000",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 9,
            name = "SP DP TP",
            category = GameModeCategory.MOTOR,
            subtitle = "Single, Double & Triple Set",
            formatExample = "Format: Ank 0–9 with SP / DP / TP toggle",
            description = "Enter an Ank 0–9 and choose SP (1400x), DP (2800x), or TP (6000x) generation.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.CLASSIC,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 10,
            name = "SP Motor",
            category = GameModeCategory.MOTOR,
            subtitle = "Permuted Single Panna Set",
            formatExample = "Format: 4+ source digits (e.g., 1234)",
            description = "Automatically generates valid Single Panna combinations from the entered digits.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.MOTOR,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 11,
            name = "DP Motor",
            category = GameModeCategory.MOTOR,
            subtitle = "Permuted Double Panna Set",
            formatExample = "Format: 2+ source digits (e.g., 1234)",
            description = "Automatically derives Double Panna combinations from your selected digit pool.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.MOTOR,
            multiplier = 2800,
            typeTag = "PANNA",
            rateLabel = "1 Ka 2800",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 12,
            name = "Red Jodi",
            category = GameModeCategory.JODI,
            subtitle = "Mirror & Twin Pair Index",
            formatExample = "Format: 00, 05, 11, 16, 22, 27 ...",
            description = "Quick-select all 20 Red Jodis, 10 Twins, or 10 Cut Pairs from the 5-column matrix.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.SPECIAL,
            multiplier = 950,
            typeTag = "JODI",
            rateLabel = "1 Ka 950",
            hubTab = MarketHubTab.JODI
        ),
        GameModeInfo(
            index = 13,
            name = "Panna Family",
            category = GameModeCategory.MOTOR,
            subtitle = "Cut-Digit Panna Group",
            formatExample = "Format: Root Panna -> family set",
            description = "Expands a root 3-digit panna into its +/-5 mirror-digit Panna Family entries.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.SPECIAL,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 14,
            name = "Cycle Patti",
            category = GameModeCategory.MOTOR,
            subtitle = "2-Digit Anchor Panna Set",
            formatExample = "Format: 2 anchor digits (e.g., 49)",
            description = "Generates Cycle Patti panna combinations sharing your 2-digit anchor pair.",
            sessionScope = "Open & Close Session",
            visualStyle = ModeVisualStyle.MOTOR,
            multiplier = 1400,
            typeTag = "PANNA",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.PANNA
        ),
        GameModeInfo(
            index = 15,
            name = "Jodi Family",
            category = GameModeCategory.JODI,
            subtitle = "Mirror-Digit Jodi Group",
            formatExample = "Format: Base Jodi -> 4/8-pair family",
            description = "Expands a two-digit Jodi into its symmetric mirror-digit Jodi Family group.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.SPECIAL,
            multiplier = 950,
            typeTag = "JODI",
            rateLabel = "1 Ka 950",
            hubTab = MarketHubTab.JODI
        ),
        GameModeInfo(
            index = 16,
            name = "Half Sangam",
            category = GameModeCategory.SANGAM,
            subtitle = "Panna + Opposite Digit",
            formatExample = "Format: 128-4 (Open Panna + Close Ank)",
            description = "Pairs a three-digit panna with the opposite session's single digit.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.SANGAM,
            multiplier = 1400,
            typeTag = "SANGAM",
            rateLabel = "1 Ka 1400",
            hubTab = MarketHubTab.SANGAM
        ),
        GameModeInfo(
            index = 17,
            name = "Full Sangam",
            category = GameModeCategory.SANGAM,
            subtitle = "Open Panna + Close Panna",
            formatExample = "Format: 128-359 (Open Panna - Close Panna)",
            description = "Complete market cycle pairing both Opening Panna and Closing Panna.",
            sessionScope = "Full Market Cycle",
            visualStyle = ModeVisualStyle.SANGAM,
            multiplier = 10000,
            typeTag = "SANGAM",
            rateLabel = "1 Ka 10000",
            hubTab = MarketHubTab.SANGAM
        )
    )
}

fun rateKeyForMode(index: Int): String = when (index) {
    0, 1 -> "single"
    2, 3, 12, 15 -> "jodi"
    4, 5, 9, 10, 13, 14 -> "sp"
    6, 7, 11 -> "dp"
    8 -> "tp"
    16 -> "halfSangam"
    17 -> "fullSangam"
    else -> ""
}

/** Game key that the server takes for this mode (index 9 picks SP / DP / TP itself). */
fun modeGameKey(index: Int): String = rateKeyForMode(index).ifBlank { "single" }

/** Server game key from a bid's game text, for example "sp" or "Half Sangam". */
fun serverGameKey(raw: String): String {
    return when (
        raw.trim().lowercase()
            .replace(" ", "")
            .replace("_", "")
            .replace("-", "")
    ) {
        "single", "singleank", "ank", "singledigit" -> "single"
        "jodi" -> "jodi"
        "sp", "singlepanna" -> "sp"
        "dp", "doublepanna" -> "dp"
        "tp", "triplepanna" -> "tp"
        "halfsangam" -> "halfSangam"
        "fullsangam" -> "fullSangam"
        else -> ""
    }
}

/** Short label shown on a bid for a server game key. */
fun gameDisplayLabel(gameKey: String): String = when (serverGameKey(gameKey)) {
    "single" -> "SINGLE"
    "jodi" -> "JODI"
    "sp" -> "SINGLE PANNA"
    "dp" -> "DOUBLE PANNA"
    "tp" -> "TRIPLE PANNA"
    "halfSangam" -> "HALF SANGAM"
    "fullSangam" -> "FULL SANGAM"
    else -> gameKey.ifBlank { "BID" }.uppercase()
}

fun GameModeInfo.withMarketRates(rates: Map<String, Int>): GameModeInfo {
    val key = rateKeyForMode(index)
    val liveRate = rates[key]?.takeIf { it > 0 } ?: multiplier
    return copy(
        multiplier = liveRate,
        rateLabel = "1 Ka $liveRate",
        rateCard = rates
    )
}

fun getGameModeForMarket(index: Int, rates: Map<String, Int>): GameModeInfo {
    return getGameModeSafe(index).withMarketRates(rates)
}

fun modesForMarket(rates: Map<String, Int>): List<GameModeInfo> {
    return GameModeDirectory.GAME_MODES.map { it.withMarketRates(rates) }
}

fun clampModeIndex(index: Int): Int {
    val size = GameModeDirectory.GAME_MODES.size
    if (size == 0) return 0
    return index.coerceIn(0, size - 1)
}

fun getGameModeSafe(index: Int): GameModeInfo {
    return GameModeDirectory.GAME_MODES[clampModeIndex(index)]
}

fun getGameModeColorSafe(index: Int): Color {
    return getGameModeSafe(index).visualStyle.gradientStart
}

fun getModeCategoryKey(modeIndex: Int): String {
    return getGameModeSafe(modeIndex).category.key
}

fun getModeCategoryKey(modeName: String): String {
    return GameModeDirectory.GAME_MODES
        .firstOrNull { it.name.equals(modeName, ignoreCase = true) }
        ?.category
        ?.key
        ?: GameModeCategory.ALL.key
}
