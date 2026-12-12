package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameModeCategory
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketScheduleItem
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.VioletGradientStart
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.delay

/**
 * Clean VIP Market Game Modes Grid (SCREEN_MARKET_PLAY = 20):
 * Sticky Header (Back, Crown-"R" badge, Market Title + GAME MODES, Wallet Pill, Notification Bell)
 * followed directly by the 2-column grid of all 18 game modes.
 */
@Composable
fun buildMarketPlayPage(
    uiState: RoyalClubUiState,
    initialMarketId: String,
    onOpenModeDetail: (marketId: String, modeIndex: Int) -> Unit,
    onMarketClosed: (MarketScheduleItem) -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onBack: () -> Unit
) {
    val selectedMarket: MarketScheduleItem? = remember(uiState.markets, initialMarketId) {
        uiState.markets.firstOrNull { it.id == initialMarketId } ?: uiState.markets.firstOrNull()
    }

    // The phone clock decides if the cards can open a mode, so a closed market
    // cannot be entered even when the admin switch is still on.
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            clockNow = System.currentTimeMillis()
        }
    }
    val liveStatus = remember(selectedMarket?.openTime, selectedMarket?.closeTime, clockNow) {
        val market = selectedMarket
        if (market == null) null
        else runCatching { MarketLiveClock.status(market.openTime, market.closeTime, clockNow) }.getOrNull()
    }
    val marketPlayable = selectedMarket?.isOpen == true &&
        (liveStatus == null || liveStatus.phase == MarketLivePhase.RUNNING)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_market_play")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.PLAY,
            title = selectedMarket?.marketName ?: "MARKET PLAY",
            subtitle = "GAME MODES",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .cinematicBackground()
        ) {
            val columnCount = when {
                maxWidth >= 840.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            if (uiState.isLoading && selectedMarket == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(modifier = Modifier.padding(24.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryPurple)
                            Text("Loading market directory...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (selectedMarket == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 420.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("No Market Selected", style = MaterialTheme.typography.titleMedium, color = MainText)
                            RoyalPrimaryButton(text = "Back to Home", onClick = onBack)
                        }
                    }
                }
            } else {
                val rows = remember(columnCount) {
                    GameModeDirectory.GAME_MODES.chunked(columnCount)
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("market_play_scroll_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(
                        items = rows,
                        key = { row -> row.joinToString("-") { it.index.toString() } },
                        contentType = { "game_mode_row" }
                    ) { rowItems ->
                        Row(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { mode ->
                                VipGameModeCard(
                                    mode = mode,
                                    isPlayable = marketPlayable,
                                    onClick = {
                                        if (marketPlayable) {
                                            onOpenModeDetail(selectedMarket.id, mode.index)
                                        } else {
                                            onMarketClosed(selectedMarket)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(208.dp)
                                )
                            }
                            repeat(columnCount - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    item(key = "bottom_spacer", contentType = "spacer") {
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VipGameModeCard(
    mode: GameModeInfo,
    isPlayable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = mode.visualStyle
    val gradient = remember(style.gradientStart, style.gradientEnd) {
        Brush.horizontalGradient(listOf(style.gradientStart, style.gradientEnd))
    }
    val modeIcon = remember(mode.category) { modeCategoryIcon(mode.category) }

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("game_mode_card_${mode.index}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = style.gradientStart.copy(alpha = 0.11f)
                ) {
                    Text(
                        text = style.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = style.gradientStart,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SoftBackground,
                    border = BorderStroke(1.dp, WarmOutline)
                ) {
                    Text(
                        text = "${mode.multiplier}x",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MainText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .shadow(2.dp, CircleShape, ambientColor = style.gradientStart, spotColor = style.gradientStart)
                    .clip(CircleShape)
                    .background(gradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = mode.name,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = mode.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = MainText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = mode.rateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isPlayable) gradient
                        else Brush.horizontalGradient(listOf(PurpleContainer, PurpleContainer))
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isPlayable) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isPlayable) Color.White else VioletGradientStart,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = if (isPlayable) "PLAY" else "CLOSED",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = if (isPlayable) Color.White else VioletGradientStart,
                    maxLines = 1
                )
            }
        }
    }
}

internal fun modeCategoryIcon(category: GameModeCategory): ImageVector {
    return when (category) {
        GameModeCategory.DIGIT -> Icons.Outlined.LooksOne
        GameModeCategory.JODI -> Icons.Outlined.Filter2
        GameModeCategory.PANNA -> Icons.Outlined.GridView
        GameModeCategory.MOTOR -> Icons.Outlined.AutoAwesomeMosaic
        GameModeCategory.SANGAM, GameModeCategory.ALL -> Icons.Outlined.Layers
    }
}
