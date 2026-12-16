package com.example.ui.screens.dashboard

import com.example.ui.components.cinematicBackground

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.app.Activity
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.LiveMarketResultSummary
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MarketBidSession
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketLiveStatus
import com.example.domain.model.ResultDeclarationStatus
import androidx.core.view.WindowCompat
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ProModalDialog
import coil.compose.AsyncImage
import com.example.ui.components.RoyalSkeletonList
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldDeep
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeGoldScript
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeLiveGreen
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeNavyDeep
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachBottom
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.HomePlayGradient
import com.example.ui.theme.HomeResultInk
import com.example.ui.theme.HomeStripNavy
import com.example.ui.theme.ArchivoFontFamily
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PacificoFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.RobotoFontFamily
import com.example.ui.theme.RoyalNumericStyle
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.theme.dk
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.CardBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.BrightGold


private fun findActivityWindow(context: Context): Window? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current.window
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

/**
 * 360dp is the design width. Narrow screens (for example 320dp) shrink the text
 * so nothing gets cut. Wider phones and tablets grow the text gently, so the
 * same screen looks right on every device.
 */
private const val HomeDesignWidthDp = 360f

/** Home content stays in a phone-width column, centred on tablets and wide screens. */
private val HomeContentMaxWidth = 420.dp

@Composable
private fun homeTextScale(): Float {
    val screenWidth = LocalConfiguration.current.screenWidthDp.toFloat()
    val width = screenWidth.coerceAtMost(HomeContentMaxWidth.value)
    return when {
        width >= HomeDesignWidthDp -> (1f + (width - HomeDesignWidthDp) / HomeDesignWidthDp * 0.35f)
            .coerceAtMost(1.1f)
        else -> (width / HomeDesignWidthDp) * 0.95f
    }
}

/** Text size of the Home design, scaled for the current screen width. */
@Composable
private fun homeText(base: Float): TextUnit = (base * homeTextScale()).sp

// The round megaphone badge uses the Home brand gradient.
private val HomeTickerBadgeGradient = HomeActionGradient

/**
 * White pill strip with a gradient megaphone badge and one bold line of text
 * that slides right to left without a break, with soft fades at both ends.
 */
