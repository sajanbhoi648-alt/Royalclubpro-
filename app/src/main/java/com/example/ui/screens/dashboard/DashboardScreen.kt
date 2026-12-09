package com.example.ui.screens.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.MarketBoardFilter
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketLiveStatus
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.CinematicBackdrop
import com.example.ui.components.CinematicVariant
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCrownIcon
import com.example.ui.components.RoyalPulseDot
import com.example.ui.components.RoyalSkeletonList
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BannerCream
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CrownPink
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldOutline
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.PacificoFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalHeroGradient
import com.example.ui.theme.RoyalMarketTitleStyle
import com.example.ui.theme.RoyalNumericStyle
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.VioletGradientStart
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    uiState: RoyalClubUiState,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAddFunds: () -> Unit,
    onOpenWithdrawal: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenGameTiming: () -> Unit = {},
    onOpenGameRates: () -> Unit = {},
    onOpenMarketResults: () -> Unit = {},
    onOpenMarketCharts: (MarketScheduleItem) -> Unit,
    onOpenMarketPlay: (MarketScheduleItem) -> Unit,
    onExternalLaunchFallback: (String) -> Unit
) {
    val context = LocalContext.current
    val member = uiState.memberProfile
    var showInviteModal by rememberSaveable { mutableStateOf(false) }

    val tickerMessage = remember(uiState.announcements) {
        val pinned = uiState.announcements.firstOrNull { it.isPinned } ?: uiState.announcements.firstOrNull()
        if (pinned != null && pinned.summary.isNotBlank()) {
            "Minimum Bid ₹10 • Maximum Bid ₹10000 • ${pinned.summary}"
        } else {
            "Minimum Bid ₹10 • Maximum Bid ₹10000 • RoyalClubMatka"
        }
    }

    val marketListState = rememberLazyListState()
    val safeMarkets = remember(uiState.markets) {
        MarketDataSanitizer.sanitizeList(uiState.markets)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_screen")
    ) {
        CinematicBackdrop(
            modifier = Modifier.fillMaxSize(),
            variant = CinematicVariant.LIGHT,
            particleCount = 16
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // 1. Sticky Top Bar: Hamburger, Crown-"R" badge, "ROYAL CLUB PRO", Wallet balance, Refresh icon
        RoyalVipStickyBar(
            title = "ROYAL CLUB PRO",
            subtitle = "LIVE MARKETS",
            walletDisplay = uiState.walletDisplay,
            onOpenMenu = onOpenDrawer,
            onWalletClick = onOpenAddFunds,
            onRefresh = onRefresh,
            isRefreshing = uiState.isRefreshing
        )

        // 2. Announcement Ticker Strip
        Surface(
            color = DarkSlateCard,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAnnouncements)
                .testTag("home_ticker_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalGold,
                    modifier = Modifier.size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = DarkSlateCard,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Text(
                    text = tickerMessage,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Pinned Home Header Sections (Hero Banner, Quick Action Pills, Contact & Telegram Row)
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp)
                .testTag("home_pinned_header_sections"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.activeError != null) {
                ApiErrorBanner(
                    error = uiState.activeError,
                    onDismiss = onDismissError,
                    onRetry = onRefresh
                )
            }

            // Brand Hero Banner: Light gold/cream with Crown, ROYAL CLUB Pro, italic "Welcome to Success"
            RoyalBrandHeroBanner(
                onClick = onOpenMarketResults
            )

            // Quick Action Pills Row: Add Funds, Withdrawal, Invite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_actions_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeGradientQuickPill(
                    label = "Add Funds",
                    icon = Icons.Outlined.AccountBalance,
                    onClick = onOpenAddFunds,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_add_funds_button")
                )
                HomeGradientQuickPill(
                    label = "Withdrawal",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    onClick = onOpenWithdrawal,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_withdrawal_button")
                )
                HomeGradientQuickPill(
                    label = "Invite",
                    icon = Icons.Outlined.GroupAdd,
                    onClick = { showInviteModal = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_invite_button")
                )
            }

            // Contact & Telegram Row: WhatsApp "+91 9172264511" left; Telegram "t.me/RoyalClubMatka" right
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, WarmOutline),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_telegram_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                launchExternalUrl(
                                    context = context,
                                    url = "https://wa.me/919172264511?text=Hello%20Royal%20Club%20Pro",
                                    onFallback = {
                                        onExternalLaunchFallback("WhatsApp unavailable. Number: +91 9172264511")
                                    }
                                )
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("home_whatsapp_link")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(WhatsAppGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Chat,
                                contentDescription = "WhatsApp Support",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "+91 9172264511",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MainText,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                launchExternalUrl(
                                    context = context,
                                    url = "https://t.me/RoyalClubMatka",
                                    onFallback = {
                                        onExternalLaunchFallback("Telegram unavailable: t.me/RoyalClubMatka")
                                    }
                                )
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("home_telegram_link")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(TelegramBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Telegram Channel",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = "t.me/RoyalClubMatka",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp
                            ),
                            color = TelegramBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Scrollable Market Cards List ONLY (weight(1f) keeps all header & footer sections pinned)
        Box(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = marketListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_markets_scroll_list"),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (safeMarkets.isEmpty() && uiState.isRefreshing) {
                    item(key = "markets_loading_skeleton", contentType = "skeleton") {
                        RoyalSkeletonList(
                            count = 5,
                            contentPadding = PaddingValues(vertical = 2.dp)
                        )
                    }
                } else if (safeMarkets.isEmpty()) {
                    item(key = "no_markets_empty", contentType = "empty_state") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = BorderStroke(1.dp, WarmOutline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No Markets Available",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MainText
                                )
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyGradientStart)
                                ) {
                                    Text("Refresh Markets", color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = safeMarkets,
                        key = { it.id },
                        contentType = { "market_card" }
                    ) { market ->
                        RoyalMarketCard(
                            market = market,
                            onOpenChart = { onOpenMarketCharts(market) },
                            onOpenPlay = { onOpenMarketPlay(market) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
        }
    }

    if (showInviteModal) {
        ProModalDialog(
            badge = "INVITE FRIENDS",
            title = "Share ROYAL CLUB PRO",
            description = "Invite fellow members to install ROYAL CLUB PRO using your referral code.",
            confirmText = "Share Link",
            cancelText = "Close",
            onDismiss = { showInviteModal = false },
            onConfirm = {
                showInviteModal = false
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join ROYAL CLUB PRO with my referral code ${member?.memberId?.ifBlank { "ROYALCLUBPRO" } ?: "ROYALCLUBPRO"}!"
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(Intent.createChooser(shareIntent, "Invite via"))
                } catch (_: Exception) {
                    onExternalLaunchFallback("No share app available on this device.")
                }
            }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TickerPeach,
                border = BorderStroke(1.dp, RoyalGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Referral Code", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    Text(
                        text = member?.memberId?.ifBlank { "Unassigned" } ?: "Unassigned",
                        style = RoyalNumericStyle.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = DarkPurple
                    )
                }
            }
        }
    }
}

