package com.example.ui.screens.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner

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

    val otpAlreadySent = !resetOtpSentContact.isNullOrBlank()

    AuthPage {
        AuthBarTitle("SET NEW PIN")

        Spacer(Modifier.height(14.dp))

        ApiErrorBanner(
            error = activeError,
            onDismiss = onDismissError
        )

        if (!successMessage.isNullOrBlank()) {
            Text(
                text = successMessage,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = Color(0xFF1B7F3B),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!otpAlreadySent) {
            AuthFieldLabel("Enter Mobile")
            AuthInput(
                value = phone,
                onValueChange = { phone = it },
                placeholder = "Enter number here",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag("forgot_phone_input")
            )
        }

        AuthFieldLabel("Enter OTP")
        AuthInput(
            value = otp,
            onValueChange = { otp = it.filter(Char::isDigit).take(6) },
            placeholder = "Enter OTP",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("forgot_otp_input")
        )

        AuthFieldLabel("Enter New Mpin")
        AuthInput(
            value = newPassword,
            onValueChange = { newPassword = it },
            placeholder = "Enter New Mpin",
            visualTransformation = if (showPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingContent = {
                IconButton(
                    onClick = { showPassword = !showPassword },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (showPassword) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = "Toggle password",
                        tint = AuthLabelGrey,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("forgot_new_password_input")
        )

        AuthFieldLabel("Confirm Mpin")
        AuthInput(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = "Confirm Mpin",
            visualTransformation = if (showPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onResetPassword(phone, otp, newPassword, confirmPassword) }
            ),
            modifier = Modifier.testTag("forgot_confirm_password_input")
        )

        Spacer(Modifier.height(8.dp))

        if (otpAlreadySent) {
            AuthRedButton(
                text = "SET PIN",
                isLoading = isLoading,
                onClick = { onResetPassword(phone, otp, newPassword, confirmPassword) },
                modifier = Modifier.testTag("forgot_submit_button")
            )

            AuthTextLink(
                text = if (resetOtpCooldownSeconds > 0) {
                    "Resend OTP in 00:${resetOtpCooldownSeconds.toString().padStart(2, '0')}"
                } else {
                    "Resend OTP"
                },
                onClick = {
                    if (!isLoading && resetOtpCooldownSeconds == 0) onSendResetCode(phone)
                },
                color = if (isLoading || resetOtpCooldownSeconds > 0) Color(0xFF9A9A9A) else AuthRed,
                modifier = Modifier.testTag("forgot_resend_code_button")
            )
        } else {
            AuthRedButton(
                text = "FORGET PASSWORD",
                isLoading = isLoading,
                onClick = { onSendResetCode(phone) },
                modifier = Modifier.testTag("forgot_send_code_button")
            )
        }

        Spacer(Modifier.height(4.dp))

        AuthTextLink(
            text = "Login",
            onClick = onBack,
            modifier = Modifier.testTag("forgot_back_to_login_button")
        )
    }
}
