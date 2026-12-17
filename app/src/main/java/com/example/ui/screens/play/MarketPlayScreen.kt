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
import androidx.compose.foundation.layout.width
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
    val modes = remember(marketRates) { modesForMarket(marketRates) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_market_play")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.example.ui.components.RoyalBackButton(onClick = onBack)
            Spacer(Modifier.width(4.dp))
            com.example.ui.components.RcpLogoBadge(size = 30.dp)

            Text(
                text = tr(selectedMarket?.marketName ?: "MARKET PLAY").uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = 0.4.sp
                ),
                color = com.example.ui.theme.PeachInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 6.dp)
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAddFunds)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("header_wallet_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = tr("Wallet"),
                    tint = com.example.ui.theme.PeachInk,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = uiState.walletDisplay,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = com.example.ui.theme.PeachInk,
                    maxLines = 1
                )
            }
        }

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
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(
                    items = modes,
                    key = { it.index },
                    contentType = { "game_mode_card" }
                ) { mode ->
                    val modeBlocked = closeOnlyWindow && needsOpenWindow(mode.index)
                    PeachModeCard(
                        mode = mode,
                        blocked = modeBlocked,
                        onClick = {
                            when {
                                !marketPlayable -> onMarketClosed(selectedMarket)
                                modeBlocked -> onModeBlocked(
                                    tr("{0} is available only during open bidding. Close bids are running now.", tr(mode.name))
                                )
                                else -> onOpenModeDetail(selectedMarket.id, mode.index)
                            }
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
private fun PeachModeCard(
    mode: GameModeInfo,
    blocked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (blocked) 0.45f else 1f)
            .shadow(elevation = 2.dp, shape = shape, ambientColor = Color(0x33B07A2A), spotColor = Color(0x33B07A2A))
            .clip(shape)
            .background(com.example.ui.theme.CardBackground)
            .border(1.dp, ModeCardBorder, shape)
            .clickable(onClick = onClick)
            .testTag("game_mode_card_${mode.index}")
            .padding(vertical = 11.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(elevation = 3.dp, shape = CircleShape, ambientColor = Color(0x557F037D), spotColor = Color(0x557F037D))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(ModeBadgeFill, ModeBadgeFillEnd)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = modeIconRes(mode.index)),
                contentDescription = tr(mode.name),
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr(mode.name),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp
            ),
            color = com.example.ui.theme.PeachInk,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        if (blocked) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr("OPEN TIME ONLY"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFB3261E),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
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
