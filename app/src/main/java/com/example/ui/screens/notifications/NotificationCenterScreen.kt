package com.example.ui.screens.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.NotificationFilter
import com.example.ui.viewmodel.RoyalClubUiState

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
    var selectedNotification by remember { mutableStateOf<NotificationItem?>(null) }

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                title = "NOTIFICATIONS",
                subtitle = "${uiState.unreadNotificationCount} unread • FCM Sync",
                onBack = onBack,
                actions = {
                    if (uiState.notifications.isNotEmpty()) {
                        IconButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("notifications_mark_all_read")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = "Mark all as read",
                                tint = PrimaryPurple
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync notifications",
                            tint = PrimaryPurple
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainBackground)
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Animated Unread Summary Banner
                AnimatedVisibility(
                    visible = uiState.unreadNotificationCount > 0,
                    enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TickerPeach,
                        border = BorderStroke(1.dp, GoldOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoyalPulseDot(
                                    color = RoyalGold,
                                    ringColor = BrightGold,
                                    dotSize = 9.dp
                                )
                                Text(
                                    text = "${uiState.unreadNotificationCount} unread alert${if (uiState.unreadNotificationCount > 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = DarkPurple
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(RoyalButtonGradient)
                                    .clickable(onClick = onMarkAllRead)
                            ) {
                                Text(
                                    text = "Mark All Read",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = CardBackground,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MagentaGradientEnd,
                                selectedLabelColor = CardBackground,
                                containerColor = CardBackground,
                                labelColor = MainText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = WarmOutline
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

                Spacer(Modifier.height(6.dp))

                if (items.isEmpty()) {
                    EmptyNotificationsView(
                        hasOtherItems = uiState.notifications.isNotEmpty(),
                        onShowAll = { onSelectFilter(NotificationFilter.ALL) },
                        onSyncNow = onRefresh
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(items, key = { _, it -> it.id }) { index, notification ->
                            var cardVisible by remember(notification.id) { mutableStateOf(false) }
                            LaunchedEffect(notification.id) {
                                cardVisible = true
                            }
                            AnimatedVisibility(
                                visible = cardVisible,
                                enter = fadeIn(tween(220, delayMillis = (index * 30).coerceAtMost(180))) +
                                    slideInVertically(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        initialOffsetY = { 24 }
                                    ),
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            ) {
                                NotificationCard(
                                    item = notification,
                                    onClick = {
                                        onMarkRead(notification.id)
                                        selectedNotification = notification.copy(isRead = true)
                                    }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (selectedNotification != null) {
        val n = selectedNotification!!
        ProModalDialog(
            badge = n.category.label.uppercase(),
            title = n.title,
            description = "${n.dateLabel}  •  ${n.timeLabel}",
            confirmText = "Close",
            showCancel = false,
            onDismiss = { selectedNotification = null },
            onConfirm = { selectedNotification = null }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftBackground,
                border = BorderStroke(1.dp, WarmOutline)
            ) {
                Text(
                    text = n.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MainText,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "notification_card_scale"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "notification_chevron_rotation"
    )
    val (icon, iconBg, iconTint) = when (item.category) {
        NotificationCategory.SECURITY -> Triple(Icons.Outlined.Security, RoseContainer, RoseError)
        NotificationCategory.ANNOUNCEMENT -> Triple(Icons.Outlined.Campaign, GoldContainer, DarkPurple)
        NotificationCategory.ACCOUNT -> Triple(Icons.Outlined.ManageAccounts, PurpleContainer, PrimaryPurple)
    }

    val animatedBg by animateColorAsState(
        targetValue = if (item.isRead) CardBackground else SoftBackground,
        animationSpec = tween(260),
        label = "notification_card_bg"
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (item.isRead) WarmOutline else GoldOutline,
        animationSpec = tween(260),
        label = "notification_card_border"
    )

    RoyalCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("notification_card_${item.id}"),
        containerColor = animatedBg,
        borderColor = animatedBorder,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = item.category.label, tint = iconTint, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = iconBg
                    ) {
                        Text(
                            text = item.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = iconTint,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                    dotSize = 8.dp
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (item.isRead) SoftBackground else GoldContainer,
                            border = BorderStroke(1.dp, if (item.isRead) WarmOutline else GoldOutline)
                        ) {
                            Text(
                                text = if (item.isRead) "Read" else "Unread",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.ExtraBold
                                ),
                                color = if (item.isRead) SecondaryText else DarkPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = CinzelFontFamily,
                        fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.ExtraBold
                    ),
                    color = MainText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SoftBackground,
                        border = BorderStroke(1.dp, WarmOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = SecondaryText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${item.dateLabel}  •  ${item.timeLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SecondaryText
                            )
                        }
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
                                    text = if (expanded) "Less" else "Expand",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PrimaryPurple
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    tint = PrimaryPurple,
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
                    contentDescription = "No Notifications",
                    modifier = Modifier
                        .size(140.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (hasOtherItems) "No Matches in This Filter" else "You Are All Caught Up",
                    style = MaterialTheme.typography.titleLarge,
                    color = MainText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (hasOtherItems) {
                        "Switch back to All to inspect your remaining club announcements and security alerts."
                    } else {
                        "General club announcements and account-security alerts delivered via Firebase Cloud Messaging will appear here."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                if (hasOtherItems) {
                    RoyalPrimaryButton(text = "Show All Notifications", onClick = onShowAll)
                } else {
                    RoyalPrimaryButton(
                        text = "Sync Notifications",
                        icon = Icons.Rounded.Refresh,
                        onClick = onSyncNow
                    )
                }
            }
        }
    }
}
