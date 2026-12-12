package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground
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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPaginationBar
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.RoyalWalletSummaryCard
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.RoyalClubUiState

private const val FUNDS_HISTORY_PAGE_SIZE = 6

@Composable
fun FundsHubScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenAddFund: () -> Unit,
    onOpenWithdrawFund: () -> Unit,
    onOpenAddBankDetails: () -> Unit,
    onOpenAddUpiDetails: () -> Unit,
    onOpenDepositHistory: () -> Unit,
    onOpenWithdrawHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_funds_hub")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.FUNDS,
            title = "Funds",
            subtitle = "WALLET & BANKING",
            walletDisplay = uiState.walletDisplay,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFund
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Add Fund",
                    subtitle = "You can add fund to your wallet",
                    onClick = onOpenAddFund,
                    testTag = "funds_add_fund_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Withdraw Fund",
                    subtitle = "You can withdraw winnings",
                    onClick = onOpenWithdrawFund,
                    testTag = "funds_withdraw_fund_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Add Bank Details",
                    subtitle = "You can add your bank details for withdrawals",
                    onClick = onOpenAddBankDetails,
                    testTag = "funds_bank_details_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.Smartphone,
                    title = "Add UPI Details",
                    subtitle = "You can add your UPI details for withdrawals",
                    onClick = onOpenAddUpiDetails,
                    testTag = "funds_upi_details_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.History,
                    title = "Fund Deposit History",
                    subtitle = "You can see history of your deposit",
                    onClick = onOpenDepositHistory,
                    testTag = "funds_deposit_history_card"
                )
                HubOptionCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = "Fund Withdraw History",
                    subtitle = "You can see history of your fund withdrawals",
                    onClick = onOpenWithdrawHistory,
                    testTag = "funds_withdraw_history_card"
                )
            }
        }
    }
}

