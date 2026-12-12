package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.AuthInputFill
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.DrawerActivePeach
import com.example.ui.theme.DrawerPeach
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainText
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen

@Composable
fun RoyalVipDrawerContent(
    walletDisplay: String,
    unreadCount: Int,
    activeRoute: AppRoute?,
    isAdminAuthenticated: Boolean,
    memberName: String = "",
    memberPhone: String = "",
    onCloseDrawer: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onOpenCharts: () -> Unit = { onNavigate(AppRoute.MarketResultsRoute) },
    onCheckAppUpdate: () -> Unit,
    onInviteFriends: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val resolvedName = memberName.ifBlank { "Member" }
    val resolvedPhone = memberPhone.ifBlank { "Verified Account" }

    ModalDrawerSheet(
        drawerContainerColor = DrawerPeach
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DrawerPeach)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Official brand crest at the top of the drawer.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RcpLogoBadge(size = 38.dp)
                Column {
                    Text(
                        text = "ROYAL CLUB PRO",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = DarkPurple
                    )
                    Text(
                        text = "PREMIUM MEMBER CLUB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp
                        ),
                        color = SecondaryText
                    )
                }
            }

            // Top White Rounded Profile Header Card with Peach-bordered Circular User Icon
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, WarmOutline),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigate(AppRoute.ProfileRoute) }
                    .testTag("drawer_profile_header")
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
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DrawerPeach.copy(alpha = 0.35f))
                            .border(2.dp, DrawerActivePeach, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Member Profile",
                            tint = DarkPurple,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            ),
                            color = MainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = resolvedPhone,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Scrollable Drawer Menu Items
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Home,
                    label = "Home",
                    selected = activeRoute == AppRoute.DashboardRoute,
                    onClick = { onNavigate(AppRoute.DashboardRoute) },
                    testTag = "drawer_home_markets"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.ConfirmationNumber,
                    label = "My Bids",
                    selected = activeRoute == AppRoute.MyBidsRoute,
                    onClick = { onNavigate(AppRoute.MyBidsRoute) },
                    testTag = "drawer_my_bids"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Book,
                    label = "Passbook",
                    selected = activeRoute == AppRoute.PassbookRoute,
                    onClick = { onNavigate(AppRoute.PassbookRoute) },
                    testTag = "drawer_passbook"
                )
                DrawerPeachMenuRow(
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    label = "Chat",
                    selected = activeRoute == AppRoute.SupportRoute,
                    onClick = { onNavigate(AppRoute.SupportRoute) },
                    testTag = "drawer_support_center"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "AI Assistant",
                    selected = activeRoute == AppRoute.AiAssistantRoute,
                    onClick = { onNavigate(AppRoute.AiAssistantRoute) },
                    testTag = "drawer_ai_assistant"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    label = "Funds",
                    trailingText = walletDisplay,
                    selected = activeRoute == AppRoute.AddFundsRoute,
                    onClick = { onNavigate(AppRoute.AddFundsRoute) },
                    testTag = "drawer_add_funds"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Campaign,
                    label = "Notice Board / Rules",
                    selected = activeRoute == AppRoute.AnnouncementsRoute,
                    onClick = { onNavigate(AppRoute.AnnouncementsRoute) },
                    testTag = "drawer_notice_board"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.EmojiEvents,
                    label = "Game Rates",
                    selected = activeRoute == AppRoute.GameRatesRoute,
                    onClick = { onNavigate(AppRoute.GameRatesRoute) },
                    testTag = "drawer_game_rates"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Schedule,
                    label = "Game Timing",
                    selected = activeRoute == AppRoute.GameTimingRoute,
                    onClick = { onNavigate(AppRoute.GameTimingRoute) },
                    testTag = "drawer_game_timing"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.BarChart,
                    label = "Charts",
                    selected = activeRoute == AppRoute.MarketResultsRoute,
                    onClick = onOpenCharts,
                    testTag = "drawer_market_results"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Lock,
                    label = "Change Password",
                    selected = false,
                    onClick = { onNavigate(AppRoute.MpinRoute(isSetupMode = true)) },
                    testTag = "drawer_app_lock"
                )
                DrawerPeachMenuRow(
                    icon = Icons.Outlined.Share,
                    label = "Share Application",
                    selected = false,
                    onClick = onInviteFriends,
                    testTag = "drawer_invite_friends"
                )
                DrawerPeachMenuRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    label = "Logout",
                    selected = false,
                    onClick = onSignOut,
                    testTag = "drawer_sign_out"
                )
            }

            // Light Gray Bottom Bar with WhatsApp Support Icon
            Surface(
                color = AuthInputFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onCloseDrawer()
                        launchExternalUrl(
                            context = context,
                            url = "https://wa.me/919172264511?text=Hello%20Royal%20Club%20Pro%20Support",
                            onFallback = { onNavigate(AppRoute.SupportRoute) }
                        )
                    }
                    .testTag("drawer_whatsapp_support")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(WhatsAppGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = "WhatsApp Support",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WhatsApp Support",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "+91 9172264511",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerPeachMenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    trailingText: String? = null,
    badgeText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DrawerActivePeach else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) NavyGradientStart else MainText,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                ),
                color = if (selected) NavyGradientStart else MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DarkPurple,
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
