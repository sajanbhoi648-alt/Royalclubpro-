package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.ApiError
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.ResultDeclarationStatus
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AuroraLine
import com.example.ui.theme.AuthInputFill
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CrownPink
import com.example.ui.theme.CrownRed
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.HeaderPeach
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MainBackground
import com.example.R
import com.example.ui.theme.MainText
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkInk
import com.example.ui.theme.PeachInk
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalAuroraGradient
import com.example.ui.theme.RoyalBadgeBorderGradient
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalButtonTextStyle
import com.example.ui.theme.RoyalCrestFontFamily
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalThemeMode
import com.example.ui.theme.RoyalHeroGradient
import com.example.ui.theme.RoyalMutedButtonGradient
import com.example.ui.theme.RoyalNumericStyle
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.SoftShadowTint
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.VioletGradientStart
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.ConfirmActionKind
import com.example.ui.viewmodel.SystemPopup
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties

/**
 * Draws a crisp golden crown icon via Compose Canvas.
 */
@Composable
fun RoyalCrownIcon(
    modifier: Modifier = Modifier,
    crownColor: Color = BrightGold,
    outlineColor: Color = Color(0xFFB45309)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val crownPath = Path().apply {
            moveTo(w * 0.10f, h * 0.85f)
            lineTo(w * 0.06f, h * 0.30f)
            lineTo(w * 0.32f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.54f)
            lineTo(w * 0.94f, h * 0.30f)
            lineTo(w * 0.90f, h * 0.85f)
            close()
        }
        drawPath(path = crownPath, color = crownColor)
        drawRect(
            color = outlineColor.copy(alpha = 0.45f),
            topLeft = Offset(w * 0.12f, h * 0.82f),
            size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.10f)
        )
        drawCircle(color = CrownPink, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.14f))
        drawCircle(color = CrownPink, radius = w * 0.045f, center = Offset(w * 0.06f, h * 0.30f))
        drawCircle(color = CrownPink, radius = w * 0.045f, center = Offset(w * 0.94f, h * 0.30f))
    }
}

/**
 * Official Royal Club Pro crest logo (the real brand image), framed by a polished
 * gold ring with a warm gold glow and a soft glass highlight.
 */
