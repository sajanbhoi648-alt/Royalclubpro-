package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.PeachScreenHeader
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.ui.i18n.AppLocale
import com.example.ui.i18n.formatDateInAppLanguage
import com.example.ui.i18n.tr
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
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
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.PassbookReferenceItem
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.CardBackground
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RobotoFontFamily
import com.example.ui.theme.MainText as MainTextLight
import com.example.ui.theme.PeachCanvasBrush as PeachCanvasBrushLight
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCanvasBrush
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkDivider
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline
import com.example.ui.theme.PeachInk as PeachInkLight
import com.example.ui.theme.PeachMutedInk as PeachMutedInkLight
import com.example.ui.theme.PeachPillBrush
import com.example.ui.theme.PeachSoftFill
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText as SecondaryTextLight
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.ui.theme.dk
import com.example.ui.components.RoyalPopupDialogFrame
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults

private const val HISTORY_PAGE_SIZE = 6


private val PeachCanvasBrush: Brush
    @Composable get() = if (LocalDarkMode.current) DarkCanvasBrush else PeachCanvasBrushLight
private val PeachInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else PeachInkLight
private val PeachMutedInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else PeachMutedInkLight
private val MainText: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else MainTextLight
private val SecondaryText: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else SecondaryTextLight
private val PeachCardBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardColor else Color.White
private val PeachCardBorder: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else Color(0xFFE3C9A8)

private val PeachHubIconBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardAlt else Color(0xFFF6F1EA)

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
        PeachScreenHeader(
            title = tr("My Bids"),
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
                    title = tr("Bid History"),
                    subtitle = tr("You can view your market bid history"),
                    onClick = onOpenBidHistory,
                    testTag = "my_bids_bid_history_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.EmojiEvents,
                    title = tr("Game Results"),
                    subtitle = tr("You can view your market result history"),
                    onClick = onOpenGameResults,
                    testTag = "my_bids_game_results_card"
                )
            }
        }
    }
}

/** Local calendar day (yyyy-MM-dd) of a stored UTC timestamp, in the phone timezone. */
private fun bidHistoryDateKey(bid: BidReferenceItem): String {
    val raw = bid.createdAt.trim()
    if (raw.isNotEmpty()) {
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (pattern in patterns) {
            try {
                val parser = java.text.SimpleDateFormat(pattern, Locale.US)
                parser.timeZone = TimeZone.getTimeZone("UTC")
                val date = parser.parse(raw)
                if (date != null) {
                    return java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
                }
            } catch (_: Exception) {
            }
        }
    }
    return raw.take(10)
}

private fun passbookHistoryDateKey(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (pattern in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, Locale.US)
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                return java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
            }
        } catch (_: Exception) {
        }
    }
    return text.take(10)
}

private fun prettyHistoryDate(dateKey: String): String {
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val date = parser.parse(dateKey) ?: return dateKey
        formatDateInAppLanguage(date, "dd MMM yyyy")
    } catch (_: Exception) {
        dateKey
    }
}

