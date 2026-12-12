package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalAuthTextField
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline

@Composable
fun OtpVerificationScreen(
    contact: String,
    flowType: String,
    isLoading: Boolean,
    otpCooldownSeconds: Int,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onVerifyOtp: (otpCode: String) -> Unit,
    onResendOtp: () -> Unit
) {
    // Hidden/immutable target phone state bound to the OTP verification session
    val targetPhone by rememberSaveable(contact) { mutableStateOf(contact.trim()) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val inlineErrorMessage = when (activeError) {
        is ApiError.Unauthorized -> activeError.message
        is ApiError.ValidationError -> activeError.message
        is ApiError.ServerError -> activeError.message
        is ApiError.Forbidden -> activeError.message
        is ApiError.BackendNotConfigured -> activeError.message
        ApiError.NetworkOffline -> "No internet connection. Please reconnect and try again."
        null -> null
    }

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.SECURITY,
                title = "OTP VERIFICATION",
                subtitle = when (flowType) {
                    "SIGNUP" -> "Verify Registration"
                    "VERIFY_PHONE" -> "Verify Mobile Number"
                    else -> "Secure Sign-In"
                },
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .cinematicBackground()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                RoyalCard(contentPadding = PaddingValues(22.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(PurpleContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MarkEmailRead,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "OTP Verification",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MainText
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PurpleContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("otp_sent_to_banner")
                        ) {
                            Text(
                                text = "OTP Sent to : $targetPhone",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PrimaryPurple,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { focusRequester.requestFocus() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(6) { index ->
                                val char = otpCode.getOrNull(index)?.toString() ?: ""
                                val isFocused = otpCode.length == index
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (char.isNotEmpty()) CardBackground else SoftBackground,
                                    border = BorderStroke(
                                        width = if (isFocused) 2.dp else 1.2.dp,
                                        color = if (isFocused || char.isNotEmpty()) PrimaryPurple else WarmOutline
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = char.ifEmpty { "•" },
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (char.isNotEmpty()) MainText else SecondaryText.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        RoyalAuthTextField(
                            value = otpCode,
                            onValueChange = { next ->
                                val digits = next.filter(Char::isDigit).take(6)
                                otpCode = digits
                                if (activeError != null) onDismissError()
                            },
                            placeholder = "Enter Verification Code",
                            isError = inlineErrorMessage != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onVerifyOtp(otpCode) }
                            ),
                            modifier = Modifier
                                .focusRequester(focusRequester)
                                .testTag("otp_code_input")
                        )

                        AnimatedVisibility(
                            visible = !inlineErrorMessage.isNullOrBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoseContainer,
                                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .testTag("otp_inline_error_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = RoseError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = inlineErrorMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = RoseError
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        RoyalPrimaryButton(
                            text = "Verify",
                            icon = Icons.Rounded.CheckCircle,
                            isLoading = isLoading,
                            onClick = { onVerifyOtp(otpCode) },
                            modifier = Modifier.testTag("otp_verify_button")
                        )

                        Spacer(Modifier.height(14.dp))

                        if (otpCooldownSeconds > 0) {
                            Text(
                                text = "Resend verification code in 00:${otpCooldownSeconds.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SecondaryText
                            )
                        } else {
                            TextButton(
                                onClick = onResendOtp,
                                enabled = !isLoading,
                                modifier = Modifier.testTag("otp_resend_button")
                            ) {
                                Text(
                                    text = "Resend Code",
                                    color = PrimaryPurple,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        TextButton(onClick = onBack) {
                            Text(
                                text = if (flowType == "VERIFY_PHONE") "Back to Profile" else "Change Contact Number",
                                color = SecondaryText,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
