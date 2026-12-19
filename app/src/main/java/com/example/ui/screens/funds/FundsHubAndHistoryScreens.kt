package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground

import com.example.ui.components.PeachScreenHeader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import com.example.ui.i18n.formatDateInAppLanguage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.AuthInputValidator
import com.example.domain.model.IfscBranchInfo
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.delay
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.MainText as MainTextLight
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.PeachCanvasBrush as PeachCanvasBrushLight
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCanvasBrush
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkDivider
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachInk as PeachInkLight
import com.example.ui.theme.PeachMutedInk as PeachMutedInkLight
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText as SecondaryTextLight
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.theme.dk
import com.example.ui.theme.EmeraldContainer
import androidx.compose.foundation.layout.heightIn
import com.example.ui.components.RoyalPopupDialogFrame


private val PeachCanvasBrush: Brush
    @Composable get() = if (LocalDarkMode.current) DarkCanvasBrush else PeachCanvasBrushLight
private val PeachInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else PeachInkLight
private val PeachMutedInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else PeachMutedInkLight
private val MainText: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else MainTextLight
private val SecondaryText: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else SecondaryTextLight
private val PeachCardBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardColor else Color.White
private val PeachCardOutline: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else WarmOutline

private fun rupeeLabel(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)

/** Current time in India as minutes from midnight. */
private fun currentIstMinuteOfDay(): Int {
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata"))
    return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
}

private val PeachSuccessGreen: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF4ADE80) else Color(0xFF00994D)
private val PeachAmountTint = Color(0xFFF0A868)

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
        PeachScreenHeader(
            title = tr("Funds"),
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFund
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = tr("Add Fund"),
                    subtitle = tr("You can add fund to your wallet"),
                    onClick = onOpenAddFund,
                    testTag = "funds_add_fund_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.Payments,
                    title = tr("Withdraw Fund"),
                    subtitle = if (uiState.withdrawEnabled) tr("You can withdraw winnings") else tr("Withdrawals are paused right now"),
                    onClick = if (uiState.withdrawEnabled) onOpenWithdrawFund else ({}),
                    testTag = "funds_withdraw_fund_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalance,
                    title = tr("Add Bank Details"),
                    subtitle = tr("You can add your bank details for withdrawals"),
                    onClick = onOpenAddBankDetails,
                    testTag = "funds_bank_details_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.AccountBalance,
                    title = tr("Add UPI Details"),
                    subtitle = tr("You can add your UPI details for withdrawals"),
                    onClick = onOpenAddUpiDetails,
                    testTag = "funds_upi_details_card"
                )
                HubOptionCard(
                    icon = Icons.Outlined.History,
                    title = tr("Fund Deposit History"),
                    subtitle = tr("You can see history of your deposit"),
                    onClick = onOpenDepositHistory,
                    testTag = "funds_deposit_history_card"
                )
                HubOptionCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = tr("Fund Withdraw History"),
                    subtitle = tr("You can see history of your fund withdrawals"),
                    onClick = onOpenWithdrawHistory,
                    testTag = "funds_withdraw_history_card"
                )
            }
        }
    }
}




@Composable
private fun PopupSendRequestButton(sending: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (sending) {
                    Brush.horizontalGradient(listOf(Color(0xFFD8D8D8), Color(0xFFBBBBBB)))
                } else {
                    Brush.horizontalGradient(
                        listOf(Color(0xFFF2C14E), PeachGold, Color(0xFFC98C1C))
                    )
                }
            )
            .clickable(enabled = !sending, onClick = onClick)
            .padding(vertical = 15.dp)
            .testTag("withdraw_send_request_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = tr(if (sending) "SENDING REQUEST..." else "SEND REQUEST"),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    letterSpacing = 0.6.sp
                ),
                color = Color.White
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\u20B9",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PopupAccountOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Color(0xFFFFF6E5) else PeachCardBg,
        border = BorderStroke(1.5.dp, if (selected) PeachGold else PeachCardOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (selected) PeachGold else Color(0xFFF8F1E2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else PeachGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = PeachInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PeachMutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Text(
                    text = "\u2713",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = PeachGold
                )
            }
        }
    }
}

@Composable
internal fun FundsTextButton(
    text: String,
    testTag: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, PeachGold),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = if (enabled) PeachInk else PeachMutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 13.dp)
        )
    }
}

