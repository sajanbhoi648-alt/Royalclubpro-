package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeNavyDeep
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

// Side menu reads the Home theme only, so it matches the Home screen.
private val MenuBaseDeep = HomeBrandDeep
private val MenuRowInk = HomeInk
private val MenuRowMuted = HomeMutedInk
private val MenuLogoutRed = HomeClosedRed
private val MenuSheetWhite = Color(0xFFFFFCF8)
private val MenuHeaderTop = Color(0xFFFFE9D4)
private val MenuHeaderBottom = Color(0xFFFFFAF4)
private val MenuSelectedFill = Color(0xFFF9E9D8)
private val MenuLogoutFill = Color(0xFFFFF1EF)

/**
 * Slide-out side menu for ROYAL CLUB PRO.
 * Warm peach header with the member card, then neat grouped menu cards.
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
    val resolvedName = memberName.ifBlank { tr("Royal Member") }
    val resolvedPhone = memberPhone.ifBlank { tr("Signed in") }
    val initials = initialsOf(resolvedName)
    val dark = darkModeEnabled
    val sheetBg = if (dark) HomeNavyDeep else MenuSheetWhite
    val headerTop = if (dark) Color(0xFF1D2742) else MenuHeaderTop
    val headerBottom = if (dark) HomeNavyDeep else MenuHeaderBottom
    val cardBg = if (dark) HomeNavyLight else Color.White.copy(alpha = 0.92f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline.copy(alpha = 0.7f)
    val ink = if (dark) Color.White else HomeInk
    val muted = if (dark) Color(0xFFB9C2D8) else HomeMutedInk

    ModalDrawerSheet(
        drawerContainerColor = sheetBg,
        modifier = Modifier
            .widthIn(max = 330.dp)
            .fillMaxWidth(0.88f),
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(sheetBg)
                .navigationBarsPadding()
        ) {
            // ---- Brand bar + member card ---------------------------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(headerTop, headerBottom)))
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(HomeActionGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ROYAL CLUB PRO",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr("MEMBER MENU"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = muted,
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(onClick = onCloseDrawer)
                            .testTag("drawer_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close menu",
                                tint = ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Member card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppRoute.ProfileRoute) }
                        .testTag("drawer_profile_header")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(HomeActionGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 19.sp
                                    ),
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = resolvedPhone,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open profile",
                                tint = muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (walletDisplay.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (dark) Modifier.background(Color(0xFF232C49))
                                        else Modifier.background(HomePeachWash)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = "Wallet balance",
                                    tint = if (dark) HomeGoldLight else HomeBrandMid,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr("Wallet Balance"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = muted,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = walletDisplay,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (dark) Color.White else MenuBaseDeep,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // ---- Grouped menu cards --------------------------------------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuSectionHeader(tr("ACCOUNT"), dark)
                MenuGroup(dark) {
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.Person,
                        label = tr("My Profile"),
                        selected = activeRoute == AppRoute.ProfileRoute,
                        onClick = { onNavigate(AppRoute.ProfileRoute) },
                        testTag = "drawer_my_profile"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.VpnKey,
                        label = tr("Change MPIN"),
                        selected = activeRoute == AppRoute.ChangeMpinRoute,
                        onClick = { onNavigate(AppRoute.ChangeMpinRoute) },
                        testTag = "drawer_change_mpin"
                    )
                }

                MenuSectionHeader(tr("FEATURES"), dark)
                MenuGroup(dark) {
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.BarChart,
                        label = tr("Charts"),
                        selected = activeRoute == AppRoute.MarketResultsRoute,
                        onClick = onOpenCharts,
                        testTag = "drawer_charts"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.NotificationsNone,
                        label = tr("Notifications"),
                        selected = activeRoute == AppRoute.NotificationsRoute,
                        badgeCount = unreadCount,
                        onClick = { onNavigate(AppRoute.NotificationsRoute) },
                        testTag = "drawer_notifications"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.ErrorOutline,
                        label = tr("How to Play"),
                        selected = activeRoute == AppRoute.HowToPlayRoute,
                        onClick = { onNavigate(AppRoute.HowToPlayRoute) },
                        testTag = "drawer_how_to_play"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.Lightbulb,
                        label = tr("User's Idea"),
                        selected = activeRoute == AppRoute.UserIdeaRoute,
                        onClick = { onNavigate(AppRoute.UserIdeaRoute) },
                        testTag = "drawer_user_idea"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.WorkspacePremium,
                        label = tr("Games Rates"),
                        selected = activeRoute == AppRoute.GamesRatesRoute,
                        onClick = { onNavigate(AppRoute.GamesRatesRoute) },
                        testTag = "drawer_games_rates"
                    )
                }

                MenuSectionHeader(tr("MORE"), dark)
                MenuGroup(dark) {
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.Info,
                        label = tr("Privacy Policy"),
                        selected = activeRoute == AppRoute.PrivacyPolicyRoute,
                        onClick = { onNavigate(AppRoute.PrivacyPolicyRoute) },
                        testTag = "drawer_privacy_policy"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.WarningAmber,
                        label = tr("Terms & Conditions"),
                        selected = activeRoute == AppRoute.TermsRoute,
                        onClick = { onNavigate(AppRoute.TermsRoute) },
                        testTag = "drawer_terms"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.Settings,
                        label = tr("Setting"),
                        selected = activeRoute == AppRoute.SettingsRoute,
                        onClick = { onNavigate(AppRoute.SettingsRoute) },
                        testTag = "drawer_settings"
                    )
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.Share,
                        label = tr("Share Application"),
                        selected = false,
                        onClick = onShareApp,
                        testTag = "drawer_share_application"
                    )
                }

                MenuSectionHeader(tr("PREFERENCES"), dark)
                MenuGroup(dark) {
                    MenuRow(
                        dark = dark,
                        icon = Icons.Outlined.DarkMode,
                        label = tr("Dark Mode"),
                        selected = false,
                        trailing = {
                            Switch(
                                checked = darkModeEnabled,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier
                                    .size(width = 42.dp, height = 24.dp)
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
                }

                MenuGroup(dark) {
                    MenuRow(
                        dark = dark,
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        label = tr("Logout"),
                        selected = false,
                        destructive = true,
                        showChevron = false,
                        onClick = onSignOut,
                        testTag = "drawer_sign_out"
                    )
                }

                if (versionName.isNotBlank()) {
                    Text(
                        text = tr("Version") + " $versionName",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = if (dark) Color(0xFFB9C2D8) else MenuRowMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 6.dp)
                            .testTag("drawer_version_text"),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuSectionHeader(title: String, dark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (dark) HomeGold else HomeBrandMid)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 1.3.sp
            ),
            color = if (dark) Color(0xFFB9C2D8) else HomeMutedInk
        )
    }
}

@Composable
private fun MenuGroup(dark: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (dark) HomeNavyLight else Color.White,
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.12f) else HomeOutline.copy(alpha = 0.6f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
            content = content
        )
    }
}

@Composable
private fun MenuRow(
    dark: Boolean,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int = 0,
    destructive: Boolean = false,
    showChevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val rowFill = when {
        destructive -> if (dark) Color(0xFF3A2126) else MenuLogoutFill
        selected -> if (dark) Color(0xFF35305E) else MenuSelectedFill
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        val iconChipModifier = when {
            selected -> Modifier.background(HomeActionGradient)
            destructive -> Modifier.background(if (dark) Color(0xFF57303A) else Color(0xFFFFE1DC))
            dark -> Modifier.background(Color(0xFF232C49))
            else -> Modifier.background(HomePeachWash)
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(iconChipModifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    selected -> Color.White
                    destructive -> if (dark) Color(0xFFFF9E96) else MenuLogoutRed
                    else -> if (dark) HomeGoldLight else HomeBrandMid
                },
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp
            ),
            color = when {
                destructive -> if (dark) Color(0xFFFF9E96) else MenuLogoutRed
                selected -> if (dark) Color.White else MenuBaseDeep
                else -> if (dark) Color.White else MenuRowInk
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .height(19.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MenuLogoutRed)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = Color.White
                )
            }
        }
        trailing?.invoke()
        if (trailing == null && showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (dark) Color(0xFFB9C2D8) else HomeMutedInk.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun initialsOf(name: String): String {
    val words = name.trim().split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return "R"
    val first = words.first().firstOrNull()?.uppercaseChar() ?: 'R'
    val second = words.getOrNull(1)?.firstOrNull()?.uppercaseChar()
    return if (second != null) "$first$second" else first.toString()
}
