package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.modesForMarket
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.components.LiveResultPillBox
import com.example.ui.components.PeachScreenHeader
import com.example.ui.theme.PeachCanvasBrush
import com.example.ui.theme.PeachInk
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.i18n.tr

@Composable
fun GameTimingScreen(
    uiState: RoyalClubUiState,
    onOpenMarketPlay: (MarketScheduleItem) -> Unit,
    onOpenMarketCharts: (MarketScheduleItem) -> Unit = {},
    onOpenMarketResults: () -> Unit = {},
    onOpenAddFunds: () -> Unit,
    onOpenNotifications: () -> Unit,
    onBack: () -> Unit
) {
    val safeMarkets = remember(uiState.markets) {
        MarketDataSanitizer.sanitizeList(uiState.markets)
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_game_timing")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.SCHEDULE,
            title = tr("GAME TIMING"),
            subtitle = tr("MARKET OPEN & CLOSE SCHEDULE"),
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "timing_banner", contentType = "timing_banner") {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalButtonGradient)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("DAILY MARKET TIMINGS"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = tr("{0} Official Markets • Live Open & Close Windows", safeMarkets.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenMarketResults)
                                .testTag("timing_open_results_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Results"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DarkPurple
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = tr("Open Market Results"),
                                    tint = DarkPurple,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(
                items = safeMarkets,
                key = { it.id },
                contentType = { "market_timing_card" }
            ) { market ->
                val isLive = market.isOpen
                val resultSummary = remember(market) {
                    runCatching { market.liveResultSummary() }.getOrElse {
                        LiveMarketResultSummary("***", "**", "***", ResultDeclarationStatus.PENDING, "Awaiting declaration")
                    }
                }
                Card(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenMarketPlay(market) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, WarmOutline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(market.marketName).uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MainText
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tr("Open: {0}   •   Close: {1}", market.openTime, market.closeTime),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isLive) EmeraldContainer else RoseContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isLive) EmeraldSuccess else RoseError)
                                    )
                                    Text(
                                        text = if (isLive) tr("LIVE") else tr("CLOSED"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isLive) EmeraldSuccess else RoseError
                                    )
                                }
                            }
                        }

                        LiveResultPillBox(summary = resultSummary)

                        HorizontalDivider(color = WarmDivider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resultSummary.declaredTimestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenMarketCharts(market) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BarChart,
                                    contentDescription = null,
                                    tint = PurpleInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr("View Results"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PurpleInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameRatesScreen(
    uiState: RoyalClubUiState,
    onOpenAddFunds: () -> Unit,
    onOpenNotifications: () -> Unit,
    onBack: () -> Unit
) {
    val activeRates = remember(uiState.markets, uiState.selectedPlayMarketId) {
        val selected = uiState.markets.firstOrNull {
            it.id == uiState.selectedPlayMarketId && it.rateCard.isNotEmpty()
        }
        selected?.rateCard
            ?: uiState.markets.firstOrNull { it.rateCard.isNotEmpty() }?.rateCard
            ?: emptyMap()
    }
    val modes = remember(activeRates) { modesForMarket(activeRates) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_game_rates")
    ) {
        PeachScreenHeader(
            title = tr("GAME RATES"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "rates_banner", contentType = "rates_banner") {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = tr("Game Win Ratio for All Bids"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = PeachInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }

            items(
                items = modes,
                key = { it.index },
                contentType = { "game_rate_card" }
            ) { mode ->
                Surface(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Same round purple badge and per-game icon as the Market Play game cards.
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .shadow(
                                    elevation = 3.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0x557F037D),
                                    spotColor = Color(0x557F037D)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF7F037D), Color(0xFFA4089B))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = modeIconRes(mode.index)),
                                contentDescription = tr(mode.name),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tr(mode.name),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = PeachInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tr("1 RS KA {0} Rs", mode.rateLabel.removePrefix("1 Ka ").trim()),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PeachInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
