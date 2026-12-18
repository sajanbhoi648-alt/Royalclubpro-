package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomePlayGradient
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.OnPurpleContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.VioletInk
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
import com.example.ui.i18n.AppLocale
import com.example.ui.i18n.formatDateInAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.i18n.trGameLabel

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
            if (target == "CLOSE") tr("Close bids are not open for this market right now.")
            else tr("Open bids are closed for this market. Pick Close for new bids.")
        )
        return true
    }
    val closedDraftSession = draftBids.firstOrNull { bid ->
        if (bid.session == "CLOSE") !closeSessionAllowed else !openSessionAllowed
    }

    val dateTimeLabel = remember(AppLocale.language) {
        formatDateInAppLanguage(Date(), "EEE, dd MMM yyyy | hh:mm a")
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
        PlayHomeHeader(
            badgeText = "PLAY",
            title = tr(mode.name),
            subtitle = "PLACE BET",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        if (uiState.isLoading && selectedMarket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PurpleInk)
            }
        } else if (selectedMarket == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                RoyalCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = PurpleInk)
                        Text(tr("Market Data Unavailable"), style = MaterialTheme.typography.titleMedium)
                        RoyalPrimaryButton(text = tr("Go Back"), onClick = onBack)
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
                // 1. Date/Time + Session Toggles + Mode Inputs Card
                PlayPanelCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = 12.dp
                ) {
                    // Date/Time Pill + Session Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(elevation = 1.dp, shape = RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3F5FC))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = OnPurpleContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr(dateTimeLabel),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = SecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isFullOnly) {
                                SessionChip(
                                    label = if (BidCalculators.needsOpenWindow(mode.index)) tr("OPEN ONLY") else tr("FULL"),
                                    selected = true,
                                    enabled = openSessionAllowed || closeSessionAllowed,
                                    onClick = {}
                                )
                            } else {
                                SessionChip(
                                    label = tr("Open"),
                                    selected = selectedSession == "OPEN",
                                    enabled = openSessionAllowed,
                                    onClick = { if (openSessionAllowed) selectedSession = "OPEN" }
                                )
                                SessionChip(
                                    label = tr("Close"),
                                    selected = selectedSession == "CLOSE",
                                    enabled = closeSessionAllowed,
                                    onClick = { if (closeSessionAllowed) selectedSession = "CLOSE" }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (liveStatus != null) {
                            val liveColor = when {
                                !selectedMarket.isOpen || liveStatus.phase == MarketLivePhase.CLOSED -> SecondaryText
                                liveStatus.session == MarketBidSession.CLOSE -> VioletInk
                                else -> EmeraldSuccess
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(liveColor)
                                )
                                Text(
                                    text = if (selectedMarket.isOpen) liveStatus.label else tr("Closed for today"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = liveColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("session_live_status")
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${tr("Limit")} ₹$minBidRupees–₹$maxBidRupees",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = SecondaryText,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(10.dp))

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

                // 3. Selected Bids Card
                PlayPanelCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr("Selected Bids"),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            color = MainText
                        )
                        Box(
                            modifier = Modifier
                                .shadow(elevation = 2.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(HomeIconGradient)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = totalBids.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                ),
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (draftBids.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(99.dp))
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFF7E3B4), Color(0xFFE9C878))))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = tr("Max Win"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF6B4700)
                                )
                                Text(
                                    text = "₹$maxWin",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color(0xFF3B2400)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (draftBids.isEmpty()) {
                        Text(
                            text = tr("No bids yet. Tap numbers above to add."),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = SecondaryText,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("NUMBER"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, modifier = Modifier.weight(1f))
                            Text(tr("POINTS"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                            Text(tr("TYPE"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(1.15f))
                            Spacer(Modifier.width(32.dp))
                        }
                        draftBids.forEachIndexed { idx, bid ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 5.dp)
                                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(7.dp))
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFF1F0FA))
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bid.number,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color(0xFF2A1A6B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "₹${bid.amount}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MainText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Row(
                                    modifier = Modifier.weight(1.15f),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Brush.horizontalGradient(listOf(Color(0xFFF9E7BC), Color(0xFFF3D28A))))
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = trGameLabel(bid.typeLabel),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            color = Color(0xFF5A3A00),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tr(bid.session),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = Color(0xFF7A5310),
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
                                        contentDescription = tr("Remove {0}", bid.number),
                                        tint = RoseError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { draftBids.clear() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("clear_selections_button")
                            ) {
                                Text(
                                    text = tr("Clear all"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = Color(0xFFB3261E)
                                )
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
                color = Color.White,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column {
                        Text(
                            text = tr("Bids"),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            color = SecondaryText
                        )
                        Text(
                            text = totalBids.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF1F1A3D)
                        )
                    }
                    Column {
                        Text(
                            text = tr("Points"),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            color = SecondaryText
                        )
                        Text(
                            text = "₹$totalAmount",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF1F1A3D)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            when {
                                selectedMarket == null || !selectedMarket.isOpen -> if (selectedMarket != null) onMarketClosed(selectedMarket)
                                draftBids.isEmpty() -> onShowMessage(tr("Add at least one number selection before placing a bid."))
                                closedDraftSession != null -> onShowMessage(
                                    if (closedDraftSession.session == "CLOSE") {
                                        tr("Close bids for {0} are not open right now.", tr(selectedMarket.marketName))
                                    } else {
                                        tr("Open bids for {0} are closed now. Remove the open-session bids to submit.", tr(selectedMarket.marketName))
                                    }
                                )
                                else -> {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    showSlipConfirm = true
                                }
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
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
                            .width(150.dp)
                            .height(48.dp)
                            .shadow(
                                elevation = 3.dp,
                                shape = RoundedCornerShape(8.dp),
                                ambientColor = Color(0xFF8E1C8C),
                                spotColor = Color(0xFF8E1C8C)
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(HomePlayGradient)
                            .testTag("place_bid_submit_button")
                    ) {
                        Text(
                            text = tr("SUBMIT"),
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
            shape = RoundedCornerShape(18.dp),
            color = CardBackground,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .widthIn(max = 440.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: market name + date, full width and never cut.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HomeActionGradient)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr("BID SLIP"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.2.sp
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${tr(marketName).uppercase()}  ·  $dateLabel",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            lineHeight = 21.sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scrollable details: full list, totals and note.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            tr("Number"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SecondaryText,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            tr("Points"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            tr("Session / Type"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    if (bids.isEmpty()) {
                        Text(
                            text = tr("No bids added."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        bids.forEach { bid ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(SoftBackground, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bid.number,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MainText,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = "₹${bid.amount}",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MainText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Column(
                                    modifier = Modifier.weight(1.4f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = trGameLabel(bid.typeLabel),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp,
                                            lineHeight = 14.sp
                                        ),
                                        color = MainText,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr(bid.session),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp
                                        ),
                                        color = SecondaryText,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SlipStatBox(tr("Total Bids"), bids.size.toString(), Modifier.weight(1f))
                        SlipStatBox(tr("Total Bid Amount"), "₹$totalAmount", Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(10.dp))

                    SlipLine(
                        label = tr("Wallet Balance Before Deduction"),
                        value = String.format(Locale.US, "₹%.2f", walletBefore)
                    )
                    Spacer(Modifier.height(5.dp))
                    SlipLine(
                        label = tr("Wallet Balance After Deduction"),
                        value = String.format(Locale.US, "₹%.2f", walletBefore - totalAmount)
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = tr("*Note: Bid Once Played Can Not Be Cancelled*"),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = RoseError
                    )
                }

                // Fixed bottom buttons, always visible.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onSubmit,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                        contentPadding = PaddingValues(0.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp, disabledElevation = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp).shadow(elevation = 3.dp, shape = RoundedCornerShape(8.dp), ambientColor = Color(0xFF8E1C8C), spotColor = Color(0xFF8E1C8C)).clip(RoundedCornerShape(8.dp)).background(HomeActionGradient)
                    ) {
                        Text(tr("SUBMIT"), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                    Button(
                        onClick = onCancel,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF3F5FC), contentColor = Color(0xFF4A4A5A)),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp).shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                    ) {
                        Text(tr("CANCEL"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlipStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(SoftBackground, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                lineHeight = 13.sp
            ),
            color = SecondaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MainText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SlipLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = SecondaryText,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MainText,
            maxLines = 1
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
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(elevation = 2.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(if (selected) HomeIconGradient else Brush.linearGradient(listOf(Color.White, Color.White)))
            .border(1.dp, if (selected) Color.Transparent else HomeGold.copy(alpha = 0.6f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("session_toggle_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tr(label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = if (selected) Color.White else Color(0xFF3A2A14),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PlayPanelCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    // Same shadow as the Home market cards: white Surface, 12dp corners, 2dp elevation.
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.35f)),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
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
            text = tr(label),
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
            color = if (highlight) PurpleInk else MainText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
