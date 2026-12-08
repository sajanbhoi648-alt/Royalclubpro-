package com.example.ui.screens.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DraftBidItem
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.clampModeIndex
import com.example.domain.model.getGameModeSafe
import com.example.ui.components.BannerLiveResultBox
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VioletGradientStart
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Interactive Bid Placement Screen (Section 5, SCREEN_MODE_DETAIL = 21) across all 18 Game Modes.
 */
@Composable
fun buildDedicatedModeDetailScreen(
    uiState: RoyalClubUiState,
    marketId: String,
    initialModeIndex: Int,
    onModeChanged: (Int) -> Unit,
    onPlaceBids: (
        market: MarketScheduleItem,
        mode: GameModeInfo,
        session: String,
        bids: List<DraftBidItem>,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onMarketClosed: (MarketScheduleItem) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onBack: () -> Unit
) {
    var activeModeIndex by rememberSaveable(initialModeIndex) {
        mutableIntStateOf(clampModeIndex(initialModeIndex))
    }

    val safeIndex = clampModeIndex(activeModeIndex)
    val mode = remember(safeIndex) { getGameModeSafe(safeIndex) }
    val selectedMarket: MarketScheduleItem? = remember(uiState.markets, marketId) {
        uiState.markets.firstOrNull { it.id == marketId } ?: uiState.markets.firstOrNull()
    }

    val isFullOnly = remember(mode.index) { BidCalculators.isFullCycleOnly(mode) }
    var selectedSession by rememberSaveable(safeIndex) {
        mutableStateOf(if (isFullOnly) "FULL" else "OPEN")
    }
    LaunchedEffect(safeIndex) {
        selectedSession = if (BidCalculators.isFullCycleOnly(mode)) "FULL" else "OPEN"
    }

    val draftBids = remember(safeIndex) { mutableStateListOf<DraftBidItem>() }
    var localNotice by remember(safeIndex) { mutableStateOf<String?>(null) }

    val dateTimeLabel = remember {
        SimpleDateFormat("EEE, dd MMM yyyy | hh:mm a", Locale.US).format(Date())
    }

    val totalBids = draftBids.size
    val totalAmount = draftBids.sumOf { it.amount }
    val estWin = draftBids.sumOf { it.amount.toLong() * it.multiplier.toLong() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_mode_detail")
    ) {
        RoyalVipStickyBar(
            title = "${selectedMarket?.marketName ?: "MARKET"} - ${mode.name}",
            subtitle = "PLACE BET",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        if (uiState.isLoading && selectedMarket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryPurple)
            }
        } else if (selectedMarket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = PrimaryPurple)
                        Text("Market Data Unavailable", style = MaterialTheme.typography.titleMedium)
                        RoyalPrimaryButton(text = "Go Back", onClick = onBack)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Purple Banner + Gold Payout Pill + Live Market Result
                Surface(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalButtonGradient)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedMarket.marketName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mode.name} • Open: ${selectedMarket.openTime} • Close: ${selectedMarket.closeTime}",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (selectedMarket.isOpen) EmeraldContainer else RoseContainer
                                ) {
                                    Text(
                                        text = if (selectedMarket.isOpen) "● LIVE OPEN" else "● MARKET CLOSED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (selectedMarket.isOpen) EmeraldSuccess else RoseError,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BrightGold
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PAYOUT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = DarkPurple,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = mode.rateLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = DarkPurple,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        BannerLiveResultBox(
                            summary = selectedMarket.liveResultSummary(),
                            modifier = Modifier.testTag("mode_detail_live_result_banner")
                        )
                    }
                }

                // 2. Date/Time + Session Toggles + Mode Inputs Card
                RoyalCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    // Date/Time Pill + Session Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PurpleContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = dateTimeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = PrimaryPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isFullOnly) {
                                SessionChip(
                                    label = "FULL",
                                    selected = true,
                                    onClick = { selectedSession = "FULL" }
                                )
                            } else {
                                SessionChip(
                                    label = "Open",
                                    selected = selectedSession == "OPEN",
                                    onClick = { selectedSession = "OPEN" }
                                )
                                SessionChip(
                                    label = "Close",
                                    selected = selectedSession == "CLOSE",
                                    onClick = { selectedSession = "CLOSE" }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(12.dp))

                    // Mode-Specific Inputs Panel
                    ModeBidInputPanel(
                        mode = mode,
                        draftBids = draftBids,
                        onAddOrIncrementBid = { num, amt, typeLabel, mult ->
                            localNotice = null
                            val idx = draftBids.indexOfFirst { it.number == num && it.typeLabel == typeLabel }
                            if (idx >= 0) {
                                val prev = draftBids[idx]
                                draftBids[idx] = prev.copy(amount = prev.amount + amt)
                            } else {
                                draftBids += DraftBidItem(
                                    id = "$typeLabel-$num",
                                    number = num,
                                    amount = amt,
                                    typeLabel = typeLabel,
                                    multiplier = mult
                                )
                            }
                        },
                        onAddBatchBids = { numbers, amt, typeLabel, mult ->
                            localNotice = null
                            numbers.forEach { num ->
                                val idx = draftBids.indexOfFirst { it.number == num && it.typeLabel == typeLabel }
                                if (idx >= 0) {
                                    val prev = draftBids[idx]
                                    draftBids[idx] = prev.copy(amount = prev.amount + amt)
                                } else {
                                    draftBids += DraftBidItem(
                                        id = "$typeLabel-$num",
                                        number = num,
                                        amount = amt,
                                        typeLabel = typeLabel,
                                        multiplier = mult
                                    )
                                }
                            }
                        },
                        onSetSingleDigitMap = { map ->
                            localNotice = null
                            draftBids.clear()
                            map.entries.sortedBy { it.key }.forEach { (digit, amt) ->
                                draftBids += DraftBidItem(
                                    id = "SINGLE-$digit",
                                    number = digit.toString(),
                                    amount = amt,
                                    typeLabel = "SINGLE",
                                    multiplier = mode.multiplier
                                )
                            }
                        },
                        onShowValidationError = { msg ->
                            localNotice = msg
                            onShowMessage(msg)
                        }
                    )

                    if (!localNotice.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoseContainer
                        ) {
                            Text(
                                text = localNotice.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = RoseError,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                // 3. Live Bid List Table Card
                RoyalCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SELECTED BIDS ($totalBids)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MainText
                        )
                        if (draftBids.isNotEmpty()) {
                            TextButton(
                                onClick = { draftBids.clear() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("clear_selections_button")
                            ) {
                                Text(
                                    text = "CLEAR SELECTIONS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RoseError
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (draftBids.isEmpty()) {
                        Text(
                            text = "No selections added yet. Enter numbers above to preview your bid summary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SoftBackground, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Number", style = MaterialTheme.typography.labelSmall, color = SecondaryText, modifier = Modifier.weight(1f))
                            Text("Amount", style = MaterialTheme.typography.labelSmall, color = SecondaryText, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("Type", style = MaterialTheme.typography.labelSmall, color = SecondaryText, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("Remove", style = MaterialTheme.typography.labelSmall, color = SecondaryText, textAlign = TextAlign.End)
                        }

                        draftBids.forEachIndexed { idx, bid ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bid.number,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = PrimaryPurple,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "₹${bid.amount}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MainText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = bid.typeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = OnGoldContainer,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { draftBids.removeAt(idx) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove ${bid.number}",
                                        tint = RoseError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx != draftBids.lastIndex) {
                                HorizontalDivider(color = WarmDivider)
                            }
                        }
                    }
                }

                // 4. Prev / Next Mode Navigation
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val prev = clampModeIndex(
                                if (safeIndex == 0) GameModeDirectory.GAME_MODES.lastIndex else safeIndex - 1
                            )
                            activeModeIndex = prev
                            onModeChanged(prev)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("mode_detail_prev_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, WarmOutline)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Prev Mode",
                            color = PrimaryPurple,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val next = clampModeIndex(
                                if (safeIndex == GameModeDirectory.GAME_MODES.lastIndex) 0 else safeIndex + 1
                            )
                            activeModeIndex = next
                            onModeChanged(next)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("mode_detail_next_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, WarmOutline)
                    ) {
                        Text(
                            text = "Next Mode",
                            color = PrimaryPurple,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 5. Sticky Bottom Summary Bar
            Surface(
                color = CardBackground,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryStat("Total Bids", totalBids.toString())
                        SummaryStat("Amount", "₹$totalAmount")
                        SummaryStat("Est. Win", "₹$estWin", highlight = true)
                    }

                    Spacer(Modifier.width(10.dp))

                    val canSubmit = selectedMarket.isOpen && draftBids.isNotEmpty()
                    val ctaBrush = when {
                        !selectedMarket.isOpen -> Brush.horizontalGradient(listOf(RoseContainer, RoseContainer))
                        canSubmit -> RoyalButtonGradient
                        else -> Brush.horizontalGradient(
                            listOf(
                                VioletGradientStart.copy(alpha = 0.42f),
                                MagentaGradientEnd.copy(alpha = 0.42f)
                            )
                        )
                    }
                    Button(
                        onClick = {
                            when {
                                !selectedMarket.isOpen -> onMarketClosed(selectedMarket)
                                draftBids.isEmpty() -> onShowMessage("Add at least one number selection before placing a bid.")
                                else -> onPlaceBids(selectedMarket, mode, selectedSession, draftBids.toList()) {
                                    draftBids.clear()
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = if (selectedMarket.isOpen) Color.White else RoseError
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(ctaBrush)
                            .testTag("place_bid_submit_button")
                    ) {
                        Text(
                            text = if (selectedMarket.isOpen) "PLACE BID" else "MARKET CLOSED",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) RoyalGold else SoftBackground,
        border = BorderStroke(1.dp, if (selected) RoyalGold else WarmOutline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("session_toggle_${label.lowercase()}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
            ),
            color = if (selected) DarkPurple else SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SummaryStat(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SecondaryText,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) PrimaryPurple else MainText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
