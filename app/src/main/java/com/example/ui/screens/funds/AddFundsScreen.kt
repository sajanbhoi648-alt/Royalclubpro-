package com.example.ui.screens.funds

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.ui.components.cinematicBackground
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.domain.model.PaymentOrder
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.RoyalWalletSummaryCard
import com.example.ui.theme.CardBackground
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainText
import com.example.ui.theme.NavyGradientStart
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFundsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onAddFunds: (amount: Double, method: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onDismissError: () -> Unit = {},
    onLoadPaymentGateways: () -> Unit = {},
    onStartUpiPayment: (amount: Double, gatewayId: String) -> Unit = { _, _ -> },
    onCheckUpiPayment: () -> Unit = {},
    onCancelUpiPayment: () -> Unit = {}
) {
    val presetAmounts = listOf("110", "200", "300", "500", "1000", "1500", "2000")
    var amountInput by rememberSaveable { mutableStateOf("") }
    var selectedMode by rememberSaveable { mutableStateOf("UPI") }
    val member = uiState.memberProfile
    val context = LocalContext.current
    val activeOrder = uiState.activePaymentOrder

    LaunchedEffect(Unit) { onLoadPaymentGateways() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_add_funds")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.FUNDS,
            title = "Add Fund",
            subtitle = "INSTANT WALLET TOP-UP",
            walletDisplay = uiState.walletDisplay,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = null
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
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                RoyalWalletSummaryCard(
                    userName = member?.fullName.orEmpty(),
                    userPhone = member?.phone.orEmpty(),
                    walletDisplay = uiState.walletDisplay
                )

                if (activeOrder != null) {
                    UpiPaymentPanel(
                        order = activeOrder,
                        isProcessing = uiState.isPaymentProcessing,
                        onOpenUpiApp = {
                            val intent = activeOrder.upiIntent
                            val opened = runCatching {
                                val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(intent))
                                viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(viewIntent)
                            }.isSuccess
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    "No UPI app found. Pay ₹${activeOrder.amount.toInt()} to ${activeOrder.upiId} from any UPI app.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        onCheckStatus = onCheckUpiPayment,
                        onCancel = onCancelUpiPayment
                    )
                    return@Column
                }

                Text(
                    text = "Add Fund",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    ),
                    color = MainText
                )

                RoyalTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter(Char::isDigit).take(7) },
                    label = "",
                    placeholder = "Enter Amount (Min ₹50)",
                    leadingIcon = Icons.Outlined.AccountBalanceWallet,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("add_funds_amount_input")
                )

                // White pill quick-amount chips: 110, 200, 300, 500, 1000, 1500, 2000
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presetAmounts.forEach { preset ->
                        val selected = amountInput == preset
                        Surface(
                            shape = CircleShape,
                            color = if (selected) NavyGradientStart else CardBackground,
                            border = BorderStroke(1.dp, if (selected) NavyGradientStart else WarmOutline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { amountInput = preset }
                                .testTag("amount_chip_$preset")
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selected) Color.White else MainText,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Compact mode selector (UPI / Online)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("UPI", "Online").forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RoyalGold else CardBackground,
                            border = BorderStroke(1.dp, if (active) RoyalGold else WarmOutline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMode = mode }
                                .testTag("payment_method_${mode.lowercase()}")
                        ) {
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else MainText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (uiState.paymentGateways.isNotEmpty()) {
                    val gateway = uiState.paymentGateways.first()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "PAYING TO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RoyalGold
                            )
                            Text(
                                text = gateway.merchantName.ifBlank { gateway.label },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MainText
                            )
                            Text(
                                text = gateway.upiId,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                                color = MainText.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                RoyalPrimaryButton(
                    text = if (uiState.paymentGateways.isNotEmpty()) "PAY WITH UPI" else "ADD CASH",
                    enabled = !uiState.isPaymentProcessing,
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (uiState.paymentGateways.isNotEmpty()) {
                            onStartUpiPayment(amt, uiState.paymentGateways.first().id)
                        } else {
                            onAddFunds(amt, selectedMode) {
                                amountInput = ""
                            }
                        }
                    },
                    modifier = Modifier.testTag("add_funds_proceed_button")
                )

                // Manual fallback: UPI apps sometimes refuse a merchant UPI ID
                // ("receiver is not accepting payments"). The member can still
                // send a deposit request and the admin approves it.
                if (uiState.paymentGateways.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !uiState.isPaymentProcessing) {
                                val amt = amountInput.toDoubleOrNull() ?: 0.0
                                onAddFunds(amt, selectedMode) { amountInput = "" }
                            }
                            .testTag("add_funds_manual_deposit_button")
                    ) {
                        Text(
                            text = "UPI FAILED? SEND MANUAL DEPOSIT REQUEST",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MainText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 11.dp).fillMaxWidth()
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
    onCheckStatus: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, RoyalGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upi_payment_panel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "COMPLETE UPI PAYMENT",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = RoyalGold
            )
            Text(
                text = "₹${order.amount.toInt()}",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MainText
            )
            Text(
                text = "Merchant: ${order.merchantName.ifBlank { order.gatewayLabel.ifBlank { order.provider } }}",
                style = MaterialTheme.typography.bodySmall,
                color = MainText
            )
            Text(
                text = "UPI ID: ${order.upiId}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                color = MainText
            )
            Text(
                text = "Order: ${order.id}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFontFamily),
                color = MainText.copy(alpha = 0.7f)
            )

            RoyalPrimaryButton(
                text = "OPEN UPI APP",
                enabled = !isProcessing,
                onClick = onOpenUpiApp,
                modifier = Modifier.testTag("upi_open_app_button")
            )
            RoyalPrimaryButton(
                text = if (isProcessing) "CHECKING..." else "I HAVE PAID — CHECK STATUS",
                enabled = !isProcessing,
                onClick = onCheckStatus,
                modifier = Modifier.testTag("upi_check_status_button")
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isProcessing, onClick = onCancel)
            ) {
                Text(
                    text = "Cancel payment",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MainText,
                    modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Text(
                text = "Pay the exact amount to the UPI ID above. The wallet is credited after the merchant account confirms the payment.",
                style = MaterialTheme.typography.bodySmall,
                color = MainText.copy(alpha = 0.7f)
            )
        }
    }
}
