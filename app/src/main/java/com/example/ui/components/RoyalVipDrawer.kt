package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

// Side menu reads the Home theme only, so it matches the Home screen.
private val MenuBase = HomeBrandMid
private val MenuBaseDeep = HomeBrandDeep
private val MenuBaseMid = HomeBrandMid
private val MenuRowInk = HomeInk
private val MenuRowMuted = HomeMutedInk
private val MenuLogoutRed = HomeClosedRed
private val MenuSheetWhite = Color.White

private val MenuHeaderBrush = HomePeachWash
private val MenuBannerBrush = HomePeachWash

/**
 * Slide-out side menu for ROYAL CLUB PRO.
 * Top bar + member banner use the app base colour, the list is white.
 */
@Composable
fun RoyalVipDrawerContent(
    walletDisplay: String = "",
    unreadCount: Int = 0,
    activeRoute: AppRoute? = null,
    isAdminAuthenticated: Boolean = false,
    memberName: String = "",
    memberPhone: String = "",
    darkModeEnabled: Boolean = false,
    versionName: String = "",
    onCloseDrawer: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onOpenCharts: () -> Unit = { onNavigate(AppRoute.MarketResultsRoute) },
    onCheckAppUpdate: () -> Unit = {},
    onInviteFriends: () -> Unit = {},
    onShareApp: () -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val resolvedName = memberName.ifBlank { "Royal Member" }
    val resolvedPhone = memberPhone.ifBlank { "Signed in" }
    val initials = initialsOf(resolvedName)

    ModalDrawerSheet(
        drawerContainerColor = MenuSheetWhite,
        modifier = Modifier
            .widthIn(max = 316.dp)
            .fillMaxWidth(0.88f),
        drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MenuSheetWhite)
                .navigationBarsPadding()
        ) {
            // ---- Top bar + member banner (base colour) ----------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MenuHeaderBrush)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(HomeActionGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            color = Color.White
                        )
                    }
                    Text(
                        text = "ROYAL CLUB PRO",
                        style = androidx.compose.material3.MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            letterSpacing = 1.2.sp
                        ),
                        color = HomeInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.55f))
                            .clickable(onClick = onCloseDrawer)
                            .testTag("drawer_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close menu",
                            tint = HomeInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Member banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MenuBannerBrush)
                        .clickable { onNavigate(AppRoute.ProfileRoute) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("drawer_profile_header"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(HomeActionGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            color = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolvedName,
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = HomeInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = resolvedPhone,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = HomeMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ---- White menu list --------------------------------------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                MenuRow(
                    icon = Icons.Outlined.Person,
                    label = "My Profile",
                    selected = activeRoute == AppRoute.ProfileRoute,
                    onClick = { onNavigate(AppRoute.ProfileRoute) },
                    testTag = "drawer_my_profile"
                )
                MenuRow(
                    icon = Icons.Outlined.VpnKey,
                    label = "Change MPIN",
                    selected = activeRoute == AppRoute.ChangeMpinRoute,
                    onClick = { onNavigate(AppRoute.ChangeMpinRoute) },
                    testTag = "drawer_change_mpin"
                )
                MenuRow(
                    icon = Icons.Outlined.BarChart,
                    label = "Charts",
                    selected = activeRoute == AppRoute.MarketResultsRoute,
                    onClick = onOpenCharts,
                    testTag = "drawer_charts"
                )
                MenuRow(
                    icon = Icons.Outlined.NotificationsNone,
                    label = "Notifications",
                    selected = activeRoute == AppRoute.NotificationsRoute,
                    badgeCount = unreadCount,
                    onClick = { onNavigate(AppRoute.NotificationsRoute) },
                    testTag = "drawer_notifications"
                )
                MenuRow(
                    icon = Icons.Outlined.ErrorOutline,
                    label = "How to Play",
                    selected = activeRoute == AppRoute.HowToPlayRoute,
                    onClick = { onNavigate(AppRoute.HowToPlayRoute) },
                    testTag = "drawer_how_to_play"
                )
                MenuRow(
                    icon = Icons.Outlined.Lightbulb,
                    label = "User's Idea",
                    selected = activeRoute == AppRoute.UserIdeaRoute,
                    onClick = { onNavigate(AppRoute.UserIdeaRoute) },
                    testTag = "drawer_user_idea"
                )
                MenuRow(
                    icon = Icons.Outlined.WorkspacePremium,
                    label = "Games Rates",
                    selected = activeRoute == AppRoute.GamesRatesRoute,
                    onClick = { onNavigate(AppRoute.GamesRatesRoute) },
                    testTag = "drawer_games_rates"
                )
                MenuRow(
                    icon = Icons.Outlined.Info,
                    label = "Privacy Policy",
                    selected = activeRoute == AppRoute.PrivacyPolicyRoute,
                    onClick = { onNavigate(AppRoute.PrivacyPolicyRoute) },
                    testTag = "drawer_privacy_policy"
                )
                MenuRow(
                    icon = Icons.Outlined.WarningAmber,
                    label = "Terms & Conditions",
                    selected = activeRoute == AppRoute.TermsRoute,
                    onClick = { onNavigate(AppRoute.TermsRoute) },
                    testTag = "drawer_terms"
                )
                MenuRow(
                    icon = Icons.Outlined.Settings,
                    label = "Setting",
                    selected = activeRoute == AppRoute.SettingsRoute,
                    onClick = { onNavigate(AppRoute.SettingsRoute) },
                    testTag = "drawer_settings"
                )
                MenuRow(
                    icon = Icons.Outlined.Share,
                    label = "Share Application",
                    selected = false,
                    onClick = onShareApp,
                    testTag = "drawer_share_application"
                )
                MenuRow(
                    icon = Icons.Outlined.DarkMode,
                    label = "Dark Mode",
                    selected = false,
                    trailing = {
                        Switch(
                            checked = darkModeEnabled,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier
                                .size(width = 40.dp, height = 24.dp)
                                .testTag("drawer_dark_mode_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HomeBrandMid,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = HomeOutline,
                                uncheckedBorderColor = HomeOutline
                            )
                        )
                    },
                    onClick = { onToggleDarkMode(!darkModeEnabled) },
                    testTag = "drawer_dark_mode"
                )
                MenuRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    label = "Logout",
                    selected = false,
                    tint = MenuLogoutRed,
                    onClick = onSignOut,
                    testTag = "drawer_sign_out"
                )
                Spacer(Modifier.height(6.dp))
            }

            if (versionName.isNotBlank()) {
                Text(
                    text = "Version $versionName",
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = MenuRowMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp, top = 2.dp)
                        .testTag("drawer_version_text"),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int = 0,
    tint: Color = MenuRowInk,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFFF7EBDD) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (tint == MenuRowInk && selected) HomeBrandMid else tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 18.sp
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(MenuLogoutRed),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = Color.White
                )
            }
        }
        trailing?.invoke()
    }
}

private fun initialsOf(name: String): String {
    val words = name.trim().split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return "R"
    val first = words.first().firstOrNull()?.uppercaseChar() ?: 'R'
    val second = words.getOrNull(1)?.firstOrNull()?.uppercaseChar()
    return if (second != null) "$first$second" else first.toString()
}