@Composable
fun RcpLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val borderWidth = if (size >= 60.dp) 2.5.dp else 1.6.dp

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (size >= 60.dp) 8.dp else 4.dp,
                shape = CircleShape,
                ambientColor = BrightGold.copy(alpha = 0.55f),
                spotColor = BrightGold.copy(alpha = 0.65f)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Real crest artwork, clipped to a perfect circle.
        Image(
            painter = painterResource(id = R.drawable.img_launcher_crest),
            contentDescription = tr("Royal Club Pro logo"),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )

        // Glass depth: light on top, shade at the bottom.
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                )
        )

        // Polished gold ring.
        Box(
            modifier = Modifier
                .size(size)
                .border(
                    width = borderWidth,
                    brush = Brush.sweepGradient(
                        listOf(
                            BrightGold,
                            Color.White.copy(alpha = 0.75f),
                            RoyalGold,
                            BrightGold
                        )
                    ),
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun RoyalVipSquareEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    RcpLogoBadge(modifier = modifier, size = size)
}

/**
 * Small icon that matches the page, shown at the start of the top bar.
 * [LOGO] keeps the brand crest; every other page shows its own icon instead.
 */
enum class RoyalPageBadge {
    LOGO, MARKETS, SCHEDULE, RATES, FUNDS, BANK, UPI, HISTORY, PLAY, RESULTS,
    PROFILE, NOTIFICATIONS, SETTINGS, SUPPORT, HELP, LEGAL, SECURITY, LOGIN, NOTICE
}

private fun RoyalPageBadge.iconVector(): ImageVector = when (this) {
    RoyalPageBadge.LOGO -> Icons.Rounded.Home
    RoyalPageBadge.MARKETS -> Icons.AutoMirrored.Rounded.ShowChart
    RoyalPageBadge.SCHEDULE -> Icons.Rounded.Schedule
    RoyalPageBadge.RATES -> Icons.Rounded.LocalOffer
    RoyalPageBadge.FUNDS -> Icons.Rounded.AccountBalanceWallet
    RoyalPageBadge.BANK -> Icons.Rounded.AccountBalance
    RoyalPageBadge.UPI -> Icons.Rounded.QrCode
    RoyalPageBadge.HISTORY -> Icons.Rounded.History
    RoyalPageBadge.PLAY -> Icons.Rounded.Casino
    RoyalPageBadge.RESULTS -> Icons.Rounded.EmojiEvents
    RoyalPageBadge.PROFILE -> Icons.Rounded.Person
    RoyalPageBadge.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    RoyalPageBadge.SETTINGS -> Icons.Rounded.Settings
    RoyalPageBadge.SUPPORT -> Icons.Rounded.SupportAgent
    RoyalPageBadge.HELP -> Icons.AutoMirrored.Rounded.HelpOutline
    RoyalPageBadge.LEGAL -> Icons.Rounded.Gavel
    RoyalPageBadge.SECURITY -> Icons.Rounded.Security
    RoyalPageBadge.LOGIN -> Icons.Rounded.PhoneAndroid
    RoyalPageBadge.NOTICE -> Icons.Rounded.Campaign
}

@Composable
fun RoyalPageBadgeIcon(badge: RoyalPageBadge, size: Dp = 34.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation = 3.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        BrightGold.copy(alpha = 0.26f),
                        RoyalGold.copy(alpha = 0.10f)
                    )
                )
            )
            .border(1.dp, RoyalGold.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = badge.iconVector(),
            contentDescription = null,
            tint = RoyalGold,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * Global VIP Sticky App Bar:
 * Left: Circular hamburger menu (or back button) + Circular Crown-"R" badge + Title + uppercase subtitle.
 * Right: Rounded white Wallet Balance pill with wallet icon + balance text + Optional Refresh / Notification Bell.
 */
@Composable
fun RoyalVipStickyBar(
    title: String = "ROYAL CLUB PRO",
    titleFontSize: TextUnit = 14.5.sp,
    subtitle: String? = "LIVE MARKETS",
    walletDisplay: String? = null,
    unreadCount: Int = 0,
    onOpenMenu: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onWalletClick: (() -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    onNotificationClick: (() -> Unit)? = null,
    badge: RoyalPageBadge = RoyalPageBadge.LOGO,
    extraAction: @Composable (() -> Unit)? = null
) {
    val darkBar = LocalDarkMode.current
    Surface(
        color = if (darkBar) Color.Transparent else GlassSurface,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pageReveal(slideDp = -10, durationMillis = 340)
            .then(if (darkBar) Modifier.cinematicHeaderBar(true) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenMenu != null) {
                    RoyalTopIconButton(
                        icon = Icons.Rounded.Menu,
                        contentDescription = tr("Open Menu"),
                        onClick = onOpenMenu,
                        testTag = "header_menu_button"
                    )
                    Spacer(Modifier.width(8.dp))
                } else if (onBack != null) {
                    RoyalBackButton(onClick = onBack)
                    Spacer(Modifier.width(8.dp))
                }

                if (badge == RoyalPageBadge.LOGO) {
                    RoyalVipSquareEmblem(size = 34.dp)
                } else {
                    RoyalPageBadgeIcon(badge = badge, size = 34.dp)
                }
                Spacer(Modifier.width(9.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(title).uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = titleFontSize,
                            letterSpacing = 0.4.sp
                        ),
                        color = MainText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = tr(subtitle).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = PurpleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (walletDisplay != null) {
                    Spacer(Modifier.width(6.dp))
                    val walletInteraction = remember { MutableInteractionSource() }
                    val walletPressed by walletInteraction.collectIsPressedAsState()
                    val walletScale by animateFloatAsState(
                        targetValue = if (walletPressed && onWalletClick != null) 0.95f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "wallet_badge_scale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = CardBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = walletScale
                                scaleY = walletScale
                            }
                            .clip(CircleShape)
                            .then(
                                if (onWalletClick != null) {
                                    Modifier.clickable(
                                        interactionSource = walletInteraction,
                                        indication = null,
                                        onClick = onWalletClick
                                    )
                                } else Modifier
                            )
                            .testTag("header_wallet_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = tr("Wallet Balance"),
                                tint = RoyalGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = walletDisplay,
                                style = RoyalNumericStyle.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = MainText,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (onRefresh != null) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = CardBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefresh)
                            .testTag("header_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = PurpleInk
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = tr("Refresh"),
                                    tint = MainText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (onNotificationClick != null) {
                    Spacer(Modifier.width(6.dp))
                    val bellInteraction = remember { MutableInteractionSource() }
                    val bellPressed by bellInteraction.collectIsPressedAsState()
                    val bellScale by animateFloatAsState(
                        targetValue = if (bellPressed) 0.92f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "bell_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = bellScale
                                scaleY = bellScale
                            }
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CardBackground,
                            border = BorderStroke(1.dp, WarmOutline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = bellInteraction,
                                    indication = null,
                                    onClick = onNotificationClick
                                )
                                .testTag("header_notification_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = tr("Notifications"),
                                    tint = MainText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = unreadCount > 0,
                            enter = fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.5f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            ),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.5f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-1).dp, y = 1.dp)
                        ) {
                            RoyalPulseDot(
                                color = RoyalGold,
                                ringColor = BrightGold,
                                dotSize = 8.dp
                            )
                        }
                    }
                }

                if (extraAction != null) {
                    Spacer(Modifier.width(4.dp))
                    extraAction()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        if (darkBar) {
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    BrightGold.copy(alpha = 0.65f),
                                    Color(0xFF8B5CF6).copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    WarmOutline.copy(alpha = 0f),
                                    AuroraLine,
                                    WarmOutline.copy(alpha = 0f)
                                )
                            )
                        }
                    )
            )
        }
    }
}

