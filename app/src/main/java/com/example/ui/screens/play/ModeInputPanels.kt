package com.example.ui.screens.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DraftBidItem
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.modeGameKey
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainText
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.OnPurpleContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline
import com.example.ui.i18n.tr

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModeBidInputPanel(
    mode: GameModeInfo,
    draftBids: List<DraftBidItem>,
    activeSession: String = "OPEN",
    openBidsAllowed: Boolean = true,
    onAddOrIncrementBid: (
        number: String,
        amount: Int,
        typeLabel: String,
        multiplier: Int,
        gameKey: String,
        sessionOverride: String?
    ) -> Unit,
    onAddBatchBids: (
        numbers: List<String>,
        amount: Int,
        typeLabel: String,
        multiplier: Int,
        gameKey: String,
        sessionOverride: String?
    ) -> Unit,
    onSetSingleDigitMap: (Map<Int, Int>) -> Unit,
    onShowValidationError: (String) -> Unit
) {
    var amountText by rememberSaveable(mode.index) { mutableStateOf("10") }
    val parsedAmount = amountText.toIntOrNull()?.takeIf { it > 0 } ?: 0

    when (mode.index) {
        // 0: Single Digit -> Amount + presets + Even/Odd + compact 2-column 0-9 inputs
        0 -> {
            // The draft list is the only source of truth. A cleared draft must
            // show empty boxes, so an old amount can never come back as a new bid.
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(10.dp))
            val stake = parsedAmount.takeIf { it > 0 } ?: 10

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickFillPill(
                    label = tr("Even (0,2,4,6,8)"),
                    onClick = {
                        val updated = draftBids
                            .filter { it.session == activeSession }
                            .mapNotNull { bid ->
                                val d = bid.number.toIntOrNull() ?: return@mapNotNull null
                                if (d !in 0..9) null else d to bid.amount
                            }
                            .toMap()
                            .toMutableMap()
                        listOf(0, 2, 4, 6, 8).forEach { d -> updated[d] = stake }
                        onSetSingleDigitMap(updated)
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickFillPill(
                    label = tr("Odd (1,3,5,7,9)"),
                    onClick = {
                        val updated = draftBids
                            .filter { it.session == activeSession }
                            .mapNotNull { bid ->
                                val d = bid.number.toIntOrNull() ?: return@mapNotNull null
                                if (d !in 0..9) null else d to bid.amount
                            }
                            .toMap()
                            .toMutableMap()
                        listOf(1, 3, 5, 7, 9).forEach { d -> updated[d] = stake }
                        onSetSingleDigitMap(updated)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))

            val pairs = (0..9).chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pairs.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowDigits.forEach { digit ->
                            val existingDraft = draftBids.firstOrNull { it.number == digit.toString() && it.session == activeSession }
                            val displayValue = existingDraft?.amount?.toString().orEmpty()
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(11.dp))
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFF3F5FC))
                                    .border(1.dp, Color(0xFFE5E8F2), RoundedCornerShape(11.dp))
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(HomeIconGradient),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = digit.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                CompactField(
                                    value = displayValue,
                                    onValueChange = { next ->
                                        val clean = next.filter(Char::isDigit).trimStart('0').take(5)
                                        val map = draftBids
                                            .filter { it.session == activeSession }
                                            .mapNotNull { bid ->
                                                val d = bid.number.toIntOrNull() ?: return@mapNotNull null
                                                if (d !in 0..9 || d == digit) null else d to bid.amount
                                            }.toMap().toMutableMap()
                                        val v = clean.toIntOrNull()?.takeIf { it > 0 }
                                        if (v != null) map[digit] = v
                                        onSetSingleDigitMap(map)
                                    },
                                    placeholder = "₹",
                                    fontSize = 14,
                                    height = 38,
                                    containerColor = Color.White,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("single_digit_input_$digit")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1: Single Digit Bulk | 5: Single Panna Bulk | 7: Double Panna Bulk -> Bet Amount + 5x2 Digit Grid
        1, 5, 7 -> {
            val ankButtons = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            AmountInputWithPresets(
                amountText = amountText,
                onAmountChange = { amountText = it }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = when (mode.index) {
                    1 -> tr("Tap any digit to add or increment stake:")
                    5 -> tr("Tap an Ank (0–9) to add all Single Pannas summing to it:")
                    else -> tr("Tap an Ank (0–9) to add all Double Pannas summing to it:")
                },
                style = MaterialTheme.typography.labelMedium,
                color = SecondaryText
            )
            Spacer(Modifier.height(8.dp))
            ankButtons.chunked(5).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { dStr ->
                        val d = dStr.toInt()
                        val bulkTag = when (mode.index) {
                            1 -> "SINGLE"
                            5 -> "SP-BULK($dStr)"
                            else -> "DP-BULK($dStr)"
                        }
                        val existing: Int? = if (mode.index == 1) {
                            draftBids.firstOrNull { it.number == dStr && it.session == activeSession }?.amount
                        } else {
                            draftBids
                                .filter { it.typeLabel == bulkTag && it.session == activeSession }
                                .sumOf { it.amount }
                                .takeIf { it > 0 }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (existing != null) PrimaryPurple else SoftBackground,
                            border = BorderStroke(1.dp, if (existing != null) PrimaryPurple else WarmOutline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (parsedAmount <= 0) {
                                        onShowValidationError(tr("Enter a valid stake amount first."))
                                    } else {
                                        when (mode.index) {
                                            1 -> onAddOrIncrementBid(
                                                dStr, parsedAmount, "SINGLE", mode.multiplier, "single", null
                                            )
                                            5 -> onAddBatchBids(
                                                BidCalculators.singlePannasForAnk(d),
                                                parsedAmount,
                                                "SP-BULK($d)",
                                                mode.multiplier,
                                                "sp",
                                                null
                                            )
                                            else -> onAddBatchBids(
                                                BidCalculators.doublePannasForAnk(d),
                                                parsedAmount,
                                                "DP-BULK($d)",
                                                mode.multiplier,
                                                "dp",
                                                null
                                            )
                                        }
                                    }
                                }
                                .testTag("bulk_digit_btn_$dStr")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = dStr,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (existing != null) Color.White else MainText
                                )
                                if (existing != null) {
                                    Text(
                                        text = "₹$existing",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = BrightGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2: Jodi | 4: Single Panna | 6: Double Panna -> Number input + Quick Picks dropdown + Amount + ADD BID
        2, 4, 6 -> {
            var numInput by rememberSaveable(mode.index) { mutableStateOf("") }
            val maxLen = if (mode.index == 2) 2 else 3
            val pool = remember(mode.index) {
                when (mode.index) {
                    2 -> BidCalculators.allHundredJodis()
                    4 -> BidCalculators.allSinglePannas()
                    else -> BidCalculators.allDoublePannas()
                }
            }
            val suggestions = remember(mode.index, numInput) {
                val q = numInput.trim()
                if (q.isEmpty()) pool.take(60)
                else pool.filter { it.startsWith(q) }.let { hits -> if (hits.isEmpty()) pool.filter { it.contains(q) } else hits }.take(60)
            }

            QuickPickField(
                value = numInput,
                onValueChange = { raw ->
                    // Reject any keystroke that can never become a valid number.
                    val digits = raw.filter(Char::isDigit).take(maxLen)
                    val canBeValid = when (mode.index) {
                        2 -> true
                        4 -> digits.toSet().size == digits.length
                        else -> digits.length < 3 || digits.toSet().size == 2
                    }
                    if (canBeValid) numInput = digits
                },
                placeholder = if (mode.index == 2) tr("Enter 2-Digit Jodi (00-99)") else tr("Enter 3-Digit Panna"),
                suggestions = suggestions,
                onPick = { numInput = it },
                fontSize = 16,
                height = 48,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mode_number_input")
            )
            Spacer(Modifier.height(10.dp))
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(12.dp))
            GoldAddBidButton(
                onClick = {
                    val valid = when (mode.index) {
                        2 -> numInput.length == 2 && numInput.all(Char::isDigit)
                        4 -> BidCalculators.isSinglePanna(numInput)
                        else -> BidCalculators.isDoublePanna(numInput)
                    }
                    when {
                        !valid -> onShowValidationError(
                            when (mode.index) {
                                2 -> tr("Enter a valid 2-digit Jodi (00 to 99).")
                                4 -> tr("Single Panna requires 3 distinct digits (e.g. 128).")
                                else -> tr("Double Panna requires 3 digits with exactly one repeated digit (e.g. 118).")
                            }
                        )
                        parsedAmount <= 0 -> onShowValidationError(tr("Enter a valid stake amount."))
                        else -> {
                            val gameKey = when (mode.index) {
                                2 -> "jodi"
                                4 -> "sp"
                                else -> "dp"
                            }
                            val typeLabel = when (mode.index) {
                                2 -> "JODI"
                                4 -> tr("SINGLE PANNA")
                                else -> tr("DOUBLE PANNA")
                            }
                            val cleanedNumber = if (mode.index == 2) numInput else BidCalculators.canonicalPanna(numInput)
                            onAddOrIncrementBid(cleanedNumber, parsedAmount, typeLabel, mode.multiplier, gameKey, null)
                            numInput = ""
                        }
                    }
                }
            )
        }

        // 3: Jodi Bulk (00-99 interactive 5-col grid + Twins + Red Jodis)
        3 -> {
            var jodiFilter by rememberSaveable { mutableStateOf("") }
            val allJodis = remember(jodiFilter) {
                val base = BidCalculators.allHundredJodis()
                if (jodiFilter.isBlank()) base else base.filter { it.contains(jodiFilter.trim()) }
            }
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickFillPill(
                    label = tr("Twins (00-99)"),
                    onClick = {
                        if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                        else onAddBatchBids(GameModeDirectory.TWINS_JODIS, parsedAmount, "TWINS", mode.multiplier, "jodi", null)
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickFillPill(
                    label = tr("Red Jodis (20)"),
                    onClick = {
                        if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                        else onAddBatchBids(GameModeDirectory.RED_JODIS, parsedAmount, "RED-JODI", mode.multiplier, "jodi", null)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            CompactField(
                value = jodiFilter,
                onValueChange = { jodiFilter = it.filter(Char::isDigit).take(2) },
                placeholder = tr("Search Jodi (00-99)"),
                fontSize = 14,
                height = 44,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 170.dp, max = 270.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(allJodis, key = { it }) { jodi ->
                    val active = draftBids.firstOrNull { it.number == jodi && it.session == activeSession }
                    val isRed = jodi in BidCalculators.redJodiSet
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active != null -> PrimaryPurple
                            isRed -> RoseContainer.copy(alpha = 0.55f)
                            else -> SoftBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                active != null -> PrimaryPurple
                                isRed -> RoseError.copy(alpha = 0.3f)
                                else -> WarmOutline
                            }
                        ),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                                else onAddOrIncrementBid(jodi, parsedAmount, "JODI", mode.multiplier, "jodi", null)
                            }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = jodi,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = when {
                                    active != null -> Color.White
                                    isRed -> RoseError
                                    else -> MainText
                                }
                            )
                            if (active != null) {
                                Text(
                                    text = "₹${active.amount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = BrightGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8: Triple Panna -> 000..999 grid + Fill All Triple
        8 -> {
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(10.dp))
            QuickFillPill(
                label = tr("Fill All 10 Triple Pannas (000 - 999)"),
                onClick = {
                    if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                    else onAddBatchBids(BidCalculators.allTriplePannas(), parsedAmount, "TP", mode.multiplier, "tp", null)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BidCalculators.allTriplePannas().forEach { tp ->
                    val active = draftBids.firstOrNull { it.number == tp && it.session == activeSession }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active != null) PrimaryPurple else SoftBackground,
                        border = BorderStroke(1.dp, if (active != null) PrimaryPurple else WarmOutline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                                else onAddOrIncrementBid(tp, parsedAmount, "TP", mode.multiplier, "tp", null)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tp,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (active != null) Color.White else MainText
                            )
                            if (active != null) {
                                Text("₹${active.amount}", fontSize = 9.sp, color = BrightGold)
                            }
                        }
                    }
                }
            }
        }

        // 9: SP DP TP -> Ank input + SP/DP/TP toggles + Amount
        9 -> {
            var ankText by rememberSaveable(mode.index) { mutableStateOf("5") }
            var selectedKind by rememberSaveable(mode.index) { mutableStateOf("SP") }
            val spMultiplier = mode.multiplierFor("sp", mode.multiplier)
            val dpMultiplier = mode.multiplierFor("dp", 2800)
            val tpMultiplier = mode.multiplierFor("tp", 6000)
            val currentMultiplier = when (selectedKind) {
                "DP" -> dpMultiplier
                "TP" -> tpMultiplier
                else -> spMultiplier
            }
            QuickPickField(
                value = ankText,
                onValueChange = { ankText = it.filter(Char::isDigit).take(1) },
                placeholder = tr("Enter Ank Digit (0-9)"),
                suggestions = (0..9).map { it.toString() }.filter { it.startsWith(ankText) },
                onPick = { ankText = it },
                fontSize = 15,
                height = 46,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "SP" to tr("SP ({0}x)", spMultiplier),
                    "DP" to tr("DP ({0}x)", dpMultiplier),
                    "TP" to tr("TP ({0}x)", tpMultiplier)
                ).forEach { (key, label) ->
                    val selected = selectedKind == key
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) RoyalGold else SoftBackground,
                        border = BorderStroke(1.dp, if (selected) RoyalGold else WarmOutline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedKind = key }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) DarkPurple else SecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(12.dp))
            GoldAddBidButton(
                onClick = {
                    val ank = ankText.toIntOrNull()
                    if (ank == null) {
                        onShowValidationError(tr("Enter a single Ank digit (0-9)."))
                    } else if (parsedAmount <= 0) {
                        onShowValidationError(tr("Enter a valid stake amount."))
                    } else {
                        val generated = when (selectedKind) {
                            "DP" -> BidCalculators.doublePannasForAnk(ank)
                            "TP" -> listOf("$ank$ank$ank")
                            else -> BidCalculators.singlePannasForAnk(ank)
                        }
                        onAddBatchBids(generated, parsedAmount, selectedKind, currentMultiplier, selectedKind.lowercase(), null)
                    }
                }
            )
        }

        // 10: SP Motor | 11: DP Motor | 13: Panna Family | 14: Cycle Patti | 15: Jodi Family
        10, 11, 13, 14, 15 -> {
            var poolInput by rememberSaveable(mode.index) { mutableStateOf("") }
            val maxChars = when (mode.index) {
                10, 11 -> 8
                13 -> 3
                else -> 2
            }
            val labelText = when (mode.index) {
                10 -> tr("Source Digits (e.g. 1234)")
                11 -> tr("Source Digits for DP (e.g. 1234)")
                13 -> tr("Root 3-Digit Panna (e.g. 128)")
                14 -> tr("2 Anchor Digits (e.g. 49)")
                else -> tr("Base 2-Digit Jodi (e.g. 46)")
            }
            val presets = when (mode.index) {
                10 -> listOf("1234", "1357", "2468")
                11 -> listOf("123", "1234", "456")
                13 -> listOf("128", "248", "359")
                14 -> listOf("12", "49", "68")
                else -> listOf("12", "46", "38")
            }

            val pool = remember(mode.index) {
                when (mode.index) {
                    10 -> listOf(
                        "1234", "1357", "2468", "1245", "1379", "2345", "1235", "4567",
                        "0123", "7890", "123", "234", "345", "456", "567", "678", "789", "890", "901", "012"
                    )
                    11 -> listOf(
                        "123", "1234", "456", "234", "345", "124", "125", "134", "235",
                        "12345", "123456", "1357", "2468", "0123", "7890"
                    )
                    13 -> BidCalculators.allSinglePannas()
                    14, 15 -> BidCalculators.allHundredJodis()
                    else -> emptyList()
                }
            }
            val suggestions = remember(mode.index, poolInput) {
                val q = poolInput.trim()
                if (q.isEmpty()) pool.take(60)
                else pool.filter { it.startsWith(q) }.let { hits -> if (hits.isEmpty()) pool.filter { it.contains(q) } else hits }.take(60)
            }
            QuickPickField(
                value = poolInput,
                onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(maxChars)
                    // Motor modes ignore repeated digits, so block them while typing.
                    val noRepeat = (mode.index != 10 && mode.index != 11) || digits.toSet().size == digits.length
                    if (noRepeat) poolInput = digits
                },
                placeholder = labelText,
                suggestions = suggestions,
                onPick = { poolInput = it },
                fontSize = 15,
                height = 48,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mode_motor_input")
            )
            Spacer(Modifier.height(10.dp))
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(12.dp))
            GoldAddBidButton(
                onClick = {
                    if (parsedAmount <= 0) {
                        onShowValidationError(tr("Enter a valid stake amount."))
                        return@GoldAddBidButton
                    }
                    val generated = when (mode.index) {
                        10 -> BidCalculators.spMotorPannas(poolInput)
                        11 -> BidCalculators.dpMotorPannas(poolInput)
                        13 -> BidCalculators.pannaFamily(poolInput)
                        14 -> BidCalculators.cyclePatti(poolInput)
                        else -> BidCalculators.jodiFamily(poolInput)
                    }
                    if (generated.isEmpty()) {
                        onShowValidationError(tr("Enter valid digits matching {0} format.", mode.name))
                    } else if (mode.index == 13 || mode.index == 14) {
                        // Panna Family and Cycle Patti hold mixed pannas. The server
                        // takes each panna by its own type, so send one batch per type.
                        val typeLabel = tr(mode.name).uppercase()
                        val byType = listOf(
                            "sp" to generated.filter { it.toSet().size == 3 },
                            "dp" to generated.filter { it.toSet().size == 2 },
                            "tp" to generated.filter { it.toSet().size == 1 }
                        )
                        var added = false
                        byType.forEach { (key, numbers) ->
                            if (numbers.isNotEmpty()) {
                                added = true
                                onAddBatchBids(
                                    numbers,
                                    parsedAmount,
                                    typeLabel,
                                    mode.multiplierFor(key, mode.multiplier),
                                    key,
                                    null
                                )
                            }
                        }
                        if (!added) {
                            onShowValidationError(tr("Enter valid digits matching {0} format.", mode.name))
                        }
                    } else {
                        onAddBatchBids(
                            generated,
                            parsedAmount,
                            tr(mode.name).uppercase(),
                            mode.multiplier,
                            modeGameKey(mode.index),
                            null
                        )
                    }
                }
            )
        }

        // 12: Red Jodi -> Quick filters + 5-col 20 Red Jodi matrix
        12 -> {
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickFillPill(
                    label = tr("All 20 Red Jodis"),
                    onClick = {
                        if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                        else onAddBatchBids(GameModeDirectory.RED_JODIS, parsedAmount, "RED-JODI", mode.multiplier, "jodi", null)
                    }
                )
                QuickFillPill(
                    label = tr("Twins (10)"),
                    onClick = {
                        if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                        else onAddBatchBids(GameModeDirectory.TWINS_JODIS, parsedAmount, "TWINS", mode.multiplier, "jodi", null)
                    }
                )
                QuickFillPill(
                    label = tr("Cut Pairs (10)"),
                    onClick = {
                        if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                        else onAddBatchBids(GameModeDirectory.CUT_JODIS, parsedAmount, "CUT-JODI", mode.multiplier, "jodi", null)
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            GameModeDirectory.RED_JODIS.chunked(5).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { rj ->
                        val active = draftBids.firstOrNull { it.number == rj && it.session == activeSession }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active != null) PrimaryPurple else RoseContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (active != null) PrimaryPurple else RoseError.copy(alpha = 0.35f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (parsedAmount <= 0) onShowValidationError(tr("Enter valid amount first."))
                                    else onAddOrIncrementBid(rj, parsedAmount, "RED-JODI", mode.multiplier, "jodi", null)
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = rj,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (active != null) Color.White else RoseError
                                )
                                if (active != null) {
                                    Text("₹${active.amount}", fontSize = 8.5.sp, color = BrightGold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 16: Half Sangam | 17: Full Sangam -> Dual inputs + Mode Switcher
        else -> {
            var isOpenPannaMode by rememberSaveable(mode.index) { mutableStateOf(openBidsAllowed) }
            LaunchedEffect(openBidsAllowed) {
                if (!openBidsAllowed) isOpenPannaMode = false
            }
            var firstInput by rememberSaveable(mode.index) { mutableStateOf("") }
            var secondInput by rememberSaveable(mode.index) { mutableStateOf("") }

            if (mode.index == 16) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickFillPill(
                        label = tr("Panna + Ank"),
                        selected = isOpenPannaMode,
                        enabled = openBidsAllowed,
                        onClick = {
                            if (!openBidsAllowed) {
                                onShowValidationError(tr("Open bids are closed. Use Open Ank + Close Panna for close bidding."))
                            } else {
                                isOpenPannaMode = true
                                firstInput = ""
                                secondInput = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickFillPill(
                        label = tr("Ank + Panna"),
                        selected = !isOpenPannaMode,
                        onClick = {
                            isOpenPannaMode = false
                            firstInput = ""
                            secondInput = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            // Short labels fit inside the half-width field on 320dp phones.
            val firstLabel = when {
                mode.index == 17 -> tr("Open Panna")
                isOpenPannaMode -> tr("Open Panna")
                else -> tr("Open Ank")
            }
            val secondLabel = when {
                mode.index == 17 -> tr("Close Panna")
                isOpenPannaMode -> tr("Close Ank")
                else -> tr("Close Panna")
            }
            val firstMax = if (mode.index == 17 || isOpenPannaMode) 3 else 1
            val secondMax = if (mode.index == 17 || !isOpenPannaMode) 3 else 1

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactField(
                    value = firstInput,
                    onValueChange = { firstInput = it.filter(Char::isDigit).take(firstMax) },
                    placeholder = firstLabel,
                    fontSize = 14,
                    height = 46,
                    modifier = Modifier.weight(1f)
                )
                CompactField(
                    value = secondInput,
                    onValueChange = { secondInput = it.filter(Char::isDigit).take(secondMax) },
                    placeholder = secondLabel,
                    fontSize = 14,
                    height = 46,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            AmountInputWithPresets(amountText = amountText, onAmountChange = { amountText = it })
            Spacer(Modifier.height(12.dp))
            GoldAddBidButton(
                onClick = {
                    if (firstInput.length != firstMax || secondInput.length != secondMax) {
                        onShowValidationError(tr("Enter both Sangam fields with exact digit counts."))
                    } else if (parsedAmount <= 0) {
                        onShowValidationError(tr("Enter a valid stake amount."))
                    } else {
                        val number: String
                        val gameKey: String
                        val typeLabel: String
                        val sessionSide: String?
                        when {
                            mode.index == 17 -> {
                                number = "${BidCalculators.canonicalPanna(firstInput)}-${BidCalculators.canonicalPanna(secondInput)}"
                                gameKey = "fullSangam"
                                typeLabel = "FULL SANGAM"
                                sessionSide = null
                            }
                            isOpenPannaMode -> {
                                number = "${BidCalculators.canonicalPanna(firstInput)}-$secondInput"
                                gameKey = "halfSangam"
                                typeLabel = "HALF SANGAM"
                                sessionSide = "OPEN"
                            }
                            else -> {
                                number = "$firstInput-${BidCalculators.canonicalPanna(secondInput)}"
                                gameKey = "halfSangam"
                                typeLabel = "HALF SANGAM"
                                sessionSide = "CLOSE"
                            }
                        }
                        onAddOrIncrementBid(number, parsedAmount, typeLabel, mode.multiplier, gameKey, sessionSide)
                        firstInput = ""
                        secondInput = ""
                    }
                }
            )
        }
    }
}

@Composable
private fun AmountInputWithPresets(
    amountText: String,
    onAmountChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tr("AMOUNT"),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            ),
            color = SecondaryText
        )
        CompactField(
            value = amountText,
            onValueChange = { onAmountChange(it.filter(Char::isDigit).trimStart('0').take(6)) },
            placeholder = "0",
            prefix = "₹",
            fontSize = 18,
            height = 50,
            containerColor = Color(0xFFF5F0FF),
            modifier = Modifier
                .weight(1f)
                .testTag("mode_amount_input")
        )
    }
    Spacer(Modifier.height(8.dp))
    QuickStakePresetRow(
        selectedAmount = amountText.toIntOrNull() ?: 0,
        onSelect = { onAmountChange(it.toString()) }
    )
}

@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    prefix: String? = null,
    fontSize: Int = 15,
    height: Int = 46,
    containerColor: Color = SoftBackground
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .height(height.dp)
            .shadow(elevation = 2.dp, shape = shape)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, HomeGold.copy(alpha = 0.45f), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix != null) {
            Text(
                text = tr(prefix),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (fontSize + 1).sp
                ),
                color = PurpleInk
            )
            Spacer(Modifier.width(4.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = tr(placeholder),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp
                    ),
                    color = SecondaryText.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.filter(Char::isDigit)) },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize.sp,
                    color = MainText,
                    fontFeatureSettings = "tnum"
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(PurpleInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuickStakePresetRow(
    selectedAmount: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BidCalculators.quickAmounts.forEach { amt ->
            val selected = selectedAmount == amt
            Box(
                modifier = Modifier
                    .shadow(elevation = if (selected) 4.dp else 2.dp, shape = CircleShape, ambientColor = if (selected) Color(0xFF8E1C8C) else Color.Transparent, spotColor = if (selected) Color(0xFF8E1C8C) else Color.Transparent)
                    .clip(CircleShape)
                    .background(if (selected) Brush.linearGradient(listOf(Color(0xFFB81C86), Color(0xFF8E1C8C))) else Brush.linearGradient(listOf(Color(0xFFFFF6E0), Color(0xFFFFF6E0))))
                    .border(1.dp, if (selected) Color.Transparent else HomeGold.copy(alpha = 0.6f), CircleShape)
                    .clickable { onSelect(amt) }
                    .testTag("stake_preset_$amt")
            ) {
                Text(
                    text = "₹$amt",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (selected) Color.White else Color(0xFF6B4700),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickFillPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) HomeIconGradient else Brush.linearGradient(listOf(Color(0xFFF3F5FC), Color(0xFFF3F5FC))))
            .border(1.dp, if (selected) Color.Transparent else Color(0xFFE5E8F2), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = if (selected) Color.White else Color(0xFF4A4A5A),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun GoldAddBidButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = Color(0xFF8E1C8C),
                spotColor = Color(0xFF8E1C8C)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(HomeActionGradient)
            .testTag("add_bid_gold_button")
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = tr("ADD BID"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
    }
}

@Composable
private fun QuickPickField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 15,
    height: Int = 46
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        CompactField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            placeholder = placeholder,
            fontSize = fontSize,
            height = height,
            containerColor = Color.White,
            modifier = Modifier.fillMaxWidth()
        )
        if (expanded && suggestions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    items(suggestions, key = { it }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPick(item)
                                    expanded = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF1F1A3D)
                            )
                        }
                        HorizontalDivider(color = Color(0xFFF0F1F6))
                    }
                }
            }
        }
    }
}

@Composable
private fun vipFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CardBackground,
    unfocusedContainerColor = CardBackground,
    focusedBorderColor = PurpleInk,
    unfocusedBorderColor = WarmOutline,
    focusedTextColor = MainText,
    unfocusedTextColor = MainText,
    focusedLabelColor = PurpleInk,
    unfocusedLabelColor = SecondaryText
)