/** Date bar for history pages: pick a date, or clear it to see all. */
@Composable
internal fun ColumnScope.HistoryDateFilterBar(
    selectedDate: String?,
    countLabel: String,
    onPickDate: (String) -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val openPicker = {
        val calendar = Calendar.getInstance()
        if (selectedDate != null) {
            val parts = selectedDate.split("-")
            if (parts.size == 3) {
                parts.getOrNull(0)?.toIntOrNull()?.let { calendar.set(Calendar.YEAR, it) }
                parts.getOrNull(1)?.toIntOrNull()?.let { calendar.set(Calendar.MONTH, it - 1) }
                parts.getOrNull(2)?.toIntOrNull()?.let { calendar.set(Calendar.DAY_OF_MONTH, it) }
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                onPickDate(picked)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Row(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.clickable { openPicker() }.testTag("history_date_picker_button"),
            shape = RoundedCornerShape(12.dp),
            color = PeachCardBg,
            border = BorderStroke(1.dp, PeachCardBorder),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DateRange,
                    contentDescription = tr("Select date"),
                    tint = PeachInk,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (selectedDate == null) tr("Select Date") else prettyHistoryDate(selectedDate),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    ),
                    color = PeachInk
                )
            }
        }
        if (selectedDate != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onClear() }
                    .testTag("history_date_clear_button"),
                shape = RoundedCornerShape(12.dp),
                color = dk(Color(0xFFFFF8EF), DarkCardAlt),
                border = BorderStroke(1.dp, dk(Color(0xFFE3C9A8), DarkBorderColor))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Clear date"),
                        tint = PeachInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("All"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = PeachInk
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
    }

    // Clear banner that shows the picked date on the screen.
    if (selectedDate != null) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .testTag("history_selected_date_banner"),
            shape = RoundedCornerShape(12.dp),
            color = dk(Color(0xFFFFF3E0), DarkCardAlt),
            border = BorderStroke(1.dp, dk(Color(0xFFE3C9A8), DarkBorderColor))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DateRange,
                    contentDescription = null,
                    tint = PeachGold,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Selected Date"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = PeachMutedInk
                    )
                    Text(
                        text = prettyHistoryDate(selectedDate),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        color = PeachInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (countLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = dk(Color(0xFFFFE7C7), DarkCardColor)
                    ) {
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = dk(Color(0xFF8A4B00), PeachGold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BidHistoryScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onDismissError: () -> Unit = {},
    onLoadDate: (String) -> Unit = {},
    onFetchForPdf: (String?, (List<BidReferenceItem>?, String?) -> Unit) -> Unit = { _, onDone ->
        onDone(null, tr("Could not load the full history from the server. Check your internet and try again."))
    }
) {
    var selectedSessionFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pdfBusy by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val filteredBids = remember(uiState.bidsReference, selectedSessionFilter, selectedDate) {
        val sessionFiltered = when (selectedSessionFilter) {
            "OPEN" -> uiState.bidsReference.filter { it.sessionLabel.equals("OPEN", ignoreCase = true) }
            "CLOSE" -> uiState.bidsReference.filter { it.sessionLabel.equals("CLOSE", ignoreCase = true) }
            else -> uiState.bidsReference
        }
        val date = selectedDate
        if (date == null) sessionFiltered
        else sessionFiltered.filter { bid ->
            bidHistoryDateKey(bid) == date || bid.dateLabel.trim().take(10) == date
        }
    }

    val startPdfDownload: () -> Unit = {
        if (!pdfBusy && filteredBids.isNotEmpty()) {
            pdfBusy = true
            pdfError = null
            val dateSnapshot = selectedDate
            scope.launch {
                // Ask the server for the complete list: all dates, or the whole picked date.
                val fetched = CompletableDeferred<Pair<List<BidReferenceItem>?, String?>>()
                onFetchForPdf(dateSnapshot) { rows, error ->
                    if (!fetched.isCompleted) fetched.complete(rows to error)
                }
                val result = withTimeoutOrNull(20_000) { fetched.await() }
                val rows = result?.first
                val error = result?.second
                if (rows.isNullOrEmpty()) {
                    pdfBusy = false
                    pdfError = error?.takeIf { it.isNotBlank() }
                        ?: tr("Could not load the full history from the server. Check your internet and try again.")
                    return@launch
                }
                val saved = withContext(Dispatchers.IO) {
                    runCatching { exportBidHistoryPdf(context, rows, dateSnapshot) }.getOrNull()
                }
                pdfBusy = false
                if (saved != null) {
                    Toast.makeText(context, tr("PDF saved: {0}", saved), Toast.LENGTH_LONG).show()
                } else {
                    pdfError = tr("Could not save the PDF. Please try again.")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_bid_history")
    ) {
        PeachScreenHeader(
            title = tr("BID HISTORY"),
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
                            text = if (selectedSessionFilter == "ALL") tr("Filter Type") else tr(if (selectedSessionFilter == "OPEN") "Open Only" else "Close Only"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = PeachInk
                        )
                        Icon(
                            imageVector = Icons.Outlined.FilterAlt,
                            contentDescription = tr("Filter Type"),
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
                                text = { Text(tr(label)) },
                                onClick = {
                                    selectedSessionFilter = key
                                    filterMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        )

        HistoryDateFilterBar(
            selectedDate = selectedDate,
            countLabel = if (selectedDate == null) "" else tr("{0} bids", filteredBids.size),
            onPickDate = { picked ->
                selectedDate = picked
                onLoadDate(picked)
            },
            onClear = { selectedDate = null }
        )

        HistoryPdfDownloadRow(
            label = tr("DOWNLOAD BID HISTORY PDF"),
            enabled = filteredBids.isNotEmpty(),
            busy = pdfBusy,
            testTag = "bid_history_pdf_button",
            onClick = { startPdfDownload() }
        )

        pdfError?.let { message ->
            HistoryPdfErrorDialog(
                message = message,
                onRetry = { startPdfDownload() },
                onDismiss = { pdfError = null }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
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

            if (filteredBids.isEmpty()) {
                item(key = "empty_bids", contentType = "empty_state") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        containerColor = PeachCardBg,
                        borderColor = PeachCardBorder,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        val dateFilterOn = selectedDate != null
                        Text(
                            text = if (dateFilterOn) {
                                tr("No Bids On {0}", prettyHistoryDate(selectedDate.orEmpty()))
                            } else if (uiState.bidsReference.isEmpty() && uiState.isRefreshing) {
                                tr("Loading Your Bids")
                            } else {
                                tr("No Bids Placed Yet")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MainText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (dateFilterOn) {
                                tr("Pick another date or tap All to see every bid.")
                            } else if (uiState.bidsReference.isEmpty() && uiState.isRefreshing) {
                                tr("Please wait while your bid records load.")
                            } else {
                                tr("Select a market from the Home screen to place your first bid.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(
                    items = filteredBids,
                    key = { it.id },
                    contentType = { "bid_history_card" }
                ) { bid ->
                    BidHistoryCard(
                        bid = bid,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

private val BidPlacedInk: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFFFBBF24) else Color(0xFFB7791F)
private val BidWonInk: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF4ADE80) else Color(0xFF12805F)
private val BidLostInk: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFFF87171) else Color(0xFFC0392B)
private val PeachRowDivider: Color
    @Composable get() = if (LocalDarkMode.current) DarkDivider else Color(0xFFF4E4CE)

@Composable
private fun BidHistoryCard(
    bid: BidReferenceItem,
    modifier: Modifier = Modifier
) {
    val isWon = bid.statusLabel.contains("WIN", ignoreCase = true) ||
        bid.statusLabel.contains("WON", ignoreCase = true)
    val isLost = bid.statusLabel.contains("LOST", ignoreCase = true) ||
        bid.statusLabel.contains("LOSE", ignoreCase = true) ||
        bid.statusLabel.contains("CANCEL", ignoreCase = true) ||
        bid.statusLabel.contains("REFUND", ignoreCase = true)

    val marketTitle = buildString {
        append(tr(bid.marketName.trim()).uppercase())
        val sessionText = tr(passbookWords(bid.sessionLabel))
        if (sessionText.isNotBlank()) {
            append(" (")
            append(sessionText)
            append(")")
        }
    }
    val dateTime = remember(bid.createdAt, bid.dateLabel) {
        bidStamp(bid.createdAt).ifBlank { bid.dateLabel.trim() }
    }
    val gameLabel = tr(bidGameLabel(bid.gameType))

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = marketTitle,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.0.sp
            ),
            color = PeachInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(7.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PeachCardBg,
            border = BorderStroke(1.dp, PassbookCardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bid_history_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BidMetricCell(
                        label = tr("Game Type"),
                        value = gameLabel,
                        modifier = Modifier.weight(1.25f)
                    )
                    BidMetricCell(
                        label = tr("Digits"),
                        value = bid.numberValue.trim(),
                        modifier = Modifier.weight(0.85f),
                        alignment = Alignment.CenterHorizontally
                    )
                    BidMetricCell(
                        label = tr("Points"),
                        value = formatMoney(bid.amount),
                        modifier = Modifier.weight(0.85f),
                        alignment = Alignment.End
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
                        label = tr("Bid Id"),
                        value = bid.id,
                        modifier = Modifier.weight(1f)
                    )
                    BidMetricCell(
                        label = tr("Bid Date"),
                        value = bidDateDisplay(bid.dateLabel),
                        modifier = Modifier.weight(1f),
                        alignment = Alignment.CenterHorizontally
                    )
                }

                HorizontalDivider(color = PeachRowDivider)

                Text(
                    text = tr("Transaction Time : {0}", dateTime),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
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
                        isWon -> {
                            Text(
                                text = if (bid.payoutAmount > 0.0) {
                                    tr("Congratulations! You Won ₹{0}", passbookMoney(bid.payoutAmount))
                                } else {
                                    tr("Congratulations! You Won")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                ),
                                color = BidWonInk
                            )
                        }
                        isLost -> {
                            Text(
                                text = tr("Better luck next time"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                ),
                                color = BidLostInk
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Outlined.ThumbDown,
                                contentDescription = null,
                                tint = PeachGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        else -> {
                            Text(
                                text = tr("Bid Placed • Result Awaited"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = BidPlacedInk
                            )
                        }
                    }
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            ),
            color = PeachMutedInk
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

/** Turns server game codes such as "single" or "sp" into clean labels. */
private fun bidGameLabel(raw: String): String {
    val key = raw.trim().lowercase(java.util.Locale.US)
        .replace(" ", "")
        .replace("_", "")
        .replace("-", "")
    return when (key) {
        "single", "singleank", "ank", "singledigit" -> "Single Digit"
        "jodi" -> "Jodi"
        "sp", "singlepanna", "panna" -> "Single Panna"
        "dp", "doublepanna" -> "Double Panna"
        "tp", "triplepanna" -> "Triple Panna"
        "halfsangam" -> "Half Sangam"
        "fullsangam" -> "Full Sangam"
        "bid" -> "Bid"
        "" -> ""
        else -> passbookWords(raw)
    }
}

/** Clean local date and time from an ISO stamp, for example "15 Dec 2026 • 10:15 AM". */
private fun bidStamp(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (pattern in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                return formatDateInAppLanguage(date, "dd MMM yyyy • hh:mm a")
            }
        } catch (_: Exception) {
        }
    }
    return passbookStamp(text)
}

private val PassbookDivider: Color
    @Composable get() = if (LocalDarkMode.current) DarkDivider else Color(0xFFEDE3D8)
private val PassbookCardBorder: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else Color(0xFFF0E3D2)
private val PassbookTitleInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else Color(0xFF2A2A2A)
private val PassbookBodyInk: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFFE3E8F4) else Color(0xFF3F3F3F)
private val PassbookPaperFill: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF232C49) else Color(0xFFFBF7F2)
private val PassbookPaperBorder: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else Color(0xFFF2E7DA)
private val PassbookBalanceFill: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardAlt else Color(0xFFFFF8EF)
private val PassbookBalanceBorder: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else Color(0xFFF0E0CB)
private val PassbookCreditInk = Color(0xFF12805F)
private val PassbookCreditSoft = Color(0xFFE7F5EE)
private val PassbookDebitInk = Color(0xFFC0392B)
private val PassbookDebitSoft = Color(0xFFFDECEA)

private val PassbookLabelStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 10.sp,
    lineHeight = 13.sp,
    letterSpacing = 0.5.sp
)

private val PassbookValueStyle = TextStyle(
    fontFamily = RobotoFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontFeatureSettings = "tnum"
)

private val PassbookTitleStyle = TextStyle(
    fontFamily = RobotoFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 21.sp
)

private val PassbookMoneyStyle = TextStyle(
    fontFamily = RobotoFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 23.sp,
    fontFeatureSettings = "tnum"
)

private val PassbookPillGradient = Brush.linearGradient(
    colorStops = arrayOf(
        0f to Color(0xFFC2188B),
        0.55f to Color(0xFF8E139C),
        1f to Color(0xFF4A148C)
    )
)

/** Two decimals with thousands separators, so every amount reads the same way. */
private fun passbookMoney(value: Double): String =
    String.format(java.util.Locale.US, "%,.2f", kotlin.math.round(value * 100.0) / 100.0)

/** Turns raw codes such as "bet" or "single_digit" into clean, readable words. */
/** Translates the server-built passbook detail text into the selected app language. */
internal fun translatePassbookDetails(raw: String): String {
    return raw.trim().lines().map { line -> translatePassbookDetailLine(line) }.joinToString("\n")
}

private fun translatePassbookDetailLine(raw: String): String {
    val line = raw.trim()
    if (line.isEmpty()) return ""
    val exact = tr(line)
    if (exact != line) return exact
    if (line.startsWith("Order ID: ")) return tr("Order ID: {0}", line.removePrefix("Order ID: "))
    if (line.startsWith("Note: ")) return tr("Note: {0}", line.removePrefix("Note: "))
    val totalMatch = Regex("^Total bids: (\\d+) • Total (.+)$").find(line)
    if (totalMatch != null) return tr("Total bids: {0} • Total {1}", totalMatch.groupValues[1], totalMatch.groupValues[2])
    val gamePrefixes = listOf("Single Digit", "Single Panna", "Double Panna", "Triple Panna", "Half Sangam", "Full Sangam", "Jodi")
    return line.split(" • ").joinToString(" • ") { part ->
        val piece = part.trim()
        if (piece.isEmpty()) return@joinToString piece
        if (piece.contains("Opening balance") || piece.contains("Closing balance")) return@joinToString tr(piece)
        // Market name, session, date chunk like "Kalyan • CLOSE • 2026-12-16".
        val market = tr(piece)
        if (market != piece) return@joinToString market
        // Amount line like "₹10.00 Winning" or "Jodi 45".
        val amountSuffix = Regex("^(₹[\\d.,]+) ([A-Za-z][A-Za-z ]+)$").find(piece)
        if (amountSuffix != null) return@joinToString amountSuffix.groupValues[1] + " " + tr(amountSuffix.groupValues[2].trim())
        for (prefix in gamePrefixes) {
            if (piece == prefix || piece.startsWith("$prefix ")) {
                return@joinToString tr(prefix) + piece.removePrefix(prefix)
            }
        }
        // "Deposit credited", "Withdrawal Approved", "Pending review" etc.
        for (word in listOf("credited", "pending", "failed", "Approved", "Rejected", "Pending review")) {
            if (piece.endsWith(word)) {
                val head = piece.removeSuffix(word).trim()
                val translated = tr(piece)
                return@joinToString if (translated != piece) translated else tr(head) + " " + tr(word)
            }
        }
        piece
    }
}

private fun passbookWords(raw: String): String {
    val clean = raw.trim().replace('_', ' ').replace('-', ' ')
    if (clean.isEmpty()) return ""
    return clean.split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase(java.util.Locale.US)
                .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(java.util.Locale.US) else ch.toString() }
        }
}

private fun passbookTypeLabel(raw: String): String = when (raw.trim().lowercase(java.util.Locale.US)) {
    "bet", "bid" -> "Bid"
    "win", "winning" -> "Winning"
    "withdrawal" -> "Withdrawal"
    "deposit" -> "Deposit"
    "bonus" -> "Bonus"
    "adjustment" -> "Adjustment"
    "credit" -> "Credit"
    "debit" -> "Debit"
    else -> passbookWords(raw)
}

/** Full date and time as one clean line, without raw ISO markers. */
private fun bidDateDisplay(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val date = runCatching { parser.parse(text) }.getOrNull() ?: return text
    return formatDateInAppLanguage(date, "dd MMM yyyy")
}

private fun passbookStamp(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    if (text.contains("•")) {
        return text.split("•").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" • ")
    }
    val stampPatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss'Z'" to true,
        "yyyy-MM-dd HH:mm:ss" to false,
        "yyyy-MM-dd'T'HH:mm:ss" to false,
        "yyyy-MM-dd" to false
    )
    for ((pattern, isUtc) in stampPatterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            if (isUtc) parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                val outPattern = if (pattern == "yyyy-MM-dd") "dd MMM yyyy" else "dd MMM yyyy • hh:mm a"
                return formatDateInAppLanguage(date, outPattern)
            }
        } catch (_: Exception) {
        }
    }
    var clean = text.replace('T', ' ').removeSuffix("Z")
    val dot = clean.indexOf('.')
    if (dot > 0 && clean.substring(0, dot).contains(':')) clean = clean.substring(0, dot)
    val plus = clean.lastIndexOf('+')
    if (plus > 0 && clean.substring(0, plus).contains(':')) clean = clean.substring(0, plus)
    return clean.trim()
}

@Composable
fun PassbookScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadDate: (String) -> Unit = {},
    onFetchForPdf: (String?, (List<PassbookReferenceItem>?, String?) -> Unit) -> Unit = { _, onDone ->
        onDone(null, tr("Could not load the full history from the server. Check your internet and try again."))
    }
) {
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pdfBusy by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }
    val allEntries = uiState.passbookReference
    val entries = remember(allEntries, selectedDate) {
        val date = selectedDate
        if (date == null) allEntries
        else allEntries.filter { entry ->
            entry.dateTimeLabel.trim().take(10) == date || passbookHistoryDateKey(entry.dateTimeLabel) == date
        }
    }
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val startPdfDownload: () -> Unit = {
        if (!pdfBusy && entries.isNotEmpty()) {
            pdfBusy = true
            pdfError = null
            val dateSnapshot = selectedDate
            scope.launch {
                // Ask the server for the complete list: all dates, or the whole picked date.
                val fetched = CompletableDeferred<Pair<List<PassbookReferenceItem>?, String?>>()
                onFetchForPdf(dateSnapshot) { rows, error ->
                    if (!fetched.isCompleted) fetched.complete(rows to error)
                }
                val result = withTimeoutOrNull(20_000) { fetched.await() }
                val rows = result?.first
                val error = result?.second
                if (rows.isNullOrEmpty()) {
                    pdfBusy = false
                    pdfError = error?.takeIf { it.isNotBlank() }
                        ?: tr("Could not load the full history from the server. Check your internet and try again.")
                    return@launch
                }
                val saved = withContext(Dispatchers.IO) {
                    runCatching { exportPassbookPdf(context, rows, dateSnapshot) }.getOrNull()
                }
                pdfBusy = false
                if (saved != null) {
                    Toast.makeText(context, tr("PDF saved: {0}", saved), Toast.LENGTH_LONG).show()
                } else {
                    pdfError = tr("Could not save the PDF. Please try again.")
                }
            }
        }
    }
    // The passbook stays fresh by itself: load now, then again every 8 seconds.
    LaunchedEffect(Unit) {
        while (true) {
            currentOnRefresh()
            delay(8_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_passbook")
    ) {
        PeachScreenHeader(
            title = tr("Passbook"),
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds,
            trailing = {
                PassbookRefreshIndicator(refreshing = uiState.isPassbookRefreshing)
            }
        )

        HistoryDateFilterBar(
            selectedDate = selectedDate,
            countLabel = if (selectedDate == null) "" else "${entries.size} ${if (entries.size == 1) "entry" else "entries"}",
            onPickDate = { picked ->
                selectedDate = picked
                onLoadDate(picked)
            },
            onClear = { selectedDate = null }
        )

        HistoryPdfDownloadRow(
            label = tr("DOWNLOAD PASSBOOK PDF"),
            enabled = entries.isNotEmpty(),
            busy = pdfBusy,
            testTag = "passbook_pdf_button",
            onClick = { startPdfDownload() }
        )

        pdfError?.let { message ->
            HistoryPdfErrorDialog(
                message = message,
                onRetry = { startPdfDownload() },
                onDismiss = { pdfError = null }
            )
        }

        if (entries.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 40.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (selectedDate != null) tr("No Entries On {0}", prettyHistoryDate(selectedDate.orEmpty())) else tr("No Passbook Entries Yet"),
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp
                    ),
                    color = PeachInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (selectedDate != null) tr("Pick another date or tap All to see every entry.") else tr("Deposits, bids, wins, refunds and payouts appear here."),
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = PeachMutedInk,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("passbook_table"),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .padding(start = 3.dp, end = 3.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = tr("TRANSACTION STATEMENT"),
                            style = PassbookLabelStyle.copy(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp),
                            color = PeachInk
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (entries.size == 1) tr("1 entry  •  newest first") else tr("{0} entries  •  newest first", entries.size),
                            style = PassbookLabelStyle.copy(fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.3.sp),
                            color = PeachMutedInk
                        )
                    }
                }
                items(entries.size, key = { index -> entries[index].id + "_" + index }) { index ->
                    PassbookEntryCard(entry = entries[index])
                }
            }
        }
    }
}

/** Clear dialog shown when the server full history or the PDF save fails, with a retry option. */
@Composable
private fun HistoryPdfErrorDialog(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp),
            shape = RoundedCornerShape(20.dp),
            color = PeachCardBg,
            border = BorderStroke(1.dp, PeachCardBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text(
                    text = tr("PDF Not Downloaded"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = PeachInk
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(message),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = PeachInk
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("history_pdf_cancel_button"),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PeachSoftFill,
                            contentColor = PeachMutedInk
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = tr("CANCEL"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("history_pdf_retry_button"),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PeachGold,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = tr("TRY AGAIN"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Full-width peach button that saves the shown history as a PDF in Downloads. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.HistoryPdfDownloadRow(
    label: String,
    enabled: Boolean,
    busy: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled && !busy) { onClick() }
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) PeachCardBg else if (LocalDarkMode.current) DarkCardAlt else Color(0xFFF4EDE4),
            border = BorderStroke(1.dp, PeachCardBorder),
            shadowElevation = if (enabled) 2.dp else 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = tr("Download PDF"),
                    tint = if (enabled) PeachInk else PeachMutedInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (busy) tr("CREATING PDF...") else label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    ),
                    color = if (enabled) PeachInk else PeachMutedInk
                )
            }
        }
    }
}

