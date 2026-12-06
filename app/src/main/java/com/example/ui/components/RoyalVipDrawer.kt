package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmOutline

@Composable
fun RoyalVipDrawerContent(
    walletDisplay: String,
    unreadCount: Int,
    activeRoute: AppRoute?,
    isAdminAuthenticated: Boolean,
    onCloseDrawer: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onInviteFriends: () -> Unit,
    onSignOut: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MainBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Top Royal Purple VIP Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(PrimaryPurple, DarkPurple))
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        RoyalVipSquareEmblem(size = 40.dp)
                        Column {
                            Text(
                                text = "ROYAL CLUB PRO",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "VIP MEMBER SUITE • v1.0.0-debug",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = BrightGold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCloseDrawer)
                            .testTag("drawer_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✕", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onNavigate(AppRoute.AddFundsRoute) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Wallet: $walletDisplay",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerSectionHeading("OVERVIEW")

                DrawerVipCardItem(
                    icon = Icons.Outlined.Home,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Home Markets",
                    subtitle = "Live markets & quick actions",
                    selected = activeRoute == AppRoute.DashboardRoute,
                    onClick = { onNavigate(AppRoute.DashboardRoute) },
                    testTag = "drawer_home_markets"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    iconBg = AmberContainer,
                    iconTint = AmberWarning,
                    title = "Add Funds",
                    subtitle = "Instant wallet top-up",
                    selected = activeRoute == AppRoute.AddFundsRoute,
                    onClick = { onNavigate(AppRoute.AddFundsRoute) },
                    testTag = "drawer_add_funds"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.AccountBalance,
                    iconBg = EmeraldContainer,
                    iconTint = EmeraldSuccess,
                    title = "Withdrawals",
                    subtitle = "Request payout & status",
                    selected = activeRoute == AppRoute.WithdrawalRoute,
                    onClick = { onNavigate(AppRoute.WithdrawalRoute) },
                    testTag = "drawer_withdrawals"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Book,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Passbook",
                    subtitle = "Transaction & refund ledger",
                    selected = activeRoute == AppRoute.PassbookRoute,
                    onClick = { onNavigate(AppRoute.PassbookRoute) },
                    testTag = "drawer_passbook"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.ConfirmationNumber,
                    iconBg = AmberContainer,
                    iconTint = AmberWarning,
                    title = "My Bids",
                    subtitle = "Placed bids & results",
                    selected = activeRoute == AppRoute.MyBidsRoute,
                    onClick = { onNavigate(AppRoute.MyBidsRoute) },
                    testTag = "drawer_my_bids"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.BarChart,
                    iconBg = EmeraldContainer,
                    iconTint = EmeraldSuccess,
                    title = "Market Results",
                    subtitle = "Daily Open, Jodi & Close board",
                    selected = activeRoute == AppRoute.MarketResultsRoute,
                    onClick = { onNavigate(AppRoute.MarketResultsRoute) },
                    testTag = "drawer_market_results"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Schedule,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Game Timing",
                    subtitle = "Open & close market schedule",
                    selected = activeRoute == AppRoute.GameTimingRoute,
                    onClick = { onNavigate(AppRoute.GameTimingRoute) },
                    testTag = "drawer_game_timing"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Campaign,
                    iconBg = RoseContainer,
                    iconTint = RoseError,
                    title = "Notice Board",
                    subtitle = "Updates & published market results",
                    selected = activeRoute == AppRoute.AnnouncementsRoute,
                    onClick = { onNavigate(AppRoute.AnnouncementsRoute) },
                    testTag = "drawer_notice_board"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.EmojiEvents,
                    iconBg = AmberContainer,
                    iconTint = AmberWarning,
                    title = "Game Rates",
                    subtitle = "Payout charts & modes",
                    selected = activeRoute == AppRoute.GameRatesRoute,
                    onClick = { onNavigate(AppRoute.GameRatesRoute) },
                    testTag = "drawer_game_rates"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.SystemUpdate,
                    iconBg = EmeraldContainer,
                    iconTint = EmeraldSuccess,
                    title = "App Update",
                    subtitle = "Check latest version (v1.0.0-debug)",
                    onClick = onCheckAppUpdate,
                    testTag = "drawer_app_update"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.SupportAgent,
                    iconBg = EmeraldContainer,
                    iconTint = EmeraldSuccess,
                    title = "Support Center",
                    subtitle = "WhatsApp chat & help desk",
                    selected = activeRoute == AppRoute.SupportRoute,
                    onClick = { onNavigate(AppRoute.SupportRoute) },
                    testTag = "drawer_support_center"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Share,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Invite Friends",
                    subtitle = "Share app link with friends",
                    onClick = onInviteFriends,
                    testTag = "drawer_invite_friends"
                )

                Spacer(Modifier.height(6.dp))
                DrawerSectionHeading("ACCOUNT & SECURITY")

                DrawerVipCardItem(
                    icon = Icons.Outlined.Person,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "User Profile",
                    subtitle = "View member account details",
                    selected = activeRoute == AppRoute.ProfileRoute,
                    onClick = { onNavigate(AppRoute.ProfileRoute) },
                    testTag = "drawer_user_profile"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Notifications,
                    iconBg = AmberContainer,
                    iconTint = AmberWarning,
                    title = "Notifications",
                    subtitle = "Updates, alerts & announcements",
                    badgeText = if (unreadCount > 0) unreadCount.toString() else null,
                    selected = activeRoute == AppRoute.NotificationsRoute,
                    onClick = { onNavigate(AppRoute.NotificationsRoute) },
                    testTag = "drawer_notifications"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Lock,
                    iconBg = RoseContainer,
                    iconTint = RoseError,
                    title = "App Lock",
                    subtitle = "MPIN & fingerprint security",
                    onClick = { onNavigate(AppRoute.MpinRoute(isSetupMode = true)) },
                    testTag = "drawer_app_lock"
                )
                DrawerVipCardItem(
                    icon = Icons.Outlined.Settings,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Settings",
                    subtitle = "Language & app preferences",
                    selected = activeRoute == AppRoute.SettingsRoute,
                    onClick = { onNavigate(AppRoute.SettingsRoute) },
                    testTag = "drawer_settings"
                )

                Spacer(Modifier.height(6.dp))
                DrawerSectionHeading("ADMIN & GOVERNANCE")

                DrawerVipCardItem(
                    icon = Icons.Outlined.AdminPanelSettings,
                    iconBg = PurpleContainer,
                    iconTint = PrimaryPurple,
                    title = "Admin Console",
                    subtitle = "RoyalClub management desk",
                    onClick = {
                        onNavigate(if (isAdminAuthenticated) AppRoute.AdminPanelRoute else AppRoute.AdminLoginRoute)
                    },
                    testTag = "drawer_admin_console"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoseContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSignOut)
                        .testTag("drawer_sign_out")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = RoseError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sign Out",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = RoseError
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DrawerSectionHeading(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = SecondaryText,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerVipCardItem(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PurpleContainer else CardBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) PrimaryPurple.copy(alpha = 0.4f) else WarmOutline
        ),
        shadowElevation = if (selected) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) PrimaryPurple else iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) Color.White else iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = if (selected) PrimaryPurple else MainText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(shape = CircleShape, color = BrightGold) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DarkPurple,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (selected) PrimaryPurple else SecondaryText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
