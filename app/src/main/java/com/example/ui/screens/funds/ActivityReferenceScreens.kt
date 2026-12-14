package com.example.ui.screens.funds

import com.example.ui.components.PeachScreenHeader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PassbookReferenceItem
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientPillButton
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.CardBackground
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RobotoFontFamily
import com.example.ui.theme.MainText
import com.example.ui.theme.PeachCanvasBrush
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline
import com.example.ui.theme.PeachInk
import com.example.ui.theme.PeachMutedInk
import com.example.ui.theme.PeachPillBrush
import com.example.ui.theme.PeachSoftFill
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

private const val HISTORY_PAGE_SIZE = 6

private val PeachRowDivider = Color(0xFFF4E4CE)
private val PeachHubIconBg = Color(0xFFF6F1EA)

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
            .background(PeachCanvasBrush)
            .testTag("screen_my_bids")
    ) {
        PeachScreenHeader(
            title = "My Bids",
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
            .background(PeachCanvasBrush)
            .testTag("screen_bid_history")
    ) {
        PeachScreenHeader(
            title = "BID HISTORY",
            onBack = onBack,
            trailing = {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { filterMenuExpanded = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("bid_history_filter_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (selectedSessionFilter == "ALL") "Filter Type" else selectedSessionFilter,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = PeachInk
                        )
                        Icon(
                            imageVector = Icons.Outlined.FilterAlt,
                            contentDescription = "Filter Type",
                            tint = PeachInk,
                            modifier = Modifier.size(20.dp)
                        )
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
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 20.dp),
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

                    val marketTitle = buildString {
                        append(bid.marketName.uppercase())
                        if (bid.sessionLabel.isNotBlank()) {
                            append(" (")
                            append(bid.sessionLabel.lowercase())
                            append(")")
                        }
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = marketTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(7.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    BidMetricCell(
                                        label = "Game Type",
                                        value = bid.gameType,
                                        modifier = Modifier.weight(1.25f),
                                        labelBold = true
                                    )
                                    BidMetricCell(
                                        label = "Digits",
                                        value = bid.numberValue,
                                        modifier = Modifier.weight(0.85f),
                                        alignment = Alignment.CenterHorizontally,
                                        labelBold = true
                                    )
                                    BidMetricCell(
                                        label = "Points",
                                        value = bid.amount.toInt().toString(),
                                        modifier = Modifier.weight(0.85f),
                                        alignment = Alignment.End,
                                        labelBold = true
                                    )
                                }

                                HorizontalDivider(color = PeachRowDivider)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    BidMetricCell(
                                        label = "Bid Id",
                                        value = bid.id,
                                        modifier = Modifier.weight(1f),
                                        alignment = Alignment.CenterHorizontally
                                    )
                                    BidMetricCell(
                                        label = "Bid Date",
                                        value = bid.dateLabel,
                                        modifier = Modifier.weight(1f),
                                        alignment = Alignment.CenterHorizontally
                                    )
                                }

                                HorizontalDivider(color = PeachRowDivider)

                                Text(
                                    text = "Transaction Time : ${bid.dateLabel}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 11.5.sp
                                    ),
                                    color = PeachInk,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                )

                                HorizontalDivider(color = PeachRowDivider)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                color = PeachInk
                                            )
                                        }
                                        else -> {
                                            Text(
                                                text = "Better luck next time",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 12.5.sp
                                                ),
                                                color = RoseError
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Icon(
                                                imageVector = Icons.Outlined.ThumbDown,
                                                contentDescription = null,
                                                tint = PeachGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bids_pagination", contentType = "pagination") {
                    PeachPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .padding(top = 2.dp)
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
    alignment: Alignment.Horizontal = Alignment.Start,
    labelBold: Boolean = false
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = if (labelBold) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.5.sp
            ),
            color = if (labelBold) PeachInk else PeachMutedInk
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum"
            ),
            color = PeachInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val PassbookTableWidth = 720.dp
private val PassbookDateWidth = 140.dp
private val PassbookParticularsWidth = 240.dp
private val PassbookAmountWidth = 110.dp
private val PassbookTxnWidth = 120.dp
private val PassbookCurrentWidth = 110.dp
private val PassbookDivider = Color(0xFFE5E5E5)

private val PassbookValueStyle = TextStyle(
    fontFamily = RobotoFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.5.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum"
)

private val PassbookPillGradient = Brush.linearGradient(
    colorStops = arrayOf(
        0f to Color(0xFFC2188B),
        0.55f to Color(0xFF8E139C),
        1f to Color(0xFF4A148C)
    )
)

/** Two decimals, so the passbook always shows a decimal value. */
private fun passbookMoney(value: Double): String =
    String.format(java.util.Locale.US, "%.2f", kotlin.math.round(value * 100.0) / 100.0)

@Composable
fun PassbookScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRefresh: () -> Unit = {}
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
    val verticalState = rememberScrollState()
    val horizontalState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PeachCanvasBrush)
            .testTag("screen_passbook")
    ) {
        PeachScreenHeader(
            title = "Passbook",
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                        .clickable(onClick = onRefresh)
                        .testTag("passbook_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Passbook",
                        tint = PeachInk,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
                .verticalScroll(verticalState)
        ) {
            Column(
                modifier = Modifier
                    .horizontalScroll(horizontalState)
                    .padding(bottom = 6.dp)
            ) {
                Column(modifier = Modifier.width(PassbookTableWidth)) {
                    PassbookTableHeader()

                    if (pageEntries.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Passbook Entries Yet",
                                style = TextStyle(
                                    fontFamily = RobotoFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp
                                ),
                                color = PeachInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Deposits, bids, wins, refunds and payouts appear here.",
                                style = TextStyle(
                                    fontFamily = RobotoFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                ),
                                color = PeachMutedInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        pageEntries.forEach { entry ->
                            PassbookRow(entry = entry)
                        }
                    }
                }
            }
        }

        PassbookPagerBar(
            currentPage = safePage,
            totalPages = totalPages,
            onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
            onNext = { if (safePage < totalPages) currentPage = safePage + 1 }
        )
    }
}