/** Round icon that spins only while the passbook is loading new entries. */
@Composable
private fun PassbookRefreshIndicator(refreshing: Boolean) {
    val transition = rememberInfiniteTransition(label = "passbook_refresh")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing)
        ),
        label = "passbook_refresh_angle"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag("passbook_auto_refresh_indicator"),
        contentAlignment = Alignment.Center
    ) {
        if (refreshing) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (LocalDarkMode.current) DarkCardAlt else Color.White.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = tr("Refreshing Passbook"),
                    tint = PeachInk,
                    modifier = Modifier
                        .size(21.dp)
                        .rotate(angle)
                )
            }
        }
    }
}

@Composable
private fun PassbookEntryCard(entry: PassbookReferenceItem) {
    val isDebit = entry.isDebit
    val amountColor = if (isDebit) PassbookDebitInk else PassbookCreditInk
    val amountSoft = if (isDebit) PassbookDebitSoft else PassbookCreditSoft
    val amountText = "${if (isDebit) "−" else "+"} ₹${passbookMoney(entry.amount)}"
    val details = remember(entry, AppLocale.language) {
        listOf(
            tr("Date and time") to passbookStamp(entry.dateTimeLabel),
            tr("Details") to translatePassbookDetails(entry.details),
            tr("Transaction type") to tr(passbookTypeLabel(entry.transactionType)),
            tr("Category") to tr(passbookWords(entry.categoryLabel)),
            tr("Game") to tr(passbookWords(entry.gameType)),
            tr("Session") to tr(passbookWords(entry.session)),
            tr("Number / Digit") to entry.numberValue.trim(),
            tr("Reference no.") to entry.referenceCode.trim()
        ).filter { (_, value) -> value.isNotBlank() && value != "-" }
    }

    Surface(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .testTag("passbook_entry_card"),
        shape = RoundedCornerShape(16.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, PassbookCardBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(PassbookPillGradient)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(amountSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDebit) "−" else "+",
                            style = PassbookMoneyStyle.copy(fontSize = 24.sp, lineHeight = 26.sp),
                            color = amountColor
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(entry.title.ifBlank { if (isDebit) "Debit entry" else "Credit entry" }),
                            style = PassbookTitleStyle,
                            color = PassbookTitleInk,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = amountSoft
                            ) {
                                Text(
                                    text = tr(if (isDebit) "DEBIT" else "CREDIT"),
                                    style = PassbookLabelStyle.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 12.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = amountColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = amountText,
                                style = PassbookMoneyStyle,
                                color = amountColor,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                        }
                    }
                }

                Spacer(Modifier.height(11.dp))

                if (details.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = PassbookPaperFill,
                        border = BorderStroke(1.dp, PassbookPaperBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            details.forEachIndexed { index, (label, value) ->
                                if (index > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = PassbookDivider)
                                }
                                PassbookDetailRow(label = label, value = value)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PassbookBalanceCell(
                        label = tr("Opening balance"),
                        amount = entry.balanceBefore,
                        modifier = Modifier.weight(1f)
                    )
                    PassbookBalanceCell(
                        label = tr("Closing balance"),
                        amount = entry.balanceAfter,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PassbookDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label.uppercase(),
            style = PassbookLabelStyle,
            color = PeachMutedInk,
            softWrap = true,
            modifier = Modifier.weight(0.4f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = PassbookValueStyle,
            color = PassbookBodyInk,
            textAlign = TextAlign.End,
            softWrap = true,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun PassbookBalanceCell(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = PassbookBalanceFill,
        border = BorderStroke(1.dp, PassbookBalanceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = PassbookLabelStyle.copy(fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.4.sp),
                color = PeachMutedInk
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "₹${passbookMoney(amount)}",
                style = PassbookValueStyle.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                color = PassbookTitleInk,
                maxLines = 2
            )
        }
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
            text = tr("PREVIOUS"),
            enabled = safeCurrent > 1,
            onClick = onPrevious,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_previous_button")
        )

        Surface(
            shape = RoundedCornerShape(23.dp),
            color = PeachCardBg,
            border = BorderStroke(1.dp, if (LocalDarkMode.current) DarkBorderColor else WarmOutline),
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
            text = tr("NEXT"),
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
            text = tr(text),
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
        color = PeachCardBg,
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
                    text = tr(title),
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
                    text = tr(subtitle),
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
                    contentDescription = tr("Open $title"),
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
