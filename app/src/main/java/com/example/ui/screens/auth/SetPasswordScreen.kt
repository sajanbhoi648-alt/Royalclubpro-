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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr

/**
 * Password setup for members who signed up without a password (3.26 flow).
 * Verifies the registered mobile with an OTP, then saves a new password.
 */
@Composable
fun SetPasswordScreen(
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
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val otpAlreadySent = !resetOtpSentContact.isNullOrBlank()

    AuthPage {
        AuthBarTitle(tr("SET PASSWORD"))

        Spacer(Modifier.height(14.dp))

        ApiErrorBanner(
            error = activeError,
            onDismiss = onDismissError
        )

        if (!successMessage.isNullOrBlank()) {
            Text(
                text = tr(successMessage),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = AuthInkGrey,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!otpAlreadySent) {
            AuthFieldLabel(tr("Registered mobile number"))
            AuthInput(
                value = phone,
                onValueChange = { phone = it },
                placeholder = tr("Enter number here"),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag("set_password_phone_input")
            )
        }

        AuthFieldLabel(tr("Enter OTP"))
        AuthInput(
            value = otp,
            onValueChange = { otp = it.filter(Char::isDigit).take(6) },
            placeholder = tr("Enter OTP"),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("set_password_otp_input")
        )

        AuthFieldLabel(tr("New password"))
        AuthInput(
            value = newPassword,
            onValueChange = { newPassword = it },
            placeholder = tr("At least 6 characters"),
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
                        contentDescription = tr("Toggle password"),
                        tint = AuthLabelGrey,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("set_password_new_input")
        )

        AuthFieldLabel(tr("Confirm password"))
        AuthInput(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = tr("Re-enter password"),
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
            modifier = Modifier.testTag("set_password_confirm_input")
        )

        Spacer(Modifier.height(8.dp))

        if (otpAlreadySent) {
            AuthRedButton(
                text = tr("SAVE PASSWORD"),
                isLoading = isLoading,
                onClick = { onResetPassword(phone, otp, newPassword, confirmPassword) },
                modifier = Modifier.testTag("set_password_submit_button")
            )

            AuthTextLink(
                text = if (resetOtpCooldownSeconds > 0) {
                    tr("Resend OTP in 00:{0}", resetOtpCooldownSeconds.toString().padStart(2, '0'))
                } else {
                    tr("Resend OTP")
                },
                onClick = {
                    if (!isLoading && resetOtpCooldownSeconds == 0) onSendResetCode(phone)
                },
                color = if (isLoading || resetOtpCooldownSeconds > 0) AuthLabelGrey else AuthRed,
                modifier = Modifier.testTag("set_password_resend_button")
            )
        } else {
            AuthRedButton(
                text = tr("SEND OTP"),
                isLoading = isLoading,
                onClick = { onSendResetCode(phone) },
                modifier = Modifier.testTag("set_password_send_otp_button")
            )
        }

        Spacer(Modifier.height(4.dp))

        AuthTextLink(
            text = tr("Login"),
            onClick = onBack,
            modifier = Modifier.testTag("set_password_back_to_login_button")
        )
    }
}
