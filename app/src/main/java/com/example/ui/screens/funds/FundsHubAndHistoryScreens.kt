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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.imePadding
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
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.DarkSlateCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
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
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RobotoFontFamily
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

// Withdrawal Home-style colours, same as Add Funds.
private val WdCardBg: Color
    @Composable get() = if (LocalDarkMode.current) HomeNavyLight else Color.White
private val WdInk: Color
    @Composable get() = if (LocalDarkMode.current) Color.White else Color(0xFF262626)
private val WdMuted: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFFC7CDDD) else Color(0xFF6B6B6B)
private val WdBorder: Color
    @Composable get() = if (LocalDarkMode.current) Color.White.copy(alpha = 0.14f) else HomeOutline
private val WdTintBg: Color
    @Composable get() = if (LocalDarkMode.current) Color.White.copy(alpha = 0.06f) else Color(0xFFFFF6E6)

private const val FUNDS_HISTORY_PAGE_SIZE = 6

private fun rupeeLabel(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)

private val PeachSuccessGreen: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF4ADE80) else Color(0xFF00994D)
private val PeachAmountTint = Color(0xFFF0A868)
private val PeachUnderline = Color(0xFFF6B77E)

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
private fun WdSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = MontserratFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            letterSpacing = 0.6.sp
        ),
        color = HomeGold
    )
}