@Composable
fun RoyalTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    walletDisplay: String? = null,
    unreadCount: Int = 0,
    onWalletClick: (() -> Unit)? = null,
    onNotificationClick: (() -> Unit)? = null,
    badge: RoyalPageBadge = RoyalPageBadge.LOGO,
    actions: @Composable () -> Unit = {}
) {
    RoyalVipStickyBar(
        title = title,
        subtitle = subtitle ?: "ROYAL CLUB PRO",
        walletDisplay = walletDisplay,
        unreadCount = unreadCount,
        onBack = onBack,
        onWalletClick = onWalletClick,
        onNotificationClick = onNotificationClick,
        badge = badge,
        extraAction = actions
    )
}

@Composable
fun RoyalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardBackground,
    borderColor: Color = WarmOutline,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = RoundedCornerShape(22.dp),
            ambientColor = SoftShadowTint,
            spotColor = SoftShadowTint
        ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun RoyalPulseDot(
    color: Color,
    ringColor: Color = color,
    dotSize: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "royal_pulse_dot")
    val ringScale = transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val ringAlpha = transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )
    Box(
        modifier = modifier.size(dotSize * 1.9f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .graphicsLayer {
                    scaleX = ringScale.value
                    scaleY = ringScale.value
                    alpha = ringAlpha.value
                }
                .clip(CircleShape)
                .background(ringColor)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
        )
    }
}

@Composable
fun RoyalPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = PrimaryPurple,
    contentColor: Color = Color.White
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "primary_btn_scale"
    )
    val useGradient = containerColor == PrimaryPurple || containerColor == DarkPurple
    val buttonBrush = if (useGradient) {
        if (enabled && !isLoading) RoyalButtonGradient
        else Brush.horizontalGradient(
            listOf(
                VioletGradientStart.copy(alpha = 0.45f),
                MagentaGradientEnd.copy(alpha = 0.45f)
            )
        )
    } else {
        val solid = if (enabled && !isLoading) containerColor else containerColor.copy(alpha = 0.45f)
        Brush.horizontalGradient(listOf(solid, solid))
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled && !isLoading) 10.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MagentaGradientEnd,
                spotColor = VioletGradientStart
            )
            .clip(RoundedCornerShape(16.dp))
            .background(buttonBrush)
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = contentColor.copy(alpha = 0.75f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(Modifier.width(10.dp))
            Text(text = tr("Please wait..."), style = MaterialTheme.typography.labelLarge)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = RoyalButtonTextStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RoyalGradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 38.dp,
    customBrush: Brush? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "gradient_pill_scale"
    )
    val brush = customBrush ?: if (enabled) {
        RoyalButtonGradient
    } else {
        Brush.horizontalGradient(
            listOf(
                NavyGradientStart.copy(alpha = 0.35f),
                MagentaGradientEnd.copy(alpha = 0.35f)
            )
        )
    }

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = if (enabled) 3.dp else 0.dp,
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(brush)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 1f else 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    letterSpacing = 0.35.sp
                ),
                color = Color.White.copy(alpha = if (enabled) 1f else 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = BrightGold.copy(alpha = if (enabled) 1f else 0.72f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun RoyalPaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(1, safeTotal)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoyalGradientPillButton(
            text = tr("PREVIOUS"),
            enabled = safeCurrent > 1,
            onClick = onPrevious,
            customBrush = if (safeCurrent > 1) RoyalMutedButtonGradient else Brush.horizontalGradient(
                listOf(Color(0xFF9C7B90).copy(alpha = 0.55f), Color(0xFFC25C8E).copy(alpha = 0.55f))
            ),
            modifier = Modifier.testTag("pagination_previous_button")
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, WarmOutline),
            shadowElevation = 1.dp,
            modifier = Modifier.testTag("pagination_page_indicator")
        ) {
            Text(
                text = "($safeCurrent/$safeTotal)",
                style = RoyalNumericStyle.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MainText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            )
        }

        RoyalGradientPillButton(
            text = tr("NEXT"),
            enabled = safeCurrent < safeTotal,
            onClick = onNext,
            modifier = Modifier.testTag("pagination_next_button")
        )
    }
}

@Composable
fun RoyalGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "gold_btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RoyalGold,
            contentColor = DarkPurple
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RoyalOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    borderColor: Color = PurpleInk,
    contentColor: Color = PurpleInk
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "outlined_btn_scale"
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, if (enabled) borderColor else WarmOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CardBackground,
            contentColor = contentColor
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Crisp white rounded/pill input bar with Amber/Gold circular left icon badge
 * used across Fund, Bank, UPI, and dashboard forms.
 */
@Composable
fun RoyalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = if (label.isNotBlank()) {
            { Text(tr(label), style = MaterialTheme.typography.bodySmall) }
        } else null,
        placeholder = {
            if (placeholder.isNotBlank()) {
                Text(tr(placeholder), color = SecondaryText.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isError) RoseError else RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        trailingIcon = trailingContent,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MagentaGradientEnd,
            unfocusedBorderColor = WarmOutline,
            focusedContainerColor = CardBackground,
            unfocusedContainerColor = CardBackground,
            focusedLabelColor = PurpleInk,
            unfocusedLabelColor = SecondaryText,
            cursorColor = MagentaGradientEnd,
            focusedTextColor = MainText,
            unfocusedTextColor = MainText
        )
    )
}

