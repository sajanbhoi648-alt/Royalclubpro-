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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.DraftBidItem
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.MarketBidSession
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.clampModeIndex
import com.example.domain.model.getGameModeForMarket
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
    val selectedMarket: MarketScheduleItem? = remember(uiState.markets, marketId) {
        uiState.markets.firstOrNull { it.id == marketId } ?: uiState.markets.firstOrNull()
    }
    // Use the rates saved in the admin panel for this market.
    val marketRates = selectedMarket?.rateCard.orEmpty()
    val mode = remember(safeIndex, marketRates) {
        getGameModeForMarket(safeIndex, marketRates)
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
    // Server flags decide the session: after the open result only close bids run.
    val openSessionAllowed = selectedMarket?.openBidsOpen
        ?: (liveStatus == null || liveStatus.openBidsAllowed)
    val closeSessionAllowed = selectedMarket?.closeBidsOpen
        ?: (liveStatus == null || liveStatus.closeBidsAllowed)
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
            // Keep a session the member picked while it can still take a bid.
            selectedSession == "OPEN" && openSessionAllowed -> "OPEN"
            selectedSession == "CLOSE" && closeSessionAllowed -> "CLOSE"
            liveStatus?.session == MarketBidSession.CLOSE -> "CLOSE"
            openSessionAllowed -> "OPEN"
            closeSessionAllowed -> "CLOSE"
            else -> selectedSession
        }
    }
    val draftBids = remember(safeIndex) { mutableStateListOf<DraftBidItem>() }
    var showSlipConfirm by rememberSaveable(safeIndex) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Every bid carries its own session, so one slip can hold open and close
    // bids. Full-cycle games use the close side while it is open, because
    // the server takes close bids in both halves of a running market.
    val defaultSession = remember(safeIndex, selectedSession, openSessionAllowed, closeSessionAllowed) {
        when {
            // Jodi, Jodi Family and Full Sangam need the open bidding window.
            BidCalculators.needsOpenWindow(mode.index) -> "OPEN"
            BidCalculators.isFullCycleOnly(mode) -> if (closeSessionAllowed) "CLOSE" else "OPEN"
            selectedSession == "CLOSE" -> "CLOSE"
            else -> "OPEN"
        }
    }
    fun resolveSession(sessionOverride: String?): String {
        if (!sessionOverride.isNullOrBlank()) return sessionOverride
        return defaultSession
    }
    fun isSessionOpen(target: String): Boolean =
        if (target == "CLOSE") closeSessionAllowed else openSessionAllowed
    fun blockIfClosed(target: String): Boolean {
        if (isSessionOpen(target)) return false
        onShowMessage(
            if (target == "CLOSE") "Close bids are not open for this market right now."
            else "Open bids are closed for this market. Pick Close for new bids."
        )
        return true
    }
    val closedDraftSession = draftBids.firstOrNull { bid ->
        if (bid.session == "CLOSE") !closeSessionAllowed else !openSessionAllowed
    }

    val dateTimeLabel = remember {
        SimpleDateFormat("EEE, dd MMM yyyy | hh:mm a", Locale.US).format(Date())
    }

    val minBidRupees = ((selectedMarket?.minBidPaise ?: 1000L) / 100L).coerceAtLeast(1L)
    val maxBidRupees = ((selectedMarket?.maxBidPaise ?: 100000L) / 100L).coerceAtLeast(minBidRupees)
    val totalBids = draftBids.size
    val totalAmount = draftBids.sumOf { it.amount }
    // Only one number wins a session, so the win is the best single payout.
    // multiplier is the payout on Rs 10, so divide by 10.
    val maxWin = draftBids.maxOfOrNull { it.amount.toLong() * it.multiplier.toLong() / 10L } ?: 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .imePadding()
            .testTag("screen_mode_detail")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.PLAY,
            title = selectedMarket?.marketName ?: "MARKET",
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
                // Compact mode banner
                Box(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalButtonGradient)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = mode.name.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 22.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedMarket?.marketName ?: "MARKET"} • PLACE BET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 1. Date/Time + Session Toggles + Mode Inputs Card
                RoyalCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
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
                                    label = if (BidCalculators.needsOpenWindow(mode.index)) "OPEN ONLY" else "FULL",
                                    selected = true,
                                    enabled = openSessionAllowed || closeSessionAllowed,
                                    onClick = {}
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
                                fontWeight = FontWeight.Bold,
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

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Bid limit: ₹$minBidRupees – ₹$maxBidRupees per number",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = SecondaryText
                    )
                    Spacer(Modifier.height(8.dp))

                    // Mode-Specific Inputs Panel
                    ModeBidInputPanel(
                        mode = mode,
                        draftBids = draftBids,
                        activeSession = defaultSession,
                        openBidsAllowed = openSessionAllowed,
                        onAddOrIncrementBid = { num, amt, typeLabel, mult, gameKey, sessionOverride ->
                            val targetSession = resolveSession(sessionOverride)
                            if (!blockIfClosed(targetSession)) {
                                // Same number, game and side merge into one bid.
                                val idx = draftBids.indexOfFirst {
                                    it.number == num && it.gameKey == gameKey && it.session == targetSession
                                }
                                if (idx >= 0) {
                                    val prev = draftBids[idx]
                                    draftBids[idx] = prev.copy(amount = prev.amount + amt)
                                } else {
                                    draftBids += DraftBidItem(
                                        id = "$typeLabel-$num-$targetSession",
                                        number = num,
                                        amount = amt,
                                        typeLabel = typeLabel,
                                        multiplier = mult,
                                        gameKey = gameKey,
                                        session = targetSession
                                    )
                                }
                            }
                        },
                        onAddBatchBids = { numbers, amt, typeLabel, mult, gameKey, sessionOverride ->
                            val targetSession = resolveSession(sessionOverride)
                            if (!blockIfClosed(targetSession)) {
                                numbers.forEach { num ->
                                    val idx = draftBids.indexOfFirst {
                                        it.number == num && it.gameKey == gameKey && it.session == targetSession
                                    }
                                    if (idx >= 0) {
                                        val prev = draftBids[idx]
                                        draftBids[idx] = prev.copy(amount = prev.amount + amt)
                                    } else {
                                        draftBids += DraftBidItem(
                                            id = "$typeLabel-$num-$targetSession",
                                            number = num,
                                            amount = amt,
                                            typeLabel = typeLabel,
                                            multiplier = mult,
                                            gameKey = gameKey,
                                            session = targetSession
                                        )
                                    }
                                }
                            }
                        },
                        onSetSingleDigitMap = { map ->
                            val targetSession = defaultSession
                            if (!blockIfClosed(targetSession)) {
                                // Keep bids of the other session, rebuild this side only.
                                val kept = draftBids.filter { it.session != targetSession }
                                val rebuilt = map.entries.sortedBy { it.key }.map { (digit, amt) ->
                                    DraftBidItem(
                                        id = "SINGLE-$digit-$targetSession",
                                        number = digit.toString(),
                                        amount = amt,
                                        typeLabel = "SINGLE",
                                        multiplier = mode.multiplier,
                                        gameKey = "single",
                                        session = targetSession
                                    )
                                }
                                draftBids.clear()
                                draftBids += kept
                                draftBids += rebuilt
                            }
                        },
                        onShowValidationError = { msg -> onShowMessage(msg) }
                    )
                }

                // 3. Live Bid List Table Card
                RoyalCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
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
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Max Win (one winning bid)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SecondaryText
                            )
                            Text(
                                text = "₹$maxWin",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PrimaryPurple
                            )
                        }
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
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = bid.typeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            color = OnGoldContainer,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = bid.session,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = OnGoldContainer.copy(alpha = 0.75f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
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

            if (showSlipConfirm && selectedMarket != null) {
                BidSlipDialog(
                    marketName = selectedMarket.marketName,
                    dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()),
                    bids = draftBids.toList(),
                    walletBefore = uiState.walletBalance,
                    totalAmount = totalAmount,
                    onCancel = { showSlipConfirm = false },
                    onSubmit = {
                        onPlaceBids(selectedMarket, mode, selectedSession, draftBids.toList()) {
                            draftBids.clear()
                            showSlipConfirm = false
                        }
                    }
                )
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
                        .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Column {
                            Text(
                                text = "Bids",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                                color = SecondaryText
                            )
                            Text(
                                text = totalBids.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = MainText
                            )
                        }
                        Column {
                            Text(
                                text = "Points",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                                color = SecondaryText
                            )
                            Text(
                                text = "₹$totalAmount",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = MainText
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                when {
                                    !selectedMarket.isOpen -> onMarketClosed(selectedMarket)
                                    draftBids.isEmpty() -> onShowMessage("Add at least one number selection before placing a bid.")
                                    closedDraftSession != null -> onShowMessage(
                                        if (closedDraftSession.session == "CLOSE") {
                                            "Close bids for ${selectedMarket.marketName} are not open right now."
                                        } else {
                                            "Open bids for ${selectedMarket.marketName} are closed now. Remove the open-session bids to submit."
                                        }
                                    )
                                    else -> {
                                        // Close the keyboard so the slip gets the full screen.
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        showSlipConfirm = true
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SlipOrange,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .width(150.dp)
                                .height(48.dp)
                                .testTag("place_bid_submit_button")
                        ) {
                            Text(
                                text = "SUBMIT",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private val SlipOrange = Color(0xFFFF8A00)

@Composable
private fun BidSlipDialog(
    marketName: String,
    dateLabel: String,
    bids: List<DraftBidItem>,
    walletBefore: Double,
    totalAmount: Int,
    onCancel: () -> Unit,
    onSubmit: () -> Unit
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .imePadding()
                .navigationBarsPadding()
                .testTag("bid_slip_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Orange header with the market name and date
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(SlipOrange, Color(0xFFFFB347))))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column {
                        Text(
                            text = "BID SLIP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = marketName.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                lineHeight = 22.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }

                // Bid list and totals. It scrolls only when the list is long.
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text("NUMBER", style = slipHeaderStyle(), color = SecondaryText, modifier = Modifier.weight(0.8f))
                        Text("POINTS", style = slipHeaderStyle(), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                        Text("SESSION / TYPE", style = slipHeaderStyle(), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(1.3f))
                    }

                    bids.forEach { bid ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF6F5FA), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bid.number,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PrimaryPurple,
                                maxLines = 1,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "₹${bid.amount}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MainText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.weight(0.9f)
                            )
                            Box(
                                modifier = Modifier.weight(1.3f),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldContainer
                                ) {
                                    Text(
                                        text = "${bid.session.lowercase()} • ${bid.typeLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = OnGoldContainer,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SlipStat(
                            label = "Total Bids",
                            value = bids.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SlipStat(
                            label = "Total Amount",
                            value = "₹$totalAmount",
                            modifier = Modifier.weight(1f),
                            highlight = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SlipStat(
                            label = "Wallet Before",
                            value = String.format(Locale.US, "%.2f", walletBefore),
                            modifier = Modifier.weight(1f)
                        )
                        SlipStat(
                            label = "Wallet After",
                            value = String.format(Locale.US, "%.2f", walletBefore - totalAmount),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Note: Bids cannot be cancelled after placement.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = Color(0xFFD32F2F)
                    )
                }

                // SUBMIT and CANCEL stay fixed at the bottom of the slip.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCancel,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoftBackground,
                            contentColor = MainText
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bid_slip_cancel_button")
                    ) {
                        Text(
                            text = "CANCEL",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp),
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onSubmit,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SlipOrange,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bid_slip_submit_button")
                    ) {
                        Text(
                            text = "SUBMIT",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                letterSpacing = 0.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun slipHeaderStyle() = MaterialTheme.typography.labelSmall.copy(
    fontWeight = FontWeight.Bold,
    fontSize = 9.5.sp,
    letterSpacing = 0.4.sp
)

@Composable
private fun SlipStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SoftBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = SecondaryText,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) PrimaryPurple else MainText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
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
