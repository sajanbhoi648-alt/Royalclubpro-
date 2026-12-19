package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.PaymentOrder
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.PeachScreenHeader
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RobotoFontFamily
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.delay

// Home-style colours. Dark mode uses the navy card, light mode uses white cards.
private val FundsCardBg: @Composable () -> Color = { if (FundsDark()) HomeNavyLight else Color.White }
private val FundsInk: @Composable () -> Color = { if (FundsDark()) Color.White else Color(0xFF262626) }
private val FundsMuted: @Composable () -> Color = { if (FundsDark()) Color(0xFFC7CDDD) else Color(0xFF6B6B6B) }
private val FundsBorder: @Composable () -> Color = { if (FundsDark()) Color.White.copy(alpha = 0.14f) else HomeOutline }
private val FundsTintBg: @Composable () -> Color = { if (FundsDark()) Color.White.copy(alpha = 0.06f) else Color(0xFFFFF6E6) }

@Composable
private fun FundsDark(): Boolean = com.example.ui.theme.LocalDarkMode.current

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFundsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onLoadPaymentGateways: () -> Unit = {},
    onStartUpiPayment: (amount: Double, gatewayId: String) -> Unit = { _, _ -> },
    onCancelUpiPayment: () -> Unit = {},
    onAutoCheckUpiPayment: () -> Unit = {}
) {
    val presetAmounts = listOf("110", "200", "300", "500", "1000", "1500", "2000")
    var amountInput by rememberSaveable { mutableStateOf("") }
    val member = uiState.memberProfile
    val context = LocalContext.current
    val activeOrder = uiState.activePaymentOrder
    val dark = uiState.preferences.darkModeEnabled
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // True after the payment page was opened, so a return to the app checks on its own.
    var openedPaymentPage by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOrder by rememberUpdatedState(activeOrder)

    LaunchedEffect(Unit) { onLoadPaymentGateways() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && openedPaymentPage && currentOrder != null) {
                onAutoCheckUpiPayment()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Quiet background check while a payment page is open: about 5 minutes in total.
    LaunchedEffect(activeOrder?.id) {
        if (activeOrder == null) {
            openedPaymentPage = false
            return@LaunchedEffect
        }
        repeat(30) {
            delay(10_000)
            val pending = currentOrder
            if (pending == null || pending.isPaid) return@LaunchedEffect
            onAutoCheckUpiPayment()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (dark) Modifier.cinematicBackground() else Modifier.background(HomePeachWash))
            .testTag("screen_add_funds")
    ) {
        PeachScreenHeader(
            title = tr("Add Fund"),
            onBack = onBack,
            onOpenMenu = null,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = {}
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .padding(bottom = 24.dp + navBottom),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                Spacer(Modifier.height(8.dp))

                // Navy-gold wallet hero, same look as the Home top bar card.
                AddFundsWalletHero(
                    userName = member?.fullName.orEmpty().ifBlank { tr("Member") },
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay
                )

                if (activeOrder != null) {
                    UpiPaymentPanel(
                        order = activeOrder,
                        isProcessing = uiState.isPaymentProcessing,
                        onOpenUpiApp = {
                            openedPaymentPage = true
                            val intent = activeOrder.upiIntent
                            val opened = runCatching {
                                val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(intent))
                                viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(viewIntent)
                            }.isSuccess
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    tr("No UPI app found. Open the payment page to pay ₹{0}.", activeOrder.amount.toInt()),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        onCancel = onCancelUpiPayment
                    )
                    return@Column
                }

                // White Home-style card for amount + quick chips.
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FundsCardBg(),
                    border = BorderStroke(1.dp, FundsBorder()),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = tr("ENTER AMOUNT"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = HomeGold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FundsTintBg())
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₹",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = RobotoFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp
                                ),
                                color = HomeGold
                            )
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                value = amountInput,
                                onValueChange = { amountInput = it.filter(Char::isDigit).take(7) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    fontFeatureSettings = "tnum",
                                    color = FundsInk()
                                ),
                                cursorBrush = SolidColor(FundsInk()),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_funds_amount_input"),
                                decorationBox = { innerTextField ->
                                    androidx.compose.foundation.layout.Box {
                                        if (amountInput.isEmpty()) {
                                            Text(
                                                text = tr("Enter Amount"),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp
                                                ),
                                                color = FundsMuted(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presetAmounts.forEach { preset ->
                                val selected = amountInput == preset
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) HomeGoldLight else FundsCardBg(),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) HomeGold else FundsBorder()
                                    ),
                                    shadowElevation = if (selected) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { amountInput = preset }
                                        .testTag("amount_chip_$preset")
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (selected) Color(0xFF7A5510) else FundsInk(),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.paymentGateways.isNotEmpty()) {
                    val gateway = uiState.paymentGateways.first()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FundsCardBg(),
                        border = BorderStroke(1.dp, FundsBorder()),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(HomeGold),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("PAYING TO"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = HomeGold
                                )
                                Text(
                                    text = gateway.merchantName.ifBlank { gateway.label },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FundsInk()
                                )
                                if (gateway.upiId.isNotBlank()) {
                                    Text(
                                        text = gateway.upiId,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                                        color = FundsMuted()
                                    )
                                }
                            }
                        }
                    }
                }

                val paymentAvailable = uiState.paymentGateways.isNotEmpty()
                RoyalPrimaryButton(
                    text = tr("PAY WITH UPI"),
                    enabled = paymentAvailable && !uiState.isPaymentProcessing,
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        onStartUpiPayment(amt, uiState.paymentGateways.first().id)
                    },
                    icon = Icons.Outlined.Payments,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_funds_proceed_button")
                )

                if (!paymentAvailable) {
                    Text(
                        text = tr("Online payment is not available right now. Please try again later."),
                        style = MaterialTheme.typography.bodySmall,
                        color = FundsMuted(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FundsTintBg(),
                    border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = HomeGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tr("The wallet is credited with the exact amount you pay. Payment is confirmed automatically."),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                            color = FundsMuted()
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AddFundsWalletHero(userName: String, userPhone: String, walletDisplay: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF2A3554),
        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.6f)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))
                    )
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(HomeGold),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = tr("Wallet"),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("CURRENT BALANCE"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = HomeGoldLight
                    )
                    Text(
                        text = "₹$walletDisplay",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = RobotoFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                        color = HomeGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (userPhone.isNotBlank()) {
                        Text(
                            text = userPhone,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpiPaymentPanel(
    order: PaymentOrder,
    isProcessing: Boolean,
    onOpenUpiApp: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FundsCardBg(),
        border = BorderStroke(1.dp, HomeGold),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upi_payment_panel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tr("COMPLETE UPI PAYMENT"),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                ),
                color = HomeGold
            )
            Text(
                text = "₹${order.amount.toInt()}",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = RobotoFontFamily,
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum"
                ),
                color = FundsInk()
            )
            Text(
                text = tr("Merchant: {0}", order.merchantName.ifBlank { order.gatewayLabel.ifBlank { order.provider } }),
                style = MaterialTheme.typography.bodySmall,
                color = FundsInk()
            )
            if (order.upiId.isNotBlank()) {
                Text(
                    text = tr("UPI ID: {0}", order.upiId),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                    color = FundsInk()
                )
            }
            Text(
                text = tr("Order: {0}", order.id),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                color = FundsMuted()
            )

            RoyalPrimaryButton(
                text = tr("OPEN UPI APP"),
                enabled = !isProcessing,
                onClick = onOpenUpiApp,
                modifier = Modifier.testTag("upi_open_app_button")
            )
            if (isProcessing) {
                Text(
                    text = tr("CHECKING PAYMENT..."),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FundsMuted()
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FundsCardBg(),
                border = BorderStroke(1.dp, FundsBorder()),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isProcessing, onClick = onCancel)
            ) {
                Text(
                    text = tr("Cancel payment"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = FundsInk(),
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = tr("Pay the exact amount of ₹{0} on the payment page. The wallet is credited with this same amount after payment confirmation.", order.amount.toInt()),
                style = MaterialTheme.typography.bodySmall,
                color = FundsMuted()
            )
        }
    }
}