/**
 * Rounded rectangular input with light gray fill (#ECECEC) for Auth screens
 * (Login, Sign-Up, Forgot Password).
 */
@Composable
fun RoyalAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = tr(placeholder),
                color = SecondaryText.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingIcon = trailingContent,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MagentaGradientEnd,
            unfocusedBorderColor = WarmOutline,
            focusedContainerColor = AuthInputFill,
            unfocusedContainerColor = AuthInputFill,
            cursorColor = NavyGradientStart,
            focusedTextColor = MainText,
            unfocusedTextColor = MainText
        )
    )
}

/**
 * Wallet Summary Card with dark slate/charcoal top banner (#232732) showing user name & mobile,
 * white body with wallet icon, golden balance text, and Mastercard-style overlapping circles.
 */
@Composable
fun RoyalWalletSummaryCard(
    userName: String,
    userPhone: String,
    walletDisplay: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Midnight brand banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoyalHeroGradient)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = userName.ifBlank { tr("Member") },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = userPhone.ifBlank { tr("Verified Member") },
                    style = RoyalNumericStyle.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            // White bottom area with wallet icon, golden balance text, and overlapping circles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GoldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = tr("Wallet"),
                            tint = RoyalGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = walletDisplay,
                            style = RoyalNumericStyle.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                lineHeight = 25.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = MainText
                        )
                        Text(
                            text = tr("Current Balance"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = SecondaryText
                        )
                    }
                }

                // Mastercard-style red/amber overlapping circles
                Box(
                    modifier = Modifier.width(44.dp).height(26.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEB001B).copy(alpha = 0.9f))
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = 16.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF79E1B).copy(alpha = 0.88f))
                    )
                }
            }
        }
    }
}

// Dark-mode alert dialog surface: a deep cinematic navy-indigo-violet gradient.
private val DarkDialogBrush = Brush.linearGradient(
    listOf(Color(0xFF141B38), Color(0xFF1B1548), Color(0xFF26104A))
)

/**
 * Shared frame for every pop-up: full window width, safe insets and one centred,
 * compact card with clear side margins so the pop-up never touches the edges.
 */
