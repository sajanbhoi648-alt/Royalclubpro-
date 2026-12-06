package com.example.ui.screens.auth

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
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
    var otpCode by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                title = "OTP VERIFICATION",
                subtitle = if (flowType == "SIGNUP") "Verify Registration" else "Secure Sign-In",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainBackground)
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
                            text = "Enter 6-Digit Code",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MainText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sent to $contact",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = PrimaryPurple,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(22.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { focusRequester.requestFocus() },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = otpCode,
                                onValueChange = { next ->
                                    val digits = next.filter(Char::isDigit).take(6)
                                    otpCode = digits
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier
                                    .focusRequester(focusRequester)
                                    .alpha(0.01f)
                                    .size(width = 1.dp, height = 1.dp)
                                    .testTag("otp_hidden_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(6) { index ->
                                    val char = otpCode.getOrNull(index)?.toString() ?: ""
                                    val isFocused = otpCode.length == index
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (char.isNotEmpty()) CardBackground else SoftBackground,
                                        border = BorderStroke(
                                            width = if (isFocused) 2.dp else 1.2.dp,
                                            color = if (isFocused || char.isNotEmpty()) PrimaryPurple else WarmOutline
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = char.ifEmpty { if (isFocused) "|" else "•" },
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (char.isNotEmpty()) MainText else SecondaryText.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        RoyalPrimaryButton(
                            text = "Verify & Continue",
                            icon = Icons.Rounded.CheckCircle,
                            isLoading = isLoading,
                            onClick = { onVerifyOtp(otpCode) },
                            modifier = Modifier.testTag("otp_verify_button")
                        )

                        Spacer(Modifier.height(14.dp))

                        if (otpCooldownSeconds > 0) {
                            Text(
                                text = "Resend verification code in 00:${otpCooldownSeconds.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.bodySmall,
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
                                text = "Change Contact Number",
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
