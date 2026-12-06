package com.example.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Security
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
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
                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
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
                                selectedContainerColor = PrimaryPurple,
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

                Spacer(Modifier.height(8.dp))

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
                        items(items, key = { it.id }) { notification ->
                            NotificationCard(
                                item = notification,
                                onClick = {
                                    onMarkRead(notification.id)
                                    selectedNotification = notification.copy(isRead = true)
                                }
                            )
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
    val (icon, iconBg, iconTint) = when (item.category) {
        NotificationCategory.SECURITY -> Triple(Icons.Outlined.Security, RoseContainer, RoseError)
        NotificationCategory.ANNOUNCEMENT -> Triple(Icons.Outlined.Campaign, GoldContainer, DarkPurple)
        NotificationCategory.ACCOUNT -> Triple(Icons.Outlined.ManageAccounts, PurpleContainer, PrimaryPurple)
    }

    RoyalCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("notification_card_${item.id}"),
        containerColor = if (item.isRead) CardBackground else SoftBackground,
        borderColor = if (item.isRead) WarmOutline else PrimaryPurple.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp)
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
                        if (!item.isRead) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = if (item.isRead) "Read" else "Unread",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isRead) SecondaryText else PrimaryPurple,
                            fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold
                    ),
                    color = MainText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${item.dateLabel}  •  ${item.timeLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = SecondaryText
                )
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