@Composable
private fun WdField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    prefix: String = "",
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(WdTintBg)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = RobotoFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp
                ),
                color = HomeGold
            )
            Spacer(Modifier.width(8.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                fontFeatureSettings = "tnum",
                color = WdInk
            ),
            cursorBrush = SolidColor(WdInk),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.weight(1f).testTag(testTag),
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
                            color = WdMuted,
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

@Composable
private fun RowScope.WdMethodCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) HomeGoldLight else WdCardBg,
        border = BorderStroke(1.dp, if (selected) HomeGold else WdBorder),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (selected) HomeGold else WdTintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else HomeGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = if (selected) Color(0xFF7A5510) else WdInk,
                maxLines = 1
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = InterFontFamily),
                    color = if (selected) Color(0xFF7A5510) else WdMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    // Email is verified once and locked. Only admin can change it later.
    val emailLocked = member?.isEmailVerified == true
    var emailInput by rememberSaveable { mutableStateOf(member?.email.orEmpty()) }
    var emailOtpSent by rememberSaveable { mutableStateOf(false) }
    var emailCode by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    val upiAvailable = uiState.upiWithdrawEnabled
    var selectedMethod by rememberSaveable {
        mutableStateOf(if (uiState.upiWithdrawEnabled && saved.upiIdOrPhone.isNotBlank()) "UPI" else "Bank")
    }
    val activeMethod = if (selectedMethod == "UPI" && !upiAvailable) "Bank" else selectedMethod
    val withdrawPaused = !uiState.withdrawEnabled
    val dark = uiState.preferences.darkModeEnabled
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (dark) Modifier.cinematicBackground() else Modifier.background(HomePeachWash))
            .testTag("screen_withdrawals")
    ) {
        PeachScreenHeader(
            title = tr("Withdraw Fund"),
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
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
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                Spacer(Modifier.height(8.dp))

                // Navy-gold wallet hero, same as Add Funds / Home.
                AddFundsWalletHero(
                    userName = member?.fullName.orEmpty().ifBlank { tr("Member") },
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay
                )

                if (withdrawPaused) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WdCardBg,
                        border = BorderStroke(1.dp, RoseError),
                        shadowElevation = 2.dp,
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

                // Call / WhatsApp support card (admin can hide it).
                if (uiState.whatsappEnabled) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WdCardBg,
                    border = BorderStroke(1.dp, WdBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            launchExternalUrl(
                                context = context,
                                url = uiState.supportWhatsappUrl,
                                onFallback = {}
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("Call or WhatsApp for Withdraw Related Queries"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 17.sp
                            ),
                            color = PeachInk,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(WhatsAppGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = tr("WhatsApp Support"),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("10:00 AM - 10:00 PM"),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    ),
                                    color = PeachSuccessGreen
                                )
                                Text(
                                    text = tr("WhatsApp Support"),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = PeachInk
                                )
                            }
                        }
                    }
                }
                }

                // White Home-style amount card, same as Add Funds.
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WdCardBg,
                    border = BorderStroke(1.dp, WdBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WdSectionLabel(tr("ENTER AMOUNT"))
                        WdField(
                            value = amount,
                            onValueChange = { amount = it.filter(Char::isDigit).take(7) },
                            placeholder = tr("Enter Amount"),
                            prefix = "₹",
                            keyboardType = KeyboardType.Number,
                            testTag = "withdraw_amount_input"
                        )
                        WdSectionLabel(tr("WITHDRAW TO"))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WdMethodCard(
                                title = tr("Bank"),
                                subtitle = if (saved.bankAccountNumber.isNotBlank()) {
                                    "${saved.bankName.ifBlank { tr("Bank") }} • ${saved.bankAccountNumber}"
                                } else "",
                                icon = Icons.Outlined.AccountBalance,
                                selected = activeMethod == "Bank",
                                onClick = { selectedMethod = "Bank" }
                            )
                            if (upiAvailable) {
                                WdMethodCard(
                                    title = tr("UPI"),
                                    subtitle = saved.upiIdOrPhone,
                                    icon = Icons.Outlined.Payments,
                                    selected = activeMethod == "UPI",
                                    onClick = { selectedMethod = "UPI" }
                                )
                            }
                        }
                    }
                }

                if (emailLocked) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WdCardBg,
                        border = BorderStroke(1.dp, WdBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(HomeGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                WdSectionLabel(tr("EMAIL OTP"))
                                Text(
                                    text = member?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = WdInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr("Email is locked. Only admin can change it."),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WdMuted
                                )
                            }
                        }
                    }

                    WdField(
                        value = otp,
                        onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                        placeholder = tr("Email OTP"),
                        keyboardType = KeyboardType.Number,
                        testTag = "withdraw_otp_input"
                    )

                    val sendingWithdrawOtp = uiState.isSendingWithdrawOtp
                    Text(
                        text = if (sendingWithdrawOtp) tr("SENDING OTP...") else tr("SEND OTP TO MY EMAIL"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = if (sendingWithdrawOtp) PeachMutedInk else PeachInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !sendingWithdrawOtp) {
                                onSendWithdrawOtp(amount.toDoubleOrNull() ?: 0.0, member?.email.orEmpty())
                            }
                            .padding(vertical = 10.dp)
                            .testTag("withdraw_send_otp_button")
                    )
                } else {
                    Text(
                        text = tr("Verify your email once. The withdrawal OTP goes to this email. Only admin can change it later."),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = PeachMutedInk
                    )
                    WdField(
                        value = emailInput,
                        onValueChange = { emailInput = it.trim() },
                        placeholder = tr("Your email for OTP"),
                        keyboardType = KeyboardType.Email,
                        testTag = "withdraw_email_input"
                    )
                    if (!emailOtpSent) {
                        Text(
                            text = tr("SEND EMAIL OTP"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = PeachInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !uiState.isLoading) {
                                    onSendEmailOtp(emailInput) { emailOtpSent = true }
                                }
                                .padding(vertical = 10.dp)
                                .testTag("withdraw_send_email_otp_button")
                        )
                    } else {
                        WdField(
                            value = emailCode,
                            onValueChange = { emailCode = it.filter(Char::isDigit).take(6) },
                            placeholder = tr("Email verification OTP"),
                            keyboardType = KeyboardType.Number,
                            testTag = "withdraw_email_verify_otp_input"
                        )
                        Text(
                            text = tr("VERIFY EMAIL"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = PeachInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !uiState.isLoading) {
                                    onVerifyEmailOtp(emailInput, emailCode) {
                                        emailOtpSent = false
                                        emailCode = ""
                                    }
                                }
                                .padding(vertical = 10.dp)
                                .testTag("withdraw_verify_email_button")
                        )
                        Text(
                            text = tr("Resend OTP"),
                            style = MaterialTheme.typography.labelMedium,
                            color = PeachMutedInk,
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

                RoyalPrimaryButton(
                    text = if (withdrawPaused) tr("WITHDRAWALS PAUSED") else tr("SEND REQUEST"),
                    enabled = !withdrawPaused && emailLocked,
                    onClick = {
                        val parsed = amount.toDoubleOrNull() ?: 0.0
                        val destination = if (activeMethod == "UPI") {
                            saved.upiIdOrPhone
                        } else {
                            saved.bankAccountNumber
                        }
                        onRequestWithdrawal(parsed, destination, activeMethod, otp) {
                            amount = ""
                            otp = ""
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("request_withdrawal_button")
                )

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showTermsModal && !withdrawPaused) {
        RoyalPopupDialogFrame(onDismissRequest = { showTermsModal = false }) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WdCardBg,
                border = BorderStroke(1.dp, WdBorder),
                shadowElevation = 8.dp,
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(WdTintBg)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = tr("WITHDRAWAL LIMITS & TIMINGS"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            ),
                            color = HomeGold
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
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = PeachCardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(dk(Color(0xFFFFE9D2), DarkCardAlt))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = dk(Color(0xFF262626), Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userPhone,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = dk(Color(0xFF262626), Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onWalletClick)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = tr("Wallet"),
                    tint = PeachAmountTint,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "₹$walletDisplay",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PeachAmountTint,
                        maxLines = 1
                    )
                    Text(
                        text = tr("Current Balance"),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp
                        ),
                        color = PeachInk
                    )
                }
                // Two overlapping brand dots.
                Box(modifier = Modifier.width(54.dp).height(34.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .offset(x = 0.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEB001B))
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .offset(x = 20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF79E1B))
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
                    onValueChange = { holderName = it },
                    placeholder = tr("Account Holder Name"),
                    icon = Icons.Outlined.Person,
                    testTag = "bank_holder_name_input"
                )
                PeachInputRow(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter(Char::isDigit).take(24) },
                    placeholder = tr("Account Number"),
                    icon = Icons.Outlined.AccountBalance,
                    keyboardType = KeyboardType.Number,
                    testTag = "bank_account_number_input"
                )
                PeachInputRow(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase().take(15) },
                    placeholder = tr("IFSC Code"),
                    icon = Icons.Outlined.ConfirmationNumber,
                    testTag = "bank_ifsc_input"
                )
                PeachInputRow(
                    value = bankName,
                    onValueChange = { bankName = it },
                    placeholder = tr("Bank Name"),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    testTag = "bank_name_input"
                )

                Spacer(Modifier.height(10.dp))

                RoyalPrimaryButton(
                    text = tr("SAVE"),
                    onClick = { onSaveBankDetails(accountNumber, holderName, bankName, ifscCode) },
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
                    onValueChange = { holderName = it },
                    placeholder = tr("Holder Name"),
                    icon = Icons.Outlined.Person,
                    testTag = "upi_holder_name_input"
                )
                PeachInputRow(
                    value = upiId,
                    onValueChange = { upiId = it.trim() },
                    placeholder = tr("Enter UPI ID (e.g. name@upi)"),
                    icon = Icons.Outlined.Smartphone,
                    testTag = "upi_id_input"
                )

                Spacer(Modifier.height(10.dp))

                RoyalPrimaryButton(
                    text = tr("SAVE"),
                    onClick = { onSaveUpiDetails(holderName, upiId) },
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
        PeachScreenHeader(
            title = tr("Fund Deposit History"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageItems.isEmpty()) {
                item(key = "empty_deposits", contentType = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("Data Not Found"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = PeachMutedInk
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
                    PeachTextPagination(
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
        PeachScreenHeader(
            title = tr("Fund Withdraw History"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (pageItems.isEmpty()) {
                item(key = "empty_withdrawals", contentType = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("Data Not Found"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = PeachMutedInk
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
            }

            item(key = "withdrawals_pagination", contentType = "pagination") {
                PeachTextPagination(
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
        isSuccess -> PeachSuccessGreen
        isPending -> PeachGold
        else -> RoseError
    }
    val badgeIcon = when {
        isSuccess -> Icons.Rounded.CheckCircle
        isPending -> Icons.Rounded.Schedule
        else -> Icons.Rounded.Cancel
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = PeachCardBg,
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = PeachAmountTint
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSuccess) dk(Color(0xFFCDEFDA), EmeraldContainer) else badgeColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = tr(statusText),
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = tr(statusText),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = badgeColor
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = PeachAmountTint,
                    modifier = Modifier.weight(1f)
                )
                Column(modifier = Modifier.weight(1.4f)) {
                    Text(
                        text = tr("Transaction ID"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = PeachInk
                    )
                    Text(
                        text = transactionId,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PeachInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = if (LocalDarkMode.current) DarkDivider else Color(0xFF2B2B2B), thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Request Type"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = PeachInk
                    )
                    Text(
                        text = tr(requestType),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        ),
                        color = PeachInk
                    )
                }
                Column(modifier = Modifier.weight(1.4f)) {
                    Text(
                        text = tr("Deposit Mode"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = PeachInk
                    )
                    Text(
                        text = tr(mode),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        ),
                        color = PeachInk
                    )
                }
            }
        }
    }
}

@Composable
private fun PeachTextPagination(
    currentPage: Int,
    totalPages: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(1, safeTotal)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PeachUnderlineAction(
            text = tr("PREVIOUS"),
            enabled = safeCurrent > 1,
            onClick = onPrevious,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_previous_button")
        )
        Text(
            text = "($safeCurrent/$safeTotal)",
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = PeachInk,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .weight(0.8f)
                .testTag("pagination_page_indicator")
        )
        PeachUnderlineAction(
            text = tr("NEXT"),
            enabled = safeCurrent < safeTotal,
            onClick = onNext,
            modifier = Modifier
                .weight(1f)
                .testTag("pagination_next_button")
        )
    }
}

@Composable
private fun PeachUnderlineAction(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = tr(text),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            ),
            color = if (enabled) PeachInk else PeachMutedInk,
            maxLines = 1
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (enabled) PeachUnderline else PeachUnderline.copy(alpha = 0.45f))
        )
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