@Composable
private fun HomeAnnouncementMarquee(
    message: String,
    dark: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textStyle = TextStyle(
        fontFamily = RobotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = homeText(14.5f),
        lineHeight = homeText(16f),
        letterSpacing = 0.2.sp
    )
    val gapPx = with(density) { 48.dp.toPx() }
    // An empty admin text must never leave the strip blank.
    val safeMessage = message.ifBlank { tr("Welcome to our family ★ Stay tuned for new updates ★") }
    // Exact text width, measured once, so the loop is seamless at every screen size.
    val textWidthPx = remember(safeMessage, textStyle.fontSize, density) {
        runCatching {
            measurer.measure(
                text = safeMessage,
                style = textStyle,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints()
            ).size.width.toFloat()
        }.getOrDefault(0f)
    }
    val cyclePx = textWidthPx + gapPx

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(50))
            .border(width = 1.5.dp, brush = HomeTickerBadgeGradient, shape = RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(if (dark) HomeNavyLight else Color.White)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp)
            .testTag("home_ticker_strip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gradient circle with a white megaphone.
        Box(
            modifier = Modifier
                .padding(start = 5.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(HomeTickerBadgeGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Campaign,
                contentDescription = tr("Announcements"),
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, end = 6.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val stripWidthPx = with(density) { maxWidth.toPx() }
            val fitsStrip = textWidthPx > 0f && textWidthPx <= stripWidthPx
            if (fitsStrip) {
                // Short notice sits still and shows in full, never cut.
                Text(
                    text = safeMessage,
                    style = textStyle,
                    color = if (dark) Color.White else HomeInk,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Steady scroll: one full pass, then the next copy starts exactly
                // where the first one ended, so the strip is never empty.
                val durationMs = with(density) {
                    ((cyclePx / 45.dp.toPx()) * 1000f).toInt().coerceIn(8000, 120000)
                }
                val transition = rememberInfiniteTransition(label = "home_ticker")
                val progress = transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = durationMs, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "home_ticker_progress"
                )
                val copies = if (cyclePx <= 0f) {
                    2
                } else {
                    ((stripWidthPx / cyclePx).toInt() + 3).coerceIn(2, 40)
                }
                Row(
                    modifier = Modifier
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                        .graphicsLayer { translationX = -progress.value * cyclePx },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(copies) {
                        Text(
                            text = safeMessage,
                            style = textStyle,
                            color = if (dark) Color.White else HomeInk,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(64.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: RoyalClubUiState,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAddFunds: () -> Unit,
    onOpenWithdrawal: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenGameTiming: () -> Unit = {},
    onOpenGameRates: () -> Unit = {},
    onOpenMarketResults: () -> Unit = {},
    onOpenMarketCharts: (MarketScheduleItem) -> Unit,
    onOpenMarketPlay: (MarketScheduleItem) -> Unit,
    onExternalLaunchFallback: (String) -> Unit
) {
    val context = LocalContext.current
    val darkMode = uiState.preferences.darkModeEnabled
    // Keep the phone's status and navigation bars in the Home colours.
    val view = LocalView.current
    DisposableEffect(view, darkMode) {
        val window = findActivityWindow(view.context)
        if (window == null) {
            onDispose { }
        } else {
            runCatching {
                window.statusBarColor = if (darkMode) HomeNavyDeep.toArgb() else HomePeachTop.toArgb()
                window.navigationBarColor = if (darkMode) Color(0xFF0D1226).toArgb() else HomePeachBottom.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkMode
                controller.isAppearanceLightNavigationBars = !darkMode
            }
            onDispose { }
        }
    }
    val member = uiState.memberProfile
    var showInviteModal by rememberSaveable { mutableStateOf(false) }
    // Closed market tap shows the bidding timing pop-up instead of opening play.
    var closedMarketInfo by remember { mutableStateOf<MarketScheduleItem?>(null) }

    // Notice line from the admin panel Settings page runs right to left in the Home pill strip.
    val tickerMessage = trServer(uiState.noticeText)
    // An admin banner replaces the ROYAL CLUB wordmark strip, so the market list keeps its space.
    val hasAdminBanner = remember(uiState.announcements) {
        promoBanners(uiState.announcements).isNotEmpty()
    }

    val marketListState = rememberLazyListState()
    val safeMarkets = remember(uiState.markets) {
        MarketDataSanitizer.sanitizeList(uiState.markets)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (darkMode) Modifier.cinematicBackground()
                else Modifier.background(HomePeachWash)
            )
            .testTag("home_dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = HomeContentMaxWidth)
                .fillMaxSize()
        ) {
            HomeTopBar(
                    title = "ROYAL CLUB PRO",
                    walletDisplay = uiState.walletDisplay,
                    onOpenMenu = onOpenDrawer,
                    onWalletClick = onOpenAddFunds
                )

            HomeAnnouncementMarquee(
                message = tickerMessage,
                dark = darkMode,
                onClick = onOpenAnnouncements
            )

            HomePromoBanner(
                announcements = uiState.announcements,
                onOpenLink = { url ->
                    launchExternalUrl(
                        context = context,
                        url = url,
                        onFallback = { onOpenAnnouncements() }
                    )
                },
                onOpenAnnouncements = onOpenAnnouncements
            )

            if (!hasAdminBanner) {
                HomeBrandBanner()
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeQuickCard(
                    dark = darkMode,
                    onOpenAddFunds = onOpenAddFunds,
                    onOpenInvite = { showInviteModal = true },
                    onOpenWithdrawal = onOpenWithdrawal,
                    withdrawEnabled = uiState.withdrawEnabled,
                    whatsappEnabled = uiState.whatsappEnabled,
                    telegramEnabled = uiState.telegramEnabled,
                    onOpenWhatsApp = {
                        launchExternalUrl(
                            context = context,
                            url = uiState.supportWhatsappUrl,
                            onFallback = {
                                onExternalLaunchFallback(tr("WhatsApp unavailable. Check the support number in Settings."))
                            }
                        )
                    },
                    onOpenTelegram = {
                        launchExternalUrl(
                            context = context,
                            url = uiState.supportTelegramUrl,
                            onFallback = {
                                onExternalLaunchFallback(tr("Telegram unavailable. Check the support link in Settings."))
                            }
                        )
                    }
                )
            }

            if (uiState.activeError != null) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
                    ApiErrorBanner(
                        error = uiState.activeError,
                        onDismiss = onDismissError,
                        onRetry = onRefresh
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
            LazyColumn(
                state = marketListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_markets_scroll_list"),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
            if (safeMarkets.isEmpty() && uiState.isRefreshing) {
                item(key = "markets_loading_skeleton", contentType = "skeleton") {
                    RoyalSkeletonList(
                        count = 5,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            } else if (safeMarkets.isEmpty()) {
                item(key = "no_markets_empty", contentType = "empty_state") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = if (darkMode) HomeNavyLight else Color.White),
                        border = BorderStroke(1.dp, if (darkMode) Color.White.copy(alpha = 0.14f) else HomeOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tr("No Markets Available"),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (darkMode) Color.White else HomeInk
                            )
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E1C8C))
                            ) {
                                Text(tr("Refresh Markets"), color = Color.White)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = safeMarkets,
                    key = { it.id },
                    contentType = { "market_card" }
                ) { market ->
                    Box(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        RoyalMarketCard(
                            market = market,
                            dark = darkMode,
                            onOpenChart = { onOpenMarketCharts(market) },
                            onOpenPlay = {
                                if (isMarketOpenNow(market)) {
                                    onOpenMarketPlay(market)
                                } else {
                                    closedMarketInfo = market
                                }
                            }
                        )
                    }
                }
            }
            }
            }
            }
        }
    }

    closedMarketInfo?.let { market ->
        BiddingClosedDialog(
            market = market,
            onDismiss = { closedMarketInfo = null }
        )
    }

    if (showInviteModal) {
        ProModalDialog(
            badge = tr("INVITE FRIENDS"),
            title = tr("Share ROYAL CLUB PRO"),
            description = tr("Invite fellow members to install ROYAL CLUB PRO using your referral code."),
            confirmText = tr("Share Link"),
            cancelText = tr("Close"),
            onDismiss = { showInviteModal = false },
            onConfirm = {
                showInviteModal = false
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        tr("Join ROYAL CLUB PRO with my referral code {0}!", member?.memberId?.ifBlank { "ROYALCLUBPRO" } ?: "ROYALCLUBPRO")
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(Intent.createChooser(shareIntent, tr("Invite via")))
                } catch (_: Exception) {
                    onExternalLaunchFallback(tr("No share app available on this device."))
                }
            }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = dk(Color(0xFFFFF6E6), DarkCardAlt),
                border = BorderStroke(1.dp, HomeGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Referral Code"), style = MaterialTheme.typography.bodySmall, color = HomeMutedInk)
                    Text(
                        text = member?.memberId?.ifBlank { tr("Unassigned") } ?: tr("Unassigned"),
                        style = RoyalNumericStyle.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = dk(Color(0xFF4A2A7A), BrightGold)
                    )
                }
            }
        }
    }
}

/**
 * Floating server-sync panel. It shows while new market data is on the way.
 * It is drawn over the list and takes no layout space, so the cards never move.
 */
@Composable
private fun ServerSyncOverlay(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(280)) { -it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { -it / 2 },
        modifier = modifier
    ) {
        val tech = rememberInfiniteTransition(label = "server_sync_tech")
        val orbit = tech.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "server_sync_orbit"
        )
        val sweep = tech.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1350, easing = LinearEasing)),
            label = "server_sync_sweep"
        )
        val breath = tech.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(780, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "server_sync_breath"
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = HomeStripNavy.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.55f)),
            shadowElevation = 10.dp,
            modifier = Modifier.testTag("server_sync_overlay")
        ) {
            Column(
                modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Radar ring: one bright arc turns while the core pulses.
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val radius = size.minDimension / 2f
                        drawCircle(
                            color = Color(0xFF8E1C8C).copy(alpha = 0.9f),
                            radius = radius - 0.8f,
                            style = Stroke(width = 1.4f)
                        )
                        drawCircle(
                            color = HomeGold.copy(alpha = 0.25f + 0.65f * breath.value),
                            radius = radius * 0.42f
                        )
                        rotate(orbit.value) {
                            drawArc(
                                color = HomeGold,
                                startAngle = 0f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Spacer(Modifier.width(9.dp))
                    // Data line: a bright packet keeps travelling to the right.
                    Box(
                        modifier = Modifier
                            .width(58.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, HomeGold, Color.Transparent)
                                    )
                                )
                                .graphicsLayer { translationX = 36.dp.toPx() * sweep.value }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    title: String,
    walletDisplay: String?,
    onOpenMenu: () -> Unit,
    onWalletClick: () -> Unit
) {
    val sheen = rememberInfiniteTransition(label = "home_top_bar_sheen")
    val sheenX = sheen.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_top_bar_sheen_x"
    )
    val goldBrush = Brush.linearGradient(
        listOf(HomeGoldLight, HomeGold, HomeGoldDeep)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Menu, crest and app name sit together in one deep navy card.
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .testTag("header_brand_card"),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2A3554),
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.6f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))
                            )
                        )
                )
                // Slow gold sheen that crosses the card, like polished metal.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            drawContent()
                            val band = size.width * 0.38f
                            val startX = -band + (size.width + band * 2f) * sheenX.value
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFFFFF4D6).copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + band, size.height)
                                )
                            )
                        }
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 7.dp, end = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(HomeGoldLight.copy(alpha = 0.5f), HomeGold.copy(alpha = 0.26f))
                                )
                            )
                            .border(1.dp, HomeGold.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
                            .clickable(onClick = onOpenMenu)
                            .testTag("header_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = tr("Open Menu"),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    // Crest sits in a gold ring.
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
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.img_launcher_crest),
                                contentDescription = tr("Royal Club logo"),
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = tr(title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = homeText(13.5f),
                            letterSpacing = 0.5.sp,
                            brush = goldBrush
                        ),
                        color = HomeGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    // Wallet balance sits inside the same card, as a gold-trim pill.
                    Surface(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(onClick = onWalletClick)
                            .testTag("header_wallet_badge"),
                        shape = RoundedCornerShape(11.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = tr("Wallet Balance"),
                                tint = HomeGoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = walletDisplay ?: "₹0",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = RobotoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = homeText(13.5f),
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/*
 * Slider banners uploaded in the admin panel (Banners page).
 * The frame keeps a fixed 3:1 shape, so the image always fits the screen width
 * and the market list below never jumps while the picture loads.
 */
/* Admin banners are stored as base64 data URLs, which Coil cannot fetch. */
@Composable
private fun HomeBannerImage(dataUrl: String, contentDescription: String) {
    if (dataUrl.startsWith("http")) {
        AsyncImage(
            model = dataUrl,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        return
    }
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = dataUrl) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            decodeBannerDataUrl(dataUrl)
        }
    }
    bitmap?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

private fun decodeBannerDataUrl(dataUrl: String): android.graphics.Bitmap? {
    val marker = dataUrl.indexOf(',')
    if (marker <= 0) return null
    val header = dataUrl.substring(0, marker)
    val payload = dataUrl.substring(marker + 1)
    return runCatching {
        val bytes = if (header.contains("base64")) {
            android.util.Base64.decode(payload, android.util.Base64.DEFAULT)
        } else {
            Uri.decode(payload).toByteArray()
        }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

/** Admin panel banners that carry a real image (data URI or http link). */
private fun promoBanners(announcements: List<AnnouncementItem>): List<AnnouncementItem> =
    announcements.filter { item ->
        item.badge == "BANNER" &&
            item.fullContent.let { it.startsWith("data:image") || it.startsWith("http") }
    }

@Composable
private fun HomePromoBanner(
    announcements: List<AnnouncementItem>,
    onOpenLink: (String) -> Unit,
    onOpenAnnouncements: () -> Unit
) {
    val banners = remember(announcements) { promoBanners(announcements) }
    if (banners.isEmpty()) return

    var bannerIndex by remember(banners.size) { mutableStateOf(0) }
    LaunchedEffect(banners.size) {
        if (banners.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(4_500L)
                bannerIndex = (bannerIndex + 1) % banners.size
            }
        }
    }
    val current = banners[bannerIndex.coerceIn(0, banners.lastIndex)]

    Box(
        modifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f)
                .clip(RoundedCornerShape(12.dp))
                .background(HomeGoldLight)
                .testTag("home_promo_banner")
                .clickable {
                    val link = current.summary
                    if (link.startsWith("http")) onOpenLink(link) else onOpenAnnouncements()
                }
        ) {
            Crossfade(targetState = current, label = "home_banner_fade") { banner ->
                HomeBannerImage(
                    dataUrl = banner.fullContent,
                    contentDescription = tr(banner.title)
                )
            }
            if (banners.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    banners.indices.forEach { dot ->
                        Box(
                            modifier = Modifier
                                .size(if (dot == bannerIndex) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (dot == bannerIndex) Color.White
                                    else Color.White.copy(alpha = 0.55f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBrandBanner() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 5.dp)
            .testTag("home_brand_hero_banner"),
        contentAlignment = Alignment.Center
    ) {
        // Size the wordmark from the screen width so it always fills the banner
        // evenly on small and large phones.
        val titleSize = (maxWidth.value * 0.085f).coerceIn(22f, 31f).sp
        val starSize = titleSize * 0.88f
        val scriptSize = (titleSize.value * 0.55f).coerceIn(13f, 17f).sp

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val titleStyle = TextStyle(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = titleSize,
                letterSpacing = 0.5.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "★", fontSize = starSize, color = HomeGold)
                val shine = rememberInfiniteTransition(label = "brand_shine")
                val shineX = shine.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(3600, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "brand_shine_x"
                )
                Box(
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        // Slow gold sheen that crosses the wordmark, like real foil.
                        val band = size.width * 0.55f
                        val startX = -band + (size.width + band * 2f) * shineX.value
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + band, size.height)
                            )
                        )
                    }
                ) {
                    // Deep gold layer under the bright one: the embossed look of the reference banner.
                    Text(
                        text = "ROYAL CLUB",
                        style = titleStyle.copy(color = Color(0xFFB07A12)),
                        maxLines = 1,
                        modifier = Modifier.offset(y = 1.5.dp)
                    )
                    Text(
                        text = "ROYAL CLUB",
                        style = titleStyle.copy(
                            color = HomeGold,
                            shadow = Shadow(
                                color = Color(0x66FFFFFF),
                                offset = Offset(0f, -0.5f),
                                blurRadius = 2f
                            )
                        ),
                        maxLines = 1
                    )
                }
                Text(text = "★", fontSize = starSize, color = HomeGold)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(top = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .width(26.dp)
                        .clip(CircleShape)
                        .background(HomeGoldScript.copy(alpha = 0.45f))
                )
                Text(
                    text = tr("~ Welcome to Matka ~"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PacificoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = scriptSize,
                        letterSpacing = 0.2.sp
                    ),
                    color = HomeGoldScript,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .width(26.dp)
                        .clip(CircleShape)
                        .background(HomeGoldScript.copy(alpha = 0.45f))
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .height(2.dp)
                    .width(150.dp)
                    .clip(CircleShape)
                    .background(HomeGold.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
private fun HomeActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "home_action_scale"
    )
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color(0xFF8E1C8C),
                spotColor = Color(0xFF8E1C8C)
            )
            .clip(RoundedCornerShape(14.dp))
            .background(HomeActionGradient)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color(0xFF8E1C8C),
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr(label),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = homeText(11f),
                    lineHeight = homeText(13f),
                    letterSpacing = 0.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeQuickCard(
    dark: Boolean = false,
    onOpenAddFunds: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenWithdrawal: () -> Unit,
    withdrawEnabled: Boolean,
    whatsappEnabled: Boolean,
    telegramEnabled: Boolean,
    onOpenWhatsApp: () -> Unit,
    onOpenTelegram: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_card"),
        shape = RoundedCornerShape(16.dp),
        color = if (dark) HomeNavyLight else Color.White,
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                HomeActionButton(
                    label = tr("Add Funds"),
                    icon = Icons.Outlined.AccountBalance,
                    onClick = onOpenAddFunds,
                    modifier = Modifier.weight(1f).testTag("home_add_funds_button")
                )
                HomeActionButton(
                    label = tr("Invite & Earn"),
                    icon = Icons.Outlined.GroupAdd,
                    onClick = onOpenInvite,
                    modifier = Modifier.weight(1f).testTag("home_invite_button")
                )
                if (withdrawEnabled) {
                    HomeActionButton(
                        label = tr("Withdrawal"),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        onClick = onOpenWithdrawal,
                        modifier = Modifier.weight(1f).testTag("home_withdrawal_button")
                    )
                }
            }
            if (whatsappEnabled || telegramEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (whatsappEnabled) {
                        HomeContactRow(
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            accent = Color(0xFF25D366),
                            background = dk(Color(0xFFEAF9F0), Color(0xFF12301F)),
                            label = "WhatsApp",
                            onClick = onOpenWhatsApp,
                            modifier = Modifier.weight(1f).testTag("home_whatsapp_link")
                        )
                    }
                    if (telegramEnabled) {
                        HomeContactRow(
                            icon = Icons.AutoMirrored.Rounded.Send,
                            accent = Color(0xFF29A9EB),
                            background = dk(Color(0xFFEAF5FD), Color(0xFF1A2A3D)),
                            label = "Telegram",
                            onClick = onOpenTelegram,
                            modifier = Modifier.weight(1f).testTag("home_telegram_link")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContactRow(
    icon: ImageVector,
    accent: Color,
    background: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        // Only the name shows. The number and the link stay hidden.
        Text(
            text = tr(label),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = homeText(12f),
                letterSpacing = 0.2.sp
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = accent.copy(alpha = 0.55f),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun RoyalMarketCard(
    market: MarketScheduleItem,
    dark: Boolean = false,
    onOpenChart: () -> Unit,
    onOpenPlay: () -> Unit
) {
    val safeName = tr((market.marketName as String?).orEmpty().trim().ifBlank { "MARKET" })
    val safeOpenTime = remember(market.openTime) {
        (market.openTime as String?).orEmpty().trim().ifBlank { "--:--" }
    }
    val safeCloseTime = remember(market.closeTime) {
        (market.closeTime as String?).orEmpty().trim().ifBlank { "--:--" }
    }
    // Narrow phones get slimmer side lanes so the bid times keep one line.
    // Wide screens grow the lanes with the text so the card stays balanced.
    val cardScale = homeTextScale()
    val sideLane = if (LocalConfiguration.current.screenWidthDp < 340) 72.dp else 84.dp * cardScale
    val roundButton = 52.dp
    val safeRawResult = remember(market.resultDisplay) {
        (market.resultDisplay as String?).orEmpty().trim()
    }

    val formattedResult = remember(safeRawResult) {
        if (safeRawResult.isBlank() || safeRawResult.all { it == '*' || it == '-' || it == ' ' || it == '_' }) {
            "***-**-***"
        } else {
            // Compact form: "248 - 46 - 150" becomes "248-46-150".
            safeRawResult
                .replace(Regex("\\s*-\\s*"), "-")
                .replace(Regex("\\s+"), "")
        }
    }

    // Card entrance: each card fades and rises once, so the list feels alive.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 340, easing = FastOutSlowInEasing))
    }

    // When the server sends a new result, a light sweep crosses the number.
    var previousResult by remember { mutableStateOf(formattedResult) }
    val resultShine = remember { Animatable(1f) }
    LaunchedEffect(formattedResult) {
        if (previousResult != formattedResult) {
            previousResult = formattedResult
            resultShine.snapTo(0f)
            resultShine.animateTo(1f, tween(durationMillis = 760, easing = LinearEasing))
        }
    }

    // Live clock: the card shows the real open/close state without a refresh.
    val nowTick by produceState(initialValue = System.currentTimeMillis(), safeOpenTime, safeCloseTime) {
        while (true) {
            value = System.currentTimeMillis()
            kotlinx.coroutines.delay(15_000L)
        }
    }
    val liveStatus = remember(nowTick, safeOpenTime, safeCloseTime) {
        runCatching { MarketLiveClock.status(safeOpenTime, safeCloseTime, nowTick) }
            .getOrElse { MarketLiveStatus(MarketLivePhase.CLOSED, tr("Timing not set")) }
    }

    val marketLive = market.isOpen && liveStatus.phase == MarketLivePhase.RUNNING
    // Server flags: after the open result only close bids run until close time.
    val openBidActive = marketLive && market.openBidsOpen
    val closeBidActive = marketLive && market.closeBidsOpen
    val statusText = when {
        !market.isOpen -> tr("Closed for Today")
        liveStatus.phase == MarketLivePhase.CLOSED -> tr("Closed for Today")
        !market.openBidsOpen && market.closeBidsOpen -> tr("Close Bid Running")
        else -> liveStatus.label
    }
    val statusColor = when {
        !marketLive -> Color(0xFFE53935)
        closeBidActive -> Color(0xFF8E1C8C)
        else -> HomeLiveGreen
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 16f
                val cardScale = 0.985f + 0.015f * appear.value
                scaleX = cardScale
                scaleY = cardScale
            }
            .testTag("market_card_${market.id}"),
        shape = RoundedCornerShape(12.dp),
        color = if (dark) HomeNavyLight else Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left lane is as wide as the play lane, so the market name and the
            // result stay in the true centre of the card on every phone.
            Box(
                modifier = Modifier.width(sideLane),
                contentAlignment = Alignment.Center
            ) {
            // Round purple chart button from the supplied chart-button design.
            Image(
                painter = painterResource(id = R.drawable.ic_button_chart),
                contentDescription = tr("${safeName} chart"),
                modifier = Modifier
                    .size(roundButton)
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF8E1C8C),
                        spotColor = Color(0xFF8E1C8C)
                    )
                    .clickable(onClick = onOpenChart)
                    .testTag("market_chart_button_${market.id}")
            )
            }

            // Center: market name, result, open/close bid times.
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = safeName.uppercase(),
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = homeText(17f),
                        lineHeight = homeText(18f),
                        letterSpacing = 0.2.sp
                    ),
                    color = if (dark) Color.White else Color(0xFF1F1F1F),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = formattedResult,
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = homeText(16f),
                        lineHeight = homeText(17f),
                        letterSpacing = 0.6.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (dark) HomeGoldLight else Color(0xFF24379E),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            drawContent()
                            val progress = resultShine.value
                            if (progress < 1f) {
                                val band = size.width * 0.5f
                                val startX = -band + (size.width + band * 2f) * progress
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.85f),
                                            Color.Transparent
                                        ),
                                        start = Offset(startX, 0f),
                                        end = Offset(startX + band, size.height)
                                    )
                                )
                            }
                        }
                        .testTag("market_result_box_${market.id}")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp, start = 2.dp, end = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenChart)
                        .testTag("market_schedule_results_${market.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = tr("Open Bids :"),
                            style = TextStyle(
                                fontFamily = RobotoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = homeText(10.5f),
                                lineHeight = homeText(12f),
                                letterSpacing = 0.sp
                            ),
                            color = if (dark) Color(0xFFC9CFE0) else Color(0xFF3A3A3A),
                            maxLines = 1
                        )
                        Text(
                            text = safeOpenTime,
                            style = TextStyle(
                                fontSize = homeText(12.5f),
                                lineHeight = homeText(14f),
                                fontFamily = RobotoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (openBidActive) HomeLiveGreen else if (dark) Color(0xFFE7EAF3) else Color(0xFF2E2E2E),
                            maxLines = 1
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = tr("Close Bids :"),
                            style = TextStyle(
                                fontFamily = RobotoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = homeText(10.5f),
                                lineHeight = homeText(12f),
                                letterSpacing = 0.sp
                            ),
                            color = if (dark) Color(0xFFC9CFE0) else Color(0xFF3A3A3A),
                            maxLines = 1
                        )
                        Text(
                            text = safeCloseTime,
                            style = TextStyle(
                                fontSize = homeText(12.5f),
                                lineHeight = homeText(14f),
                                fontFamily = RobotoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (closeBidActive) (if (dark) HomeGoldLight else Color(0xFF8E1C8C)) else if (dark) Color(0xFFE7EAF3) else Color(0xFF2E2E2E),
                            maxLines = 1
                        )
                    }
                }
            }

            // Right: status text and the big round Play Game button.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(sideLane)
            ) {
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = homeText(9f),
                        lineHeight = homeText(10.5f),
                        letterSpacing = 0.sp
                    ),
                    color = statusColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(1.dp))

                Box(contentAlignment = Alignment.Center) {
                if (marketLive) {
                    // Soft ring that grows and fades: the market is running now.
                    // The animation exists only for a live market and its value is
                    // read in the draw phase, so closed cards and the screen tree
                    // are not recomposed on every frame.
                    val livePulse = rememberInfiniteTransition(label = "market_live_pulse")
                    val pulse = livePulse.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing)),
                        label = "market_live_pulse_value"
                    )
                    Canvas(modifier = Modifier.size(roundButton)) {
                        val p = pulse.value
                        val radius = size.minDimension / 2f
                        drawCircle(
                            color = HomeLiveGreen.copy(alpha = (1f - p) * 0.4f),
                            radius = radius + radius * 0.55f * p,
                            style = Stroke(width = 2f)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(roundButton)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF8E1C8C),
                            spotColor = Color(0xFF8E1C8C)
                        )
                        .clip(CircleShape)
                        .background(HomePlayGradient)
                        .clickable(onClick = onOpenPlay)
                        .semantics {
                            contentDescription = if (marketLive) {
                                tr("Play {0}", market.marketName)
                            } else {
                                tr("Market closed")
                            }
                        }
                        .testTag("market_play_button_${market.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (marketLive) {
                        // Round purple play button from the supplied play-button design.
                        Image(
                            painter = painterResource(id = R.drawable.ic_button_play),
                            contentDescription = null,
                            modifier = Modifier.size(roundButton)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = tr("Market closed"),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                }

                Spacer(Modifier.height(1.dp))

                Text(
                    text = tr("Play Game"),
                    style = TextStyle(
                        fontFamily = RobotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = homeText(10.5f),
                        lineHeight = homeText(11.5f),
                        letterSpacing = 0.sp
                    ),
                    color = if (dark) Color(0xFFE7EAF3) else Color(0xFF333333),
                    maxLines = 1
                )
            }
        }
    }
}

