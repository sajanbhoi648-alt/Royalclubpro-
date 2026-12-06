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
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.MarketBoardFilter
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.LiveResultPillBox
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalPulseDot
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalMarketTitleStyle
import com.example.ui.theme.RoyalNumericStyle
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.TickerPeach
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
    val coroutineScope = rememberCoroutineScope()
    val member = uiState.memberProfile
    var showInviteModal by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterName by rememberSaveable { mutableStateOf(MarketBoardFilter.ALL.name) }
    var headerEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { headerEntered = true }

    val selectedFilter = remember(selectedFilterName) {
        MarketBoardFilter.entries.firstOrNull { it.name == selectedFilterName } ?: MarketBoardFilter.ALL
    }

    val filteredMarkets = remember(uiState.markets, searchQuery, selectedFilter) {
        val query = searchQuery.trim()
        uiState.markets.filter { market ->
            val matchesFilter = market.matchesBoardFilter(selectedFilter)
            val matchesQuery = query.isBlank() ||
                market.marketName.contains(query, ignoreCase = true) ||
                market.openTime.contains(query, ignoreCase = true) ||
                market.resultDisplay.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val latestDeclaredMarkets = remember(uiState.markets) {
        uiState.markets.filter { it.liveResultSummary().status != ResultDeclarationStatus.PENDING }
    }

    val openMarketCount = remember(uiState.markets) { uiState.markets.count { it.isOpen } }
    val marketListState = rememberLazyListState()
    val showScrollTopFab by remember {
        derivedStateOf { marketListState.firstVisibleItemIndex >= 2 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("home_dashboard_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Sticky VIP Top App Bar (Fixed)
        RoyalVipStickyBar(
            title = "ROYAL CLUB PRO",
            subtitle = "LIVE MARKETS",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = onOpenDrawer,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        // 2. Fixed Top Chrome (Hero Pulse + Quick Pills + Latest Results Strip)
        AnimatedVisibility(
            visible = headerEntered,
            enter = fadeIn(tween(260)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { -16 }
            )
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 0.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ApiErrorBanner(
                    error = uiState.activeError,
                    onDismiss = onDismissError,
                    onRetry = onRefresh
                )

                CompactHeroMarketPulseCard(
                    openMarketCount = openMarketCount,
                    totalMarkets = uiState.markets.size,
                    onAddFunds = onOpenAddFunds,
                    onWithdraw = onOpenWithdrawal,
                    onRates = onOpenGameRates
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickActionPill(
                        label = "Timings",
                        icon = Icons.Outlined.Schedule,
                        iconTint = PrimaryPurple,
                        onClick = onOpenGameTiming,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_timings_pill")
                    )
                    QuickActionPill(
                        label = "WhatsApp",
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        iconTint = WhatsAppGreen,
                        onClick = {
                            launchExternalUrl(context, RoyalClubApiConfig.WHATSAPP_SUPPORT_URL) {
                                onExternalLaunchFallback("WhatsApp app or browser unavailable.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_whatsapp_button")
                    )
                    QuickActionPill(
                        label = "Invite",
                        icon = Icons.Outlined.Share,
                        iconTint = PrimaryPurple,
                        onClick = { showInviteModal = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_invite_button")
                    )
                }

                if (latestDeclaredMarkets.isNotEmpty()) {
                    CompactLatestResultsStrip(
                        markets = latestDeclaredMarkets,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onViewAllResults = onOpenMarketResults,
                        onSelectMarket = onOpenMarketCharts
                    )
                }
            }
        }

        // 3. Dedicated Independently Scrollable Markets Container (weight(1f))
        Surface(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = SoftBackground,
            border = BorderStroke(1.dp, GoldOutline),
            shadowElevation = 3.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Non-scrolling Market Board Header + Search + Filter Pills inside container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(SoftBackground.copy(alpha = 0.65f), CardBackground)
                            )
                        )
                        .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "MARKET BOARD",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MainText
                            )
                            Text(
                                text = "(${filteredMarkets.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = SecondaryText
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SoftBackground,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onRefresh)
                                    .testTag("market_board_refresh_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (uiState.isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.8.dp,
                                            color = PrimaryPurple
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh live results",
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = "Refresh",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = PrimaryPurple
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (openMarketCount > 0) EmeraldContainer else RoseContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (openMarketCount > 0) {
                                        RoyalPulseDot(
                                            color = EmeraldSuccess,
                                            dotSize = 6.dp
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(RoseError)
                                        )
                                    }
                                    Text(
                                        text = if (openMarketCount > 0) "$openMarketCount LIVE" else "CLOSED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (openMarketCount > 0) EmeraldSuccess else RoseError
                                    )
                                }
                            }
                        }
                    }

                    // Compact Search Input Bar (preserves EditableText semantics directly on testTag)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(31.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search markets",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search market or result (e.g. Kalyan, 128)...",
                                        color = SecondaryText.copy(alpha = 0.72f),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MainText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(PrimaryPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_market_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { searchQuery = "" }
                                        .testTag("home_clear_search_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = SecondaryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Filter Pills: ALL MARKETS | MORNING | DAY | NIGHT | DECLARED TODAY
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarketBoardFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) MagentaGradientEnd else CardBackground,
                                animationSpec = tween(180),
                                label = "filter_bg"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (selected) Color.White else SecondaryText,
                                animationSpec = tween(180),
                                label = "filter_text"
                            )
                            Surface(
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(1.dp, if (selected) MagentaGradientEnd else WarmOutline),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedFilterName = filter.name }
                                    .testTag("market_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = pillText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = WarmDivider)

                // Independently Scrollable Markets List (bounded to show ~5 cards at once)
                Box(
                    modifier = Modifier
                        .heightIn(max = 480.dp)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = marketListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_markets_scroll_list"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (filteredMarkets.isEmpty()) {
                            item(key = "no_markets_empty") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = SoftBackground),
                                    border = BorderStroke(1.dp, WarmOutline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No Matching Markets",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MainText
                                        )
                                        Text(
                                            text = "Try clearing your search or switching to ALL MARKETS.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryText
                                        )
                                        Button(
                                            onClick = {
                                                searchQuery = ""
                                                selectedFilterName = MarketBoardFilter.ALL.name
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                                        ) {
                                            Text("Show All Markets", color = Color.White)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredMarkets, key = { it.id }) { market ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            fadeInSpec = tween(220),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                ) {
                                    CompactVipMarketRowCard(
                                        market = market,
                                        onOpenChart = { onOpenMarketCharts(market) },
                                        onOpenPlay = { onOpenMarketPlay(market) }
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollTopFab,
                        enter = fadeIn(tween(180)) + scaleIn(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            initialScale = 0.78f
                        ),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.78f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = { coroutineScope.launch { marketListState.animateScrollToItem(0) } },
                            containerColor = PrimaryPurple,
                            contentColor = BrightGold,
                            shape = CircleShape,
                            modifier = Modifier.testTag("markets_scroll_top_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Scroll markets to top"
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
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
private fun CompactHeroMarketPulseCard(
    openMarketCount: Int,
    totalMarkets: Int,
    onAddFunds: () -> Unit,
    onWithdraw: () -> Unit,
    onRates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = PrimaryPurple,
                spotColor = PrimaryPurple
            ),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoyalButtonGradient)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MARKET PULSE",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        color = BrightGold,
                        maxLines = 1
                    )
                    Text(
                        text = "• $openMarketCount/$totalMarkets active",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = EmeraldContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoyalPulseDot(
                            color = EmeraldSuccess,
                            dotSize = 6.dp
                        )
                        Text(
                            text = "LIVE NOW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalGold,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(31.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAddFunds)
                        .testTag("home_add_funds_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = DarkPurple,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Add Funds",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            color = DarkPurple,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(31.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onWithdraw)
                        .testTag("home_withdrawal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Withdraw",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(31.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRates)
                        .testTag("home_rates_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Rates",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_pill_scale"
    )
    Surface(
        modifier = modifier
            .height(31.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(10.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactLatestResultsStrip(
    markets: List<MarketScheduleItem>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onViewAllResults: () -> Unit,
    onSelectMarket: (MarketScheduleItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("latest_results_strip"),
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, GoldOutline),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SoftBackground,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRefresh)
                    .testTag("latest_results_refresh_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = PrimaryPurple
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh latest results",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                markets.forEach { market ->
                    val summary = market.liveResultSummary()
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TickerPeach,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectMarket(market) }
                            .testTag("latest_result_chip_${market.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = market.marketName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = MainText,
                                maxLines = 1
                            )
                            Text(
                                text = summary.formattedDisplay,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PrimaryPurple,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = PurpleContainer,
                border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onViewAllResults)
                    .testTag("latest_results_all_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "All",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = PrimaryPurple
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactVipMarketRowCard(
    market: MarketScheduleItem,
    onOpenChart: () -> Unit,
    onOpenPlay: () -> Unit
) {
    val statusBg = if (market.isOpen) EmeraldContainer else RoseContainer
    val statusFg = if (market.isOpen) EmeraldSuccess else RoseError
    val resultSummary = remember(market.resultDisplay, market.declaredAt, market.openTime, market.closeTime) {
        market.liveResultSummary()
    }
    val playInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "play_btn_scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_card_${market.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (market.isOpen) GoldOutline else WarmOutline
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Chart Shortcut Button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PurpleContainer,
                border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.2f)),
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenChart)
                    .testTag("market_chart_button_${market.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = "View Chart for ${market.marketName}",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // Middle: Prominent Title + Status on top line, Timings on second line, Roomy Live Result Pill below
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = market.marketName,
                        style = RoyalMarketTitleStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
                        color = MainText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(6.dp))

                    Surface(
                        shape = CircleShape,
                        color = statusBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (market.isOpen) {
                                RoyalPulseDot(
                                    color = statusFg,
                                    dotSize = 5.dp
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(statusFg)
                                )
                            }
                            Text(
                                text = if (market.isOpen) "LIVE" else "CLOSED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = statusFg
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Timings: ${market.openTime} - ${market.closeTime}",
                        style = RoyalNumericStyle.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        ),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenChart)
                            .padding(vertical = 1.dp)
                            .testTag("market_schedule_results_${market.id}")
                    )
                }

                LiveResultPillBox(
                    summary = resultSummary,
                    compact = false,
                    modifier = Modifier.testTag("market_result_box_${market.id}")
                )
            }

            Spacer(Modifier.width(10.dp))

            // Right: Solid Royal "PLAY" Button
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.8f)),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer {
                        scaleX = playScale
                        scaleY = playScale
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(RoyalButtonGradient)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = onOpenPlay
                    )
                    .testTag("market_play_button_${market.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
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