@Composable
private fun RoyalBrandHeroBanner(
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.38f)),
        shadowElevation = 7.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("home_brand_hero_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoyalHeroGradient)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.55f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    RoyalCrownIcon(
                        modifier = Modifier
                            .width(26.dp)
                            .height(18.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append("ROYAL CLUB ")
                        }
                        withStyle(
                            SpanStyle(
                                color = BrightGold,
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append("Pro")
                        }
                    },
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Welcome to Success",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = PacificoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp
                    ),
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "RESULTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeGradientQuickPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "home_pill_scale"
    )
    Surface(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(3.dp, CircleShape, ambientColor = MagentaGradientEnd, spotColor = NavyGradientStart)
            .clip(CircleShape)
            .background(RoyalButtonGradient)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.15.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoyalMarketCard(
    market: MarketScheduleItem,
    onOpenChart: () -> Unit,
    onOpenPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeName = remember(market.marketName) {
        (market.marketName as String?).orEmpty().trim().ifBlank { "MARKET" }
    }
    val safeOpenTime = remember(market.openTime) {
        (market.openTime as String?).orEmpty().trim().ifBlank { "--:--" }
    }
    val safeCloseTime = remember(market.closeTime) {
        (market.closeTime as String?).orEmpty().trim().ifBlank { "--:--" }
    }
    val safeRawResult = remember(market.resultDisplay) {
        (market.resultDisplay as String?).orEmpty().trim()
    }

    val resultSummary = remember(safeRawResult, market.declaredAt, safeOpenTime, safeCloseTime) {
        runCatching { market.liveResultSummary() }.getOrElse {
            LiveMarketResultSummary(
                openPanna = "***",
                jodi = "**",
                closePanna = "***",
                status = ResultDeclarationStatus.PENDING,
                declaredTimestamp = "Awaiting declaration"
            )
        }
    }

    val formattedResult = remember(safeRawResult, resultSummary) {
        if (safeRawResult.isBlank() || safeRawResult.all { it == '*' || it == '-' || it == ' ' || it == '_' }) {
            "***_**_***"
        } else {
            safeRawResult
        }
    }

    // Live clock: the card shows the real open/close state without a refresh.
    val nowTick by produceState(initialValue = System.currentTimeMillis(), safeOpenTime, safeCloseTime) {
        while (true) {
            value = System.currentTimeMillis()
            kotlinx.coroutines.delay(15_000L)
        }
    }
    val liveStatus = remember(nowTick, safeOpenTime, safeCloseTime) {
        runCatching { MarketLiveClock.status(safeOpenTime, safeCloseTime, nowTick) }
            .getOrElse { MarketLiveStatus(MarketLivePhase.CLOSED, "Timing not set") }
    }

    val isRunningForClose = market.isOpen && resultSummary.status == ResultDeclarationStatus.OPEN_DECLARED
    val statusText = when {
        !market.isOpen -> "Closed for Today"
        liveStatus.phase == MarketLivePhase.UPCOMING -> liveStatus.label
        liveStatus.phase == MarketLivePhase.CLOSED -> "Closed • opens ${safeOpenTime}"
        isRunningForClose -> "${liveStatus.label} • close running"
        else -> liveStatus.label
    }
    val statusColor = when {
        !market.isOpen -> SecondaryText
        liveStatus.phase == MarketLivePhase.UPCOMING -> RoyalGold
        liveStatus.phase == MarketLivePhase.CLOSED -> SecondaryText
        isRunningForClose -> VioletGradientStart
        else -> EmeraldSuccess
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("market_card_${market.id}"),
        shape = RoundedCornerShape(18.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, if (market.isOpen) GoldOutline.copy(alpha = 0.5f) else WarmOutline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Purple-to-Magenta Gradient Chart Icon Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoyalButtonGradient)
                    .clickable(onClick = onOpenChart)
                    .testTag("market_chart_button_${market.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = "View Chart for ${market.marketName}",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            // Center: Market Name, Result, Open/Close Bids Timings
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = safeName.uppercase(),
                    style = RoyalMarketTitleStyle.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.35.sp
                    ),
                    color = MainText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = formattedResult,
                    style = RoyalNumericStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.25.sp
                    ),
                    color = NavyGradientStart,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("market_result_box_${market.id}")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenChart)
                        .testTag("market_schedule_results_${market.id}"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Bids: $safeOpenTime",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmDivider
                    )
                    Text(
                        text = "Close Bids: $safeCloseTime",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Right: Status + Play Icon Circle (unclipped, generous width & 48dp touch target)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(min = 84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPlay)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("market_play_button_${market.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (market.isOpen) {
                        RoyalPulseDot(color = statusColor, dotSize = 5.dp)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = statusColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))

                if (!market.isOpen) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PurpleContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Closed for Today",
                            tint = VioletGradientStart,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(RoyalButtonGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${market.marketName}",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "Play Game",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (market.isOpen) PrimaryPurple else SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun launchExternalUrl(
    context: Context,
    url: String,
    onFallback: () -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onFallback()
    }
}
