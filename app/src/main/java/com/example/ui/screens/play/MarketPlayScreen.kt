package com.example.ui.screens.play

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameModeCategory
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.MarketHubTab
import com.example.domain.model.MarketScheduleItem
import com.example.ui.components.BannerLiveResultBox
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.RoyalMarketTitleStyle
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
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
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

/**
 * VIP Market Game Modes Hub (Section 4, SCREEN_MARKET_PLAY = 20):
 * Switch Market dropdown, Dark Purple Market Summary Banner, Search Bar,
 * 5 Category Tabs (All, Single, Jodi, Panna, Sangam), and 2-column grid of all 18 modes.
 */
@Composable
fun buildMarketPlayPage(
    uiState: RoyalClubUiState,
    initialMarketId: String,
    onSwitchMarket: (String) -> Unit,
    onOpenModeDetail: (marketId: String, modeIndex: Int) -> Unit,
    onOpenGameRates: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onBack: () -> Unit
) {
    var activeMarketId by rememberSaveable(initialMarketId) { mutableStateOf(initialMarketId) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTabName by rememberSaveable { mutableStateOf(MarketHubTab.ALL.name) }
    var marketMenuExpanded by remember { mutableStateOf(false) }

    val selectedMarket: MarketScheduleItem? = remember(uiState.markets, activeMarketId) {
        uiState.markets.firstOrNull { it.id == activeMarketId } ?: uiState.markets.firstOrNull()
    }

    val selectedTab = remember(selectedTabName) {
        MarketHubTab.entries.firstOrNull { it.name == selectedTabName } ?: MarketHubTab.ALL
    }

    val filteredModes = remember(searchQuery, selectedTab) {
        val trimmedQuery = searchQuery.trim()
        GameModeDirectory.GAME_MODES.filter { mode ->
            val matchesTab = selectedTab == MarketHubTab.ALL || mode.hubTab == selectedTab
            val matchesSearch = trimmedQuery.isBlank() ||
                mode.name.contains(trimmedQuery, ignoreCase = true) ||
                mode.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                mode.typeTag.contains(trimmedQuery, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_market_play")
    ) {
        RoyalVipStickyBar(
            title = selectedMarket?.marketName ?: "MARKET PLAY",
            subtitle = "GAME MODES",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MainBackground)
        ) {
            val columnCount = when {
                maxWidth >= 840.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            if (uiState.isLoading && selectedMarket == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(modifier = Modifier.padding(24.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryPurple)
                            Text("Loading market directory...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (selectedMarket == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 420.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("No Market Selected", style = MaterialTheme.typography.titleMedium, color = MainText)
                            RoyalPrimaryButton(text = "Back to Home", onClick = onBack)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("market_play_scroll_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Switch Market Dropdown Row
                    item(key = "switch_market_row") {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Switch Market:",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MainText
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CardBackground,
                                        border = BorderStroke(1.dp, WarmOutline),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { marketMenuExpanded = true }
                                            .testTag("switch_market_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedMarket.marketName,
                                                style = RoyalMarketTitleStyle,
                                                color = PrimaryPurple,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = "Select Market",
                                                tint = PrimaryPurple
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = marketMenuExpanded,
                                        onDismissRequest = { marketMenuExpanded = false },
                                        modifier = Modifier
                                            .background(CardBackground)
                                            .widthIn(min = 240.dp, max = 340.dp)
                                    ) {
                                        uiState.markets.forEach { market ->
                                            val isSelected = market.id == selectedMarket.id
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = market.marketName,
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                                ),
                                                                color = if (isSelected) PrimaryPurple else MainText
                                                            )
                                                            Text(
                                                                text = "${market.openTime} • ${if (market.isOpen) "LIVE" else "CLOSED"}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (market.isOpen) EmeraldSuccess else RoseError
                                                            )
                                                        }
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.CheckCircle,
                                                                contentDescription = null,
                                                                tint = PrimaryPurple,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    activeMarketId = market.id
                                                    onSwitchMarket(market.id)
                                                    marketMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Dark Purple Market Summary Banner
                    item(key = "market_hero") {
                        MarketSummaryBanner(
                            market = selectedMarket,
                            onRatesClick = onOpenGameRates,
                            modifier = Modifier.widthIn(max = 840.dp)
                        )
                    }

                    // 3. Search Game Modes Input
                    item(key = "mode_search") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search game mode (e.g. Jodi, Panna, Sangam)...",
                                    color = SecondaryText.copy(alpha = 0.75f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search modes",
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("clear_mode_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear Search",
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
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .testTag("mode_search_input")
                        )
                    }

                    // 4. Filter Tabs: All | Single | Jodi | Panna | Sangam
                    item(key = "mode_filters") {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarketHubTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MagentaGradientEnd else CardBackground,
                                    border = BorderStroke(1.dp, if (selected) MagentaGradientEnd else WarmOutline),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { selectedTabName = tab.name }
                                        .testTag("mode_filter_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selected) Color.White else SecondaryText,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 5. Empty State or 2-column VIP Game Mode Cards
                    if (filteredModes.isEmpty()) {
                        item(key = "no_modes_found") {
                            RoyalCard(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxWidth()
                                    .testTag("no_modes_found_card"),
                                contentPadding = PaddingValues(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(PurpleContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SearchOff,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = "No Game Modes Found",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MainText
                                    )
                                    RoyalPrimaryButton(
                                        text = "Show All 18 Game Modes",
                                        onClick = {
                                            searchQuery = ""
                                            selectedTabName = MarketHubTab.ALL.name
                                        },
                                        modifier = Modifier.testTag("empty_clear_search_button")
                                    )
                                }
                            }
                        }
                    } else {
                        val rows = filteredModes.chunked(columnCount)
                        items(
                            items = rows,
                            key = { row -> row.joinToString("-") { it.index.toString() } }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { mode ->
                                    VipGameModeCard(
                                        mode = mode,
                                        onClick = { onOpenModeDetail(selectedMarket.id, mode.index) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                repeat(columnCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketSummaryBanner(
    market: MarketScheduleItem,
    onRatesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = PrimaryPurple, spotColor = PrimaryPurple),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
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
                Surface(
                    shape = CircleShape,
                    color = if (market.isOpen) EmeraldContainer else RoseContainer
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
                                .background(if (market.isOpen) EmeraldSuccess else RoseError)
                        )
                        Text(
                            text = if (market.isOpen) "LIVE OPEN" else "MARKET CLOSED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (market.isOpen) EmeraldSuccess else RoseError
                        )
                    }
                }

                // Gold "Rates >" Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalGold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRatesClick)
                        .testTag("market_hub_rates_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Rates",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkPurple
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "View Rates",
                            tint = DarkPurple,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = market.marketName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Open: ${market.openTime} • Close: ${market.closeTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            BannerLiveResultBox(
                summary = market.liveResultSummary(),
                modifier = Modifier.testTag("market_play_live_result_banner")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${GameModeDirectory.GAME_MODES.size} Game Modes",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Payout up to 1 Ka 10000",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VipGameModeCard(
    mode: GameModeInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = mode.visualStyle
    val gradient = Brush.horizontalGradient(listOf(style.gradientStart, style.gradientEnd))
    val modeIcon = modeCategoryIcon(mode.category)

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("game_mode_card_${mode.index}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Category Tag + Multiplier Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = style.gradientStart.copy(alpha = 0.11f)
                ) {
                    Text(
                        text = style.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = style.gradientStart,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SoftBackground,
                    border = BorderStroke(1.dp, WarmOutline)
                ) {
                    Text(
                        text = "${mode.multiplier}x",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MainText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Centered Colored Icon Circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(3.dp, CircleShape, ambientColor = style.gradientStart, spotColor = style.gradientStart)
                    .clip(CircleShape)
                    .background(gradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = mode.name,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Mode Title & Rate Text
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = mode.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = MainText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = mode.rateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = SecondaryText
                )
            }

            Spacer(Modifier.height(12.dp))

            // Full-width Gradient "PLAY >" Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(gradient),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

internal fun modeCategoryIcon(category: GameModeCategory): ImageVector {
    return when (category) {
        GameModeCategory.DIGIT -> Icons.Outlined.LooksOne
        GameModeCategory.JODI -> Icons.Outlined.Filter2
        GameModeCategory.PANNA -> Icons.Outlined.GridView
        GameModeCategory.MOTOR -> Icons.Outlined.AutoAwesomeMosaic
        GameModeCategory.SANGAM, GameModeCategory.ALL -> Icons.Outlined.Layers
    }
}