private fun isMarketOpenNow(market: MarketScheduleItem): Boolean {
    if (!market.isOpen) return false
    return runCatching {
        MarketLiveClock.status(market.openTime, market.closeTime, System.currentTimeMillis())
    }.getOrNull()?.phase != MarketLivePhase.CLOSED
}

/** Red X card with the market timing, shown when bidding is already closed. */
@Composable
private fun BiddingClosedDialog(
    market: MarketScheduleItem,
    onDismiss: () -> Unit
) {
    val marketName = tr((market.marketName as String?).orEmpty().trim().ifBlank { "MARKET" })
    val openTime = (market.openTime as String?).orEmpty().trim().ifBlank { "--:--" }
    val closeTime = (market.closeTime as String?).orEmpty().trim().ifBlank { "--:--" }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("bidding_closed_dialog"),
            shape = RoundedCornerShape(14.dp),
            color = CardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(dk(Color(0xFFFBE3E3), RoseContainer)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Bidding closed"),
                        tint = Color(0xFFE53935),
                        modifier = Modifier.size(54.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = tr("Bidding is Closed For Today"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE91E63),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = tr(marketName).uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MainText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))

                ClosedTimingRow(tr("Open Result Time :"), openTime)
                ClosedTimingRow(tr("Open Bid Last Time :"), openTime)
                ClosedTimingRow(tr("Close Result Time :"), closeTime)
                ClosedTimingRow(tr("Close Bid Last Time :"), closeTime)

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFE00000))
                        .clickable(onClick = onDismiss)
                        .testTag("bidding_closed_ok_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("OK"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ClosedTimingRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr(label),
            fontSize = 13.5.sp,
            color = SecondaryText
        )
        Text(
            text = tr(value),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MainText
        )
    }
}

fun launchExternalUrl(
    context: Context,
    url: String,
    onFallback: () -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onFallback()
    }
}
