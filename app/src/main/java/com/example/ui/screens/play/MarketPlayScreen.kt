package com.example.ui.screens.play

import com.example.ui.components.cinematicBackground

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.GameModeCategory
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo
import com.example.domain.model.MarketLiveClock
import com.example.domain.model.MarketLivePhase
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.modesForMarket
import com.example.ui.screens.play.BidCalculators.needsOpenWindow
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PeachCanvasBrush
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachInk
import com.example.ui.theme.PeachMutedInk
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.delay
import com.example.ui.i18n.tr

private val ModeCardBorder = Color(0xFFF2C078)
private val ModeBadgeFill = Color(0xFF7F037D)
private val ModeBadgeFillEnd = Color(0xFFA4089B)
private val ModeLabelInk = Color(0xFF3A2A14)

/**
 * Peach market game-mode grid: back arrow, market name, wallet and a two column
 * card grid. Each card holds a round icon badge and the mode name.
 */
@Composable
fun buildMarketPlayPage(
    uiState: RoyalClubUiState,
    initialMarketId: String,
    onOpenModeDetail: (marketId: String, modeIndex: Int) -> Unit,
    onMarketClosed: (MarketScheduleItem) -> Unit = {},
    onModeBlocked: (String) -> Unit = {},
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
    // Server flags decide the live session: after open bidding ends, only
    // close-time games stay usable and the rest of the cards get blocked.
    val openWindowOpen = selectedMarket?.openBidsOpen == true
    val closeWindowOpen = selectedMarket?.closeBidsOpen == true
    val marketPlayable = selectedMarket?.isOpen == true &&
        (openWindowOpen || closeWindowOpen) &&
        (liveStatus == null || liveStatus.phase == MarketLivePhase.RUNNING)
    val closeOnlyWindow = !openWindowOpen && closeWindowOpen
    val marketRates = selectedMarket?.rateCard.orEmpty()
    val allModes = remember(marketRates) { modesForMarket(marketRates) }
    // Close-only window: open-window modes are hidden, the remaining close modes stay.
    val modes = remember(allModes, closeOnlyWindow) {
        if (closeOnlyWindow) allModes.filter { !needsOpenWindow(it.index) && it.index != 16 }
        else allModes
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_market_play")
    ) {
        PlayHomeHeader(
            title = selectedMarket?.marketName ?: "MARKET PLAY",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        if (uiState.isLoading && selectedMarket == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = PeachGold)
                    Text(
                        text = tr("Loading market directory..."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PeachMutedInk
                    )
                }
            }
        } else if (selectedMarket == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = PeachGold,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = tr("No Market Selected"),
                        style = MaterialTheme.typography.titleMedium,
                        color = PeachInk
                    )
                    RoyalPrimaryButton(text = tr("Back to Home"), onClick = onBack)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("market_play_scroll_list"),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "play_hero", span = { GridItemSpan(2) }) {
                    PlayHeroCard(
                        marketName = selectedMarket.marketName,
                        openTime = selectedMarket.openTime,
                        closeTime = selectedMarket.closeTime,
                        playable = marketPlayable,
                        totalModes = modes.size
                    )
                }
                items(
                    items = modes,
                    key = { it.index },
                    contentType = { "game_mode_card" }
                ) { mode ->
                    PeachModeCard(
                        mode = mode,
                        onClick = {
                            if (!marketPlayable) onMarketClosed(selectedMarket)
                            else onOpenModeDetail(selectedMarket.id, mode.index)
                        }
                    )
                }

                item(key = "bottom_spacer", span = { GridItemSpan(2) }) {
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayHeroCard(
    marketName: String,
    openTime: String,
    closeTime: String,
    playable: Boolean,
    totalModes: Int
) {
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF2A3554),
        shadowElevation = 6.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.HomeGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().testTag("play_hero_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))))
                .padding(16.dp)
        ) {
            Text(text = tr("PLAY ZONE").uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.2.sp), color = com.example.ui.theme.HomeGoldLight)
            Spacer(Modifier.height(4.dp))
            Text(text = tr(marketName), style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.shadow(3.dp, RoundedCornerShape(99.dp), ambientColor = Color(0xFF8E1C8C), spotColor = Color(0xFF8E1C8C)).clip(RoundedCornerShape(99.dp)).background(Brush.linearGradient(listOf(Color(0xFFB81C86), Color(0xFF8E1C8C)))).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (playable) Color(0xFF69F0AE) else Color.White))
                    Text(text = (if (playable) tr("LIVE") else tr("CLOSED")) + " · $totalModes " + tr("GAMES"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.5.sp), color = Color.White)
                }
                Text(text = "${tr("Open")} $openTime · ${tr("Close")} $closeTime", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = Color(0xFFD9DEEC), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PeachModeCard(
    mode: GameModeInfo,
    blocked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (blocked) 0.45f else 1f)
            .clickable(onClick = onClick)
            .testTag("game_mode_card_${mode.index}"),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.HomeGold.copy(alpha = 0.55f)),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(Brush.linearGradient(listOf(Color(0xFF8E1C8C), com.example.ui.theme.HomeGold))))
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(62.dp).border(3.dp, Color(0xFFF7E3B4), CircleShape).shadow(elevation = 6.dp, shape = CircleShape, ambientColor = Color(0xFF8E1C8C), spotColor = Color(0xFF8E1C8C)).clip(CircleShape).background(com.example.ui.theme.HomeIconGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painter = painterResource(id = modeIconRes(mode.index)), contentDescription = tr(mode.name), modifier = Modifier.size(42.dp))
                }
                Spacer(Modifier.height(9.dp))
                Text(text = tr(mode.name), style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp), color = Color(0xFF1F1A3D), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text(text = "%02d · ".format(mode.index + 1) + tr("PLAY") + " ›", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp), color = Color(0xFF8E1C8C))
            }
        }
    }
}

