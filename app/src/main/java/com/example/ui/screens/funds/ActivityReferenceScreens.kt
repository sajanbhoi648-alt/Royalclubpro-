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
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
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
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        color = PurpleContainer,
                        border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "${uiState.bidsReference.size} Bets",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PrimaryPurple,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalGold,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onRepeatLatestBid)
                            .testTag("repeat_latest_bid_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Repeat Latest Bid",
                                tint = DarkPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Repeat Latest Bid",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = DarkPurple
                            )
                        }
                    }
                }
            }

            if (uiState.bidsReference.isEmpty()) {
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
                items(uiState.bidsReference, key = { it.id }) { bid ->
                    val estWin = (bid.amount * bid.multiplier).toLong()
                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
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
                                        color = PurpleContainer
                                    ) {
                                        Text(
                                            text = bid.id,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = PrimaryPurple,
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
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = PrimaryPurple
                                    )
                                    Text(
                                        text = "Est. Win: ₹$estWin",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.5.sp
                                        ),
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                        }
                    }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.passbookReference.isEmpty()) {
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
                items(uiState.passbookReference, key = { it.id }) { entry ->
                    val badgeBg = if (entry.isDebit) RoseContainer else EmeraldContainer
                    val badgeFg = if (entry.isDebit) RoseError else EmeraldSuccess

                    Card(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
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
                                    Surface(shape = RoundedCornerShape(8.dp), color = PurpleContainer) {
                                        Text(
                                            text = entry.referenceCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = PrimaryPurple,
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
                                        valueColor = PrimaryPurple,
                                        alignment = Alignment.End
                                    )
                                }
                            }
                        }
                    }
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
                fontWeight = FontWeight.Bold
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_withdrawals")
    ) {
        RoyalVipStickyBar(
            title = "WITHDRAWALS",
            subtitle = "PAYOUT REQUESTS",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                // Purple Wallet Header Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(PrimaryPurple, DarkPurple)))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "AVAILABLE FOR WITHDRAWAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = uiState.walletDisplay,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White
                        )
                    }
                }

                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Withdrawal Details")
                    Spacer(Modifier.height(10.dp))

                    RoyalTextField(
                        value = amount,
                        onValueChange = { amount = it.filter(Char::isDigit).take(7) },
                        label = "Withdrawal Amount (Min ₹100)",
                        placeholder = "e.g. 500",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("withdraw_amount_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it },
                        label = "UPI ID or Mobile Number",
                        placeholder = "name@upi or 10-digit mobile"
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = "Bank Account Holder Name",
                        placeholder = "Full Name"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyalTextField(
                            value = bankAccount,
                            onValueChange = { bankAccount = it },
                            label = "Bank Account No.",
                            modifier = Modifier.weight(1.3f)
                        )
                        RoyalTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it.uppercase() },
                            label = "IFSC Code",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Yellow SECURITY NOTE Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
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
                        text = "Request Withdrawal",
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
                    if (uiState.withdrawals.isEmpty()) {
                        Text(
                            text = "No withdrawal requests recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        uiState.withdrawals.forEachIndexed { idx, wdr ->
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
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MainText
                                    )
                                    Text(
                                        text = "${wdr.destination} • ${wdr.timestamp}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = SecondaryText
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (wdr.status == "COMPLETED") EmeraldContainer else GoldContainer
                                ) {
                                    Text(
                                        text = wdr.status,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (wdr.status == "COMPLETED") EmeraldSuccess else OnGoldContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (idx != uiState.withdrawals.lastIndex) {
                                HorizontalDivider(color = WarmDivider)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMoney(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}