@Composable
fun RoyalPopupDialogFrame(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun ProModalDialog(
    badge: String,
    title: String,
    description: String,
    confirmText: String = tr("Confirm"),
    cancelText: String = tr("Cancel"),
    showCancel: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)) +
                scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .testTag("pro_modal_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = CardBackground,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, WarmOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFFF3DC),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = tr(badge).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        fontSize = 10.5.sp
                                    ),
                                    color = DarkPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = SoftBackground,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("pro_modal_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr("Close Dialog"),
                                    tint = MainText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = tr(title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp
                        ),
                        color = MainText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(description),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = SecondaryText
                    )

                    Spacer(Modifier.height(12.dp))
                    content()
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showCancel) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("pro_modal_cancel_button"),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, WarmOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardBackground,
                                    contentColor = SecondaryText
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = tr(cancelText),
                                    color = SecondaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(RoyalButtonGradient)
                                .testTag("pro_modal_confirm_button"),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = tr(confirmText).uppercase(),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoyalAnimatedSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        var toastVisible by remember(data) { mutableStateOf(false) }
        LaunchedEffect(data) { toastVisible = true }
        AnimatedVisibility(
            visible = toastVisible,
            enter = fadeIn(tween(220)) +
                slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = CardBackground,
                border = BorderStroke(1.2.dp, RoyalGold),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(RoyalButtonGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = trServer(data.visuals.message),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MainText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun ApiErrorBanner(
    error: ApiError?,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // The popup already shows every error. This inline card was a duplicate
    // error box on the page behind the popup, so it is kept as a no-op.
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

@Composable
fun MaintenanceScreen(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .cinematicBackground()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        RoyalCard(
            modifier = Modifier.widthIn(max = 460.dp),
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr("UNDER MAINTENANCE"),
                    style = MaterialTheme.typography.labelMedium,
                    color = RoseError,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = tr("We will be back soon"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MainText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message.ifBlank { tr("Scheduled maintenance in progress. Please try again shortly.") }.let { tr(it) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                RoyalPrimaryButton(
                    text = tr("Retry"),
                    onClick = onRetry,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.testTag("maintenance_retry_button")
                )
            }
        }
    }
}

@Composable
fun OfflineErrorScreen(
    isOffline: Boolean,
    errorMessage: String? = null,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .cinematicBackground()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        RoyalCard(
            modifier = Modifier.widthIn(max = 460.dp),
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(RoseContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = RoseError,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (isOffline) tr("No Internet Connection") else tr("Connection Error"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MainText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = trServer(errorMessage
                        ?: "ROYAL CLUB PRO cannot sync with the server right now. Check Wi-Fi or mobile data and try again."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                RoyalPrimaryButton(
                    text = tr("Retry Connection"),
                    onClick = onRetry,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.testTag("offline_retry_button")
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(17.dp)
                    .clip(CircleShape)
                    .background(RoyalAuroraGradient)
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = tr(title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.sp,
                    lineHeight = 22.sp
                ),
                color = MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = tr(actionLabel),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = PurpleInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class VipBottomNavItem(
    val route: AppRoute,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val isCenterHome: Boolean = false
)

val vipBottomNavItems = listOf(
    VipBottomNavItem(
        route = AppRoute.MyBidsRoute,
        label = "My Bids",
        activeIcon = Icons.Outlined.Gavel,
        inactiveIcon = Icons.Outlined.Gavel
    ),
    VipBottomNavItem(
        route = AppRoute.PassbookRoute,
        label = "Passbook",
        activeIcon = Icons.Outlined.Wallet,
        inactiveIcon = Icons.Outlined.Wallet
    ),
    VipBottomNavItem(
        route = AppRoute.DashboardRoute,
        label = "Home",
        activeIcon = Icons.Outlined.Home,
        inactiveIcon = Icons.Outlined.Home,
        isCenterHome = true
    ),
    VipBottomNavItem(
        route = AppRoute.AddFundsRoute,
        label = "Funds",
        activeIcon = Icons.Outlined.AccountBalance,
        inactiveIcon = Icons.Outlined.AccountBalance
    ),
    VipBottomNavItem(
        route = AppRoute.SupportRoute,
        label = "Support",
        activeIcon = Icons.Outlined.Forum,
        inactiveIcon = Icons.Outlined.Forum
    )
)

/**
 * Next-level bottom navigation dock:
 * rounded top sheet with soft depth, an animated pill highlight behind the open tab,
 * and a raised brand-gradient Home button with a white ring and magenta glow.
 */
@Composable
fun RoyalBottomNavBar(
    currentRoute: AppRoute,
    unreadCount: Int,
    dark: Boolean = false,
    onNavigate: (AppRoute) -> Unit
) {
    val navAccent = if (dark) BrightGold else Color(0xFF8E1C8C)
    val navGray = if (dark) Color(0xFF9AA3BC) else Color(0xFF7A7286)
    val homeGradient = Brush.linearGradient(
        colors = listOf(Color(0xFFC2188B), Color(0xFF8E139C), Color(0xFF4A148C))
    )
    val barShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val barBackground = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF1A1444), Color(0xFF0D0A24)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFF8F1)))
    }
    val topHairline = Brush.horizontalGradient(
        listOf(
            Color.Transparent,
            if (dark) BrightGold.copy(alpha = 0.38f) else Color(0xFFD9A96B).copy(alpha = 0.50f),
            if (dark) BrightGold.copy(alpha = 0.38f) else Color(0xFFD9A96B).copy(alpha = 0.50f),
            Color.Transparent
        )
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val slotWidth = maxWidth / 5
        val pillWidth = 50.dp
        val pillHeight = 30.dp
        val selectedIndex = vipBottomNavItems.indexOfFirst { !it.isCenterHome && it.route == currentRoute }
        // Spring-driven pill that glides from tab to tab behind the icons.
        val indicatorX by animateDpAsState(
            targetValue = slotWidth * (if (selectedIndex >= 0) selectedIndex else 1) + (slotWidth - pillWidth) / 2,
            animationSpec = spring(
                dampingRatio = 0.66f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "nav_indicator_x"
        )
        val indicatorAlpha by animateFloatAsState(
            targetValue = if (selectedIndex >= 0) 1f else 0f,
            animationSpec = tween(220),
            label = "nav_indicator_alpha"
        )
        val indicatorBrush = Brush.linearGradient(
            if (dark) listOf(BrightGold.copy(alpha = 0.28f), BrightGold.copy(alpha = 0.10f))
            else listOf(Color(0xFF8E1C8C).copy(alpha = 0.17f), Color(0xFFDF1F8C).copy(alpha = 0.09f))
        )
        // Continuous subtle motion: breathing icon on the open tab.
        val motion = rememberInfiniteTransition(label = "nav_motion")
        val iconBreath by motion.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nav_icon_breath"
        )

        val innerShade = if (dark) Color.Black else Color(0xFF3A0F5A)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .background(barBackground)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        if (dark) listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))
                        else listOf(Color.White, Color(0xFFFFEFE0))
                    ),
                    shape = barShape
                )
        ) {
            // Soft gold accent hairline across the top edge of the dock.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.2.dp)
                    .background(topHairline)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("bottom_nav_bar")
            ) {
                // Inner shadow inside the bar only: soft shade under the top edge for depth.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(9.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    innerShade.copy(alpha = if (dark) 0.38f else 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Sliding active pill sits behind the tabs and animates with a spring.
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX, y = 8.dp)
                        .size(pillWidth, pillHeight)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .clip(RoundedCornerShape(13.dp))
                        .background(indicatorBrush)
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    vipBottomNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        if (item.isCenterHome) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.15f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "nav_icon_scale"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) navAccent else navGray,
                                animationSpec = tween(220),
                                label = "nav_tint"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { onNavigate(item.route) }
                                    .padding(top = 6.dp, bottom = 5.dp)
                                    .testTag("bottom_nav_${item.label.lowercase().replace(" ", "_")}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .width(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.route == AppRoute.AddFundsRoute) {
                                        // Bank building with a rupee mark in the middle.
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = item.activeIcon,
                                                contentDescription = tr(item.label),
                                                tint = contentColor,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .graphicsLayer {
                                                        val breath = if (selected) iconBreath else 1f
                                                        scaleX = iconScale * breath
                                                        scaleY = iconScale * breath
                                                    }
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(if (dark) Color(0xFF1A1444) else Color.White),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "\u20B9",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = contentColor
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = item.activeIcon,
                                            contentDescription = tr(item.label),
                                            tint = contentColor,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer {
                                                    val breath = if (selected) iconBreath else 1f
                                                    scaleX = iconScale * breath
                                                    scaleY = iconScale * breath
                                                }
                                        )
                                    }
                                    if (item.route == AppRoute.SupportRoute) {
                                        val badgeText = if (unreadCount > 99) "99+" else unreadCount.toString()
                                        val hasUnread = unreadCount > 0
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-3).dp)
                                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (hasUnread) Color(0xFFE53935)
                                                    else if (dark) Color(0xFF2A3450) else Color(0xFFE8E9F0)
                                                )
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = badgeText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = if (hasUnread) Color.White
                                                    else if (dark) Color(0xFFB9C2D8) else Color(0xFF4B5563)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tr(item.label),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }

        // Raised center Home button: brand gradient, white ring, static soft glow.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-22).dp)
                .size(58.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFFB01E9A),
                    spotColor = Color(0xFF8E1C8E)
                )
                .clip(CircleShape)
                .background(homeGradient)
                .border(width = 3.dp, color = Color.White, shape = CircleShape)
                .clickable { onNavigate(AppRoute.DashboardRoute) }
                .testTag("bottom_nav_home"),
            contentAlignment = Alignment.Center
        ) {
            // Gloss on the top half for a raised, glassy look.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.26f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.12f)
                            )
                        )
                    )
            )
            Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = tr("Home"),
                tint = Color.White,
                modifier = Modifier.size(29.dp)
            )
        }
    }
}

