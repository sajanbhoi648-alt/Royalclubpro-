package com.example.ui.screens.notifications

import com.example.ui.components.cinematicBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.i18n.formatDateInAppLanguage
import com.example.ui.i18n.translateDateNames
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPulseDot
import com.example.ui.components.RoyalSkeletonList
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOutline
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.OnPurpleContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.SoftShadowTint
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.NotificationFilter
import com.example.ui.viewmodel.RoyalClubUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.theme.dk
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkCardColor

/** A readable heading for one calendar day of notifications. */
private data class DateHeading(val title: String, val dateText: String)

/**
 * Turns a stored date label ("09/12/2026") into a friendly heading:
 * "Today", "Yesterday" or the weekday name, plus a printed date.
 */
private fun buildDateHeading(raw: String): DateHeading {
    val text = raw.trim()
    if (text.isEmpty()) return DateHeading(tr("Recent updates"), "")

    val parser = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    val parsed = runCatching { parser.parse(text) }.getOrNull()
        ?: return DateHeading(translateDateNames(text), "")

    val keyFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time

    val title = when (keyFormat.format(parsed)) {
        keyFormat.format(Date()) -> tr("Today")
        keyFormat.format(yesterday) -> tr("Yesterday")
        else -> formatDateInAppLanguage(parsed, "EEEE")
    }

    return DateHeading(title = title, dateText = formatDateInAppLanguage(parsed, "dd MMM yyyy"))
}

private fun todayDateText(): String =
    formatDateInAppLanguage(Date(), "dd MMM yyyy")