internal fun modeIconRes(index: Int): Int = when (index) {
    0 -> R.drawable.ic_game_mode_00
    1 -> R.drawable.ic_game_mode_01
    2 -> R.drawable.ic_game_mode_02
    3 -> R.drawable.ic_game_mode_03
    4 -> R.drawable.ic_game_mode_04
    5 -> R.drawable.ic_game_mode_05
    6 -> R.drawable.ic_game_mode_06
    7 -> R.drawable.ic_game_mode_07
    8 -> R.drawable.ic_game_mode_08
    9 -> R.drawable.ic_game_mode_09
    10 -> R.drawable.ic_game_mode_10
    11 -> R.drawable.ic_game_mode_11
    12 -> R.drawable.ic_game_mode_12
    13 -> R.drawable.ic_game_mode_13
    14 -> R.drawable.ic_game_mode_14
    15 -> R.drawable.ic_game_mode_15
    16 -> R.drawable.ic_game_mode_16
    17 -> R.drawable.ic_game_mode_17
    else -> R.drawable.ic_game_mode_00
}

internal fun modeIcon(index: Int, category: GameModeCategory): ImageVector {
    return when (index) {
        0 -> Icons.Outlined.LooksOne
        1 -> Icons.Outlined.Dialpad
        2 -> Icons.Outlined.Link
        3 -> Icons.Outlined.GridView
        4 -> Icons.Outlined.ConfirmationNumber
        5 -> Icons.Outlined.AutoAwesomeMosaic
        6 -> Icons.Outlined.Layers
        7 -> Icons.Outlined.ViewModule
        8 -> Icons.Outlined.WorkspacePremium
        9 -> Icons.Outlined.Category
        10 -> Icons.Outlined.Speed
        11 -> Icons.Outlined.Autorenew
        12 -> Icons.Outlined.LocalFireDepartment
        13 -> Icons.Outlined.FamilyRestroom
        14 -> Icons.Outlined.DonutLarge
        15 -> Icons.Outlined.Hub
        16 -> Icons.Outlined.PieChart
        17 -> Icons.Outlined.Album
        else -> modeCategoryIcon(category)
    }
}

internal fun modeCategoryIcon(category: GameModeCategory): ImageVector {
    return when (category) {
        GameModeCategory.DIGIT -> Icons.Outlined.LooksOne
        GameModeCategory.JODI -> Icons.Outlined.Link
        GameModeCategory.PANNA -> Icons.Outlined.GridView
        GameModeCategory.MOTOR -> Icons.Outlined.AutoAwesomeMosaic
        GameModeCategory.SANGAM, GameModeCategory.ALL -> Icons.Outlined.Layers
    }
}
