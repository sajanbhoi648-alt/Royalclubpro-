package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientPillButton
import com.example.ui.components.RoyalPaginationBar
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

private const val HISTORY_PAGE_SIZE = 6

@Composable
fun MyBidsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenBidHistory: () -> Unit = {},
    onOpenGameResults: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_my_bids")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.RESULTS,
            title = "My Bids",
            subtitle = "BIDS & MARKET RESULTS",
            walletDisplay = uiState.walletDisplay,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFunds
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubOptionCard(
                    icon = Icons.Outlined.History,
                    title = "Bid History",
                    subtitle = "You can view your market bid history",
                    onClick = onOpenBidHistory,
                    testTag = "my_bids_bid_history_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "Game Results",
                    subtitle = "You can view your market result history",
                    onClick = onOpenGameResults,
                    testTag = "my_bids_game_results_card"
                )
            }
        }
    }
}

@Composable
fun BidHistoryScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onRepeatLatestBid: () -> Unit = {},
    onDismissError: () -> Unit = {}
) {
    var selectedSessionFilter by rememberSaveable { mutableStateOf("ALL") }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableIntStateOf(1) }

    val filteredBids = remember(uiState.bidsReference, selectedSessionFilter) {
        when (selectedSessionFilter) {
            "OPEN" -> uiState.bidsReference.filter { it.sessionLabel.equals("OPEN", ignoreCase = true) }
            "CLOSE" -> uiState.bidsReference.filter { it.sessionLabel.equals("CLOSE", ignoreCase = true) }
            else -> uiState.bidsReference
        }
    }

    val totalPages = remember(filteredBids.size) {
        ((filteredBids.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageItems = remember(filteredBids, safePage) {
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        val to = (from + HISTORY_PAGE_SIZE).coerceAtMost(filteredBids.size)
        if (from < to) filteredBids.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_bid_history")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.HISTORY,
            title = "BID HISTORY",
            subtitle = "MARKET BID RECORDS",
            onBack = onBack,
            extraAction = {
                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { filterMenuExpanded = true }
                            .testTag("bid_history_filter_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (selectedSessionFilter == "ALL") "Filter Type" else selectedSessionFilter,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MainText
                            )
                            Icon(
                                imageVector = Icons.Outlined.FilterAlt,
                                contentDescription = "Filter Type",
                                tint = NavyGradientStart,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false }
                    ) {
                        listOf("ALL" to "All Bids", "OPEN" to "Open Only", "CLOSE" to "Close Only").forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedSessionFilter = key
                                    currentPage = 1
                                    filterMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.activeError != null) {
                item(key = "bids_error", contentType = "error_banner") {
                    Box(modifier = Modifier.widthIn(max = 760.dp)) {
                        ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                    }
                }
            }

            if (uiState.bidsReference.isNotEmpty()) {
                item(key = "bids_repeat_row", contentType = "repeat_bid_action") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        RoyalGradientPillButton(
                            text = "REPEAT LATEST BID",
                            leadingIcon = Icons.Rounded.Refresh,
                            onClick = onRepeatLatestBid,
                            modifier = Modifier.testTag("repeat_latest_bid_button")
                        )
                    }
                }
            }

            if (pageItems.isEmpty()) {
                item(key = "empty_bids", contentType = "empty_state") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text(
                            text = if (uiState.bidsReference.isEmpty() && uiState.isRefreshing) {
                                "Loading Your Bids"
                            } else {
                                "No Bids Placed Yet"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MainText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (uiState.bidsReference.isEmpty() && uiState.isRefreshing) {
                                "Please wait while your bid records load."
                            } else {
                                "Select a market from the Home screen to place your first bid."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(
                    items = pageItems,
                    key = { it.id },
                    contentType = { "bid_history_card" }
                ) { bid ->
                    val isWin = bid.statusLabel.contains("WIN", ignoreCase = true) ||
                        bid.statusLabel.contains("WON", ignoreCase = true)
                    val isPlaced = bid.statusLabel.equals("PLACED", ignoreCase = true) ||
                        bid.statusLabel.equals("PENDING", ignoreCase = true)

                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, WarmOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Amber/Gold Header Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(RoyalGold)
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "${bid.marketName.uppercase()} (${bid.sessionLabel.lowercase()})",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 3-Column Row: Game Type | Digits | Points
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BidMetricCell(
                                    label = "Game Type",
                                    value = bid.gameType,
                                    modifier = Modifier.weight(1.2f)
                                )
                                BidMetricCell(
                                    label = "Digits",
                                    value = bid.numberValue,
                                    modifier = Modifier.weight(0.9f),
                                    alignment = Alignment.CenterHorizontally
                                )
                                BidMetricCell(
                                    label = "Points",
                                    value = bid.amount.toInt().toString(),
                                    modifier = Modifier.weight(0.9f),
                                    alignment = Alignment.End
                                )
                            }

                            HorizontalDivider(color = WarmDivider)

                            // 2-Column Row: Bid Id | Bid Date & Time
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BidMetricCell(
                                    label = "Bid Id",
                                    value = bid.id,
                                    modifier = Modifier.weight(1f)
                                )
                                BidMetricCell(
                                    label = "Bid Date & Time",
                                    value = bid.dateLabel,
                                    modifier = Modifier.weight(1.2f),
                                    alignment = Alignment.End
                                )
                            }

                            HorizontalDivider(color = WarmDivider)

                            // Centered Status Row ("Better luck next time" with thumbs down or win/pending)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when {
                                    isWin -> {
                                        Text(
                                            text = "Congratulations! You Won",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldSuccess
                                        )
                                    }
                                    isPlaced -> {
                                        Text(
                                            text = "Bid Placed • Result Awaited",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = NavyGradientStart
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.ThumbDown,
                                            contentDescription = null,
                                            tint = RoseError,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Better luck next time",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = RoseError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bids_pagination", contentType = "pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BidMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = SecondaryText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MainText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PassbookScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val totalPages = remember(uiState.passbookReference.size) {
        ((uiState.passbookReference.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageEntries = remember(uiState.passbookReference, safePage) {
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        val to = (from + HISTORY_PAGE_SIZE).coerceAtMost(uiState.passbookReference.size)
        if (from < to) uiState.passbookReference.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_passbook")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.HISTORY,
            title = "Passbook",
            subtitle = "TRANSACTION LEDGER",
            walletDisplay = uiState.walletDisplay,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageEntries.isEmpty()) {
                item(key = "empty_passbook", contentType = "empty_state") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("No Passbook Entries Yet", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Deposits, bids, wins, refunds, and payouts appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(
                    items = pageEntries,
                    key = { it.id },
                    contentType = { "passbook_entry_card" }
                ) { entry ->
                    var expanded by rememberSaveable(entry.id) { mutableStateOf(false) }
                    val amountColor = if (entry.isDebit) RoseError else EmeraldSuccess
                    val signedAmount = "${if (entry.isDebit) "- " else "+ "}₹${formatMoney(entry.amount)}"

                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, WarmOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Transaction Date",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = SecondaryText
                                    )
                                    Text(
                                        text = entry.dateTimeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MainText
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = signedAmount,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = amountColor
                                    )
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Expand Particulars",
                                        tint = RoyalGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Particulars",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = SecondaryText
                                )
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MainText
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SoftBackground,
                                    border = BorderStroke(1.dp, WarmOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Game: ${entry.gameType} (${entry.session}) • Digit: ${entry.numberValue}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MainText
                                        )
                                        Text(
                                            text = "Reference: ${entry.referenceCode}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = InterFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = SecondaryText
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = WarmDivider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PassbookStatCol(
                                    label = "Previous Amount",
                                    value = "₹${formatMoney(entry.balanceBefore)}",
                                    valueColor = SecondaryText,
                                    alignment = Alignment.Start
                                )
                                PassbookStatCol(
                                    label = "Transaction Amount",
                                    value = signedAmount,
                                    valueColor = amountColor,
                                    alignment = Alignment.CenterHorizontally
                                )
                                PassbookStatCol(
                                    label = "Current Amount",
                                    value = "₹${formatMoney(entry.balanceAfter)}",
                                    valueColor = MainText,
                                    alignment = Alignment.End
                                )
                            }
                        }
                    }
                }

                item(key = "passbook_pagination", contentType = "pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HubOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(RoyalGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    ),
                    color = MainText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = SecondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PassbookStatCol(
    label: String,
    value: String,
    valueColor: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = SecondaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

internal fun formatMoney(value: Double): String {
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}
