package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.MontserratFontFamily

/**
 * Forgot MPIN: verifies the registered mobile with an OTP and saves a new MPIN.
 */
@Composable
fun ResetMpinScreen(
    isLoading: Boolean,
    otpCooldownSeconds: Int,
    otpSentContact: String?,
    initialPhone: String = "",
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSendResetCode: (phone: String) -> Unit,
    onResetMpin: (phone: String, otp: String, newMpin: String, confirmMpin: String) -> Unit
) {
    var phone by rememberSaveable { mutableStateOf(initialPhone.filter(Char::isDigit).takeLast(10)) }
    var otp by remember { mutableStateOf("") }
    var newMpin by remember { mutableStateOf("") }
    var confirmMpin by remember { mutableStateOf("") }
    var showMpin by remember { mutableStateOf(false) }

    val sentContact = otpSentContact?.takeIf { it.isNotBlank() }
    val otpAlreadySent = sentContact != null
    val contact = sentContact ?: phone

    val currentSentContact by rememberUpdatedState(sentContact)
    SmsOtpAutofillEffect(enabled = otpAlreadySent) { code ->
        val sent = currentSentContact
        if (!sent.isNullOrBlank() && !sent.contains("@")) {
            otp = code
            if (activeError != null) onDismissError()
        }
    }

    AuthHomeBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuthHomeBrandHero(tagline = "~ Reset your MPIN ~")

                AuthHomePill(text = "Change MPIN with OTP • Safe & quick")

                AuthHomeCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(HomeActionGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Forgot MPIN"),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = HomeInk
                            )
                            Text(
                                text = tr("Verify with OTP and set a new 4-digit MPIN."),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = HomeMutedInk
                            )
                        }
                    }

                    if (activeError != null) {
                        Spacer(Modifier.height(12.dp))
                        ApiErrorBanner(
                            error = activeError,
                            onDismiss = onDismissError
                        )
                    }

                    if (!otpAlreadySent) {
                        Spacer(Modifier.height(14.dp))
                        AuthHomeInput(
                            value = phone,
                            onValueChange = { phone = it },
                            placeholder = tr("Registered mobile number"),
                            icon = Icons.Outlined.Person,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("reset_mpin_phone_input")
                        )
                    } else {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tr("OTP sent to {0}", sentContact.orEmpty()),
                            style = TextStyle(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = HomeMutedInk,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    AuthHomeInput(
                        value = otp,
                        onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                        placeholder = tr("Enter OTP"),
                        icon = Icons.Rounded.Sms,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("reset_mpin_otp_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    AuthHomeInput(
                        value = newMpin,
                        onValueChange = { newMpin = it.filter(Char::isDigit).take(4) },
                        placeholder = tr("New 4-digit MPIN"),
                        icon = Icons.Outlined.Lock,
                        visualTransformation = if (showMpin) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingContent = {
                            IconButton(
                                onClick = { showMpin = !showMpin },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (showMpin) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = tr("Toggle MPIN"),
                                    tint = HomeMutedInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("reset_mpin_new_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    AuthHomeInput(
                        value = confirmMpin,
                        onValueChange = { confirmMpin = it.filter(Char::isDigit).take(4) },
                        placeholder = tr("Confirm new MPIN"),
                        icon = Icons.Outlined.Lock,
                        visualTransformation = if (showMpin) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onResetMpin(contact, otp, newMpin, confirmMpin) }
                        ),
                        modifier = Modifier.testTag("reset_mpin_confirm_input")
                    )

                    Spacer(Modifier.height(16.dp))

                    if (otpAlreadySent) {
                        AuthHomeButton(
                            text = "SAVE NEW MPIN",
                            isLoading = isLoading,
                            onClick = { onResetMpin(contact, otp, newMpin, confirmMpin) },
                            modifier = Modifier.testTag("reset_mpin_submit_button")
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_mpin_resend_button")
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    enabled = !isLoading && otpCooldownSeconds == 0,
                                    onClick = {
                                        if (!isLoading && otpCooldownSeconds == 0) onSendResetCode(contact)
                                    }
                                )
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (otpCooldownSeconds > 0) {
                                Text(
                                    text = tr(
                                        "Resend OTP in 00:{0}",
                                        otpCooldownSeconds.toString().padStart(2, '0')
                                    ),
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = HomeMutedInk
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = if (isLoading) HomeMutedInk else HomeBrandMid,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tr("Resend OTP"),
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = if (isLoading) HomeMutedInk else HomeBrandMid
                                )
                            }
                        }
                    } else {
                        AuthHomeButton(
                            text = "SEND OTP",
                            isLoading = isLoading,
                            onClick = { onSendResetCode(contact) },
                            modifier = Modifier.testTag("reset_mpin_send_otp_button")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = tr("Back to MPIN Login"),
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = HomeBrandMid,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_mpin_back_button")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onBack)
                            .padding(vertical = 8.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = HomeBrandDeep,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tr("Secure reset • Your details stay encrypted"),
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = HomeMutedInk
                    )
                }
            }
        }
    }
}