@Composable
fun WithdrawalScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRequestWithdrawal: (amount: Double, destination: String, method: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDismissError: () -> Unit = {}
) {
    val context = LocalContext.current
    val saved = uiState.payoutDetails
    val member = uiState.memberProfile
    var showTermsModal by rememberSaveable { mutableStateOf(true) }
    var amount by rememberSaveable { mutableStateOf("") }
    var selectedMethod by rememberSaveable { mutableStateOf(if (saved.upiIdOrPhone.isNotBlank()) "UPI" else "Bank") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_withdrawals")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.FUNDS,
            title = "Withdraw Fund",
            subtitle = "PAYOUT REQUEST",
            walletDisplay = uiState.walletDisplay,
            onBack = onBack,
            onWalletClick = onOpenAddFunds
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Withdrawal errors are already presented in the system popup dialog,
                // so no duplicate inline banner is shown here.

                RoyalWalletSummaryCard(
                    userName = member?.fullName.orEmpty(),
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay
                )

                // White WhatsApp Support Card (10:00 AM - 10:00 PM, +91 9172264511)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, WarmOutline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            launchExternalUrl(
                                context = context,
                                url = "https://wa.me/919172264511?text=Withdrawal%20Support%20Request",
                                onFallback = {}
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(WhatsAppGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Chat,
                                contentDescription = "WhatsApp Support",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "10:00 AM - 10:00 PM",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MainText
                            )
                            Text(
                                text = "+91 9172264511",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SecondaryText
                            )
                        }
                    }
                }

                Text(
                    text = "Withdraw Fund",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    ),
                    color = MainText
                )

                RoyalTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(7) },
                    label = "",
                    placeholder = "Enter Amount",
                    leadingIcon = Icons.Outlined.AccountBalanceWallet,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("withdraw_amount_input")
                )

                // Radio Selection: Bank / UPI
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, WarmOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMethod = "Bank" }
                        ) {
                            RadioButton(
                                selected = selectedMethod == "Bank",
                                onClick = { selectedMethod = "Bank" },
                                colors = RadioButtonDefaults.colors(selectedColor = NavyGradientStart)
                            )
                            Column {
                                Text(
                                    text = "Bank",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MainText
                                )
                                if (saved.bankAccountNumber.isNotBlank()) {
                                    Text(
                                        text = "${saved.bankName.ifBlank { "Bank" }} • ${saved.bankAccountNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = WarmDivider)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMethod = "UPI" }
                        ) {
                            RadioButton(
                                selected = selectedMethod == "UPI",
                                onClick = { selectedMethod = "UPI" },
                                colors = RadioButtonDefaults.colors(selectedColor = NavyGradientStart)
                            )
                            Column {
                                Text(
                                    text = "UPI",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MainText
                                )
                                if (saved.upiIdOrPhone.isNotBlank()) {
                                    Text(
                                        text = saved.upiIdOrPhone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                RoyalPrimaryButton(
                    text = "SEND REQUEST",
                    onClick = {
                        val parsed = amount.toDoubleOrNull() ?: 0.0
                        val destination = if (selectedMethod == "UPI") {
                            saved.upiIdOrPhone
                        } else {
                            saved.bankAccountNumber
                        }
                        onRequestWithdrawal(parsed, destination, selectedMethod) {
                            amount = ""
                        }
                    },
                    modifier = Modifier.testTag("request_withdrawal_button")
                )
            }
        }
    }

    if (showTermsModal) {
        Dialog(onDismissRequest = { showTermsModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, WarmOutline),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSlateCard)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "WITHDRAWAL LIMITS & TIMINGS",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White
                        )
                    }

                    Text(
                        text = "• Minimum Withdrawal: ₹500/-",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MainText
                    )
                    Text(
                        text = "• Maximum Withdrawal: ₹50,000/-",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MainText
                    )
                    Text(
                        text = "• Above ₹50,000/-: Manual request via WhatsApp support",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Text(
                        text = "• Withdrawal Timings: 09:00 AM – 11:59 PM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MainText
                    )
                    Text(
                        text = "• Processing Time: 12 – 24 Hours (except National Holidays)",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Text(
                        text = "Important Notice: Please verify your Bank / UPI details carefully before requesting withdrawal.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = RoseError
                    )

                    Spacer(Modifier.height(4.dp))

                    RoyalPrimaryButton(
                        text = "ACCEPT",
                        onClick = { showTermsModal = false },
                        modifier = Modifier.testTag("withdrawal_terms_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
fun AddBankDetailsScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onSaveBankDetails: (accountNo: String, holderName: String, bankName: String, ifscCode: String) -> Unit,
    onDismissError: () -> Unit = {}
) {
    val saved = uiState.payoutDetails
    var accountNumber by rememberSaveable(saved.bankAccountNumber) { mutableStateOf(saved.bankAccountNumber) }
    var holderName by rememberSaveable(saved.accountHolderName) { mutableStateOf(saved.accountHolderName) }
    var bankName by rememberSaveable(saved.bankName) { mutableStateOf(saved.bankName) }
    var ifscCode by rememberSaveable(saved.ifscCode) { mutableStateOf(saved.ifscCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_add_bank_details")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.BANK,
            title = "Add Bank Details",
            subtitle = "WITHDRAWAL BANK",
            walletDisplay = uiState.walletDisplay,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                RoyalTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter(Char::isDigit).take(24) },
                    label = "",
                    placeholder = "Enter Account Number",
                    leadingIcon = Icons.Outlined.AccountBalance,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("bank_account_number_input")
                )
                RoyalTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = "",
                    placeholder = "Enter Account Holder Name",
                    leadingIcon = Icons.Outlined.Person,
                    modifier = Modifier.testTag("bank_holder_name_input")
                )
                RoyalTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = "",
                    placeholder = "Enter Bank Name",
                    leadingIcon = Icons.Outlined.AccountBalanceWallet,
                    modifier = Modifier.testTag("bank_name_input")
                )
                RoyalTextField(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase().take(15) },
                    label = "",
                    placeholder = "Enter IFSC Code",
                    leadingIcon = Icons.Outlined.ConfirmationNumber,
                    modifier = Modifier.testTag("bank_ifsc_input")
                )

                Spacer(Modifier.height(6.dp))

                RoyalPrimaryButton(
                    text = "UPDATE BANK",
                    onClick = { onSaveBankDetails(accountNumber, holderName, bankName, ifscCode) },
                    modifier = Modifier.testTag("update_bank_button")
                )
            }
        }
    }
}

@Composable
fun AddUpiDetailsScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onSaveUpiDetails: (holderName: String, upiId: String) -> Unit,
    onDismissError: () -> Unit = {}
) {
    val saved = uiState.payoutDetails
    var holderName by rememberSaveable(saved.accountHolderName) { mutableStateOf(saved.accountHolderName) }
    var upiId by rememberSaveable(saved.upiIdOrPhone) { mutableStateOf(saved.upiIdOrPhone) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_add_upi_details")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.UPI,
            title = "Add UPI Details",
            subtitle = "INSTANT UPI PAYOUT",
            walletDisplay = uiState.walletDisplay,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                RoyalTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = "",
                    placeholder = "Enter Holder Name",
                    leadingIcon = Icons.Outlined.Person,
                    modifier = Modifier.testTag("upi_holder_name_input")
                )
                RoyalTextField(
                    value = upiId,
                    onValueChange = { upiId = it.trim() },
                    label = "",
                    placeholder = "Enter UPI ID (e.g. name@upi)",
                    leadingIcon = Icons.Outlined.Smartphone,
                    modifier = Modifier.testTag("upi_id_input")
                )

                Spacer(Modifier.height(6.dp))

                RoyalPrimaryButton(
                    text = "UPDATE UPI",
                    onClick = { onSaveUpiDetails(holderName, upiId) },
                    modifier = Modifier.testTag("update_upi_button")
                )
            }
        }
    }
}

