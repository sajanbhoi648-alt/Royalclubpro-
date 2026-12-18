package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.MarketScheduleItem
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MotorStart
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoseError
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.dk
import com.example.ui.theme.RoyalMarketTitleStyle
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.ui.i18n.formatDateInAppLanguage
import com.example.ui.i18n.tr
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.RoyalPopupDialogFrame


internal data class WeeklyChartCell(
    val openPanna: String,
    val jodi: String,
    val closePanna: String,
    val isHighlightedRed: Boolean,
    val isPending: Boolean = false
)

internal data class WeeklyChartRow(
    val startDate: String,
    val endDate: String,
    val days: List<WeeklyChartCell>
)

@Composable
fun ChartsSelectionModal(
    marketName: String,
    onDismiss: () -> Unit,
    onSelectJodi: () -> Unit,
    onSelectPanna: () -> Unit
) {
    val safeMarketName = tr((marketName as String?).orEmpty().trim().ifBlank { "MARKET" })
    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, WarmOutline),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("charts_selection_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("CHARTS"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = SecondaryText
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = safeMarketName,
                            style = RoyalMarketTitleStyle.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(dk(SoftBackground, DarkSlateCard))
                            .clickable(onClick = onDismiss)
                            .testTag("charts_modal_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("Close Charts Modal"),
                            tint = dk(MainText, Color.White),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChartTileOptionCard(
                        title = tr("Jodi"),
                        subtitle = tr("Digit pair"),
                        icon = Icons.Outlined.GridOn,
                        containerColor = NavyGradientStart,
                        onClick = onSelectJodi,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("charts_modal_jodi_tile")
                    )

                    ChartTileOptionCard(
                        title = tr("Panna"),
                        subtitle = tr("3-digit panel"),
                        icon = Icons.Outlined.Link,
                        containerColor = MotorStart,
                        onClick = onSelectPanna,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("charts_modal_panna_tile")
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = tr("Tap a chart to view today's numbers"),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ChartTileOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        shadowElevation = 4.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr(subtitle),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dedicated Jodi Chart and Panel Chart Screen matching the weekly Date | MON..SUN table layout.
 */
@Composable
fun MarketChartsScreen(
    uiState: RoyalClubUiState,
    initialMarketId: String,
    initialTab: Int = 1,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    val market: MarketScheduleItem? = remember(uiState.markets, initialMarketId) {
        val safeMarkets = com.example.domain.model.MarketDataSanitizer.sanitizeList(uiState.markets)
        safeMarkets.firstOrNull { it.id == initialMarketId } ?: safeMarkets.firstOrNull()
    }

    val weeklyRows = remember(market) {
        if (market == null) emptyList() else buildWeeklyChartRows(market)
    }

    val headerTitle = if (market != null) {
        val chartType = if (selectedTab == 0) tr("Jodi Chart") else tr("Panel Chart")
        "${market.marketName.ifBlank { tr("Market") }} $chartType"
    } else {
        tr("Panel Chart")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .navigationBarsPadding()
            .testTag("market_charts_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.MARKETS,
            title = headerTitle,
            subtitle = null,
            walletDisplay = null,
            onBack = onBack
        )

        if (market == null) {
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
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = PurpleInk,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = tr("No Market Chart Available"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MainText
                        )
                        RoyalPrimaryButton(text = tr("Back"), onClick = onBack)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                // Two Tabs below header: "Jodi Chart" and tr("Panel Chart")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(tr("Jodi Chart"), tr("Panel Chart")).forEachIndexed { idx, label ->
                        val isActive = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) NavyGradientStart else CardBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isActive) NavyGradientStart else WarmDivider
                            ),
                            shadowElevation = if (isActive) 3.dp else 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTab = idx }
                                .testTag("chart_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr(label),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    ),
                                    color = if (isActive) Color.White else MainText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Weekly Chart Table Container
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, WarmDivider),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Table Header Row: Deep Navy/Royal Blue (#0B1F7A) bar with white column headers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .background(NavyGradientStart),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChartHeaderCell(
                                text = tr("Date"),
                                modifier = Modifier.weight(1.45f)
                            )
                            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                                VerticalDivider(
                                    color = Color.White.copy(alpha = 0.22f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.fillMaxHeight()
                                )
                                ChartHeaderCell(
                                    text = tr(day),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Table Rows: Crisp white rows with thin light gray borders
                        if (weeklyRows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("Chart data is currently unavailable for this market."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(if (selectedTab == 0) "jodi_chart_table" else "panel_chart_table"),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                itemsIndexed(
                                    items = weeklyRows,
                                    key = { index, week -> "${index}_${week.startDate}" },
                                    contentType = { _, _ -> if (selectedTab == 0) "jodi_week_row" else "panel_week_row" }
                                ) { index, week ->
                                val rowHeight = if (selectedTab == 0) 44.dp else 42.dp
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(rowHeight)
                                        .background(CardBackground),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left Date Range Cell
                                    Column(
                                        modifier = Modifier
                                            .weight(1.45f)
                                            .fillMaxHeight()
                                            .padding(horizontal = 2.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = week.startDate,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = InterFontFamily,
                                                fontSize = 8.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MainText,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = tr("To"),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 7.5.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = SecondaryText,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = week.endDate,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = InterFontFamily,
                                                fontSize = 8.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MainText,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }

                                    week.days.forEach { cell ->
                                        VerticalDivider(
                                            color = WarmDivider,
                                            thickness = 0.8.dp,
                                            modifier = Modifier.fillMaxHeight()
                                        )
                                        if (selectedTab == 0) {
                                            JodiDayCell(
                                                cell = cell,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        } else {
                                            PanelDayCell(
                                                cell = cell,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }

                                if (index != weeklyRows.lastIndex) {
                                    HorizontalDivider(color = WarmDivider, thickness = 0.8.dp)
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

@Composable
private fun ChartHeaderCell(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(vertical = 10.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.5.sp,
                letterSpacing = 0.3.sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun JodiDayCell(
    cell: WeeklyChartCell,
    modifier: Modifier = Modifier
) {
    val textColor = when {
        cell.isPending -> SecondaryText
        cell.isHighlightedRed -> RoseError
        else -> MainText
    }
    Box(
        modifier = modifier.padding(vertical = 12.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cell.jodi,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun PanelDayCell(
    cell: WeeklyChartCell,
    modifier: Modifier = Modifier
) {
    val inkColor = when {
        cell.isPending -> SecondaryText
        cell.isHighlightedRed -> RoseError
        else -> MainText
    }
    val openDigits = cell.openPanna.padEnd(3, '*').take(3)
    val closeDigits = cell.closePanna.padEnd(3, '*').take(3)

    Row(
        modifier = modifier.padding(vertical = 6.dp, horizontal = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Left vertical 3-digit open panna
        Text(
            text = "${openDigits[0]}\n${openDigits[1]}\n${openDigits[2]}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                lineHeight = 9.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = inkColor,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.width(2.dp))

        // Center bold 2-digit jodi
        Text(
            text = cell.jodi,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                fontFeatureSettings = "tnum"
            ),
            color = inkColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(Modifier.width(2.dp))

        // Right vertical 3-digit close panna
        Text(
            text = "${closeDigits[0]}\n${closeDigits[1]}\n${closeDigits[2]}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                lineHeight = 9.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = inkColor,
            textAlign = TextAlign.Center
        )
    }
}

private val chartIsoDateFormat = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
}

private val chartEntryDateFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MMM dd", Locale.US).apply { isLenient = false }
}

private const val MAX_CHART_WEEKS = 18

/** Parses an admin chart date label like "Dec 09" into a calendar day. Returns null for unknown labels. */
private fun parseChartEntryDate(rawLabel: String): Calendar? {
    val label = rawLabel.trim()
    if (label.isBlank()) return null
    return runCatching {
        val format = chartEntryDateFormat.get() ?: return null
        val parsed = format.parse(label) ?: return null
        val day = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = Calendar.getInstance()
        day.set(Calendar.YEAR, now.get(Calendar.YEAR))
        if (day.after(now)) day.add(Calendar.YEAR, -1)
        day
    }.getOrNull()
}

/**
 * Builds the weekly chart from the result rows that the admin panel published for this market.
 * It never generates placeholder results: a day without a published row stays pending.
 */
internal fun buildWeeklyChartRows(market: MarketScheduleItem): List<WeeklyChartRow> {
    return runCatching {
        val isoFmt = chartIsoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val entriesByWeek = java.util.TreeMap<Long, MutableMap<Int, WeeklyChartCell>>()

        market.parsedChartEntries().forEach { entry ->
            val day = parseChartEntryDate(entry.dateLabel) ?: return@forEach
            val dayOfWeek = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0 ... Sunday = 6
            val weekStart = (day.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -dayOfWeek)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val weekCells = entriesByWeek.getOrPut(weekStart.timeInMillis) { mutableMapOf() }
            weekCells[dayOfWeek] = makeCell(entry.openPanna, entry.jodi, entry.closePanna)
        }

        if (entriesByWeek.isEmpty()) return emptyList()

        val pendingCell = WeeklyChartCell(
            openPanna = "***",
            jodi = "**",
            closePanna = "***",
            isHighlightedRed = false,
            isPending = true
        )

        entriesByWeek.entries.toList().takeLast(MAX_CHART_WEEKS).map { (weekStartMillis, weekCells) ->
            val startCal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
            val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
            WeeklyChartRow(
                startDate = formatDateInAppLanguage(startCal.time, "dd MMM"),
                endDate = formatDateInAppLanguage(endCal.time, "dd MMM"),
                days = (0..6).map { weekCells[it] ?: pendingCell }
            )
        }
    }.getOrElse { emptyList() }
}

private fun makeCell(openPanna: String, jodi: String, closePanna: String): WeeklyChartCell {
    val cleanOpen = (openPanna as String?).orEmpty().trim().ifBlank { "***" }
    val cleanJodi = (jodi as String?).orEmpty().trim().ifBlank { "**" }
    val cleanClose = (closePanna as String?).orEmpty().trim().ifBlank { "***" }
    val isPending = cleanJodi.contains('*') || cleanJodi.contains('-')
    val isRed = !isPending && GameModeDirectory.RED_JODIS.contains(cleanJodi)
    return WeeklyChartCell(
        openPanna = cleanOpen,
        jodi = cleanJodi,
        closePanna = cleanClose,
        isHighlightedRed = isRed,
        isPending = isPending
    )
}