@Composable
fun WithdrawalScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRequestWithdrawal: (amount: Double, destination: String, method: String, otp: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onSendWithdrawOtp: (amount: Double, email: String) -> Unit = { _, _ -> },
    onSendEmailOtp: (email: String, onSent: () -> Unit) -> Unit = { _, _ -> },
    onVerifyEmailOtp: (email: String, otp: String, onVerified: () -> Unit) -> Unit = { _, _, _ -> },
    onDismissError: () -> Unit = {}
) {
    val context = LocalContext.current
    val saved = uiState.payoutDetails
    val member = uiState.memberProfile
    var showTermsModal by rememberSaveable { mutableStateOf(true) }
    var amount by rememberSaveable { mutableStateOf("") }
    var amountError by rememberSaveable { mutableStateOf<String?>(null) }
    // Email is verified once and locked. Only admin can change it later.
    val emailLocked = member?.isEmailVerified == true
    var emailInput by rememberSaveable { mutableStateOf(member?.email.orEmpty()) }
    var emailOtpSent by rememberSaveable { mutableStateOf(false) }
    var emailCode by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    val upiAvailable = uiState.upiWithdrawEnabled
    var selectedMethod by rememberSaveable {
        mutableStateOf(if (uiState.upiWithdrawEnabled && saved.upiIdOrPhone.isNotBlank()) "UPI" else "Bank")
    }
    val activeMethod = if (selectedMethod == "UPI" && !upiAvailable) "Bank" else selectedMethod
    val withdrawPaused = !uiState.withdrawEnabled
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showBankDialog by rememberSaveable { mutableStateOf(false) }
    var showEmailDialog by rememberSaveable { mutableStateOf(false) }
    val destinationText = if (activeMethod == "UPI") saved.upiIdOrPhone else saved.bankAccountNumber
    val destinationTitle = if (activeMethod == "UPI") {
        tr("UPI")
    } else if (saved.bankAccountNumber.isNotBlank()) {
        "${tr("Bank")} \u2022\u2022 ${saved.bankAccountNumber.takeLast(4)}"
    } else {
        tr("Bank")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_withdrawals")
    ) {
        PeachScreenHeader(
            title = tr("Withdraw Fund"),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .padding(bottom = 24.dp + navBottom),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PeachWalletCard(
                    userName = member?.fullName.orEmpty().ifBlank { tr("Member") },
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay,
                    onWalletClick = onOpenAddFunds
                )

                if (withdrawPaused) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PeachCardBg,
                        border = BorderStroke(1.dp, RoseError),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("Withdrawals are paused right now. Please try again later."),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = RoseError,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                FundsSectionTitle(tr("ENTER AMOUNT"))
                PeachInputRow(
                    value = amount,
                    onValueChange = {
                        amount = it.filter(Char::isDigit).take(7)
                        amountError = null
                    },
                    placeholder = tr("Enter Amount"),
                    icon = Icons.Outlined.Payments,
                    keyboardType = KeyboardType.Number,
                    testTag = "withdraw_amount_input"
                )
                Text(
                    text = tr("Minimum \u20B9{0} \u2022 Maximum \u20B9{1}", rupeeLabel(uiState.minWithdrawalAmount), rupeeLabel(uiState.maxWithdrawalAmount)),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = PeachGold,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("withdraw_min_amount_hint")
                )
                if (amountError != null) {
                    Text(
                        text = amountError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = RoseError,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .testTag("withdraw_amount_error")
                    )
                }

                FundsGoldButton(
                    text = if (withdrawPaused) tr("WITHDRAWALS PAUSED") else tr("SEND REQUEST"),
                    testTag = "request_withdrawal_button",
                    enabled = !withdrawPaused,
                    onClick = {
                        val parsed = amount.toDoubleOrNull() ?: 0.0
                        val hasBankDetails = saved.bankAccountNumber.isNotBlank()
                        val hasUpiDetails = upiAvailable && saved.upiIdOrPhone.isNotBlank()
                        val hasPendingWithdrawal = uiState.withdrawals.any { it.status.equals("pending", ignoreCase = true) }
                        val err = AuthInputValidator.validateWithdrawalAmount(
                            parsed,
                            uiState.minWithdrawalAmount,
                            uiState.maxWithdrawalAmount
                        ) ?: if (parsed > uiState.walletBalance) {
                            tr("Insufficient wallet balance. Your balance is \u20B9{0}.", rupeeLabel(uiState.walletBalance))
                        } else if (!AuthInputValidator.isWithinWithdrawalWindow(
                                currentIstMinuteOfDay(),
                                uiState.withdrawalStart,
                                uiState.withdrawalEnd
                            )
                        ) {
                            tr(
                                "Withdrawal requests are accepted between {0} and {1}. Please try again during active hours.",
                                AuthInputValidator.formatTimeLabel(uiState.withdrawalStart),
                                AuthInputValidator.formatTimeLabel(uiState.withdrawalEnd)
                            )
                        } else if (hasPendingWithdrawal) {
                            tr("You already have a pending withdrawal request.")
                        } else if (!hasBankDetails && !hasUpiDetails) {
                            tr("Please add your bank or UPI details in Funds first.")
                        } else {
                            null
                        }
                        if (err != null) {
                            amountError = err
                        } else {
                            amountError = null
                            showBankDialog = true
                        }
                    }
                )

                if (uiState.whatsappEnabled) {
                    Text(
                        text = tr("WhatsApp Support 10:00 AM - 10:00 PM"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = PeachSuccessGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                launchExternalUrl(
                                    context = context,
                                    url = uiState.supportWhatsappUrl,
                                    onFallback = {}
                                )
                            }
                            .padding(vertical = 4.dp)
                    )
                }

            }
        }
    }


    if (showBankDialog) {
        RoyalPopupDialogFrame(onDismissRequest = { showBankDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PeachCardBg,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("Select Account"),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        ),
                        color = PeachInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (saved.bankAccountNumber.isNotBlank()) {
                        PopupAccountOption(
                            title = "${tr("Bank")} \u2022\u2022 ${saved.bankAccountNumber.takeLast(4)}",
                            subtitle = saved.bankName.ifBlank { tr("Bank") },
                            icon = Icons.Outlined.AccountBalance,
                            selected = activeMethod == "Bank",
                            onClick = {
                                selectedMethod = "Bank"
                                showBankDialog = false
                                showEmailDialog = true
                            }
                        )
                    }
                    if (upiAvailable && saved.upiIdOrPhone.isNotBlank()) {
                        PopupAccountOption(
                            title = tr("UPI"),
                            subtitle = saved.upiIdOrPhone,
                            icon = Icons.Outlined.Payments,
                            selected = activeMethod == "UPI",
                            onClick = {
                                selectedMethod = "UPI"
                                showBankDialog = false
                                showEmailDialog = true
                            }
                        )
                    }
                    FundsTextButton(
                        text = tr("CANCEL"),
                        testTag = "withdraw_bank_cancel_button",
                        enabled = true,
                        onClick = { showBankDialog = false }
                    )
                }
            }
        }
    }

    if (showEmailDialog) {
        RoyalPopupDialogFrame(onDismissRequest = { showEmailDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PeachCardBg,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("Email Verification"),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        ),
                        color = PeachInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (emailLocked) {
                        Text(
                            text = member?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = PeachInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PeachInputRow(
                            value = otp,
                            onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                            placeholder = tr("Email OTP"),
                            icon = Icons.Outlined.Lock,
                            keyboardType = KeyboardType.Number,
                            testTag = "withdraw_otp_input"
                        )
                        val sendingWithdrawOtp = uiState.isSendingWithdrawOtp
                        FundsTextButton(
                            text = if (sendingWithdrawOtp) tr("SENDING OTP...") else tr("SEND OTP TO MY EMAIL"),
                            testTag = "withdraw_send_otp_button",
                            enabled = !sendingWithdrawOtp,
                            onClick = { onSendWithdrawOtp(amount.toDoubleOrNull() ?: 0.0, member?.email.orEmpty()) }
                        )
                        if (otp.length == 6) {
                            PopupSendRequestButton(
                                sending = uiState.isSubmittingWithdrawal,
                                onClick = {
                                    if (!uiState.isSubmittingWithdrawal) {
                                        val parsed = amount.toDoubleOrNull() ?: 0.0
                                        onRequestWithdrawal(parsed, destinationText, activeMethod, otp) {
                                            amount = ""
                                            otp = ""
                                            showEmailDialog = false
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        Text(
                            text = tr("Verify your email once. The withdrawal OTP goes to this email. Only admin can change it later."),
                            style = MaterialTheme.typography.bodySmall,
                            color = PeachMutedInk
                        )
                        PeachInputRow(
                            value = emailInput,
                            onValueChange = { emailInput = it.trim() },
                            placeholder = tr("Your email for OTP"),
                            icon = Icons.Outlined.Email,
                            keyboardType = KeyboardType.Email,
                            testTag = "withdraw_email_input"
                        )
                        if (!emailOtpSent) {
                            FundsTextButton(
                                text = tr("SEND EMAIL OTP"),
                                testTag = "withdraw_send_email_otp_button",
                                enabled = !uiState.isLoading,
                                onClick = { onSendEmailOtp(emailInput) { emailOtpSent = true } }
                            )
                        } else {
                            PeachInputRow(
                                value = emailCode,
                                onValueChange = { emailCode = it.filter(Char::isDigit).take(6) },
                                placeholder = tr("Email verification OTP"),
                                icon = Icons.Outlined.Lock,
                                keyboardType = KeyboardType.Number,
                                testTag = "withdraw_email_verify_otp_input"
                            )
                            FundsTextButton(
                                text = tr("VERIFY EMAIL"),
                                testTag = "withdraw_verify_email_button",
                                enabled = !uiState.isLoading && emailCode.length == 6,
                                onClick = {
                                    onVerifyEmailOtp(emailInput, emailCode) {
                                        emailOtpSent = false
                                        emailCode = ""
                                    }
                                }
                            )
                            Text(
                                text = tr("Resend OTP"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PeachGold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !uiState.isLoading) {
                                        onSendEmailOtp(emailInput) {}
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("withdraw_resend_email_otp_button")
                            )
                        }
                    }
                    FundsTextButton(
                        text = tr("CANCEL"),
                        testTag = "withdraw_email_cancel_button",
                        enabled = true,
                        onClick = { showEmailDialog = false }
                    )
                }
            }
        }
    }

    if (showTermsModal && !withdrawPaused) {
        RoyalPopupDialogFrame(onDismissRequest = { showTermsModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PeachCardBg,
                border = BorderStroke(1.dp, PeachCardOutline),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                                                .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(dk(Color(0xFFFFE9D2), DarkCardAlt))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = tr("WITHDRAWAL LIMITS & TIMINGS"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = dk(Color(0xFF5A2A00), Color.White)
                        )
                    }

                    val adminTerms = uiState.withdrawTerms
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    if (adminTerms.isNotEmpty()) {
                        adminTerms.forEach { line ->
                            Text(
                                text = if (line.startsWith("•")) trServer(line) else "• ${trServer(line)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MainText
                            )
                        }
                    } else {
                        Text(
                            text = tr("• Minimum Withdrawal: ₹{0}/-", rupeeLabel(uiState.minWithdrawalAmount)),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MainText
                        )
                        Text(
                            text = tr("• Maximum Withdrawal: ₹{0}/-", rupeeLabel(uiState.maxWithdrawalAmount)),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MainText
                        )
                        Text(
                            text = tr("• Withdrawal Timings: {0} – {1}", AuthInputValidator.formatTimeLabel(uiState.withdrawalStart), AuthInputValidator.formatTimeLabel(uiState.withdrawalEnd)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MainText
                        )
                        Text(
                            text = tr("• Processing Time: 12 – 24 Hours (except National Holidays)"),
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Text(
                        text = tr("Important Notice: Please verify your Bank / UPI details carefully before requesting withdrawal."),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RoseError
                    )

                    Spacer(Modifier.height(4.dp))

                    RoyalPrimaryButton(
                        text = tr("ACCEPT"),
                        onClick = { showTermsModal = false },
                        modifier = Modifier.testTag("withdrawal_terms_accept_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun PeachWalletCard(
    userName: String,
    userPhone: String,
    walletDisplay: String,
    onWalletClick: () -> Unit
) {
    val initial = userName.trim().firstOrNull()?.uppercase() ?: "M"
    val goldBrush = Brush.horizontalGradient(
        listOf(Color(0xFFF2C14E), PeachGold, Color(0xFFC98C1C))
    )
    val stripBrush = Brush.horizontalGradient(
        listOf(
            dk(Color(0xFFFFE9D2), DarkCardAlt),
            dk(Color(0xFFFFDDB4), DarkCardAlt)
        )
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, PeachCardOutline),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top user strip: avatar + name + phone.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stripBrush)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(goldBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp
                        ),
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = dk(Color(0xFF262626), Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userPhone,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = dk(Color(0xFF8A6D3B), Color.White.copy(alpha = 0.7f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom row: balance + card brand dots.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onWalletClick)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(PeachGold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = PeachGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("CURRENT BALANCE"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = PeachGold
                    )
                    Text(
                        text = walletDisplay,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PeachInk,
                        maxLines = 1
                    )
                }
                // Two overlapping brand dots.
                Box(modifier = Modifier.width(52.dp).height(32.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .offset(x = 0.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEB001B))
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .offset(x = 20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF79E1B).copy(alpha = 0.88f))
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
    onLookupIfsc: (ifscCode: String, onResult: (IfscBranchInfo?) -> Unit) -> Unit = { _, onResult -> onResult(null) },
    onDismissError: () -> Unit = {}
) {
    val saved = uiState.payoutDetails
    var accountNumber by rememberSaveable(saved.bankAccountNumber) { mutableStateOf(saved.bankAccountNumber) }
    var holderName by rememberSaveable(saved.accountHolderName) { mutableStateOf(saved.accountHolderName) }
    var bankName by rememberSaveable(saved.bankName) { mutableStateOf(saved.bankName) }
    var ifscCode by rememberSaveable(saved.ifscCode) { mutableStateOf(saved.ifscCode) }
    var ifscInfo by remember { mutableStateOf<IfscBranchInfo?>(null) }
    var ifscChecking by remember { mutableStateOf(false) }
    var ifscFailed by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf("") }

    // As soon as a full IFSC code is typed, fetch the bank branch and fill in the bank name.
    LaunchedEffect(ifscCode) {
        val code = ifscCode.trim().uppercase()
        ifscFailed = false
        if (ifscInfo?.ifsc == code) {
            ifscChecking = false
            return@LaunchedEffect
        }
        ifscInfo = null
        if (code.length != 11) {
            ifscChecking = false
            return@LaunchedEffect
        }
        ifscChecking = true
        delay(350)
        onLookupIfsc(code) { info ->
            if (ifscCode.trim().uppercase() != code) return@onLookupIfsc
            ifscChecking = false
            ifscInfo = info
            ifscFailed = info == null
            if (info != null && info.bankName.isNotBlank()) bankName = info.bankName
            formError = ""
        }
    }

    // Details are typed by hand. SAVE is blocked until every field is valid and
    // the IFSC code is a real code from the bank directory. The bank name is
    // always taken from the IFSC lookup so a wrong bank name cannot be saved.
    val handleSaveBank: () -> Unit = {
        val acc = accountNumber.trim()
        val code = ifscCode.trim().uppercase()
        val lookup = ifscInfo?.takeIf { it.ifsc.equals(code, ignoreCase = true) }
        val holder = AuthInputValidator.normalizeFullName(holderName)
        val shapeOk = Regex("^[A-Z]{4}0[A-Z0-9]{6}$").matches(code)
        val error = when {
            holder.count { it.isLetter() } < 2 || holder.any { it.isDigit() } ->
                tr("Enter the account holder name as per bank.")
            acc.length !in 9..18 ->
                tr("Enter a valid bank account number (9 to 18 digits).")
            code.isEmpty() -> tr("Please enter your bank IFSC code.")
            !shapeOk ->
                tr("Enter a valid 11-character IFSC code (e.g. SBIN0001234).")
            ifscChecking -> tr("Checking IFSC code... Please wait.")
            lookup == null ->
                tr("IFSC code not found. Check the code and try again.")
            else -> ""
        }
        if (error.isNotEmpty()) {
            formError = error
        } else {
            formError = ""
            val confirmedBank = lookup?.bankName?.takeIf { it.isNotBlank() } ?: bankName.trim()
            bankName = confirmedBank
            onSaveBankDetails(acc, holder, confirmedBank, code)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_add_bank_details")
    ) {
        PeachScreenHeader(
            title = tr("Bank Details"),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(30.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    RcpLogoBadge(size = 104.dp)
                }

                Spacer(Modifier.height(150.dp))

                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                PeachInputRow(
                    value = holderName,
                    onValueChange = { holderName = it; formError = "" },
                    placeholder = tr("Account Holder Name"),
                    icon = Icons.Outlined.Person,
                    testTag = "bank_holder_name_input"
                )
                PeachInputRow(
                    value = accountNumber,
                    onValueChange = {
                        accountNumber = it.filter(Char::isDigit).take(18)
                        formError = ""
                    },
                    placeholder = tr("Account Number"),
                    icon = Icons.Outlined.AccountBalance,
                    keyboardType = KeyboardType.Number,
                    testTag = "bank_account_number_input"
                )
                PeachInputRow(
                    value = ifscCode,
                    onValueChange = {
                        ifscCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(11)
                        formError = ""
                    },
                    placeholder = tr("IFSC Code"),
                    icon = Icons.Outlined.ConfirmationNumber,
                    testTag = "bank_ifsc_input"
                )
                if (ifscChecking) {
                    Text(
                        text = tr("Checking IFSC code..."),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = PeachMutedInk,
                        modifier = Modifier
                            .padding(start = 18.dp)
                            .testTag("bank_ifsc_status")
                    )
                } else if (ifscInfo != null) {
                    val place = listOf(ifscInfo?.city.orEmpty(), ifscInfo?.state.orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    val address = ifscInfo?.address.orEmpty().takeIf { it.isNotBlank() } ?: place
                    val detail = listOf(
                        listOf(ifscInfo?.bankName.orEmpty(), ifscInfo?.branch.orEmpty())
                            .filter { it.isNotBlank() }
                            .joinToString(" \u2022 "),
                        address
                    ).filter { it.isNotBlank() }.joinToString("\n")
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = PeachMutedInk,
                        modifier = Modifier
                            .padding(start = 18.dp)
                            .testTag("bank_ifsc_details")
                    )
                } else if (ifscFailed) {
                    Text(
                        text = tr("IFSC code not found. Check the code and try again."),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = RoseError,
                        modifier = Modifier
                            .padding(start = 18.dp)
                            .testTag("bank_ifsc_error")
                    )
                }
                PeachInputRow(
                    value = bankName,
                    onValueChange = { bankName = it; formError = "" },
                    placeholder = tr("Bank Name"),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    testTag = "bank_name_input"
                )

                if (formError.isNotEmpty()) {
                    Text(
                        text = formError,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = RoseError,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("bank_form_error")
                    )
                }

                Spacer(Modifier.height(10.dp))

                RoyalPrimaryButton(
                    text = tr("SAVE"),
                    onClick = handleSaveBank,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("update_bank_button")
                )

                Spacer(Modifier.height(20.dp))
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
    onDismissError: () -> Unit = {},
) {
    val saved = uiState.payoutDetails
    var holderName by rememberSaveable(saved.accountHolderName) { mutableStateOf(saved.accountHolderName) }
    var upiId by rememberSaveable(saved.upiIdOrPhone) { mutableStateOf(saved.upiIdOrPhone) }
    var formError by remember { mutableStateOf("") }
    val upiBank = remember(upiId) { bankFromUpiHandle(upiId) }
    val upiShapeOk = Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z][A-Za-z0-9-]*[A-Za-z0-9]$").matches(upiId.trim())

    // Details are typed by hand. SAVE is blocked until the holder name and the
    // UPI ID are in a valid format.
    val handleSaveUpi: () -> Unit = {
        val clean = upiId.trim()
        val holder = AuthInputValidator.normalizeFullName(holderName)
        val error = when {
            holder.count { it.isLetter() } < 2 || holder.any { it.isDigit() } ->
                tr("Enter the holder name as per bank.")
            clean.isEmpty() -> tr("Please enter your UPI ID.")
            !upiShapeOk -> tr("Enter a valid UPI ID (e.g. name@okaxis or 9876543210@paytm).")
            else -> ""
        }
        if (error.isNotEmpty()) {
            formError = error
        } else {
            formError = ""
            onSaveUpiDetails(holder, clean)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_add_upi_details")
    ) {
        PeachScreenHeader(
            title = tr("UPI Details"),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(30.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    RcpLogoBadge(size = 104.dp)
                }

                Spacer(Modifier.height(150.dp))

                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                PeachInputRow(
                    value = holderName,
                    onValueChange = { holderName = it; formError = "" },
                    placeholder = tr("Holder Name"),
                    icon = Icons.Outlined.Person,
                    testTag = "upi_holder_name_input"
                )
                PeachInputRow(
                    value = upiId,
                    onValueChange = {
                        upiId = it.trim()
                        formError = ""
                    },
                    placeholder = tr("Enter UPI ID (e.g. name@upi)"),
                    icon = Icons.Outlined.Smartphone,
                    testTag = "upi_id_input"
                )
                if (upiBank != null) {
                    Text(
                        text = "${tr("Bank")}: $upiBank",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = PeachMutedInk,
                        modifier = Modifier
                            .padding(start = 18.dp)
                            .testTag("upi_bank_name")
                    )
                }
                if (upiBank == null && upiShapeOk) {
                    Text(
                        text = tr("Bank not recognised from this UPI handle. Check the spelling."),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = RoseError,
                        modifier = Modifier
                            .padding(start = 18.dp)
                            .testTag("upi_handle_warning")
                    )
                }
                if (formError.isNotEmpty()) {
                    Text(
                        text = formError,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = RoseError,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("upi_form_error")
                    )
                }

                Spacer(Modifier.height(10.dp))

                RoyalPrimaryButton(
                    text = tr("SAVE"),
                    onClick = handleSaveUpi,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("update_upi_button")
                )

                Spacer(Modifier.height(20.dp))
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
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = remember(uiState.deposits, selectedDate) {
        val date = selectedDate
        if (date == null) uiState.deposits
        else uiState.deposits.filter { fundHistoryDateKey(it.timestamp) == date }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_deposit_history")
    ) {
        PeachScreenHeader(
            title = tr("Fund Deposit History"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        HistoryDateFilterBar(
            selectedDate = selectedDate,
            countLabel = if (selectedDate == null) "" else fundHistoryCountLabel(entries.size),
            onPickDate = { selectedDate = it },
            onClear = { selectedDate = null }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (entries.isEmpty()) {
                item(key = "empty_deposits", contentType = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedDate != null) {
                                    tr("No Entries On {0}", fundHistoryStamp(selectedDate.orEmpty()))
                                } else {
                                    tr("Data Not Found")
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = PeachMutedInk,
                                textAlign = TextAlign.Center
                            )
                            if (selectedDate != null) {
                                Text(
                                    text = tr("Pick another date or tap All to see every entry."),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp
                                    ),
                                    color = PeachMutedInk,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = entries,
                    key = { it.id },
                    contentType = { "fund_history_card" }
                ) { dep ->
                    val isRejected = dep.status.contains("REJECT", ignoreCase = true) ||
                        dep.status.contains("FAIL", ignoreCase = true)
                    val isPending = !isRejected && (
                        dep.status.contains("PROCESS", ignoreCase = true) ||
                            dep.status.contains("PENDING", ignoreCase = true) ||
                            dep.status.equals("created", ignoreCase = true)
                        )
                    FundHistoryCard(
                        timestamp = dep.timestamp,
                        statusText = when {
                            isRejected -> "Failed"
                            isPending -> "Pending"
                            else -> "Success"
                        },
                        isSuccess = !isRejected && !isPending,
                        isPending = isPending,
                        amountText = "₹${formatMoney(dep.amount)}",
                        transactionId = dep.id,
                        requestType = "Credit",
                        mode = dep.method,
                        modeLabel = tr("Deposit Mode")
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
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = remember(uiState.withdrawals, selectedDate) {
        val date = selectedDate
        if (date == null) uiState.withdrawals
        else uiState.withdrawals.filter { fundHistoryDateKey(it.timestamp) == date }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_withdraw_history")
    ) {
        PeachScreenHeader(
            title = tr("Fund Withdraw History"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        HistoryDateFilterBar(
            selectedDate = selectedDate,
            countLabel = if (selectedDate == null) "" else fundHistoryCountLabel(entries.size),
            onPickDate = { selectedDate = it },
            onClear = { selectedDate = null }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (entries.isEmpty()) {
                item(key = "empty_withdrawals", contentType = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedDate != null) {
                                    tr("No Entries On {0}", fundHistoryStamp(selectedDate.orEmpty()))
                                } else {
                                    tr("Data Not Found")
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = PeachMutedInk,
                                textAlign = TextAlign.Center
                            )
                            if (selectedDate != null) {
                                Text(
                                    text = tr("Pick another date or tap All to see every entry."),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp
                                    ),
                                    color = PeachMutedInk,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = entries,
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
                        mode = wdr.method.ifBlank { if (wdr.destination.contains("@")) "upi" else "bank" },
                        modeLabel = tr("Withdraw Mode")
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
    mode: String,
    modeLabel: String
) {
    val badgeColor = when {
        isSuccess -> EmeraldSuccess
        isPending -> PeachGold
        else -> RoseError
    }
    val badgeIcon = when {
        isSuccess -> Icons.Rounded.CheckCircle
        isPending -> Icons.Rounded.Schedule
        else -> Icons.Rounded.Cancel
    }
    val isDebit = requestType.equals("Debit", ignoreCase = true)
    val amountColor = if (isDebit) RoseError else EmeraldSuccess
    val dateText = fundHistoryStamp(timestamp)
    val modeText = tr(fundHistoryModeLabel(mode))
    val infoFill = if (LocalDarkMode.current) DarkCardAlt else Color(0xFFFAF6F0)
    val infoBorder = if (LocalDarkMode.current) DarkBorderColor else Color(0xFFF0E6D8)

    Surface(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .testTag("fund_history_card"),
        shape = RoundedCornerShape(16.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, PeachCardOutline),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(badgeColor.copy(alpha = 0.9f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSuccess) EmeraldContainer else badgeColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDebit) "\u2212" else "+",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp
                            ),
                            color = amountColor
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = amountText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PeachInk,
                            maxLines = 1
                        )
                        Text(
                            text = tr(requestType).uppercase(java.util.Locale.US),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = amountColor
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSuccess) EmeraldContainer else badgeColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr(statusText),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = badgeColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(11.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = infoFill,
                    border = BorderStroke(1.dp, infoBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        FundHistoryInfoRow(label = tr("Date and time"), value = dateText.ifBlank { "-" })
                        HorizontalDivider(thickness = 1.dp, color = infoBorder)
                        FundHistoryIdRow(label = tr("Transaction ID"), value = transactionId)
                        HorizontalDivider(thickness = 1.dp, color = infoBorder)
                        FundHistoryInfoRow(label = tr("Request Type"), value = tr(requestType))
                        HorizontalDivider(thickness = 1.dp, color = infoBorder)
                        FundHistoryInfoRow(label = modeLabel, value = modeText.ifBlank { "-" })
                    }
                }
            }
        }
    }
}

@Composable
private fun FundHistoryInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label.uppercase(java.util.Locale.US),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = PeachMutedInk,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = PeachInk,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

/** Full-width transaction ID row, so long IDs stay on one clean line. */
@Composable
private fun FundHistoryIdRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label.uppercase(java.util.Locale.US),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = PeachMutedInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                letterSpacing = 0.2.sp,
                fontFeatureSettings = "tnum"
            ),
            color = PeachInk,
            softWrap = true,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Local calendar day (yyyy-MM-dd) of a stored timestamp, in the phone time zone. */
private fun fundHistoryDateKey(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val millis = text.toLongOrNull()
    if (millis != null && millis > 1_000_000_000_000L) {
        return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(millis))
    }
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss.SSS" to false,
        "yyyy-MM-dd HH:mm:ss" to false,
        "yyyy-MM-dd'T'HH:mm:ss" to false,
        "yyyy-MM-dd" to false
    )
    for ((pattern, isUtc) in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            if (isUtc) parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(date)
            }
        } catch (_: Exception) {
        }
    }
    return text.take(10)
}

private fun fundHistoryCountLabel(count: Int): String =
    if (count == 1) "1 entry" else "$count entries"

/** Formats a stored UTC timestamp as "19 Dec 2026 • 05:37 PM" in the phone time zone. */
private fun fundHistoryStamp(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val millis = text.toLongOrNull()
    if (millis != null && millis > 1_000_000_000_000L) {
        return formatDateInAppLanguage(java.util.Date(millis), "dd MMM yyyy • hh:mm a")
    }
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss.SSS" to false,
        "yyyy-MM-dd HH:mm:ss" to false,
        "yyyy-MM-dd'T'HH:mm:ss" to false,
        "yyyy-MM-dd" to false
    )
    for ((pattern, isUtc) in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            if (isUtc) parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                val outPattern = if (pattern == "yyyy-MM-dd") "dd MMM yyyy" else "dd MMM yyyy • hh:mm a"
                return formatDateInAppLanguage(date, outPattern)
            }
        } catch (_: Exception) {
        }
    }
    return text.replace('T', ' ').removeSuffix("Z").substringBefore('.').substringBefore('+')
}

/** Friendly payment mode name: pay0 -> UPI (Pay0), bank -> Bank, upi -> UPI. */
private fun fundHistoryModeLabel(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return ""
    return when (clean.lowercase(java.util.Locale.US)) {
        "pay0", "upi_pay0", "online" -> "UPI (Pay0)"
        "upi" -> "UPI"
        "bank" -> "Bank"
        "manual" -> "Manual"
        else -> clean.replace('_', ' ').replaceFirstChar { it.uppercase(java.util.Locale.US) }
    }
}

/** Names the bank or UPI app behind a UPI handle (the part after @). */
private fun bankFromUpiHandle(upiId: String): String? {
    val trimmed = upiId.trim()
    val at = trimmed.indexOf('@')
    if (at <= 0 || at >= trimmed.length - 1) return null
    return when (trimmed.substring(at + 1).lowercase()) {
        "okhdfcbank", "hdfcbank", "hdfcbanklite" -> "HDFC Bank"
        "okicici", "icici" -> "ICICI Bank"
        "oksbi", "sbi", "sbipay" -> "State Bank of India"
        "okaxis", "axisbank" -> "Axis Bank"
        "ybl" -> "PhonePe (Yes Bank)"
        "ibl" -> "PhonePe (IDFC First Bank)"
        "axl" -> "PhonePe (Axis Bank)"
        "paytm" -> "Paytm Payments Bank"
        "apl" -> "Amazon Pay (Axis Bank)"
        "kmbl", "kotak" -> "Kotak Mahindra Bank"
        "idfcbank", "idfcfirstbank" -> "IDFC First Bank"
        "barodampay" -> "Bank of Baroda"
        "pnb" -> "Punjab National Bank"
        "cnrb" -> "Canara Bank"
        "indus" -> "IndusInd Bank"
        "airtel", "airtelpaymentsbank" -> "Airtel Payments Bank"
        "fbl", "federal" -> "Federal Bank"
        "unionbank" -> "Union Bank of India"
        "upi" -> "BHIM UPI"
        "waaxis" -> "WhatsApp Pay (Axis Bank)"
        "waicici" -> "WhatsApp Pay (ICICI Bank)"
        "wahdfcbank" -> "WhatsApp Pay (HDFC Bank)"
        "wasbi" -> "WhatsApp Pay (State Bank of India)"
        "sliceaxis" -> "Slice (Axis Bank)"
        "naviaxis" -> "Navi (Axis Bank)"
        "jupiteraxis" -> "Jupiter (Axis Bank)"
        "fam" -> "FamPay"
        "pockets" -> "ICICI Pockets"
        "ikwik" -> "MobiKwik"
        "freecharge" -> "Freecharge"
        else -> null
    }
}

@Composable
internal fun PeachInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(PeachCardBg)
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(PeachGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PeachInk
            ),
            cursorBrush = SolidColor(PeachInk),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 16.dp)
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = tr(placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = PeachMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