@Composable
fun RoyalNavigationRail(
    currentRoute: AppRoute,
    unreadCount: Int,
    dark: Boolean = false,
    onNavigate: (AppRoute) -> Unit
) {
    NavigationRail(
        containerColor = if (dark) Color(0xFF0D1226) else CardBackground,
        header = {
            Spacer(Modifier.height(12.dp))
            RoyalVipSquareEmblem(size = 44.dp)
            Spacer(Modifier.height(12.dp))
        }
    ) {
        vipBottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                        contentDescription = tr(item.label),
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        tr(item.label),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = if (dark) Color.White else PrimaryPurple,
                    selectedTextColor = if (dark) Color.White else PrimaryPurple,
                    indicatorColor = if (dark) Color(0xFF35305E) else PurpleContainer,
                    unselectedIconColor = if (dark) Color(0xFF9AA3BC) else SecondaryText,
                    unselectedTextColor = if (dark) Color(0xFF9AA3BC) else SecondaryText
                )
            )
        }
    }
}

@Composable
fun ResultStatusBadge(
    status: ResultDeclarationStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when (status) {
        ResultDeclarationStatus.DECLARED ->
            Triple(EmeraldContainer, EmeraldSuccess, EmeraldSuccess.copy(alpha = 0.25f))
        ResultDeclarationStatus.OPEN_DECLARED ->
            Triple(AmberContainer, AmberWarning, RoyalGold.copy(alpha = 0.45f))
        ResultDeclarationStatus.PENDING ->
            Triple(SoftBackground, SecondaryText, WarmOutline)
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = tr(status.label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiveResultPillBox(
    summary: LiveMarketResultSummary,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isPending = summary.status == ResultDeclarationStatus.PENDING
    val borderColor = when (summary.status) {
        ResultDeclarationStatus.DECLARED -> RoyalGold.copy(alpha = 0.55f)
        ResultDeclarationStatus.OPEN_DECLARED -> RoyalGold.copy(alpha = 0.45f)
        ResultDeclarationStatus.PENDING -> WarmOutline
    }
    val boxBg = when (summary.status) {
        ResultDeclarationStatus.DECLARED -> TickerPeach
        ResultDeclarationStatus.OPEN_DECLARED -> SoftBackground
        ResultDeclarationStatus.PENDING -> SoftBackground
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 8.dp else 10.dp),
        color = boxBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 10.dp,
                    vertical = if (compact) 4.dp else 7.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                Text(
                    text = summary.openPanna,
                    style = RoyalNumericStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 13.5.sp
                    ),
                    color = if (isPending) SecondaryText else PurpleInk
                )
                Text(
                    text = "-",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = if (isPending) CardBackground else PrimaryPurple
                ) {
                    Text(
                        text = summary.jodi,
                        style = RoyalNumericStyle.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 11.5.sp else 12.5.sp
                        ),
                        color = if (isPending) SecondaryText else BrightGold,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 6.dp else 7.dp,
                            vertical = if (compact) 1.dp else 2.dp
                        )
                    )
                }
                Text(
                    text = "-",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
                Text(
                    text = summary.closePanna,
                    style = RoyalNumericStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 13.5.sp
                    ),
                    color = if (summary.status == ResultDeclarationStatus.DECLARED) PurpleInk else SecondaryText
                )
            }

            Spacer(Modifier.width(6.dp))
            ResultStatusBadge(status = summary.status)
        }
    }
}

