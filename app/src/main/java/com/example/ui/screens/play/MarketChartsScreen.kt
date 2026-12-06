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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.MarketChartEntry
import com.example.domain.model.MarketScheduleItem
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HeaderPeach
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

/**
 * Dedicated Market Results, Jodi Chart, and Panel Chart informational screen.
 */
@Composable
fun MarketChartsScreen(
    uiState: RoyalClubUiState,
    initialMarketId: String,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    var activeMarketId by rememberSaveable(initialMarketId) { mutableStateOf(initialMarketId) }
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showMarketPicker by rememberSaveable { mutableStateOf(false) }

    val market: MarketScheduleItem? = remember(uiState.markets, activeMarketId) {
        uiState.markets.firstOrNull { it.id == activeMarketId } ?: uiState.markets.firstOrNull()
    }

    val entries: List<MarketChartEntry> = remember(market) {
        market?.parsedChartEntries().orEmpty()
    }

    val tabTitles = listOf("Results", "Jodi Chart", "Panel Chart")

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                title = "MARKET CHARTS",
                subtitle = market?.marketName ?: "Published Archives",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainBackground)
                .padding(padding)
                .testTag("market_charts_screen"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (market == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(modifier = Modifier.padding(24.dp).widthIn(max = 420.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(34.dp))
                            Text("No Market Chart Available", style = MaterialTheme.typography.titleMedium, color = MainText)
                            RoyalPrimaryButton(text = "Back", onClick = onBack)
                        }
                    }
                }
            } else {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = HeaderPeach,
                    contentColor = PrimaryPurple,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = PrimaryPurple
                        )
                    }
                ) {
                    tabTitles.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selectedTab == idx) PrimaryPurple else SecondaryText
                                )
                            },
                            modifier = Modifier.testTag("chart_tab_$idx")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Market Banner with Switcher
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, RoyalGold),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(listOf(DarkPurple, PrimaryPurple, MagentaAccent))
                                    )
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = market.marketName,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = CinzelFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Open: ${market.openTime}  •  Close: ${market.closeTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Latest: ${market.resultDisplay}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = BrightGold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, BrightGold),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showMarketPicker = true }
                                        .testTag("charts_switch_market_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch market", tint = BrightGold, modifier = Modifier.size(16.dp))
                                        Text("Switch", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    if (entries.isEmpty()) {
                        item {
                            RoyalCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No historical chart records published for ${market.marketName} yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText
                                )
                            }
                        }
                    } else {
                        when (selectedTab) {
                            0 -> {
                                item { SectionHeader(title = "Published Market Results") }
                                itemsIndexed(entries) { idx, row ->
                                    RoyalCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(row.dateLabel, style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                                                Text(
                                                    text = if (idx == 0) "Latest Published Record" else "Verified Archive",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MainText
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SoftBackground,
                                                border = BorderStroke(1.dp, WarmOutline)
                                            ) {
                                                Text(
                                                    text = row.fullDisplay,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = PrimaryPurple,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                item { SectionHeader(title = "Jodi Chart (Informational)") }
                                item {
                                    RoyalCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Date", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SecondaryText)
                                            Text("Jodi Pair", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SecondaryText)
                                        }
                                        HorizontalDivider(color = WarmDivider)
                                        entries.forEachIndexed { idx, row ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.GridOn, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(row.dateLabel, style = MaterialTheme.typography.bodyMedium, color = MainText)
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = PurpleContainer
                                                ) {
                                                    Text(
                                                        text = row.jodi,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = DarkPurple,
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                            if (idx != entries.lastIndex) HorizontalDivider(color = WarmDivider)
                                        }
                                    }
                                }
                            }

                            else -> {
                                item { SectionHeader(title = "Panel Chart (Open • Jodi • Close)") }
                                item {
                                    RoyalCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Date", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, modifier = Modifier.weight(1f))
                                            Text("Open", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                            Text("Jodi", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                                            Text("Close", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryText, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                        }
                                        HorizontalDivider(color = WarmDivider)
                                        entries.forEachIndexed { idx, row ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(row.dateLabel, style = MaterialTheme.typography.bodySmall, color = MainText, modifier = Modifier.weight(1f))
                                                Text(
                                                    text = row.openPanna,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                                    color = PrimaryPurple,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = row.jodi,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                                    color = DarkPurple,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.weight(0.7f)
                                                )
                                                Text(
                                                    text = row.closePanna,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                                    color = PrimaryPurple,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (idx != entries.lastIndex) HorizontalDivider(color = WarmDivider)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMarketPicker) {
        ProModalDialog(
            badge = "SELECT MARKET",
            title = "Switch Chart Market",
            description = "Choose a market to inspect its published Results, Jodi Chart, and Panel Chart.",
            confirmText = "Done",
            showCancel = false,
            onDismiss = { showMarketPicker = false },
            onConfirm = { showMarketPicker = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.markets.forEach { item ->
                    val selected = item.id == market?.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PurpleContainer else SoftBackground,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) PrimaryPurple else WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                activeMarketId = item.id
                                showMarketPicker = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.marketName, style = MaterialTheme.typography.titleSmall, color = MainText)
                                Text("${item.openTime} – ${item.closeTime}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PrimaryPurple)
                            }
                        }
                    }
                }
            }
        }
    }
}
