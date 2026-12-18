package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldDeep
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeNavyDeep
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import kotlinx.coroutines.delay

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
 * Animated reveal, spring press feedback and warm peach cards.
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
    isOpen: Boolean = false,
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
    val cardBg = if (dark) HomeNavyLight else Color.White
    val cardBorder = if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline
    val goldBrush = Brush.linearGradient(listOf(HomeGoldLight, HomeGold, HomeGoldDeep))
    val ink = if (dark) Color.White else HomeInk
    val muted = if (dark) Color(0xFFB9C2D8) else HomeMutedInk
    val swipeThreshold = with(LocalDensity.current) { 64.dp.toPx() }
    var drawerDrag by remember { mutableFloatStateOf(0f) }

    ModalDrawerSheet(
        drawerContainerColor = if (dark) Color(0xFF070B18) else HomePeachTop,
        modifier = Modifier
            .widthIn(max = 330.dp)
            .fillMaxWidth(0.88f),
        drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (dark) Modifier.cinematicBackground() else Modifier.background(HomePeachWash))
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { drawerDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> drawerDrag += dragAmount },
                        onDragEnd = {
                            if (drawerDrag < -swipeThreshold) onCloseDrawer()
                            drawerDrag = 0f
                        },
                        onDragCancel = { drawerDrag = 0f }
                    )
                }
        ) {
            // Fit the whole menu on short screens and with large system fonts.
            // The menu needs about 700dp at normal font size, and text grows with fontScale.
            val fitDensity = LocalDensity.current
            // Large system fonts are capped so long labels like "Terms & Conditions" do not cut off.
            val fitFontScale = fitDensity.fontScale.coerceAtMost(1.25f)
            // Natural menu height is about 840dp: it fills the full screen height, no bottom gap.
            val neededDp = 840f * (0.93f + 0.07f * fitFontScale.coerceAtLeast(1f))
            val fit = (maxHeight.value / neededDp).coerceIn(0.66f, 1f)
            CompositionLocalProvider(
                LocalDensity provides Density(fitDensity.density * fit, fitFontScale)
            ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ---- Brand bar + member card ---------------------------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 3.dp, bottom = 2.dp)
            ) {
                // Same navy + gold brand card as the Home screen top bar.
                DrawerReveal(visible = isOpen, index = 0) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF2A3554),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 8.dp, end = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Menu title with its own menu icon, same pattern as the page headers.
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(goldBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(23.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = null,
                                            tint = HomeBrandMid,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.widthIn(min = 7.dp))
                                Text(
                                    text = tr("Menu"),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp,
                                        letterSpacing = 0.5.sp,
                                        brush = goldBrush
                                    ),
                                    color = HomeGoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                val closeInteraction = remember { MutableInteractionSource() }
                                val closePressed by closeInteraction.collectIsPressedAsState()
                                val closeScale by animateFloatAsState(
                                    targetValue = if (closePressed) 0.9f else 1f,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                                    label = "drawer_close_scale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .graphicsLayer {
                                            scaleX = closeScale
                                            scaleY = closeScale
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(HomeGoldLight.copy(alpha = 0.5f), HomeGold.copy(alpha = 0.26f))
                                            )
                                        )
                                        .border(1.dp, HomeGold.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                        .clickable(
                                            interactionSource = closeInteraction,
                                            indication = null,
                                            onClick = onCloseDrawer
                                        )
                                        .testTag("drawer_close_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr("Close menu"),
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Member card
                DrawerReveal(visible = isOpen, index = 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigate(AppRoute.ProfileRoute) }
                            .testTag("drawer_profile_header")
                    ) {
                        // Compact single row: avatar, name + phone, wallet on the right.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(HomeActionGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                FitText(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 19.sp
                                    ),
                                    color = ink,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FitText(
                                    text = resolvedPhone,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = muted,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (walletDisplay.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (dark) Color(0xFF232C49) else Color(0xFFFDF1E1),
                                    border = BorderStroke(
                                        1.dp,
                                        if (dark) Color.White.copy(alpha = 0.10f) else HomeOutline.copy(alpha = 0.85f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(HomeIconGradient),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                                contentDescription = tr("Wallet balance"),
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = tr("Wallet"),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp,
                                                    lineHeight = 11.sp
                                                ),
                                                color = muted,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = walletDisplay,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = MontserratFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 16.sp,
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
                    }
                }
            }

            // ---- Grouped menu cards --------------------------------------
            // No scroll: every menu item fits on one screen.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                DrawerReveal(visible = isOpen, index = 2) { MenuSectionHeader(tr("ACCOUNT"), dark) }
                DrawerReveal(visible = isOpen, index = 3) {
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
                            testTag = "drawer_change_mpin",
                            showDivider = false
                        )
                    }
                }

                DrawerReveal(visible = isOpen, index = 4) { MenuSectionHeader(tr("FEATURES"), dark) }
                DrawerReveal(visible = isOpen, index = 5) {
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
                            testTag = "drawer_games_rates",
                            showDivider = false
                        )
                    }
                }

                DrawerReveal(visible = isOpen, index = 6) { MenuSectionHeader(tr("MORE"), dark) }
                DrawerReveal(visible = isOpen, index = 7) {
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
                            testTag = "drawer_share_application",
                            showDivider = false
                        )
                    }
                }

                DrawerReveal(visible = isOpen, index = 8) { MenuSectionHeader(tr("PREFERENCES"), dark) }
                DrawerReveal(visible = isOpen, index = 9) {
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
                                        .graphicsLayer {
                                            scaleX = 0.9f
                                            scaleY = 0.9f
                                        }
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
                }

                DrawerReveal(visible = isOpen, index = 10) {
                    MenuGroup(dark) {
                        MenuRow(
                            dark = dark,
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            label = tr("Logout"),
                            selected = false,
                            destructive = true,
                            showChevron = false,
                            showDivider = false,
                            onClick = onSignOut,
                            testTag = "drawer_sign_out"
                        )
                    }
                }

                if (versionName.isNotBlank()) {
                    DrawerReveal(visible = isOpen, index = 11) {
                        Text(
                            text = tr("Version") + " $versionName",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp
                            ),
                            color = if (dark) Color(0xFFB9C2D8) else MenuRowMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 3.dp)
                                .testTag("drawer_version_text"),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
            }
        }
    }
}

