package com.example.ui.screens.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.ResultStatusBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("home_dashboard_screen")
    ) {
        // 1. Sticky VIP Top App Bar
        RoyalVipStickyBar(
            title = "ROYAL CLUB PRO",
            subtitle = "LIVE MARKETS",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = onOpenDrawer,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = marketListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_markets_scroll_list"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.activeError != null) {
                    item(key = "error_banner") {
                        Box(modifier = Modifier.widthIn(max = 820.dp)) {
                            ApiErrorBanner(
                                error = uiState.activeError,
                                onDismiss = onDismissError,
                                onRetry = onRefresh
                            )
                        }
                    }
                }

                // 2. Hero Market Pulse Card
                item(key = "hero_market_pulse") {
                    HeroMarketPulseCard(
                        openMarketCount = openMarketCount,
                        totalMarkets = uiState.markets.size,
                        onAddFunds = onOpenAddFunds,
                        onWithdraw = onOpenWithdrawal,
                        onRates = onOpenGameRates,
                        modifier = Modifier.widthIn(max = 820.dp)
                    )
                }

                // 3. Quick Action Pills Row (Timings | WhatsApp | Invite)
                item(key = "quick_actions") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            icon = Icons.Outlined.Chat,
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
                }

                // 4. LATEST RESULTS Quick Strip
                if (latestDeclaredMarkets.isNotEmpty()) {
                    item(key = "latest_results_strip") {
                        LatestResultsQuickStrip(
                            markets = latestDeclaredMarkets,
                            isRefreshing = uiState.isRefreshing,
                            lastSyncedLabel = uiState.lastSyncedLabel,
                            onRefresh = onRefresh,
                            onViewAllResults = onOpenMarketResults,
                            onSelectMarket = onOpenMarketCharts,
                            modifier = Modifier.widthIn(max = 820.dp)
                        )
                    }
                }

                // 5. MARKET BOARD Header + Search Bar + 5 Filter Pills
                item(key = "market_board_controls") {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MARKET BOARD",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MainText
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, WarmOutline),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onRefresh)
                                        .testTag("market_board_refresh_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (uiState.isRefreshing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.8.dp,
                                                color = PrimaryPurple
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Refresh live results",
                                                tint = PrimaryPurple,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = "Refresh",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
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
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (openMarketCount > 0) EmeraldSuccess else RoseError)
                                        )
                                        Text(
                                            text = if (openMarketCount > 0) "$openMarketCount LIVE" else "ALL CLOSED",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp
                                            ),
                                            color = if (openMarketCount > 0) EmeraldSuccess else RoseError
                                        )
                                    }
                                }
                            }
                        }

                        // Rounded White Search Bar
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search market or result (e.g. Kalyan, 128)...",
                                    color = SecondaryText.copy(alpha = 0.75f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search markets",
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("home_clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = SecondaryText
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CardBackground,
                                unfocusedContainerColor = CardBackground,
                                focusedBorderColor = PrimaryPurple,
                                unfocusedBorderColor = WarmOutline,
                                focusedTextColor = MainText,
                                unfocusedTextColor = MainText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_market_search_input")
                        )

                        // Filter Pills: ALL MARKETS | MORNING | DAY | NIGHT | DECLARED TODAY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarketBoardFilter.entries.forEach { filter ->
                                val selected = selectedFilter == filter
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) PrimaryPurple else CardBackground,
                                    border = BorderStroke(1.dp, if (selected) PrimaryPurple else WarmOutline),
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
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = if (selected) Color.White else SecondaryText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Market Cards List
                if (filteredMarkets.isEmpty()) {
                    item(key = "no_markets_empty") {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 820.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = BorderStroke(1.dp, WarmOutline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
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
                                .widthIn(max = 820.dp)
                                .animateItem()
                        ) {
                            VipMarketBoardCard(
                                market = market,
                                onOpenChart = { onOpenMarketCharts(market) },
                                onOpenPlay = { onOpenMarketPlay(market) }
                            )
                        }
                    }
                }
            }

            // Quick Scroll-to-Top FAB when scrolled down
            androidx.compose.animation.AnimatedVisibility(
                visible = marketListState.firstVisibleItemIndex >= 4,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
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
                        contentDescription = "Scroll to top"
                    )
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
private fun HeroMarketPulseCard(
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
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = PrimaryPurple,
                spotColor = PrimaryPurple
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(PrimaryPurple, DarkPurple)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MARKET PULSE • LIVE STATUS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        ),
                        color = BrightGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Real-time market status",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "$openMarketCount of $totalMarkets markets currently active",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = EmeraldContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(EmeraldSuccess)
                        )
                        Text(
                            text = "LIVE NOW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // + Add Funds (Gold/Amber)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalGold,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Add Funds",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkPurple,
                            maxLines = 1
                        )
                    }
                }

                // Withdraw (Translucent Purple)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onWithdraw)
                        .testTag("home_withdrawal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Withdraw",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                // Rates (Translucent Purple)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Rates",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 2.dp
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
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LatestResultsQuickStrip(
    markets: List<MarketScheduleItem>,
    isRefreshing: Boolean,
    lastSyncedLabel: String,
    onRefresh: () -> Unit,
    onViewAllResults: () -> Unit,
    onSelectMarket: (MarketScheduleItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("latest_results_strip"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, WarmOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LATEST RESULTS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = PrimaryPurple
                    )
                    if (lastSyncedLabel.isNotBlank() && lastSyncedLabel != "Not synced yet") {
                        Text(
                            text = lastSyncedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SecondaryText
                        )
                    }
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
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefresh)
                            .testTag("latest_results_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryPurple
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh latest results",
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(16.dp)
                                )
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "All Results",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = PrimaryPurple
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                markets.forEach { market ->
                    val summary = market.liveResultSummary()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TickerPeach,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectMarket(market) }
                            .testTag("latest_result_chip_${market.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = market.marketName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = MainText,
                                    maxLines = 1
                                )
                                ResultStatusBadge(status = summary.status)
                            }
                            Text(
                                text = summary.formattedDisplay,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                ),
                                color = PrimaryPurple
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VipMarketBoardCard(
    market: MarketScheduleItem,
    onOpenChart: () -> Unit,
    onOpenPlay: () -> Unit
) {
    val statusBg = if (market.isOpen) EmeraldContainer else RoseContainer
    val statusFg = if (market.isOpen) EmeraldSuccess else RoseError
    val resultSummary = remember(market.resultDisplay, market.declaredAt, market.openTime, market.closeTime) {
        market.liveResultSummary()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_card_${market.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Soft lavender square icon box (tappable for Market Charts)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PurpleContainer,
                    border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenChart)
                        .testTag("market_chart_button_${market.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = "View Chart for ${market.marketName}",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Middle: Bold Market Name + Inline Status Pill, Timing
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = market.marketName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = MainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = statusBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.5.dp)
                                        .clip(CircleShape)
                                        .background(statusFg)
                                )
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

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = "Open: ${market.openTime} • Close: ${market.closeTime}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                // Right: Solid Royal Purple "VIEW MARKET >" Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryPurple,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenPlay)
                        .testTag("market_play_button_${market.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "VIEW\nMARKET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 11.sp
                            ),
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${market.marketName}",
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Prominent Result Pill Box (Open Panna - Jodi - Close Panna + Status Badge)
            LiveResultPillBox(
                summary = resultSummary,
                modifier = Modifier.testTag("market_result_box_${market.id}")
            )

            HorizontalDivider(color = WarmDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = resultSummary.declaredTimestamp,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "View Schedule / Results >",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    ),
                    color = PrimaryPurple,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenChart)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("market_schedule_results_${market.id}")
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
