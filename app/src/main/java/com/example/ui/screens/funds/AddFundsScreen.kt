package com.example.ui.screens.funds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPaginationBar
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

private enum class DepositMethod(val label: String) {
    UPI("UPI"),
    BANK_TRANSFER("BANK TRANSFER")
}

private const val DEPOSIT_PAGE_SIZE = 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFundsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onAddFunds: (amount: Double, method: String) -> Unit = { _, _ -> },
    onSavePayoutDetails: (upi: String, holder: String, account: String, ifsc: String) -> Unit = { _, _, _, _ -> },
    onDismissError: () -> Unit = {}
) {
    val presetAmounts = listOf("100", "500", "1000", "2000", "5000")
    var amountInput by rememberSaveable { mutableStateOf("500") }
    var selectedMethod by rememberSaveable { mutableStateOf(DepositMethod.UPI) }
    var showManagePayoutDialog by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableIntStateOf(1) }

    val savedPayout = uiState.payoutDetails
    val totalPages = remember(uiState.deposits.size) {
        ((uiState.deposits.size + DEPOSIT_PAGE_SIZE - 1) / DEPOSIT_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageDeposits = remember(uiState.deposits, safePage) {
        val from = (safePage - 1) * DEPOSIT_PAGE_SIZE
        val to = (from + DEPOSIT_PAGE_SIZE).coerceAtMost(uiState.deposits.size)
        if (from < to) uiState.deposits.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .testTag("screen_add_funds")
    ) {
        RoyalVipStickyBar(
            title = "ADD FUNDS",
            subtitle = "INSTANT WALLET TOP-UP",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = null,
            onNotificationClick = onOpenNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                // Balance Hero Card with Violet-to-Magenta Gradient
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.5f)),
                    shadowElevation = 5.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalButtonGradient)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "CURRENT WALLET BALANCE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BrightGold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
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
                            Spacer(Modifier.width(10.dp))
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
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Member ID: ${uiState.memberProfile?.memberId?.ifBlank { "Pending" } ?: "Pending"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Deposit Method + Saved Payout Details + Amount + Quick Chips
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Top-Up Method")
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DepositMethod.entries.forEach { method ->
                            val selected = selectedMethod == method
                            Surface(
                                shape = CircleShape,
                                color = if (selected) Color.Transparent else CardBackground,
                                border = BorderStroke(1.dp, if (selected) MagentaGradientEnd else WarmOutline),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) Modifier.background(RoyalButtonGradient) else Modifier
                                    )
                                    .clickable { selectedMethod = method }
                                    .testTag("payment_method_${method.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (method == DepositMethod.UPI) Icons.Outlined.Smartphone else Icons.Outlined.AccountBalance,
                                        contentDescription = null,
                                        tint = if (selected) BrightGold else RoyalGold,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = method.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else MainText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Saved Payout Details Box + MANAGE UPI / BANK DETAILS >
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "PAYOUT DETAILS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = SecondaryText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "UPI: ${savedPayout.upiIdOrPhone}  •  Bank: ${savedPayout.bankAccountNumber}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MainText
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = CardBackground,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showManagePayoutDialog = true }
                                    .testTag("manage_payout_details_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "MANAGE UPI / BANK DETAILS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = PrimaryPurple
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MagentaGradientEnd,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    RoyalTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter(Char::isDigit).take(7) },
                        label = "Enter Amount (₹)",
                        placeholder = "100 - 5000",
                        leadingIcon = Icons.Outlined.AccountBalanceWallet,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("add_funds_amount_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetAmounts.forEach { preset ->
                            val selected = amountInput == preset
                            FilterChip(
                                selected = selected,
                                onClick = { amountInput = preset },
                                label = {
                                    Text(
                                        text = "+₹$preset",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MagentaGradientEnd,
                                    selectedLabelColor = Color.White,
                                    containerColor = CardBackground,
                                    labelColor = MainText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = WarmOutline
                                ),
                                modifier = Modifier.testTag("amount_chip_$preset")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    RoyalPrimaryButton(
                        text = "ADD FUNDS",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            onAddFunds(amt, selectedMethod.label)
                        },
                        modifier = Modifier.testTag("add_funds_proceed_button")
                    )
                }

                // Recent Deposits (Fund History)
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Fund History")
                    Spacer(Modifier.height(8.dp))
                    if (pageDeposits.isEmpty()) {
                        Text(
                            text = "No deposits recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    } else {
                        pageDeposits.forEachIndexed { idx, dep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dep.id} • ${dep.method}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MainText
                                    )
                                    Text(
                                        text = dep.timestamp,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = SecondaryText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+₹${dep.amount.toInt()}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = EmeraldSuccess
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Surface(shape = CircleShape, color = EmeraldContainer) {
                                        Text(
                                            text = dep.status,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (idx != pageDeposits.lastIndex) {
                                HorizontalDivider(color = WarmDivider)
                            }
                        }
                    }
                }

                if (uiState.deposits.isNotEmpty()) {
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

    if (showManagePayoutDialog) {
        var upi by rememberSaveable(savedPayout.upiIdOrPhone) { mutableStateOf(savedPayout.upiIdOrPhone) }
        var holder by rememberSaveable(savedPayout.accountHolderName) { mutableStateOf(savedPayout.accountHolderName) }
        var acc by rememberSaveable(savedPayout.bankAccountNumber) { mutableStateOf(savedPayout.bankAccountNumber) }
        var ifsc by rememberSaveable(savedPayout.ifscCode) { mutableStateOf(savedPayout.ifscCode) }

        ProModalDialog(
            badge = "BANK & UPI DETAILS",
            title = "Account Setup",
            description = "Save your default UPI ID and bank details for payouts.",
            confirmText = "SAVE",
            cancelText = "Cancel",
            onDismiss = { showManagePayoutDialog = false },
            onConfirm = {
                onSavePayoutDetails(upi, holder, acc, ifsc)
                showManagePayoutDialog = false
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RcpLogoBadge(size = 56.dp)
                RoyalTextField(
                    value = upi,
                    onValueChange = { upi = it },
                    label = "UPI ID / Mobile",
                    leadingIcon = Icons.Outlined.Smartphone
                )
                RoyalTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = "Account Holder",
                    leadingIcon = Icons.Outlined.Person
                )
                RoyalTextField(
                    value = acc,
                    onValueChange = { acc = it },
                    label = "Bank Account No.",
                    leadingIcon = Icons.Outlined.AccountBalance
                )
                RoyalTextField(
                    value = ifsc,
                    onValueChange = { ifsc = it.uppercase() },
                    label = "IFSC Code",
                    leadingIcon = Icons.Outlined.ConfirmationNumber
                )
            }
        }
    }
}