@Composable
fun FundDepositHistoryScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val totalPages = remember(uiState.deposits.size) {
        ((uiState.deposits.size + FUNDS_HISTORY_PAGE_SIZE - 1) / FUNDS_HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageItems = remember(uiState.deposits, safePage) {
        val from = (safePage - 1) * FUNDS_HISTORY_PAGE_SIZE
        val to = (from + FUNDS_HISTORY_PAGE_SIZE).coerceAtMost(uiState.deposits.size)
        if (from < to) uiState.deposits.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_deposit_history")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.HISTORY,
            title = "Fund Deposit History",
            subtitle = "CREDIT RECORDS",
            walletDisplay = uiState.walletDisplay,
            onBack = onBack,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageItems.isEmpty()) {
                item(key = "empty_deposits", contentType = "empty_state") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("No Deposit Records Yet", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Completed wallet deposits will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(
                    items = pageItems,
                    key = { it.id },
                    contentType = { "fund_history_card" }
                ) { dep ->
                    val isRejected = dep.status.contains("REJECT", ignoreCase = true) ||
                        dep.status.contains("FAIL", ignoreCase = true)
                    FundHistoryCard(
                        timestamp = dep.timestamp,
                        statusText = if (isRejected) "Rejected" else "Success",
                        isSuccess = !isRejected,
                        isPending = false,
                        amountText = "₹${formatMoney(dep.amount)}",
                        transactionId = dep.id,
                        requestType = "Credit",
                        mode = dep.method
                    )
                }

                item(key = "deposits_pagination", contentType = "pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FundWithdrawHistoryScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val totalPages = remember(uiState.withdrawals.size) {
        ((uiState.withdrawals.size + FUNDS_HISTORY_PAGE_SIZE - 1) / FUNDS_HISTORY_PAGE_SIZE).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(1, totalPages)
    val pageItems = remember(uiState.withdrawals, safePage) {
        val from = (safePage - 1) * FUNDS_HISTORY_PAGE_SIZE
        val to = (from + FUNDS_HISTORY_PAGE_SIZE).coerceAtMost(uiState.withdrawals.size)
        if (from < to) uiState.withdrawals.subList(from, to) else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_withdraw_history")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.HISTORY,
            title = "Fund Withdraw History",
            subtitle = "PAYOUT RECORDS",
            walletDisplay = uiState.walletDisplay,
            onBack = onBack,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageItems.isEmpty()) {
                item(key = "empty_withdrawals", contentType = "empty_state") {
                    RoyalCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("No Withdrawal Records Yet", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Submitted withdrawal requests will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            } else {
                items(
                    items = pageItems,
                    key = { it.id },
                    contentType = { "fund_history_card" }
                ) { wdr ->
                    val isRejected = wdr.status.contains("REJECT", ignoreCase = true) ||
                        wdr.status.contains("FAIL", ignoreCase = true)
                    val isDone = wdr.status.equals("COMPLETED", ignoreCase = true) ||
                        wdr.status.equals("SUCCESS", ignoreCase = true) ||
                        wdr.status.equals("APPROVED", ignoreCase = true)
                    FundHistoryCard(
                        timestamp = wdr.timestamp,
                        statusText = when {
                            isRejected -> "Rejected"
                            isDone -> "Success"
                            else -> "Pending"
                        },
                        isSuccess = isDone,
                        isPending = !isDone && !isRejected,
                        amountText = "₹${formatMoney(wdr.amount)}",
                        transactionId = wdr.id,
                        requestType = "Debit",
                        mode = if (wdr.destination.contains("@")) "Upi" else "Bank"
                    )
                }

                item(key = "withdrawals_pagination", contentType = "pagination") {
                    RoyalPaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        onPrevious = { if (safePage > 1) currentPage = safePage - 1 },
                        onNext = { if (safePage < totalPages) currentPage = safePage + 1 },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FundHistoryCard(
    timestamp: String,
    statusText: String,
    isSuccess: Boolean,
    isPending: Boolean,
    amountText: String,
    transactionId: String,
    requestType: String,
    mode: String
) {
    val badgeColor = when {
        isSuccess -> EmeraldSuccess
        isPending -> RoyalGold
        else -> RoseError
    }
    val badgeIcon = when {
        isSuccess -> Icons.Rounded.CheckCircle
        isPending -> Icons.Rounded.Schedule
        else -> Icons.Rounded.Cancel
    }

    Card(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, WarmOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SecondaryText
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = statusText,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = RoyalGold
                )

                Text(
                    text = mode,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = NavyGradientStart
                )
            }

            HorizontalDivider(color = WarmDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Transaction ID",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SecondaryText
                    )
                    Text(
                        text = transactionId,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MainText
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Request Type",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SecondaryText
                    )
                    Text(
                        text = requestType,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MainText
                    )
                }
            }
        }
    }
}