@Composable
private fun PassbookTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PassbookHeaderCell("Transaction Date", PassbookDateWidth)
        PassbookHeaderCell("Particulars", PassbookParticularsWidth)
        PassbookHeaderCell("Previous Amount", PassbookAmountWidth)
        PassbookHeaderCell("Transaction Amount", PassbookTxnWidth)
        PassbookHeaderCell("Current Amount", PassbookCurrentWidth)
    }
    HorizontalDivider(thickness = 1.dp, color = PassbookDivider)
}

@Composable
private fun PassbookHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = RobotoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.1.sp
        ),
        color = Color(0xFF3A3A3A),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}

@Composable
private fun PassbookRow(entry: PassbookReferenceItem) {
    var expanded by rememberSaveable(entry.id) { mutableStateOf(false) }
    val amountColor = if (entry.isDebit) Color(0xFFE85D5D) else Color(0xFF12A07A)
    val amountText = "${if (entry.isDebit) "- ₹" else "+ ₹"}${passbookMoney(entry.amount)}"
    val dateParts = remember(entry.dateTimeLabel) {
        entry.dateTimeLabel.split("•").map { it.trim() }.filter { it.isNotEmpty() }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.width(PassbookDateWidth)) {
                Text(
                    text = dateParts.getOrNull(0).orEmpty(),
                    style = PassbookValueStyle,
                    color = Color(0xFF2E2E2E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateParts.getOrNull(1).orEmpty(),
                    style = PassbookValueStyle.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFF3A3A3A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.width(PassbookParticularsWidth),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    style = PassbookValueStyle.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF2B2B2B)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Expand Particulars",
                    tint = PeachGold,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = "₹${passbookMoney(entry.balanceBefore)}",
                style = PassbookValueStyle,
                color = Color(0xFF2E2E2E),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .width(PassbookAmountWidth)
                    .padding(end = 6.dp)
            )

            Text(
                text = amountText,
                style = PassbookValueStyle.copy(fontWeight = FontWeight.Medium),
                color = amountColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .width(PassbookTxnWidth)
                    .padding(end = 6.dp)
            )

            Text(
                text = "₹${passbookMoney(entry.balanceAfter)}",
                style = PassbookValueStyle,
                color = Color(0xFF2E2E2E),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .width(PassbookCurrentWidth)
                    .padding(end = 6.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF7F5F2))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Game: ${entry.gameType} (${entry.session}) • Digit: ${entry.numberValue}",
                    style = PassbookValueStyle,
                    color = Color(0xFF3A3A3A)
                )
                Text(
                    text = "Reference: ${entry.referenceCode}",
                    style = PassbookValueStyle.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = PeachMutedInk
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = PassbookDivider)
    }
}

@Composable
private fun PassbookPagerBar(
    currentPage: Int,
    totalPages: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(1, safeTotal)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PeachCanvasBrush)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PassbookPill(
            text = "PREVIOUS",
            enabled = safeCurrent > 1,
            onClick = onPrevious,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_previous_button")
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            modifier = Modifier
                .weight(0.72f)
                .height(46.dp)
                .testTag("pagination_page_indicator")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "($safeCurrent/$safeTotal)",
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFF2B2B2B),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        PassbookPill(
            text = "NEXT",
            enabled = safeCurrent < safeTotal,
            onClick = onNext,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_next_button")
        )
    }
}

@Composable
private fun PassbookPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .shadow(if (enabled) 3.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(PassbookPillGradient)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = RobotoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.8.sp
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun PeachPaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(1, safeTotal)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PeachNavPill(
            text = "PREVIOUS",
            enabled = safeCurrent > 1,
            onClick = onPrevious,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_previous_button")
        )

        Surface(
            shape = RoundedCornerShape(23.dp),
            color = Color.White,
            border = BorderStroke(1.dp, WarmOutline),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(0.62f)
                .height(46.dp)
                .testTag("pagination_page_indicator")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$safeCurrent / $safeTotal",
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.4.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = PeachInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        PeachNavPill(
            text = "NEXT",
            enabled = safeCurrent < safeTotal,
            onClick = onNext,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_next_button")
        )
    }
}

@Composable
private fun PeachNavPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brush = if (enabled) {
        PeachPillBrush
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF9C9AAE).copy(alpha = 0.75f),
                Color(0xFFC9A9BE).copy(alpha = 0.75f)
            )
        )
    }

    Box(
        modifier = modifier
            .height(46.dp)
            .shadow(if (enabled) 3.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.8.sp
            ),
            color = Color.White,
            maxLines = 1
        )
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
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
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
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PeachHubIconBg,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = PeachGold,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = PeachInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = PeachMutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PeachSoftFill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = Color(0xFFC9BFB2),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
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
