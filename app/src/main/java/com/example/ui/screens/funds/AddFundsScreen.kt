package com.example.ui.screens.funds

import com.example.ui.components.cinematicBackground

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.app.DownloadManager
import android.content.ContentValues
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.webkit.JavascriptInterface
import androidx.core.content.FileProvider
import java.io.File
import java.util.Base64
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.viewinterop.AndroidView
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
    var showInAppPayment by rememberSaveable { mutableStateOf(false) }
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
            showInAppPayment = false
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

        val inAppPaymentOpen = showInAppPayment && activeOrder != null &&
                (activeOrder.checkoutUrl.ifBlank { activeOrder.upiIntent })
                    .startsWith("http", ignoreCase = true)
        Column(
            modifier = if (inAppPaymentOpen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = if (inAppPaymentOpen) {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .padding(bottom = 12.dp + navBottom)
                } else {
                    Modifier
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .padding(bottom = 24.dp + navBottom)
                },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                }

                Spacer(Modifier.height(6.dp))

                // No wallet card on the payment page.
                if (activeOrder == null) {
                    PeachWalletCard(
                        userName = member?.fullName.orEmpty().ifBlank { tr("Member") },
                        userPhone = member?.phone.orEmpty(),
                        walletDisplay = uiState.walletDisplay,
                        onWalletClick = {}
                    )
                }

                if (activeOrder != null) {
                    val webUrl = activeOrder.checkoutUrl.ifBlank { activeOrder.upiIntent }
                    val isWebUrl = webUrl.startsWith("http", ignoreCase = true)
                    if (showInAppPayment && isWebUrl) {
                        InAppPaymentWebView(
                            url = webUrl,
                            amount = activeOrder.amount,
                            isProcessing = uiState.isPaymentProcessing,
                            onClose = {
                                // Closing the page ends this payment: paid orders are
                                // credited, unpaid orders are closed as Failed.
                                showInAppPayment = false
                                onCancelUpiPayment()
                            },
                            onCheckStatus = { onAutoCheckUpiPayment() }
                        )
                    } else {
                        UpiPaymentPanel(
                            order = activeOrder,
                            isWebPayment = isWebUrl,
                            isProcessing = uiState.isPaymentProcessing,
                            onOpenUpiApp = {
                                openedPaymentPage = true
                                if (isWebUrl) {
                                    // Gateway page opens inside the app, never in Chrome.
                                    showInAppPayment = true
                                } else {
                                    val intent = activeOrder.upiIntent
                                    val opened = runCatching {
                                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(intent))
                                        viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(viewIntent)
                                    }.isSuccess
                                    if (!opened) {
                                        Toast.makeText(
                                            context,
                                            tr("No UPI app found. Please pay ₹{0}.", activeOrder.amount.toInt()),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            onCancel = onCancelUpiPayment
                        )
                    }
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
                                    imageVector = Icons.Outlined.Storefront,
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
    isWebPayment: Boolean,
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
                text = if (isWebPayment) tr("PAY SECURELY IN APP") else tr("OPEN UPI APP"),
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


/**
 * Opens UPI / Google Pay / Paytm / PhonePe links outside the WebView.
 * Returns true when the link was handled (WebView must not load it).
 *
 * NOTE: never gate on resolveActivity() - Android 11+ hides un-queried
 * apps, so GPay/Paytm always looked "not installed" and the buttons
 * looked dead. Start the intent directly and catch failures instead.
 * Explicit package names (GPay/Paytm/PhonePe) are tried one by one for
 * generic upi:// links, so the right app opens even for intent:// links.
 */
private fun openExternalPaymentLink(link: String, ctx: android.content.Context): Boolean {
    if (link.isBlank()) return false
    val lower = link.lowercase().trim()
    val isPaymentScheme = lower.startsWith("upi://") || lower.startsWith("upi:") ||
        lower.startsWith("intent://") || lower.startsWith("intent:") ||
        lower.startsWith("paytmmp://") || lower.startsWith("paytmmp:") ||
        lower.startsWith("phonepe://") || lower.startsWith("phonepe:") ||
        lower.startsWith("gpay://") || lower.startsWith("gpay:") ||
        lower.startsWith("tez://") || lower.startsWith("tez:") ||
        lower.startsWith("bhim://") || lower.startsWith("bhim:") ||
        lower.startsWith("pay://")
    if (!isPaymentScheme) return false

    fun tryStart(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    // intent:// links (GPay/Paytm buttons use these) carry their own
    // target package and a browser fallback URL.
    if (lower.startsWith("intent:")) {
        var fallback: String? = null
        val parsed = try {
            Intent.parseUri(link, Intent.URI_INTENT_SCHEME).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
        } catch (e: Exception) {
            null
        }
        if (parsed != null) {
            fallback = parsed.getStringExtra("browser_fallback_url")
            if (tryStart(parsed)) return true
            val explicitPackage = parsed.`package`
            if (explicitPackage != null) {
                // Same intent, forced to the named app (explicit starts
                // work even when package-visibility filtering applies).
                val retry = Intent(parsed).setPackage(explicitPackage)
                if (tryStart(retry)) return true
            }
        }
        // App not installed: open the gateway fallback page in a browser
        // (only option left) so the user can still pay by QR.
        if (fallback != null && fallback.startsWith("http", ignoreCase = true)) {
            tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)))
        }
        Toast.makeText(ctx, tr("Install a UPI app (Google Pay, PhonePe, Paytm) to pay. Or scan the QR code."), Toast.LENGTH_LONG).show()
        return true
    }

    // upi:// and friends: try the link as-is, then force each UPI app.
    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
    if (tryStart(viewIntent)) return true
    val upiAppPackages = listOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "net.one97.paytm", // Paytm
        "com.phonepe.app", // PhonePe
        "org.npci.upiapp", // BHIM
        "in.org.npci.upiapp"
    )
    for (pkg in upiAppPackages) {
        if (tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(pkg))) return true
    }
    Toast.makeText(ctx, tr("Install a UPI app (Google Pay, PhonePe, Paytm) to pay. Or scan the QR code."), Toast.LENGTH_LONG).show()
    return true
}


/**
 * Native bridge for the gateway page. Android WebView has no Web Share API
 * (Chromium bug 40540400), so the gateway share button fails there. This
 * bridge receives the QR file from the page and opens the real Android
 * share sheet, where the user picks Google Pay / PhonePe / Paytm.
 */
private class PaymentShareBridge(private val appContext: android.content.Context) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun shareFile(dataUrl: String, fileName: String, mimeType: String) {
        try {
            val bytes = decodeDataUrl(dataUrl) ?: return
            val safeName = fileName.ifBlank { "royalclub-qr.png" }
            val dir = File(appContext.cacheDir, "payment").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file
            )
            val share = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "image/png" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            mainHandler.post {
                val chooser = Intent.createChooser(share, tr("Pay with"))
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(chooser)
            }
        } catch (e: Exception) {
            mainHandler.post {
                Toast.makeText(appContext, tr("Could not open share. Please try again."), Toast.LENGTH_LONG).show()
            }
        }
    }

    @JavascriptInterface
    fun shareText(text: String, url: String) {
        val body = (text + " " + url).trim()
        if (body.isBlank()) return
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        mainHandler.post {
            appContext.startActivity(Intent.createChooser(share, tr("Share")))
        }
    }

    @JavascriptInterface
    fun downloadFile(dataUrl: String, fileName: String, mimeType: String) {
        try {
            val bytes = decodeDataUrl(dataUrl) ?: return
            val safeName = fileName.ifBlank { "royalclub-qr.png" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "image/png" })
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                File(dir, safeName).writeBytes(bytes)
            }
            mainHandler.post {
                Toast.makeText(appContext, tr("QR code saved in Downloads."), Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            mainHandler.post {
                Toast.makeText(appContext, tr("QR download failed. Please try again."), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun decodeDataUrl(dataUrl: String): ByteArray? {
        val comma = dataUrl.indexOf(',')
        if (comma < 0) return null
        return try {
            Base64.getMimeDecoder().decode(dataUrl.substring(comma + 1))
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Gateway page inside the app (WebView). No browser opens, no URL bar is
 * shown. UPI app links (upi://, intent://) are handed to the UPI app, and
 * the app returns here automatically - the existing status check then
 * credits the wallet.
 */
@Composable
private fun InAppPaymentWebView(
    url: String,
    amount: Double,
    isProcessing: Boolean,
    onClose: () -> Unit,
    onCheckStatus: () -> Unit
) {
    val context = LocalContext.current
    val currentOnCheckStatus by rememberUpdatedState(onCheckStatus)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("in_app_payment_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = PeachGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("SECURE PAYMENT"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = PeachInk
                )
                Text(
                    text = "\u20B9${amount.toInt()}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = PeachMutedInk
                )
            }
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = tr("Close"),
                tint = PeachInk,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .padding(6.dp)
                    .testTag("in_app_payment_close")
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PeachCardBg,
            border = BorderStroke(1.dp, PeachHairline),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.allowFileAccess = true
                        settings.allowContentAccess = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        // Lets the page detect Google Pay inside WebView.
                        settings.userAgentString = (settings.userAgentString ?: "") + " GOOGLE_PAY_SUPPORTED"
                        // Enable Payment Request API (Google Pay sheet) when
                        // the WebView provider supports it. Uses reflection so
                        // no extra library is needed; silently ignored if absent.
                        try {
                            val compat = Class.forName("androidx.webkit.WebSettingsCompat")
                            val setEnabled = compat.getMethod("setPaymentRequestEnabled", android.webkit.WebSettings::class.java, Boolean::class.javaPrimitiveType)
                            setEnabled.invoke(null, settings, true)
                        } catch (e: Exception) {
                            // Not available on this WebView - intent links still work.
                        }
                        addJavascriptInterface(PaymentShareBridge(ctx.applicationContext), "AndroidShare")
                        webChromeClient = object : WebChromeClient() {
                            // Gateway "Sharing not supported" alerts must never show.
                            override fun onJsAlert(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?
                            ): Boolean {
                                result?.confirm()
                                return true
                            }

                            override fun onJsConfirm(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?
                            ): Boolean {
                                result?.confirm()
                                return true
                            }

                            // Google Pay buttons often open a popup window.
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message?
                            ): Boolean {
                                val popup = WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.setSupportMultipleWindows(true)
                                    settings.userAgentString = (settings.userAgentString ?: "") + " GOOGLE_PAY_SUPPORTED"
                                    addJavascriptInterface(PaymentShareBridge(ctx.applicationContext), "AndroidShare")
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            return openExternalPaymentLink(request?.url?.toString().orEmpty(), ctx)
                                        }

                                        @Deprecated("Old WebView calls this overload")
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            url: String?
                                        ): Boolean {
                                            return openExternalPaymentLink(url.orEmpty(), ctx)
                                        }
                                    }
                                }
                                (resultMsg?.obj as? WebView.WebViewTransport)?.let { transport ->
                                    transport.webView = popup
                                    resultMsg.sendToTarget()
                                }
                                return true
                            }
                        }
                        setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                            try {
                                val request = DownloadManager.Request(Uri.parse(url)).apply {
                                    setMimeType(mimetype)
                                    addRequestHeader("User-Agent", userAgent)
                                    addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url))
                                    setTitle("QR Code")
                                    setDescription(tr("Payment QR code"))
                                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "royalclub-qr.png")
                                }
                                val manager = ctx.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as DownloadManager
                                manager.enqueue(request)
                                Toast.makeText(ctx, tr("QR code downloading..."), Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(ctx, tr("QR download failed. Please try again."), Toast.LENGTH_LONG).show()
                            }
                        })
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                return openExternalPaymentLink(request?.url?.toString().orEmpty(), ctx)
                            }

                            @Deprecated("Old WebView calls this overload")
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                url: String?
                            ): Boolean {
                                return openExternalPaymentLink(url.orEmpty(), ctx)
                            }

                            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                super.onPageFinished(view, pageUrl)
                                // Fit the whole gateway page on screen - no scrolling.
                                // Transform-scale fit, re-applied while the page renders
                                // (QR image, timer etc. change the height after load).
                                val fitScript = "javascript:(function(){" +
                                    "function fit(){" +
                                    "var de=document.documentElement,b=document.body;" +
                                    "if(!b)return;" +
                                    "var h=Math.max(de.scrollHeight,b.scrollHeight);" +
                                    "var s=Math.min(1,window.innerHeight/Math.max(h,1));" +
                                    "b.style.transform='scale('+s+')';" +
                                    "b.style.transformOrigin='0 0';" +
                                    "b.style.width=(100/s)+'%';" +
                                    "de.style.overflow='hidden';" +
                                    "}" +
                                    "fit();" +
                                    "window.addEventListener('load',fit);" +
                                    "setTimeout(fit,500);setTimeout(fit,1200);" +
                                    "setTimeout(fit,2200);setTimeout(fit,3500);" +
                                    "})()"
                                view?.loadUrl(fitScript)
                                // Web Share does not exist in WebView. Route it to
                                // the native bridge so the Android share sheet opens
                                // (user picks Google Pay / PhonePe / Paytm there).
                                val shareScript = "javascript:(function(){" +
                                    "function install(){" +
                                    "try{" +
                                    "navigator.share=function(data){return new Promise(function(resolve){" +
                                    "try{" +
                                    "var f=data&&data.files&&data.files[0];" +
                                    "if(f){var r=new FileReader();" +
                                    "r.onload=function(){try{window.AndroidShare.shareFile(r.result,f.name||'royalclub-qr.png',f.type||'image/png');}catch(e){}resolve();};" +
                                    "r.readAsDataURL(f);return;}" +
                                    "var txt=(data&&data.text)||'';var u=(data&&data.url)||'';" +
                                    "if(txt||u){try{window.AndroidShare.shareText(txt+' '+u,u);}catch(e){}}" +
                                    "resolve();" +
                                    "}catch(e){resolve();}" +
                                    "});};" +
                                    "navigator.canShare=function(){return true;};" +
                                    "document.addEventListener('click',function(e){" +
                                    "var a=e.target.closest?e.target.closest('a[download]'):null;" +
                                    "if(a&&a.href.indexOf('blob:')===0){" +
                                    "e.preventDefault();" +
                                    "fetch(a.href).then(function(r){return r.blob();}).then(function(b){" +
                                    "var r=new FileReader();" +
                                    "r.onload=function(){try{window.AndroidShare.downloadFile(r.result,a.download||'royalclub-qr.png',b.type||'image/png');}catch(e){}};" +
                                    "r.readAsDataURL(b);" +
                                    "});" +
                                    "}" +
                                    "},true);" +
                                    "}catch(e){}" +
                                    "}" +
                                    "install();" +
                                    "window.addEventListener('load',install);" +
                                    "})()"
                                view?.loadUrl(shareScript)
                                val link = pageUrl.orEmpty().lowercase()
                                // Gateway return / success page or our own callback:
                                // ask the server to credit the wallet now.
                                if (link.contains("royalclubpro") ||
                                    link.contains("success") ||
                                    link.contains("callback") ||
                                    link.contains("return")
                                ) {
                                    currentOnCheckStatus()
                                }
                            }
                        }
                        loadUrl(url)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
        if (isProcessing) {
            Text(
                text = tr("CHECKING PAYMENT..."),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = PeachMutedInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            FundsTextButton(
                text = tr("I HAVE PAID - CHECK STATUS"),
                testTag = "in_app_payment_check_button",
                enabled = true,
                onClick = onCheckStatus
            )
        }
        Text(
            text = tr("Pay on the payment page above. Do not press back until you see the success message. The wallet is credited automatically."),
            style = MaterialTheme.typography.bodySmall,
            color = PeachMutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
