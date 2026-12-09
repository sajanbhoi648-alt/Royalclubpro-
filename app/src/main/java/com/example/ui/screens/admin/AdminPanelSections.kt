package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.AdminAuditEntry
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminProfile
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.NotificationCategory
import com.example.domain.model.PaymentGatewayInput
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.ui.theme.InterFontFamily
import com.example.ui.viewmodel.RoyalClubUiState

private data class KpiSummaryData(
    val label: String,
    val value: String,
    val sub: String,
    val icon: String,
    val tintIndex: Int,
    val routeId: String,
    val routeTitle: String
)

private data class AnkCardData(
    val ank: Int,
    val scheduleCount: Int,
    val labelValue: String
)

@Composable
internal fun AdminDashboardPage(
    uiState: RoyalClubUiState,
    onNavigateRoute: (routeId: String, title: String) -> Unit
) {
    val marketTimes = listOf(
        "Select Market Time",
        "Morning (10:00 AM)",
        "Day (01:30 PM)",
        "Evening (05:00 PM)",
        "Night (09:00 PM)"
    )
    val sessions = listOf("Open", "Close")

    var selectedMarketTime by rememberSaveable { mutableStateOf(marketTimes.first()) }
    var selectedSession by rememberSaveable { mutableStateOf(sessions.first()) }
    var statusBannerText by rememberSaveable { mutableStateOf<String?>(null) }
    var ankRows by remember(uiState.markets, selectedMarketTime, selectedSession) {
        mutableStateOf(computeAnkSummary(uiState.markets, selectedSession))
    }

    val openMarketsCount = remember(uiState.markets) { uiState.markets.count { it.isOpen } }
    val openTicketCount = remember(uiState.supportTickets) { uiState.supportTickets.count { it.status != TicketStatus.RESOLVED } }
    val unreadAlertsCount = remember(uiState.notifications) { uiState.notifications.count { !it.isRead } }

    val kpis = remember(
        uiState.markets.size,
        openMarketsCount,
        uiState.adminUsers.size,
        uiState.announcements.size,
        uiState.supportTickets.size,
        openTicketCount,
        unreadAlertsCount,
        uiState.notifications.size,
        uiState.adminAuditLogs.size
    ) {
        listOf(
            KpiSummaryData("Total Markets", "${uiState.markets.size}", "Active schedules", "📊", 0, "markets-list", "Markets - Markets"),
            KpiSummaryData("Total Users", "${uiState.adminUsers.size}", "Registered members", "👥", 1, "users", "Users"),
            KpiSummaryData("Open Markets", "$openMarketsCount", "Live open status", "🎯", 2, "markets-declare", "Markets - Declare Result"),
            KpiSummaryData("Announcements", "${uiState.announcements.size}", "Published notices", "🏆", 3, "announcements", "App Data - Announcements"),
            KpiSummaryData("Support Tickets", "${uiState.supportTickets.size}", "$openTicketCount open in queue", "💬", 1, "support", "App Data - Support Queue"),
            KpiSummaryData("Unread Alerts", "$unreadAlertsCount", "${uiState.notifications.size} total alerts", "🔔", 2, "notifications", "Notifications"),
            KpiSummaryData("Audit Logs", "${uiState.adminAuditLogs.size}", "Recorded actions", "🛡", 0, "audit", "App Data - Audit Logs"),
            KpiSummaryData("Game Modes", "${GameModeDirectory.GAME_MODES.size}", "Informational modes", "🎮", 3, "game-types", "Game Types")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (statusBannerText != null) {
            item(key = "admin_status_banner", contentType = "status_banner") {
                AdminNoticeBanner(
                    message = statusBannerText!!,
                    isError = false,
                    onDismiss = { statusBannerText = null }
                )
            }
        }

        // .kpi-grid (2 cols on compact, 4 cols on >= 768dp)
        item(key = "admin_kpi_grid", contentType = "kpi_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 700.dp) 4 else 2
                val rows = kpis.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                AdminKpiCard(
                                    label = item.label,
                                    value = item.value,
                                    subtitle = item.sub,
                                    iconEmoji = item.icon,
                                    tintColor = AdminColors.PastelTints[item.tintIndex % AdminColors.PastelTints.size],
                                    onClick = { onNavigateRoute(item.routeId, item.routeTitle) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // .panel-card: Market Time + Session + Get + Ank 0-9 Pastel Grid
        item(key = "admin_ank_panel", contentType = "ank_panel") {
            AdminPanelCard {
                Text(
                    text = "Single Ank 0–9 Informational Summary",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextPrimary
                )
                Spacer(Modifier.height(14.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 600.dp
                    if (sideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdminSelectField(
                                label = "Market Time",
                                selected = selectedMarketTime,
                                options = marketTimes,
                                onSelect = { selectedMarketTime = it },
                                modifier = Modifier.weight(1f)
                            )
                            AdminSelectField(
                                label = "Session",
                                selected = selectedSession,
                                options = sessions,
                                onSelect = { selectedSession = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AdminSelectField(
                                label = "Market Time",
                                selected = selectedMarketTime,
                                options = marketTimes,
                                onSelect = { selectedMarketTime = it }
                            )
                            AdminSelectField(
                                label = "Session",
                                selected = selectedSession,
                                options = sessions,
                                onSelect = { selectedSession = it }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                AdminPrimaryButton(
                    text = "Get",
                    onClick = {
                        ankRows = computeAnkSummary(uiState.markets, selectedSession)
                        val timeLabel = if (selectedMarketTime == "Select Market Time") "All" else selectedMarketTime
                        statusBannerText =
                            "Showing Single Ank 0–9 informational summary for Market Time: $timeLabel, Session: $selectedSession."
                    },
                    modifier = Modifier.testTag("admin_get_ank_button")
                )

                Spacer(Modifier.height(14.dp))

                // .ank-grid (2 cols compact, 3 cols >= 600dp, 5 cols >= 920dp)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = when {
                        maxWidth >= 900.dp -> 5
                        maxWidth >= 560.dp -> 3
                        else -> 2
                    }
                    val grouped = ankRows.chunked(cols)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        grouped.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { card ->
                                    val tint = AdminColors.PastelTints[card.ank % AdminColors.PastelTints.size]
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = tint,
                                        border = BorderStroke(1.dp, AdminColors.Border),
                                        shadowElevation = 1.dp
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Result Hits",
                                                fontSize = 12.sp,
                                                color = AdminColors.TextSecondary
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = card.scheduleCount.toString(),
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AdminColors.TextPrimary
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Session View",
                                                fontSize = 12.sp,
                                                color = AdminColors.TextSecondary
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = card.labelValue,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AdminColors.TextPrimary
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            HorizontalDivider(color = AdminColors.TextPrimary.copy(alpha = 0.08f))
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Ank ${card.ank}",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AdminColors.Primary
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "admin_dash_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

private fun computeAnkSummary(markets: List<MarketScheduleItem>, session: String): List<AnkCardData> {
    val digitCounts = IntArray(10)
    markets.forEach { market ->
        val middle = market.resultDisplay.split("-").getOrNull(1)?.trim().orEmpty()
        val targetChar = if (session == "Open") middle.firstOrNull() else middle.lastOrNull()
        val digit = targetChar?.digitToIntOrNull()
        if (digit != null && digit in 0..9) {
            digitCounts[digit]++
        }
    }
    return (0..9).map { ank ->
        AnkCardData(
            ank = ank,
            scheduleCount = digitCounts[ank],
            labelValue = session
        )
    }
}

@Composable
private fun AdminSelectField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AdminColors.TextSecondary
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = true },
                shape = RoundedCornerShape(6.dp),
                color = AdminColors.BgSurface,
                border = BorderStroke(1.dp, AdminColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selected,
                        fontSize = 14.sp,
                        color = AdminColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select $label",
                        tint = AdminColors.TextSecondary
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 13.5.sp) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun AdminUsersPage(
    users: List<AdminUserRecord>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectUser: (AdminUserRecord) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("All") }
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    val pageSize = 5

    val filtered = remember(users, searchQuery, statusFilter) {
        users.filter { user ->
            val matchesStatus = statusFilter == "All" || user.status.equals(statusFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                user.fullName.contains(searchQuery, ignoreCase = true) ||
                user.id.contains(searchQuery, ignoreCase = true) ||
                user.phone.contains(searchQuery, ignoreCase = true)
            matchesStatus && matchesSearch
        }
    }
    val totalPages = remember(filtered.size) {
        ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val pageItems = remember(filtered, safePage) {
        filtered.drop(safePage * pageSize).take(pageSize)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_users_panel", contentType = "users_directory") {
            AdminPanelCard {
                Text("Users Directory", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(12.dp))
                AdminInputField(
                    value = searchQuery,
                    onValueChange = {
                        onSearchChange(it)
                        currentPage = 0
                    },
                    label = "",
                    placeholder = "Search by name, phone, or member ID...",
                    leadingIcon = Icons.Outlined.Search
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Active", "Suspended").forEach { option ->
                            val selected = statusFilter == option
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    statusFilter = option
                                    currentPage = 0
                                },
                                label = { Text(option, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AdminColors.BgActive,
                                    selectedLabelColor = AdminColors.Primary,
                                    containerColor = AdminColors.BgSubtle,
                                    labelColor = AdminColors.TextSecondary
                                )
                            )
                        }
                    }
                    Text("${filtered.size} users", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextMuted)
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = AdminColors.Border)

                if (pageItems.isEmpty()) {
                    Text(
                        text = "No users match this filter.",
                        fontSize = 13.sp,
                        color = AdminColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                } else {
                    pageItems.forEachIndexed { idx, user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUser(user) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AdminColors.BgActive),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                                    color = AdminColors.Primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextPrimary)
                                Text("${user.id} • ${user.phone}", fontSize = 11.5.sp, color = AdminColors.TextMuted)
                                Text("${user.tier} • ${user.lastActive}", fontSize = 11.sp, color = AdminColors.Primary)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminBadge(
                                    text = user.status,
                                    tone = if (user.status == "Active") AdminBadgeTone.MINT else AdminBadgeTone.ROSE
                                )
                                AdminSmallActionButton(
                                    text = if (user.status == "Active") "Suspend" else "Activate",
                                    isDanger = user.status == "Active",
                                    onClick = { onSelectUser(user) }
                                )
                            }
                        }
                        if (idx != pageItems.lastIndex) HorizontalDivider(color = AdminColors.Border)
                    }
                }

                if (filtered.size > pageSize) {
                    HorizontalDivider(color = AdminColors.Border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Page ${safePage + 1} of $totalPages", fontSize = 12.5.sp, color = AdminColors.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminSmallActionButton("Prev", onClick = { if (safePage > 0) currentPage = safePage - 1 })
                            AdminSmallActionButton("Next", onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 })
                        }
                    }
                }
            }
        }
        item(key = "admin_users_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminMarketsPage(
    title: String,
    markets: List<MarketScheduleItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onEditMarket: (MarketScheduleItem) -> Unit
) {
    val filtered = remember(markets, searchQuery) {
        markets.filter {
            searchQuery.isBlank() || it.marketName.contains(searchQuery, ignoreCase = true)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_markets_search", contentType = "search_header") {
            AdminPanelCard {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                AdminInputField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    label = "",
                    placeholder = "Search markets...",
                    leadingIcon = Icons.Outlined.Search
                )
            }
        }
        items(
            items = filtered,
            key = { it.id },
            contentType = { "admin_market_card" }
        ) { market ->
            AdminPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(market.marketName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                        Text("${market.openTime} – ${market.closeTime}", fontSize = 12.sp, color = AdminColors.TextMuted)
                        Text(
                            text = market.resultDisplay,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = InterFontFamily,
                            color = AdminColors.Primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminBadge(
                            text = if (market.isOpen) "OPEN" else "CLOSED",
                            tone = if (market.isOpen) AdminBadgeTone.MINT else AdminBadgeTone.ROSE
                        )
                        AdminSmallActionButton(text = "Edit Result", onClick = { onEditMarket(market) })
                    }
                }
            }
        }
        item(key = "admin_markets_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminGameTypesPage() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "admin_gametypes_header", contentType = "header") {
            AdminPanelCard {
                Text("Game Types Directory (18 Modes)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Informational catalog of the 18 Royal Club Pro game modes.",
                    fontSize = 12.5.sp,
                    color = AdminColors.TextMuted
                )
            }
        }
        items(
            items = GameModeDirectory.GAME_MODES,
            key = { it.index },
            contentType = { "admin_gametype_card" }
        ) { mode ->
            AdminPanelCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mode.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                        Text(mode.subtitle, fontSize = 12.sp, color = AdminColors.TextSecondary)
                        Text(mode.formatExample, fontSize = 11.5.sp, color = AdminColors.TextMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    AdminBadge(text = mode.category.label, tone = AdminBadgeTone.BLUE)
                }
            }
        }
        item(key = "admin_gametypes_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminAnnouncementsPage(
    uiState: RoyalClubUiState,
    onOpenAddDialog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_ann_header", contentType = "header") {
            AdminPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Announcements", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                        Text("Manage Home ticker & notice feed", fontSize = 12.5.sp, color = AdminColors.TextMuted)
                    }
                    AdminPrimaryButton(text = "New Notice", icon = Icons.Outlined.Add, onClick = onOpenAddDialog)
                }
            }
        }
        items(
            items = uiState.announcements,
            key = { it.id },
            contentType = { "admin_announcement_card" }
        ) { ann ->
            AdminPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ann.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                        Text(ann.summary, fontSize = 13.sp, color = AdminColors.TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    AdminBadge(
                        text = ann.badge,
                        tone = if (ann.isPinned) AdminBadgeTone.AMBER else AdminBadgeTone.BLUE
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(ann.timestamp, fontSize = 11.5.sp, color = AdminColors.TextMuted)
            }
        }
        item(key = "admin_ann_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminNotificationsPage(
    uiState: RoyalClubUiState,
    onBroadcast: (String, String, NotificationCategory) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(NotificationCategory.ANNOUNCEMENT) }
    val recentNotifications = remember(uiState.notifications) { uiState.notifications.take(8) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_notif_composer", contentType = "composer") {
            AdminPanelCard {
                Text("Broadcast Notification", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationCategory.entries.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.BgActive,
                                selectedLabelColor = AdminColors.Primary,
                                containerColor = AdminColors.BgSubtle,
                                labelColor = AdminColors.TextSecondary
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                AdminInputField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "Notification title")
                Spacer(Modifier.height(10.dp))
                AdminInputField(
                    value = body,
                    onValueChange = { body = it },
                    label = "Message",
                    placeholder = "Enter notification message...",
                    singleLine = false,
                    minLines = 3
                )
                Spacer(Modifier.height(14.dp))
                AdminPrimaryButton(
                    text = "Send Notification",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    fullWidth = true,
                    onClick = {
                        onBroadcast(title, body, category)
                        if (title.isNotBlank() && body.isNotBlank()) {
                            title = ""
                            body = ""
                        }
                    }
                )
            }
        }
        items(
            items = recentNotifications,
            key = { it.id },
            contentType = { "admin_notification_card" }
        ) { item ->
            AdminPanelCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    AdminBadge(
                        text = item.category.label,
                        tone = if (item.category == NotificationCategory.SECURITY) AdminBadgeTone.ROSE else AdminBadgeTone.BLUE
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(item.description, fontSize = 12.5.sp, color = AdminColors.TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text("${item.dateLabel} • ${item.timeLabel}", fontSize = 11.sp, color = AdminColors.TextMuted)
            }
        }
        item(key = "admin_notif_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminSupportPage(
    tickets: List<SupportTicket>,
    onSelectTicket: (SupportTicket) -> Unit,
    onReplyToTicket: (ticketId: String, reply: String) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("All") }
    val filtered = remember(tickets, statusFilter) {
        tickets.filter { t ->
            statusFilter == "All" || t.status.label.equals(statusFilter, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_support_filters", contentType = "filter_chips") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Open", "In Review", "Resolved").forEach { option ->
                    val selected = statusFilter == option
                    FilterChip(
                        selected = selected,
                        onClick = { statusFilter = option },
                        label = { Text(option, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminColors.BgActive,
                            selectedLabelColor = AdminColors.Primary,
                            containerColor = AdminColors.BgSurface,
                            labelColor = AdminColors.TextSecondary
                        )
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item(key = "admin_support_empty", contentType = "empty_state") {
                AdminPanelCard {
                    Text("No support tickets match this filter.", fontSize = 13.sp, color = AdminColors.TextMuted)
                }
            }
        } else {
            items(
                items = filtered,
                key = { it.id },
                contentType = { "admin_support_card" }
            ) { ticket ->
                var replyDraft by rememberSaveable(ticket.id) { mutableStateOf(ticket.adminReply) }
                AdminPanelCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ticket.id, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = InterFontFamily, color = AdminColors.Primary)
                            Text(ticket.subject, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminBadge(
                                text = ticket.priority.label,
                                tone = when (ticket.priority) {
                                    TicketPriority.URGENT -> AdminBadgeTone.ROSE
                                    TicketPriority.HIGH -> AdminBadgeTone.AMBER
                                    TicketPriority.NORMAL -> AdminBadgeTone.BLUE
                                }
                            )
                            AdminBadge(
                                text = ticket.status.label,
                                tone = when (ticket.status) {
                                    TicketStatus.OPEN -> AdminBadgeTone.AMBER
                                    TicketStatus.IN_REVIEW -> AdminBadgeTone.BLUE
                                    TicketStatus.RESOLVED -> AdminBadgeTone.MINT
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AdminColors.BgSubtle,
                        border = BorderStroke(1.dp, AdminColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ticket.message, fontSize = 13.sp, color = AdminColors.TextPrimary)
                            if (ticket.adminReply.isNotBlank()) {
                                Text("Admin Reply: ${ticket.adminReply}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.MintText)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AdminInputField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = "",
                        placeholder = "Write an admin reply...",
                        singleLine = false,
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${ticket.category.label} • ${ticket.createdAt}", fontSize = 11.5.sp, color = AdminColors.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminSmallActionButton("Advance Status", onClick = { onSelectTicket(ticket) })
                            AdminSmallActionButton("Save Reply", onClick = { onReplyToTicket(ticket.id, replyDraft) })
                        }
                    }
                }
            }
        }
        item(key = "admin_support_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminSettingsPage(
    uiState: RoyalClubUiState,
    onToggleSimulatedOffline: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_settings_card", contentType = "settings_card") {
            AdminPanelCard {
                Text("Service Settings", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                AdminNoticeBanner(
                    message = if (uiState.backendConfigured) {
                        "Backend Endpoint Configured: ${RoyalClubApiConfig.BASE_URL}"
                    } else {
                        "Authentication server URL is not configured."
                    }
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.BgSubtle,
                    border = BorderStroke(1.dp, AdminColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("FCM Token", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextSecondary)
                        Text(uiState.preferences.fcmTokenPreview, fontSize = 12.sp, fontFamily = InterFontFamily, color = AdminColors.TextPrimary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.BgSubtle,
                    border = BorderStroke(1.dp, AdminColors.BorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Simulate Offline State", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextPrimary)
                        Switch(
                            checked = uiState.simulatedOfflineMode,
                            onCheckedChange = onToggleSimulatedOffline,
                            colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.Primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminAuditPage(
    logs: List<AdminAuditEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit
) {
    val filtered = remember(logs, searchQuery) {
        logs.filter {
            searchQuery.isBlank() ||
                it.action.contains(searchQuery, ignoreCase = true) ||
                it.target.contains(searchQuery, ignoreCase = true) ||
                it.actor.contains(searchQuery, ignoreCase = true)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_audit_search", contentType = "search_header") {
            AdminPanelCard {
                AdminInputField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    label = "",
                    placeholder = "Search audit logs...",
                    leadingIcon = Icons.Outlined.Search
                )
            }
        }
        items(
            items = filtered,
            key = { it.id },
            contentType = { "admin_audit_card" }
        ) { log ->
            AdminPanelCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminBadge(text = log.id, tone = AdminBadgeTone.BLUE)
                    Text(log.timestamp, fontSize = 11.5.sp, color = AdminColors.TextMuted)
                }
                Spacer(Modifier.height(6.dp))
                Text("${log.actor}: ${log.action}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Text("Target: ${log.target}", fontSize = 12.sp, color = AdminColors.TextSecondary)
            }
        }
        item(key = "admin_audit_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun AdminProfilePage(
    adminProfile: AdminProfile?,
    backendConfigured: Boolean,
    onAdminSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminPanelCard {
                Text("Admin Profile", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.BgSubtle,
                    border = BorderStroke(1.dp, AdminColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Name: ${adminProfile?.fullName ?: "Operations Admin"}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextPrimary)
                        Text("Email / ID: ${adminProfile?.email ?: "Unassigned"}", fontSize = 13.sp, color = AdminColors.Primary)
                        Text("Role: ${adminProfile?.roleLabel ?: "Operations Admin"}", fontSize = 12.5.sp, color = AdminColors.TextSecondary)
                        Text(
                            text = "Session: ${if (backendConfigured) "Live Server Authorized" else "Server URL Required"}",
                            fontSize = 12.5.sp,
                            color = if (backendConfigured) AdminColors.MintText else AdminColors.AmberText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onAdminSignOut)
                        .testTag("admin_logout_button"),
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.RoseButtonBg,
                    border = BorderStroke(1.dp, AdminColors.RoseBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = AdminColors.RoseText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Logout", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.RoseText)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminGenericSectionPage(
    title: String,
    onReturnToDashboard: () -> Unit
) {
    AdminPanelCard {
        Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Connect this \"$title\" view to your backend endpoint (${RoyalClubApiConfig.BASE_URL.ifBlank { "/api/..." }}).",
            fontSize = 14.sp,
            color = AdminColors.TextSecondary,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(14.dp))
        AdminOutlineButton(text = "Back to Dashboard", onClick = onReturnToDashboard)
    }
}

/**
 * Admin > Payment Gateway.
 * Lets the admin connect any UPI merchant account (UPI ID, or a Razorpay /
 * Cashfree merchant with API keys) that members pay into.
 */
@Composable
internal fun AdminPaymentGatewayPage(
    gateways: List<AdminPaymentGateway>,
    onLoad: () -> Unit,
    onConnect: (PaymentGatewayInput) -> Unit,
    onToggleActive: (AdminPaymentGateway, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var label by rememberSaveable { mutableStateOf("") }
    var provider by rememberSaveable { mutableStateOf("UPI_STATIC") }
    var merchantName by rememberSaveable { mutableStateOf("") }
    var upiId by rememberSaveable { mutableStateOf("") }
    var keyId by rememberSaveable { mutableStateOf("") }
    var keySecret by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableStateOf(true) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { onLoad() }

    val needsKeys = provider != "UPI_STATIC"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pg_intro", contentType = "pg_intro") {
            AdminPanelCard {
                Text(
                    "UPI Payment Gateway",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                AdminNoticeBanner(
                    message = "Connect the merchant account that receives member deposits. " +
                        "Members pay the exact amount to this UPI ID, and the wallet is credited " +
                        "after the merchant account confirms the payment."
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Connected merchants: ${gateways.size}",
                    fontSize = 12.5.sp,
                    color = AdminColors.TextSecondary
                )
            }
        }

        item(key = "pg_form", contentType = "pg_form") {
            AdminPanelCard {
                Text(
                    "Connect Merchant Account",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextPrimary
                )
                Spacer(Modifier.height(12.dp))

                if (localError != null) {
                    AdminNoticeBanner(message = localError!!, isError = true)
                    Spacer(Modifier.height(10.dp))
                }

                Text("Provider", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AdminColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "UPI_STATIC" to "UPI ID",
                        "PAYTM" to "Paytm",
                        "RAZORPAY" to "Razorpay",
                        "CASHFREE" to "Cashfree"
                    )
                        .forEach { (value, title) ->
                            FilterChip(
                                selected = provider == value,
                                onClick = { provider = value },
                                label = { Text(title, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AdminColors.BgActive,
                                    selectedLabelColor = AdminColors.Primary
                                )
                            )
                        }
                }
                Spacer(Modifier.height(12.dp))

                AdminInputField(
                    value = label,
                    onValueChange = { label = it; localError = null },
                    label = "Gateway name",
                    placeholder = "Main Merchant UPI"
                )
                Spacer(Modifier.height(10.dp))
                AdminInputField(
                    value = merchantName,
                    onValueChange = { merchantName = it },
                    label = "Merchant display name",
                    placeholder = "ROYAL CLUB PRO"
                )
                Spacer(Modifier.height(10.dp))
                AdminInputField(
                    value = upiId,
                    onValueChange = { upiId = it.trim(); localError = null },
                    label = "Merchant UPI ID",
                    placeholder = "merchant@bank"
                )

                if (needsKeys) {
                    Spacer(Modifier.height(10.dp))
                    AdminInputField(
                        value = keyId,
                        onValueChange = { keyId = it.trim() },
                        label = when (provider) {
                            "RAZORPAY" -> "Razorpay Key ID"
                            "PAYTM" -> "Paytm MID"
                            else -> "Cashfree App ID"
                        },
                        placeholder = if (provider == "PAYTM") "MID, e.g. INTEGR7769XXXXXX9383" else "key id / app id"
                    )
                    Spacer(Modifier.height(10.dp))
                    AdminInputField(
                        value = keySecret,
                        onValueChange = { keySecret = it.trim() },
                        label = when (provider) {
                            "RAZORPAY" -> "Razorpay Key Secret"
                            "PAYTM" -> "Paytm Merchant Key"
                            else -> "Cashfree Secret Key"
                        },
                        placeholder = if (provider == "PAYTM") "16-character merchant key" else "secret"
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Accept deposits on this account",
                        fontSize = 13.sp,
                        color = AdminColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.Primary)
                    )
                }

                Spacer(Modifier.height(14.dp))
                AdminPrimaryButton(
                    text = "CONNECT MERCHANT",
                    fullWidth = true,
                    onClick = {
                        val cleanLabel = label.trim()
                        val cleanUpi = upiId.trim()
                        when {
                            cleanLabel.length < 2 -> localError = "Enter a gateway name."
                            !Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z]{2,64}$").matches(cleanUpi) ->
                                localError = "Enter a valid merchant UPI ID, for example merchant@bank."
                            needsKeys && keyId.isBlank() -> localError = "Enter the provider key ID."
                            needsKeys && keySecret.isBlank() -> localError = "Enter the provider key secret."
                            else -> {
                                onConnect(
                                    PaymentGatewayInput(
                                        label = cleanLabel,
                                        provider = provider,
                                        merchantName = merchantName.trim(),
                                        upiId = cleanUpi,
                                        keyId = keyId.trim(),
                                        keySecret = keySecret.trim(),
                                        isActive = active
                                    )
                                )
                                label = ""
                                merchantName = ""
                                upiId = ""
                                keyId = ""
                                keySecret = ""
                                active = true
                                localError = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_connect_merchant_button")
                )
            }
        }

        if (gateways.isEmpty()) {
            item(key = "pg_empty", contentType = "pg_empty") {
                AdminPanelCard {
                    Text(
                        "No merchant account is connected yet.",
                        fontSize = 13.sp,
                        color = AdminColors.TextSecondary
                    )
                }
            }
        } else {
            items(
                items = gateways,
                key = { it.id },
                contentType = { "pg_row" }
            ) { gateway ->
                AdminPanelCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                gateway.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AdminColors.TextPrimary
                            )
                            Text(
                                "${gateway.provider} • ${gateway.upiId}",
                                fontSize = 12.sp,
                                color = AdminColors.TextSecondary
                            )
                            if (gateway.merchantName.isNotBlank()) {
                                Text(
                                    gateway.merchantName,
                                    fontSize = 12.sp,
                                    color = AdminColors.TextMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            AdminBadge(
                                text = if (gateway.isActive) "ACTIVE" else "OFF",
                                tone = if (gateway.isActive) AdminBadgeTone.MINT else AdminBadgeTone.NEUTRAL
                            )
                            Spacer(Modifier.height(6.dp))
                            Switch(
                                checked = gateway.isActive,
                                onCheckedChange = { onToggleActive(gateway, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.Primary)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AdminOutlineButton(
                        text = "Remove",
                        fullWidth = true,
                        onClick = { onDelete(gateway.id) }
                    )
                }
            }
        }

        item(key = "pg_spacer", contentType = "spacer") { Spacer(Modifier.height(24.dp)) }
    }
}