@Composable
fun NotificationCenterScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onSelectFilter: (NotificationFilter) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit
) {
    val items = uiState.filteredNotifications
    val dark = LocalDarkMode.current
    var selectedNotification by remember { mutableStateOf<NotificationItem?>(null) }

    val sections = remember(items) {
        items.groupBy { it.dateLabel.trim().ifBlank { "Recent updates" } }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.NOTIFICATIONS,
                title = tr("NOTIFICATIONS"),
                subtitle = tr("{0} unread • FCM Sync", uiState.unreadNotificationCount),
                onBack = onBack,
                actions = {
                    if (uiState.notifications.isNotEmpty()) {
                        IconButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("notifications_mark_all_read")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = tr("Mark all as read"),
                                tint = PurpleInk
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = tr("Sync notifications"),
                            tint = PurpleInk
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Animated unread summary banner with today's date
                AnimatedVisibility(
                    visible = uiState.unreadNotificationCount > 0,
                    enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = DarkPurple.copy(alpha = 0.35f),
                                spotColor = DarkPurple.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (dark) Brush.linearGradient(
                                    listOf(
                                        Color(0xFF1B0A3D),
                                        Color(0xFF2A1155),
                                        Color(0xFF3A1270)
                                    )
                                ) else Brush.linearGradient(
                                    listOf(
                                        Color(0xFFFFF1DC),
                                        Color(0xFFFFE6C8),
                                        Color(0xFFFFF4E4)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        BrightGold.copy(alpha = 0.85f),
                                        RoyalGold.copy(alpha = 0.25f),
                                        BrightGold.copy(alpha = 0.85f)
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                RoyalPulseDot(
                                    color = RoyalGold,
                                    ringColor = BrightGold,
                                    dotSize = 9.dp
                                )
                                Column {
                                    Text(
                                        text = if (uiState.unreadNotificationCount == 1) tr("1 unread alert") else tr("{0} unread alerts", uiState.unreadNotificationCount),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = MontserratFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = dk(Color(0xFF3A1270), Color.White),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr("Today • {0}", todayDateText()),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = InterFontFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = dk(Color(0xFF8A5A00), BrightGold.copy(alpha = 0.82f)),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(BrightGold, RoyalGold, BrightGold)
                                        )
                                    )
                                    .clickable(onClick = onMarkAllRead)
                            ) {
                                Text(
                                    text = tr("Mark All Read"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = DarkPurple,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationFilter.entries.forEach { filter ->
                        val selected = uiState.notificationFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = tr(filter.label),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = DarkPurple,
                                containerColor = CardBackground,
                                labelColor = MainText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = if (selected) BrightGold else WarmOutline
                            )
                        )
                    }
                }

                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                    ApiErrorBanner(
                        error = uiState.activeError,
                        onDismiss = onDismissError,
                        onRetry = onRefresh
                    )
                }

                if (items.isEmpty() && uiState.isRefreshing) {
                    RoyalSkeletonList(
                        count = 4,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    )
                } else if (items.isEmpty()) {
                    EmptyNotificationsView(
                        hasOtherItems = uiState.notifications.isNotEmpty(),
                        onShowAll = { onSelectFilter(NotificationFilter.ALL) },
                        onSyncNow = onRefresh
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        sections.forEach { (rawDate, dayItems) ->
                            item(key = "date_header_$rawDate", contentType = "date_header") {
                                DateSectionHeader(
                                    heading = buildDateHeading(rawDate),
                                    totalCount = dayItems.size,
                                    unreadCount = dayItems.count { !it.isRead }
                                )
                            }
                            items(
                                items = dayItems,
                                key = { it.id },
                                contentType = { "notification_card" }
                            ) { notification ->
                                NotificationCard(
                                    item = notification,
                                    onClick = {
                                        onMarkRead(notification.id)
                                        selectedNotification = notification.copy(isRead = true)
                                    }
                                )
                            }
                        }
                        item(key = "notifications_bottom_spacer", contentType = "spacer") {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (selectedNotification != null) {
        val n = selectedNotification!!
        ProModalDialog(
            badge = tr(n.category.label).uppercase(),
            title = trServer(n.title),
            description = tr("Delivered via Royal Club notifications"),
            confirmText = tr("Close"),
            showCancel = false,
            onDismiss = { selectedNotification = null },
            onConfirm = { selectedNotification = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftBackground,
                    border = BorderStroke(1.dp, WarmOutline)
                ) {
                    Text(
                        text = trServer(n.description),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = MainText,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (n.dateLabel.isNotBlank()) {
                        MetaPill(
                            icon = Icons.Outlined.CalendarToday,
                            text = translateDateNames(n.dateLabel),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (n.timeLabel.isNotBlank()) {
                        MetaPill(
                            icon = Icons.Outlined.Schedule,
                            text = n.timeLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSectionHeader(
    heading: DateHeading,
    totalCount: Int,
    unreadCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .testTag("notification_date_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = RoyalGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = tr(heading.title),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                ),
                color = MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (heading.dateText.isNotBlank()) {
                Text(
                    text = tr(heading.dateText),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = if (unreadCount > 0) tr("{0} new / {1}", unreadCount, totalCount) else tr("{0} total", totalCount),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (unreadCount > 0) RoyalGold else SecondaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun MetaPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = SoftBackground,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(160),
        label = "notification_chevron_rotation"
    )
    val (icon, iconBg, iconTint) = when (item.category) {
        NotificationCategory.SECURITY -> Triple(Icons.Outlined.Security, RoseContainer, RoseError)
        NotificationCategory.ANNOUNCEMENT -> Triple(Icons.Outlined.Campaign, GoldContainer, OnGoldContainer)
        NotificationCategory.ACCOUNT -> Triple(Icons.Outlined.ManageAccounts, PurpleContainer, OnPurpleContainer)
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardBrush = if (item.isRead) {
        Brush.verticalGradient(listOf(CardBackground, CardBackground))
    } else {
        Brush.verticalGradient(listOf(dk(Color(0xFFFFFEFB), DarkCardAlt), dk(Color(0xFFFFF7E8), DarkCardColor)))
    }
    val cardBorderBrush = if (item.isRead) {
        Brush.linearGradient(listOf(WarmOutline, WarmOutline))
    } else {
        Brush.linearGradient(
            listOf(
                BrightGold,
                RoyalGold.copy(alpha = 0.35f),
                BrightGold.copy(alpha = 0.9f)
            )
        )
    }
    val timestampText = listOf(translateDateNames(item.dateLabel.trim()), item.timeLabel.trim())
        .filter { it.isNotEmpty() }
        .joinToString("  •  ")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (item.isRead) 2.dp else 8.dp,
                shape = cardShape,
                ambientColor = if (item.isRead) SoftShadowTint else RoyalGold.copy(alpha = 0.45f),
                spotColor = if (item.isRead) SoftShadowTint else RoyalGold.copy(alpha = 0.55f)
            )
            .clip(cardShape)
            .background(cardBrush)
            .border(width = 1.dp, brush = cardBorderBrush, shape = cardShape)
            .clickable(onClick = onClick)
            .testTag("notification_card_${item.id}")
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Accent rail: polished gold for unread, soft line for read.
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        if (item.isRead) {
                            Brush.verticalGradient(listOf(WarmOutline, WarmOutline))
                        } else {
                            Brush.verticalGradient(listOf(BrightGold, RoyalGold, BrightGold))
                        }
                    )
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(iconBg, iconBg.copy(alpha = 0.72f))
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = iconTint.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tr(item.category.label),
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.width(11.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(iconBg, iconBg.copy(alpha = 0.75f))
                                        )
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tr(item.category.label).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp,
                                        fontSize = 9.5.sp
                                    ),
                                    color = iconTint
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedVisibility(
                                    visible = !item.isRead,
                                    enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.6f),
                                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.6f)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RoyalPulseDot(
                                            color = RoyalGold,
                                            ringColor = BrightGold,
                                            dotSize = 7.dp
                                        )
                                        Spacer(Modifier.width(5.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (item.isRead) {
                                                Brush.linearGradient(
                                                    listOf(SoftBackground, SoftBackground)
                                                )
                                            } else {
                                                Brush.linearGradient(
                                                    listOf(BrightGold, RoyalGold)
                                                )
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (item.isRead) WarmOutline else BrightGold.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .padding(horizontal = 9.dp, vertical = 2.5.dp)
                                ) {
                                    Text(
                                        text = if (item.isRead) tr("Read") else tr("Unread"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (item.isRead) FontWeight.Bold else FontWeight.ExtraBold,
                                            letterSpacing = 0.3.sp
                                        ),
                                        color = if (item.isRead) SecondaryText else DarkPurple
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(7.dp))

                        Text(
                            text = trServer(item.title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = if (item.isRead) FontWeight.Bold else FontWeight.ExtraBold,
                                lineHeight = 19.sp
                            ),
                            color = MainText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = trServer(item.description),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.5.sp),
                            color = SecondaryText,
                            maxLines = if (expanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (timestampText.isNotEmpty() || item.description.length > 72) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(WarmOutline)
                    )
                    Spacer(Modifier.height(9.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (timestampText.isNotEmpty()) {
                            MetaPill(
                                icon = Icons.Outlined.Schedule,
                                text = timestampText
                            )
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        if (item.description.length > 72) {
                            Surface(
                                shape = CircleShape,
                                color = PurpleContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { expanded = !expanded }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (expanded) tr("Less") else tr("Expand"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = OnPurpleContainer
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = tr(if (expanded) "Collapse" else "Expand"),
                                        tint = OnPurpleContainer,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .rotate(chevronRotation)
                                    )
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
private fun EmptyNotificationsView(
    hasOtherItems: Boolean,
    onShowAll: () -> Unit,
    onSyncNow: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        RoyalCard(
            modifier = Modifier.widthIn(max = 440.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_notifications),
                    contentDescription = tr("No Notifications"),
                    modifier = Modifier
                        .size(140.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (hasOtherItems) tr("No Matches in This Filter") else tr("You Are All Caught Up"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MainText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (hasOtherItems) {
                        tr("Switch back to All to inspect your remaining club announcements and security alerts.")
                    } else {
                        tr("General club announcements and account-security alerts delivered via Firebase Cloud Messaging will appear here.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                if (hasOtherItems) {
                    RoyalPrimaryButton(text = tr("Show All Notifications"), onClick = onShowAll)
                } else {
                    RoyalPrimaryButton(
                        text = tr("Sync Notifications"),
                        icon = Icons.Rounded.Refresh,
                        onClick = onSyncNow
                    )
                }
            }
        }
    }
}
