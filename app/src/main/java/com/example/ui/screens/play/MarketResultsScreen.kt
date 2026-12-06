package com.example.ui.screens.play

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.RoyalClubPreviewCatalog
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MarketTimeWindow
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ResultStatusBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class ResultDateOption(
    val dayOffset: Int,
    val keyLabel: String,
    val chipLabel: String,
    val fullDateLabel: String
)

private fun buildDateOptions(): List<ResultDateOption> {
    val keyFmt = SimpleDateFormat("MMM dd", Locale.US)
    val fullFmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    val keys = RoyalClubPreviewCatalog.resultDateLabels
    return (0..3).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
        val key = keys.getOrElse(offset) { keyFmt.format(cal.time) }
        val chip = when (offset) {
            0 -> "Today • $key"
            1 -> "Yesterday • $key"
            else -> key
        }
        ResultDateOption(
            dayOffset = offset,
            keyLabel = key,
            chipLabel = chip,
            fullDateLabel = fullFmt.format(cal.time)
        )
    }
}

@Composable
fun MarketResultsScreen(
    uiState: RoyalClubUiState,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenMarketCharts: (MarketScheduleItem) -> Unit,
    onOpenMarketPlay: (MarketScheduleItem) -> Unit,
    onOpenAddFunds: () -> Unit,
    onOpenNotifications: () -> Unit,
    onBack: () -> Unit
) {
    val dateOptions = remember { buildDateOptions() }
    var selectedDateIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedWindowName by rememberSaveable { mutableStateOf(MarketTimeWindow.ALL.name) }

    val selectedDate = dateOptions.getOrElse(selectedDateIndex) { dateOptions.first() }
    val selectedWindow = remember(selectedWindowName) {
        MarketTimeWindow.entries.firstOrNull { it.name == selectedWindowName } ?: MarketTimeWindow.ALL
    }

    val marketRows = remember(uiState.markets, selectedDate, searchQuery, selectedWindow) {
        val query = searchQuery.trim()
        uiState.markets.mapNotNull { market ->
            val matchesWindow = selectedWindow == MarketTimeWindow.ALL ||
                market.inferTimeWindow() == selectedWindow
            if (!matchesWindow) return@mapNotNull null

            val summary = resolveSummaryForDate(market, selectedDate)
            val matchesQuery = query.isBlank() ||
                market.marketName.contains(query, ignoreCase = true) ||
                summary.formattedDisplay.contains(query, ignoreCase = true) ||
                market.openTime.contains(query, ignoreCase = true)
            if (!matchesQuery) return@mapNotNull null

            market to summary
        }
    }

    val declaredCount = remember(marketRows) {
        marketRows.count { it.second.status == ResultDeclarationStatus.DECLARED }
    }
    val openDeclaredCount = remember(marketRows) {
        marketRows.count { it.second.status == ResultDeclarationStatus.OPEN_DECLARED }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_market_results")
    ) {
        RoyalVipStickyBar(
            title = "MARKET RESULTS",
            subtitle = "DAILY DECLARED BOARD",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.activeError != null) {
                item(key = "results_error") {
                    Box(modifier = Modifier.widthIn(max = 820.dp)) {
                        ApiErrorBanner(
                            error = uiState.activeError,
                            onDismiss = onDismissError,
                            onRetry = onRefresh
                        )
                    }
                }
            }

            // 1. Purple Summary Banner with Date & Refresh
            item(key = "results_banner") {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                    shadowElevation = 4.dp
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = selectedDate.fullDateLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = CinzelFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$declaredCount Declared • $openDeclaredCount Open Declared • ${marketRows.size} Markets",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onRefresh)
                                    .testTag("market_results_refresh_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (uiState.isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(13.dp),
                                            strokeWidth = 1.8.dp,
                                            color = BrightGold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh Results",
                                            tint = BrightGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = "Refresh",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Date Selector Chips
            item(key = "results_date_selector") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SELECT RESULT DATE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = SecondaryText
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dateOptions.forEachIndexed { idx, option ->
                            val selected = idx == selectedDateIndex
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MagentaGradientEnd else CardBackground,
                                border = BorderStroke(1.dp, if (selected) MagentaGradientEnd else WarmOutline),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedDateIndex = idx }
                                    .testTag("results_date_chip_$idx")
                            ) {
                                Text(
                                    text = option.chipLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MainText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Search & Session Filter Row
            item(key = "results_filters") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search market or result digits...",
                                color = SecondaryText.copy(alpha = 0.75f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search results",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("results_clear_search_button")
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
                            .testTag("market_results_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MarketTimeWindow.entries.forEach { window ->
                            val selected = selectedWindow == window
                            val label = when (window) {
                                MarketTimeWindow.ALL -> "All"
                                MarketTimeWindow.MORNING -> "Morning"
                                MarketTimeWindow.DAY -> "Day"
                                MarketTimeWindow.NIGHT -> "Night"
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MagentaGradientEnd else CardBackground,
                                border = BorderStroke(1.dp, if (selected) MagentaGradientEnd else WarmOutline),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedWindowName = window.name }
                                    .testTag("results_filter_${window.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else SecondaryText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Market Result Cards
            if (marketRows.isEmpty()) {
                item(key = "results_empty") {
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
                                text = "No Market Results Found",
                                style = MaterialTheme.typography.titleMedium,
                                color = MainText
                            )
                            Text(
                                text = "Try clearing your search or selecting All sessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(marketRows, key = { it.first.id }) { (market, summary) ->
                    Box(modifier = Modifier.widthIn(max = 820.dp)) {
                        MarketResultDetailCard(
                            market = market,
                            summary = summary,
                            onOpenChart = { onOpenMarketCharts(market) },
                            onOpenPlay = { onOpenMarketPlay(market) }
                        )
                    }
                }
            }

            item(key = "results_bottom_spacer") {
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

private fun resolveSummaryForDate(
    market: MarketScheduleItem,
    dateOption: ResultDateOption
): LiveMarketResultSummary {
    if (dateOption.dayOffset == 0) {
        return market.liveResultSummary()
    }
    val archived = market.chartRows.firstOrNull {
        it.first.equals(dateOption.keyLabel, ignoreCase = true)
    }
    return if (archived != null) {
        market.liveResultSummary(
            rawOverride = archived.second,
            timestampOverride = "${dateOption.keyLabel} • ${market.closeTime}"
        )
    } else {
        market.liveResultSummary(
            rawOverride = "--- - -- - ---",
            timestampOverride = "${dateOption.keyLabel} • Not available"
        )
    }
}

@Composable
private fun MarketResultDetailCard(
    market: MarketScheduleItem,
    summary: LiveMarketResultSummary,
    onOpenChart: () -> Unit,
    onOpenPlay: () -> Unit
) {
    val isPending = summary.status == ResultDeclarationStatus.PENDING

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_card_${market.id}"),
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
            // Market Name + Timing + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = market.marketName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        color = MainText
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Open: ${market.openTime}   •   Close: ${market.closeTime}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = SecondaryText
                    )
                }

                Spacer(Modifier.width(8.dp))
                ResultStatusBadge(status = summary.status)
            }

            // Three Digit Result Boxes: Open Panna | Jodi | Close Panna
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResultSegmentBox(
                    label = "OPEN PANNA",
                    value = summary.openPanna,
                    highlighted = summary.openPanna.any { it.isDigit() },
                    modifier = Modifier.weight(1f)
                )
                ResultSegmentBox(
                    label = "JODI",
                    value = summary.jodi,
                    highlighted = !isPending,
                    isJodiCenter = true,
                    modifier = Modifier.weight(0.75f)
                )
                ResultSegmentBox(
                    label = "CLOSE PANNA",
                    value = summary.closePanna,
                    highlighted = summary.closePanna.any { it.isDigit() },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = WarmDivider)

            // Declared Timestamp + Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = SecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = summary.declaredTimestamp,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PurpleContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenChart)
                            .testTag("result_card_chart_${market.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = "View Chart",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Chart",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryPurple
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(RoyalButtonGradient)
                            .clickable(onClick = onOpenPlay)
                            .testTag("result_card_play_${market.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultSegmentBox(
    label: String,
    value: String,
    highlighted: Boolean,
    isJodiCenter: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isJodiCenter && highlighted -> PrimaryPurple
        highlighted -> TickerPeach
        else -> SoftBackground
    }
    val borderColor = when {
        isJodiCenter && highlighted -> RoyalGold
        highlighted -> RoyalGold.copy(alpha = 0.45f)
        else -> WarmOutline
    }
    val labelColor = if (isJodiCenter && highlighted) Color.White.copy(alpha = 0.78f) else SecondaryText
    val valueColor = when {
        isJodiCenter && highlighted -> BrightGold
        highlighted -> PrimaryPurple
        else -> SecondaryText
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = labelColor,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                ),
                color = valueColor,
                maxLines = 1
            )
        }
    }
}