@Composable
fun BannerLiveResultBox(
    summary: LiveMarketResultSummary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("LIVE RESULT (OPEN • JODI • CLOSE)"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary.formattedDisplay,
                    style = RoyalNumericStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = BrightGold
                )
                if (summary.declaredTimestamp.isNotBlank()) {
                    Text(
                        text = summary.declaredTimestamp,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))
            ResultStatusBadge(status = summary.status)
        }
    }
}

private data class PopupVisualStyle(
    val badge: String,
    val title: String,
    val message: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val badgeFg: Color,
    val badgeBorder: Color,
    val iconContainerBg: Color,
    val iconTint: Color,
    val details: List<Pair<String, String>>,
    val primaryText: String,
    val secondaryText: String?
)

@Composable
fun RoyalSystemPopupDialog(
    popup: SystemPopup,
    onDismiss: () -> Unit,
    onConfirmAction: (ConfirmActionKind) -> Unit,
    onAddFunds: () -> Unit,
    onRetry: () -> Unit
) {
    var visible by remember(popup) { mutableStateOf(false) }
    LaunchedEffect(popup) { visible = true }

    val style = when (popup) {
        is SystemPopup.ValidationError -> PopupVisualStyle(
            badge = tr(popup.badge),
            title = tr(popup.title),
            message = tr(popup.message),
            icon = Icons.Rounded.WarningAmber,
            badgeBg = RoseContainer,
            badgeFg = RoseError,
            badgeBorder = RoseError.copy(alpha = 0.35f),
            iconContainerBg = RoseContainer,
            iconTint = RoseError,
            details = emptyList(),
            primaryText = tr("OK"),
            secondaryText = null
        )
        is SystemPopup.InsufficientBalance -> PopupVisualStyle(
            badge = tr("INSUFFICIENT BALANCE"),
            title = tr(popup.title),
            message = tr(popup.message),
            icon = Icons.Outlined.AccountBalanceWallet,
            badgeBg = AmberContainer,
            badgeFg = AmberWarning,
            badgeBorder = RoyalGold.copy(alpha = 0.55f),
            iconContainerBg = AmberContainer,
            iconTint = AmberWarning,
            details = buildList {
                if (popup.requiredAmount > 0.0) {
                    add(tr("Required Amount") to "₹${popup.requiredAmount.toInt()}")
                }
                add(tr("Wallet Balance") to "₹${popup.currentBalance.toInt()}")
            },
            primaryText = tr("Add Funds"),
            secondaryText = tr("Close")
        )
        is SystemPopup.MarketClosed -> PopupVisualStyle(
            badge = trServer(popup.badge),
            title = trServer(popup.title),
            message = trServer(popup.message),
            icon = Icons.Rounded.Lock,
            badgeBg = PurpleContainer,
            badgeFg = PrimaryPurple,
            badgeBorder = PrimaryPurple.copy(alpha = 0.35f),
            iconContainerBg = PurpleContainer,
            iconTint = PrimaryPurple,
            details = emptyList(),
            primaryText = tr("OK"),
            secondaryText = null
        )
        is SystemPopup.ConfirmAction -> PopupVisualStyle(
            badge = trServer(popup.badge),
            title = trServer(popup.title),
            message = trServer(popup.message),
            icon = Icons.Rounded.Verified,
            badgeBg = GoldContainer,
            badgeFg = DarkPurple,
            badgeBorder = RoyalGold.copy(alpha = 0.6f),
            iconContainerBg = GoldContainer,
            iconTint = RoyalGold,
            details = popup.summaryLines,
            primaryText = tr(popup.confirmText),
            secondaryText = tr(popup.cancelText)
        )
        is SystemPopup.Success -> PopupVisualStyle(
            badge = trServer(popup.badge),
            title = trServer(popup.title),
            message = trServer(popup.message),
            icon = Icons.Rounded.CheckCircle,
            badgeBg = EmeraldContainer,
            badgeFg = EmeraldSuccess,
            badgeBorder = EmeraldSuccess.copy(alpha = 0.35f),
            iconContainerBg = EmeraldContainer,
            iconTint = EmeraldSuccess,
            details = popup.detailLines,
            primaryText = tr("OK"),
            secondaryText = null
        )
        is SystemPopup.NetworkError -> PopupVisualStyle(
            badge = trServer(popup.badge),
            title = trServer(popup.title),
            message = trServer(popup.message),
            icon = if (tr(popup.badge) == "OFFLINE") Icons.Outlined.WifiOff else Icons.Outlined.ErrorOutline,
            badgeBg = RoseContainer,
            badgeFg = RoseError,
            badgeBorder = RoseError.copy(alpha = 0.35f),
            iconContainerBg = RoseContainer,
            iconTint = RoseError,
            details = emptyList(),
            primaryText = if (popup.canRetry) tr("Retry") else tr("OK"),
            secondaryText = if (popup.canRetry) tr("Close") else null
        )
    }

    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .testTag("royal_system_popup_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = CardBackground,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, WarmOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = style.badgeBg,
                                border = BorderStroke(1.dp, style.badgeBorder)
                            ) {
                                Text(
                                    text = style.badge.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        fontSize = 10.5.sp
                                    ),
                                    color = style.badgeFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = SoftBackground,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("system_popup_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr("Close Popup"),
                                    tint = MainText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(style.iconContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = style.title,
                                tint = style.iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = style.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                lineHeight = 22.sp
                            ),
                            color = MainText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = style.message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = SecondaryText
                    )

                    if (style.details.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TickerPeach.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, WarmOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                style.details.forEachIndexed { idx, (label, value) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr(label),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                            color = SecondaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr(value),
                                            style = RoyalNumericStyle.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MainText,
                                            maxLines = 1
                                        )
                                    }
                                    if (idx != style.details.lastIndex) {
                                        HorizontalDivider(color = WarmDivider)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (style.secondaryText != null) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("system_popup_secondary_button"),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, WarmOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardBackground,
                                    contentColor = SecondaryText
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = style.secondaryText,
                                    color = SecondaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = {
                                when (popup) {
                                    is SystemPopup.InsufficientBalance -> onAddFunds()
                                    is SystemPopup.ConfirmAction -> onConfirmAction(popup.kind)
                                    is SystemPopup.NetworkError -> if (popup.canRetry) onRetry() else onDismiss()
                                    is SystemPopup.ValidationError,
                                    is SystemPopup.MarketClosed,
                                    is SystemPopup.Success -> onDismiss()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(RoyalButtonGradient)
                                .testTag("system_popup_primary_button"),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = style.primaryText.uppercase(),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoyalSkeletonCard(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "royal_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "royal_skeleton_alpha"
    )
    val barColor = WarmDivider.copy(alpha = alpha)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(barColor)
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(barColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(barColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(barColor)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun RoyalSkeletonList(
    count: Int = 4,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .testTag("royal_skeleton_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            RoyalSkeletonCard()
        }
    }
}

/**
 * Single shared top-bar icon button used by every back / menu button in the app.
 * Same rounded square, border, surface and icon every time.
 */
@Composable
fun RoyalTopIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "top_bar_back_button"
) {
    val dark = LocalDarkMode.current
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (dark) DarkCardAlt else Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (dark) DarkBorderColor else Color(0xFFE3C9A8)),
        shadowElevation = 2.dp,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (dark) DarkInk else PeachInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** The one back button style for the whole app. */
@Composable
fun RoyalBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "top_bar_back_button"
) {
    RoyalTopIconButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = tr("Back"),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag
    )
}

/**
 * Peach screen header used by the "Royal Club" style screens:
 * flat back chevron + bold title on the left, wallet balance or a custom action on the right.
 */
@Composable
fun PeachScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    onOpenMenu: (() -> Unit)? = null,
    walletDisplay: String? = null,
    onWalletClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val dark = LocalDarkMode.current
    val titleText = tr(title)
    // Long titles shrink a little instead of showing "..." next to the wallet badge.
    var titleSize by remember(titleText) { mutableStateOf(21.sp) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val menuAction = onBack ?: onOpenMenu
        if (menuAction != null) {
            RoyalTopIconButton(
                icon = if (onBack != null) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Menu,
                contentDescription = if (onBack != null) tr("Back") else tr("Open Menu"),
                onClick = menuAction
            )
        }
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = titleSize,
                letterSpacing = 0.2.sp
            ),
            color = if (dark) DarkInk else PeachInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout ->
                if (layout.hasVisualOverflow && titleSize.value > 14f) {
                    titleSize = (titleSize.value - 1f).sp
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(start = if (menuAction != null) 2.dp else 14.dp)
        )
        if (!walletDisplay.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (onWalletClick != null) Modifier.clickable(onClick = onWalletClick) else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("header_wallet_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = tr("Wallet Balance"),
                    tint = if (dark) DarkInk else PeachInk,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = walletDisplay,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = if (dark) DarkInk else PeachInk,
                    maxLines = 1
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(4.dp))
            trailing()
        }
    }
}

