package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.domain.model.MarketBidSession
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.clampModeIndex
import com.example.domain.model.getGameModeSafe
import com.example.ui.components.BannerLiveResultBox
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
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
import kotlinx.coroutines.delay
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

    // The button follows the phone clock, so a bid cannot go in after close.
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            clockNow = System.currentTimeMillis()
        }
    }
    val liveStatus = remember(selectedMarket?.openTime, selectedMarket?.closeTime, clockNow) {
        val market = selectedMarket
        val hasTiming = market != null &&
            MarketLiveClock.minutesOfDay(market.openTime) != null &&
            MarketLiveClock.minutesOfDay(market.closeTime) != null
        if (market == null || !hasTiming) null
        else MarketLiveClock.status(market.openTime, market.closeTime, clockNow)
    }
    val isFullOnly = remember(mode.index) { BidCalculators.isFullCycleOnly(mode) }
    // The open bid closes at the open time; after that only the close bid runs.
    val openSessionAllowed = liveStatus == null ||
        (liveStatus.phase == MarketLivePhase.RUNNING && liveStatus.session == MarketBidSession.OPEN)
    val closeSessionAllowed = liveStatus == null ||
        (liveStatus.phase == MarketLivePhase.RUNNING && liveStatus.session == MarketBidSession.CLOSE)
    var selectedSession by rememberSaveable(safeIndex) {
        mutableStateOf(
            when {
                isFullOnly -> "FULL"
                liveStatus?.session == MarketBidSession.CLOSE -> "CLOSE"
                else -> "OPEN"
            }
        )
    }
    LaunchedEffect(safeIndex, liveStatus?.session) {
        selectedSession = when {
            BidCalculators.isFullCycleOnly(mode) -> "FULL"
            liveStatus?.session == MarketBidSession.CLOSE -> "CLOSE"
            liveStatus?.session == MarketBidSession.OPEN -> "OPEN"
            else -> selectedSession
        }
    }
    val sessionAllowed = when (selectedSession) {
        "CLOSE" -> closeSessionAllowed
        "FULL" -> openSessionAllowed
        else -> openSessionAllowed
    }
    val biddingAllowed = selectedMarket?.isOpen == true && sessionAllowed

    val draftBids = remember(safeIndex) { mutableStateListOf<DraftBidItem>() }
    var localNotice by remember(safeIndex) { mutableStateOf<String?>(null) }

    val dateTimeLabel = remember {
        SimpleDateFormat("EEE, dd MMM yyyy | hh:mm a", Locale.US).format(Date())
    }

    val totalBids = draftBids.size
    val totalAmount = draftBids.sumOf { it.amount }
    // Only one number wins a session, so the win is the best single payout.
    val maxWin = draftBids.maxOfOrNull { it.amount.toLong() * it.multiplier.toLong() } ?: 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_mode_detail")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.PLAY,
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
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Date/Time + Session Toggles + Mode Inputs Card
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
                                    enabled = openSessionAllowed,
                                    onClick = { if (openSessionAllowed) selectedSession = "FULL" }
                                )
                            } else {
                                SessionChip(
                                    label = "Open",
                                    selected = selectedSession == "OPEN",
                                    enabled = openSessionAllowed,
                                    onClick = { if (openSessionAllowed) selectedSession = "OPEN" }
                                )
                                SessionChip(
                                    label = "Close",
                                    selected = selectedSession == "CLOSE",
                                    enabled = closeSessionAllowed,
                                    onClick = { if (closeSessionAllowed) selectedSession = "CLOSE" }
                                )
                            }
                        }
                    }

                    liveStatus?.let { status ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (selectedMarket.isOpen) status.label else "Closed for today",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = when {
                                !selectedMarket.isOpen || status.phase == MarketLivePhase.CLOSED -> SecondaryText
                                status.session == MarketBidSession.CLOSE -> VioletGradientStart
                                else -> EmeraldSuccess
                            },
                            modifier = Modifier.testTag("session_live_status")
                        )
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
                        Text(
                            text = "Only one number wins a session. Max Win shows that one winning payout, not a total.",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = SecondaryText,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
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

            }

            // 5. Sticky Bottom Summary Bar
            Surface(
                color = CardBackground,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStat("Total Bids", totalBids.toString(), modifier = Modifier.weight(1f))
                        SummaryStat("Amount", "₹$totalAmount", modifier = Modifier.weight(1f))
                        SummaryStat("Max Win", "₹$maxWin", highlight = true, modifier = Modifier.weight(1f))
                    }

                    val canSubmit = biddingAllowed && draftBids.isNotEmpty()
                    val ctaBrush = when {
                        !biddingAllowed -> Brush.horizontalGradient(listOf(RoseContainer, RoseContainer))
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
                                !biddingAllowed -> onMarketClosed(selectedMarket)
                                draftBids.isEmpty() -> onShowMessage("Add at least one number selection before placing a bid.")
                                else -> onPlaceBids(selectedMarket, mode, selectedSession, draftBids.toList()) {
                                    draftBids.clear()
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = if (biddingAllowed) Color.White else RoseError
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ctaBrush)
                            .testTag("place_bid_submit_button")
                    ) {
                        Text(
                            text = when {
                                biddingAllowed -> "PLACE BID"
                                selectedMarket.isOpen != true -> "MARKET CLOSED"
                                liveStatus?.phase == MarketLivePhase.CLOSED -> "MARKET CLOSED"
                                liveStatus?.session == MarketBidSession.CLOSE -> "OPEN BID CLOSED"
                                else -> "CLOSE BID CLOSED"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                letterSpacing = 0.4.sp
                            ),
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
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) RoyalGold else SoftBackground,
        border = BorderStroke(1.dp, if (selected) RoyalGold else WarmOutline),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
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
private fun SummaryStat(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
            color = SecondaryText,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) PrimaryPurple else MainText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
