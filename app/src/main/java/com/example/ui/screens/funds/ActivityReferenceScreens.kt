package com.example.ui.screens.funds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGradientPillButton
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPaginationBar
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CoralHighlight
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

private const val HISTORY_PAGE_SIZE = 6

@Composable
fun MyBidsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRepeatLatestBid: () -> Unit = {},
    onDismissError: () -> Unit = {}
) {
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val totalPages = remember(uiState.bidsReference.size) {
        ((uiState.bidsReference.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageItems = remember(uiState.bidsReference, safePage) {
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        val to = (from + HISTORY_PAGE_SIZE).coerceAtMost(uiState.bidsReference.size)
        if (from < to) uiState.bidsReference.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_my_bids")
    ) {
        RoyalVipStickyBar(
            title = "MY BIDS",
            subtitle = "PLACED BETS & HISTORY",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.activeError != null) {
                item(key = "bids_error") {
                    Box(modifier = Modifier.widthIn(max = 760.dp)) {
                        ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                    }
                }
            }

            // Header Counter + Repeat Latest Bid Button
            item(key = "bids_header_row") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CardBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        shadowElevation = 1.dp
                    ) {
                        Text(
                            text = "${uiState.bidsReference.size} Bets",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MainText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }

                    RoyalGradientPillButton(
                        text = "REPEAT LATEST BID",
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = onRepeatLatestBid,
                        modifier = Modifier.testTag("repeat_latest_bid_button")
                    )
                }
            }

            if (pageItems.isEmpty()) {
                item(key = "empty_bids") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("No Bids Placed Yet", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Select a market from the Market Board to place your first bid.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(pageItems, key = { it.id }) { bid ->
                    val estWin = (bid.amount * bid.multiplier).toLong()
                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .animateItem(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, WarmOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldContainer,
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = bid.id,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = OnGoldContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${bid.marketName} • ${bid.sessionLabel}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MainText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldContainer
                                ) {
                                    Text(
                                        text = bid.statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = EmeraldSuccess,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = WarmDivider)
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${bid.gameType} • Number: ${bid.numberValue}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MainText
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = bid.dateLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = SecondaryText
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹${bid.amount.toInt()}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = CoralHighlight
                                    )
                                    Text(
                                        text = "Est. Win: ₹$estWin",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bids_pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .padding(top = 4.dp, bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PassbookScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val totalPages = remember(uiState.passbookReference.size) {
        ((uiState.passbookReference.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageEntries = remember(uiState.passbookReference, safePage) {
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        val to = (from + HISTORY_PAGE_SIZE).coerceAtMost(uiState.passbookReference.size)
        if (from < to) uiState.passbookReference.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_passbook")
    ) {
        RoyalVipStickyBar(
            title = "PASSBOOK",
            subtitle = "TRANSACTION & REFUND LEDGER",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageEntries.isEmpty()) {
                item(key = "empty_passbook") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("No Passbook Entries Yet", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Deposits, bids, and payout transactions appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(pageEntries, key = { it.id }) { entry ->
                    val badgeBg = if (entry.isDebit) RoseContainer else EmeraldContainer
                    val badgeFg = if (entry.isDebit) RoseError else EmeraldSuccess

                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .animateItem(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, WarmOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldContainer,
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = entry.referenceCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = OnGoldContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MainText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(shape = CircleShape, color = badgeBg) {
                                    Text(
                                        text = if (entry.isDebit) "DEBIT" else "CREDIT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${entry.gameType} • ${entry.session} • #${entry.numberValue}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MainText
                            )
                            Text(
                                text = entry.dateTimeLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = SecondaryText
                            )

                            Spacer(Modifier.height(10.dp))

                            // 3-Column Summary Bar: BEFORE | DEBIT/CREDIT | AFTER
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBackground,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    PassbookStatCol(
                                        label = "BEFORE",
                                        value = "₹${formatMoney(entry.balanceBefore)}",
                                        valueColor = SecondaryText,
                                        alignment = Alignment.Start
                                    )
                                    PassbookStatCol(
                                        label = if (entry.isDebit) "DEBIT" else "CREDIT",
                                        value = "${if (entry.isDebit) "-" else "+"}₹${formatMoney(entry.amount)}",
                                        valueColor = badgeFg,
                                        alignment = Alignment.CenterHorizontally
                                    )
                                    PassbookStatCol(
                                        label = "AFTER",
                                        value = "₹${formatMoney(entry.balanceAfter)}",
                                        valueColor = DarkPurple,
                                        alignment = Alignment.End
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "passbook_pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .padding(top = 4.dp, bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PassbookStatCol(
    label: String,
    value: String,
    valueColor: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
            color = SecondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

@Composable
fun WithdrawalScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onSavePayoutDetails: (upi: String, holder: String, account: String, ifsc: String) -> Unit = { _, _, _, _ -> },
    onRequestWithdrawal: (amount: Double, destination: String) -> Unit = { _, _ -> },
    onDismissError: () -> Unit = {}
) {
    val saved = uiState.payoutDetails
    var amount by rememberSaveable { mutableStateOf("") }
    var upiInput by rememberSaveable(saved.upiIdOrPhone) { mutableStateOf(saved.upiIdOrPhone) }
    var holderName by rememberSaveable(saved.accountHolderName) { mutableStateOf(saved.accountHolderName) }
    var bankAccount by rememberSaveable(saved.bankAccountNumber) { mutableStateOf(saved.bankAccountNumber) }
    var ifscCode by rememberSaveable(saved.ifscCode) { mutableStateOf(saved.ifscCode) }
    var currentPage by rememberSaveable { mutableIntStateOf(1) }

    val totalPages = remember(uiState.withdrawals.size) {
        ((uiState.withdrawals.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageWithdrawals = remember(uiState.withdrawals, safePage) {
        val from = (safePage - 1) * HISTORY_PAGE_SIZE
        val to = (from + HISTORY_PAGE_SIZE).coerceAtMost(uiState.withdrawals.size)
        if (from < to) uiState.withdrawals.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_withdrawals")
    ) {
        RoyalVipStickyBar(
            title = "WITHDRAWALS",
            subtitle = "BANK DETAILS & PAYOUTS",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                // Centered Emblem & Gradient Balance Card
                RcpLogoBadge(size = 64.dp)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.55f)),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalButtonGradient)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AVAILABLE FOR WITHDRAWAL",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrightGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.walletDisplay,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(RoyalGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Pill-shaped white fields with golden-amber circular left icon containers
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Bank & Withdrawal Details")
                    Spacer(Modifier.height(10.dp))

                    RoyalTextField(
                        value = amount,
                        onValueChange = { amount = it.filter(Char::isDigit).take(7) },
                        label = "Withdrawal Amount (Min ₹100)",
                        placeholder = "e.g. 500",
                        leadingIcon = Icons.Outlined.AccountBalanceWallet,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("withdraw_amount_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it },
                        label = "UPI ID or Mobile Number",
                        placeholder = "name@upi or 10-digit mobile",
                        leadingIcon = Icons.Outlined.Smartphone
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = "Bank Account Holder Name",
                        placeholder = "Full Name",
                        leadingIcon = Icons.Outlined.Person
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = bankAccount,
                        onValueChange = { bankAccount = it },
                        label = "Bank Account No.",
                        leadingIcon = Icons.Outlined.AccountBalance
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = ifscCode,
                        onValueChange = { ifscCode = it.uppercase() },
                        label = "IFSC Code",
                        leadingIcon = Icons.Outlined.ConfirmationNumber
                    )

                    Spacer(Modifier.height(12.dp))

                    // Warm SECURITY NOTE Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "SECURITY NOTE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = OnGoldContainer
                                )
                                Text(
                                    text = "Verify your UPI ID, bank account number, and IFSC carefully. Requests are processed to your saved payout destination.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = OnGoldContainer
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    RoyalOutlinedButton(
                        text = "SAVE PAYOUT DETAILS",
                        onClick = { onSavePayoutDetails(upiInput, holderName, bankAccount, ifscCode) },
                        modifier = Modifier.testTag("save_payout_details_button")
                    )

                    Spacer(Modifier.height(10.dp))

                    RoyalPrimaryButton(
                        text = "REQUEST WITHDRAWAL",
                        onClick = {
                            val parsed = amount.toDoubleOrNull() ?: 0.0
                            onRequestWithdrawal(parsed, upiInput.ifBlank { bankAccount })
                            if (parsed >= 100.0 && parsed <= uiState.walletBalance) {
                                amount = ""
                            }
                        },
                        modifier = Modifier.testTag("request_withdrawal_button")
                    )
                }

                // Withdrawal History
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Withdrawal History")
                    Spacer(Modifier.height(10.dp))
                    if (pageWithdrawals.isEmpty()) {
                        Text(
                            text = "No withdrawal requests recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        pageWithdrawals.forEachIndexed { idx, wdr ->
                            val isDone = wdr.status.equals("COMPLETED", ignoreCase = true) ||
                                wdr.status.equals("SUCCESS", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wdr.id} • ₹${wdr.amount.toInt()}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = CoralHighlight
                                    )
                                    Text(
                                        text = "${wdr.destination} • ${wdr.timestamp}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = SecondaryText
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDone) EmeraldContainer else GoldContainer
                                ) {
                                    Text(
                                        text = wdr.status,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isDone) EmeraldSuccess else OnGoldContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (idx != pageWithdrawals.lastIndex) {
                                HorizontalDivider(color = WarmDivider)
                            }
                        }
                    }
                }

                if (uiState.withdrawals.isNotEmpty()) {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 }
                    )
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

private fun formatMoney(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}
