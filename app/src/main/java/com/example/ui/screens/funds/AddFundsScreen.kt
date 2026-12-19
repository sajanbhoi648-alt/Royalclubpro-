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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PeachCanvasBrush as PeachCanvasBrushLight
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCanvasBrush
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline as PeachHairlineLight
import com.example.ui.theme.PeachInk as PeachInkLight
import com.example.ui.theme.PeachMutedInk as PeachMutedInkLight
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.delay

private val PeachCanvasBrush: Brush
    @Composable get() = if (LocalDarkMode.current) DarkCanvasBrush else PeachCanvasBrushLight
private val PeachInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else PeachInkLight
private val PeachMutedInk: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else PeachMutedInkLight
private val PeachHairline: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else PeachHairlineLight
private val PeachCardBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardColor else Color.White



@Composable
internal fun FundsSectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PeachGold)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp
            ),
            color = PeachInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


@Composable
internal fun FundsGoldButton(
    text: String,
    testTag: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val goldBrush = Brush.horizontalGradient(
        listOf(Color(0xFFF2C14E), PeachGold, Color(0xFFC98C1C))
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 6.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = PeachGold,
                spotColor = PeachGold
            )
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) goldBrush else Brush.horizontalGradient(listOf(Color(0xFFD8D8D8), Color(0xFFBBBBBB))))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    letterSpacing = 0.6.sp
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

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
    // True after the payment page was opened, so a return to the app checks on its own.
    var openedPaymentPage by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOrder by rememberUpdatedState(activeOrder)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
            .cinematicBackground()
            .testTag("screen_add_funds")
    ) {
        PeachScreenHeader(
            title = tr("Add Fund"),
            onBack = onBack,
            onOpenMenu = null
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

                Spacer(Modifier.height(6.dp))

                PeachWalletCard(
                    userName = member?.fullName.orEmpty().ifBlank { tr("Member") },
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay,
                    onWalletClick = {}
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

                FundsSectionTitle(tr("ENTER AMOUNT"))
                PeachInputRow(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter(Char::isDigit).take(7) },
                    placeholder = tr("Enter Amount"),
                    icon = Icons.Outlined.Payments,
                    keyboardType = KeyboardType.Number,
                    testTag = "add_funds_amount_input"
                )
                // Quick-amount chips. Selected chip is a filled gold pill.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presetAmounts.forEach { preset ->
                        val selected = amountInput == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PeachGold else PeachCardBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PeachGold else PeachHairline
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
                                color = if (selected) Color.White else PeachInk,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                if (uiState.paymentGateways.isNotEmpty()) {
                    val gateway = uiState.paymentGateways.first()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PeachCardBg,
                        border = BorderStroke(1.dp, PeachHairline),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(PeachGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PeachGold
                                )
                                Text(
                                    text = gateway.merchantName.ifBlank { gateway.label },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PeachInk
                                )
                                if (gateway.upiId.isNotBlank()) {
                                    Text(
                                        text = gateway.upiId,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                                        color = PeachMutedInk
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                val paymentAvailable = uiState.paymentGateways.isNotEmpty()
                FundsGoldButton(
                    text = tr("PAY WITH UPI"),
                    testTag = "add_funds_proceed_button",
                    enabled = paymentAvailable && !uiState.isPaymentProcessing,
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        onStartUpiPayment(amt, uiState.paymentGateways.first().id)
                    }
                )

                if (!paymentAvailable) {
                    Text(
                        text = tr("Online payment is not available right now. Please try again later."),
                        style = MaterialTheme.typography.bodySmall,
                        color = PeachMutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = PeachGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("The wallet is credited with the exact amount you pay. Payment is confirmed automatically."),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                        color = PeachMutedInk
                    )
                }

                Spacer(Modifier.height(12.dp))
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
        shape = RoundedCornerShape(6.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, PeachGold),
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
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = PeachGold
            )
            Text(
                text = "₹${order.amount.toInt()}",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = PeachInk
            )
            Text(
                text = tr("Merchant: {0}", order.merchantName.ifBlank { order.gatewayLabel.ifBlank { order.provider } }),
                style = MaterialTheme.typography.bodySmall,
                color = PeachInk
            )
            if (order.upiId.isNotBlank()) {
                Text(
                    text = tr("UPI ID: {0}", order.upiId),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                    color = PeachInk
                )
            }
            Text(
                text = tr("Order: {0}", order.id),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                color = PeachMutedInk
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
                    color = PeachMutedInk
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PeachCardBg,
                border = BorderStroke(1.dp, PeachHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isProcessing, onClick = onCancel)
            ) {
                Text(
                    text = tr("Cancel payment"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = PeachInk,
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = tr("Pay the exact amount of ₹{0} on the payment page. The wallet is credited with this same amount after payment confirmation.", order.amount.toInt()),
                style = MaterialTheme.typography.bodySmall,
                color = PeachMutedInk
            )
        }
    }
}
