package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.RoyalClubPreviewCatalog
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.screens.menu.MenuTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.HomeResultInk
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalMarketTitleStyle
import com.example.ui.theme.RoyalThemeMode
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.ui.i18n.formatDateInAppLanguage
import com.example.ui.i18n.tr

private data class ResultDateOption(
    val dayOffset: Int,
    val keyLabel: String,
    val isoDateLabel: String
)

private fun resultDateDisplay(iso: String): String {
    val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) }.getOrNull() ?: return iso
    return formatDateInAppLanguage(parsed, "dd MMM yyyy")
}

private fun resultKeyDisplay(key: String): String {
    val parsed = runCatching { SimpleDateFormat("MMM dd", Locale.US).parse(key) }.getOrNull() ?: return key
    return formatDateInAppLanguage(parsed, "dd MMM")
}

private fun buildDateOptions(): List<ResultDateOption> {
    val keyFmt = SimpleDateFormat("MMM dd", Locale.US)
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val keys = RoyalClubPreviewCatalog.resultDateLabels
    return (0..3).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
        val key = keys.getOrElse(offset) { keyFmt.format(cal.time) }
        ResultDateOption(
            dayOffset = offset,
            keyLabel = key,
            isoDateLabel = isoFmt.format(cal.time)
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
    val dark = RoyalThemeMode.dark
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dateOptions = remember { buildDateOptions() }
    var selectedDateIndex by rememberSaveable { mutableIntStateOf(0) }
    var dateMenuExpanded by remember { mutableStateOf(false) }

    val selectedDate = dateOptions.getOrElse(selectedDateIndex) { dateOptions.first() }

    val marketRows = remember(uiState.markets, selectedDate) {
        MarketDataSanitizer.sanitizeList(uiState.markets).map { market ->
            market to resolveSummaryForDate(market, selectedDate)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (dark) Modifier.cinematicBackground()
                else Modifier.background(HomePeachWash)
            )
            .testTag("screen_market_results")
    ) {
        MenuTopBar(title = tr("Bid Result History"), icon = Icons.Outlined.BarChart, onBack = onBack, dark = dark) {
            if (uiState.walletDisplay.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpenAddFunds)
                        .testTag("header_wallet_badge"),
                    shape = RoundedCornerShape(11.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = tr("Wallet Balance"),
                            tint = HomeGoldLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = uiState.walletDisplay,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.activeError != null) {
                item(key = "results_error", contentType = "results_error") {
                    Box(modifier = Modifier.widthIn(max = 820.dp)) {
                        ApiErrorBanner(
                            error = uiState.activeError,
                            onDismiss = onDismissError,
                            onRetry = onRefresh
                        )
                    }
                }
            }

            // Date Picker Row: "Select Date :" on left, white rounded date pill on right
            item(key = "results_date_selector", contentType = "results_date_selector") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Select Date :"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = com.example.ui.theme.MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        ),
                        color = if (dark) Color.White else HomeInk
                    )

                    Box {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (dark) HomeNavyLight else Color.White,
                            border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { dateMenuExpanded = true }
                                .testTag("results_date_picker_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = tr("Select Date"),
                                    tint = if (dark) HomeGoldLight else HomeBrandMid,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = resultDateDisplay(selectedDate.isoDateLabel),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (dark) Color.White else HomeInk
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = dateMenuExpanded,
                            onDismissRequest = { dateMenuExpanded = false }
                        ) {
                            dateOptions.forEachIndexed { idx, option ->
                                DropdownMenuItem(
                                    text = { Text("${resultDateDisplay(option.isoDateLabel)} (${resultKeyDisplay(option.keyLabel)})") },
                                    onClick = {
                                        selectedDateIndex = idx
                                        dateMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Market Result Rows: White rounded rows with market name left & formatted/masked result right
            items(
                items = marketRows,
                key = { it.first.id },
                contentType = { "market_result_row" }
            ) { (market, summary) ->
                val resultText = if (summary.status == ResultDeclarationStatus.PENDING) {
                    "***_**_***"
                } else {
                    summary.formattedDisplay
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (dark) HomeNavyLight else Color.White,
                    border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenMarketCharts(market) }
                        .testTag("result_card_${market.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(HomeIconGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(market.marketName),
                                style = RoyalMarketTitleStyle.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (dark) Color.White else HomeInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${market.openTime} - ${market.closeTime}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (dark) Color(0xFFB9C2D8) else HomeMutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (dark) BrightGold else HomeResultInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item(key = "results_bottom_spacer", contentType = "spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun resolveSummaryForDate(
    market: MarketScheduleItem,
    dateOption: ResultDateOption
): LiveMarketResultSummary {
    return runCatching {
        if (dateOption.dayOffset == 0) {
            return@runCatching market.liveResultSummary()
        }
        val archived = market.chartRows.firstOrNull {
            it.first.equals(dateOption.keyLabel, ignoreCase = true)
        }
        if (archived != null) {
            market.liveResultSummary(
                rawOverride = archived.second,
                timestampOverride = "${dateOption.keyLabel} • ${market.closeTime}"
            )
        } else {
            market.liveResultSummary(
                rawOverride = "*** - ** - ***",
                timestampOverride = tr("{0} • Not available", dateOption.keyLabel)
            )
        }
    }.getOrElse {
        LiveMarketResultSummary(
            openPanna = "***",
            jodi = "**",
            closePanna = "***",
            status = ResultDeclarationStatus.PENDING,
            declaredTimestamp = tr("Awaiting declaration")
        )
    }
}
