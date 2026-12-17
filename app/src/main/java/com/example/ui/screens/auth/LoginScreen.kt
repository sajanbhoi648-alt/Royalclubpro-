package com.example.ui.screens.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr

@Composable
fun LoginScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onNavigateSignup: () -> Unit,
    onNavigatePhoneLogin: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onNavigateMpin: () -> Unit,
    onNavigateBiometric: () -> Unit,
    onNavigateAdminPanel: () -> Unit
) {
    var loginId by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    AuthPage {
        AuthLogo()

        Spacer(Modifier.height(44.dp))

        ApiErrorBanner(
            error = activeError,
            onDismiss = onDismissError
        )

        AuthFieldLabel(tr("Enter Mobile"))
        AuthInput(
            value = loginId,
            onValueChange = { loginId = it },
            placeholder = tr("Enter Mobile"),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("login_identifier_input")
        )

        AuthFieldLabel(tr("Enter Password"))
        AuthInput(
            value = password,
            onValueChange = { password = it },
            placeholder = tr("Enter Password"),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingContent = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (passwordVisible) {
                            tr("Hide password")
                        } else {
                            tr("Show password")
                        },
                        tint = AuthLabelGrey,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onSignIn(loginId, password) }
            ),
            modifier = Modifier.testTag("login_password_input")
        )

        Spacer(Modifier.height(8.dp))

        AuthRedButton(
            text = tr("LOGIN"),
            isLoading = isLoading,
            onClick = { onSignIn(loginId, password) },
            modifier = Modifier.testTag("login_submit_button")
        )

        Spacer(Modifier.height(6.dp))

        AuthTextLink(
            text = tr("Forgot mpin ?"),
            onClick = onNavigateForgotPassword,
            modifier = Modifier.testTag("forgot_password_button")
        )

        AuthTextLink(
            text = tr("Sign-Up"),
            onClick = onNavigateSignup,
            modifier = Modifier.testTag("go_to_signup_button")
        )

        AuthTextLink(
            text = tr("Login with OTP"),
            onClick = onNavigatePhoneLogin,
            color = AuthLabelGrey,
            modifier = Modifier.testTag("go_to_phone_otp_button")
        )
    }
}