/** Staggered slide + fade + scale reveal for each drawer block. */
@Composable
private fun DrawerReveal(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            delay(index * 26L)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            progress.snapTo(0f)
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationX = (1f - p) * -26.dp.toPx()
            val scale = 0.96f + 0.04f * p
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

@Composable
private fun MenuSectionHeader(title: String, dark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 5.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.5.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HomeActionGradient)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                letterSpacing = 1.1.sp
            ),
            color = if (dark) HomeGoldLight else HomeBrandDeep
        )
    }
}

@Composable
private fun MenuGroup(dark: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = if (dark) HomeNavyLight else Color.White,
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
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
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "menu_row_scale"
    )
    val targetFill = when {
        destructive -> if (dark) Color(0xFF3A2126) else MenuLogoutFill
        selected -> if (dark) Color(0xFF35305E) else MenuSelectedFill
        pressed -> if (dark) Color(0xFF232C49) else Color(0xFFFFF1E4)
        else -> Color.Transparent
    }
    val rowFill by animateColorAsState(
        targetValue = targetFill,
        animationSpec = tween(durationMillis = 180),
        label = "menu_row_fill"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(RoundedCornerShape(14.dp))
                .background(rowFill)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val iconChipModifier = when {
                destructive -> Modifier.background(if (dark) Color(0xFF57303A) else Color(0xFFFFE1DC))
                selected -> Modifier.background(HomeActionGradient)
                else -> Modifier.background(HomeIconGradient)
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .then(iconChipModifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (destructive) {
                        if (dark) Color(0xFFFF9E96) else MenuLogoutRed
                    } else {
                        Color.White
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp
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
                        .height(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MenuLogoutRed)
                        .padding(horizontal = 7.dp),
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
                    tint = if (dark) Color(0xFFB9C2D8) else HomeMutedInk.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, end = 8.dp)
                    .height(1.dp)
                    .background(
                        if (dark) Color.White.copy(alpha = 0.08f) else HomeOutline.copy(alpha = 0.55f)
                    )
            )
        }
    }
}

/** One-line text that shrinks just enough to fit its width, so the member name never cuts off. */
@Composable
private fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val available = constraints.maxWidth
        val factor = remember(text, available, style.fontSize, style.fontWeight, style.fontFamily) {
            if (available <= 0) 1f else {
                val width = measurer.measure(text, style).size.width
                if (width > available) ((available - 2f) / width).coerceAtLeast(0.5f) else 1f
            }
        }
        Text(
            text = text,
            style = style.copy(fontSize = style.fontSize * factor),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun initialsOf(name: String): String {
    val words = name.trim().split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return "R"
    val first = words.first().firstOrNull()?.uppercaseChar() ?: 'R'
    val second = words.getOrNull(1)?.firstOrNull()?.uppercaseChar()
    return if (second != null) "$first$second" else first.toString()
}
