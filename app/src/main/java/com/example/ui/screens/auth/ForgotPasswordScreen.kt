package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalAuthTextField
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.SecondaryText

@Composable
fun ForgotPasswordScreen(
    isLoading: Boolean,
    resetOtpCooldownSeconds: Int,
    resetOtpSentContact: String?,
    activeError: ApiError?,
    successMessage: String?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSendResetCode: (phoneOrEmail: String) -> Unit,
    onResetPassword: (phoneOrEmail: String, otp: String, newPassword: String, confirmPassword: String) -> Unit
) {
    var phone by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showVerifyFields by rememberSaveable { mutableStateOf(false) }

    val revealVerifySection = showVerifyFields || !resetOtpSentContact.isNullOrBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RcpLogoBadge(size = 84.dp)

                Text(
                    text = "ROYAL CLUB PRO",
                    color = DarkPurple,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                if (!successMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                            Text(
                                text = successMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                        }
                    }
                }

                RoyalAuthTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = "Enter Mobile",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("forgot_phone_input")
                )

                RoyalPrimaryButton(
                    text = when {
                        resetOtpCooldownSeconds > 0 -> "RESEND OTP (${resetOtpCooldownSeconds}s)"
                        !resetOtpSentContact.isNullOrBlank() -> "RESEND OTP"
                        else -> "SEND OTP"
                    },
                    enabled = !isLoading && resetOtpCooldownSeconds == 0,
                    isLoading = isLoading && !revealVerifySection,
                    onClick = { onSendResetCode(phone) },
                    modifier = Modifier.testTag("forgot_send_code_button")
                )

                AnimatedVisibility(
                    visible = revealVerifySection,
                    enter = fadeIn() + expandVertically()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        RoyalAuthTextField(
                            value = otp,
                            onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                            placeholder = "Enter 6-digit OTP",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.testTag("forgot_otp_input")
                        )

                        RoyalAuthTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            placeholder = "New Password",
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingContent = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password",
                                        tint = SecondaryText
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.testTag("forgot_new_password_input")
                        )

                        RoyalAuthTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            placeholder = "Confirm Password",
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.testTag("forgot_confirm_password_input")
                        )

                        RoyalPrimaryButton(
                            text = "RESET PASSWORD",
                            isLoading = isLoading,
                            onClick = { onResetPassword(phone, otp, newPassword, confirmPassword) },
                            modifier = Modifier.testTag("forgot_submit_button")
                        )
                    }
                }

                if (!revealVerifySection) {
                    TextButton(onClick = { showVerifyFields = true }) {
                        Text(
                            text = "Already have an OTP?",
                            color = SecondaryText,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("forgot_back_to_login_button")
                ) {
                    Text(
                        text = "Back to Login",
                        color = MainText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
