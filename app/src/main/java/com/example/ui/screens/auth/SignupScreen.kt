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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr

@Composable
fun SignupScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSignup: (
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        referralCode: String,
        acceptedTerms: Boolean
    ) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val passwordsMismatch = confirmPassword.isNotEmpty() && confirmPassword != password
    val passwordTooShort = password.isNotEmpty() && password.length < 6

    AuthPage {
        AuthLogo()

        Spacer(Modifier.height(24.dp))

        ApiErrorBanner(
            error = activeError,
            onDismiss = onDismissError
        )

        AuthFieldLabel(tr("Enter Name"))
        AuthInput(
            value = fullName,
            onValueChange = { fullName = it },
            placeholder = tr("Enter Name"),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("signup_name_input")
        )

        AuthFieldLabel(tr("Enter Mobile"))
        AuthInput(
            value = phone,
            onValueChange = { next ->
                phone = next.filter { it.isDigit() || it == '+' || it == ' ' }.take(16)
            },
            placeholder = tr("Enter Mobile"),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("signup_phone_input")
        )

        AuthFieldLabel(tr("Enter Password"))
        AuthInput(
            value = password,
            onValueChange = { password = it },
            placeholder = tr("Enter Password"),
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
                        contentDescription = tr("Toggle password visibility"),
                        tint = AuthLabelGrey,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("signup_password_input")
        )

        AuthFieldLabel(tr("Confirm Password"))
        AuthInput(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = tr("Confirm Password"),
            visualTransformation = if (showPassword) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.testTag("signup_confirm_password_input")
        )

        AuthFieldLabel(tr("Invite Code (optional)"))
        AuthInput(
            value = referralCode,
            onValueChange = { referralCode = it.take(20) },
            placeholder = tr("Invite Code (optional)"),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    onSignup(fullName, "", "", phone, password, confirmPassword, referralCode, true)
                }
            ),
            modifier = Modifier.testTag("signup_referral_input")
        )

        if (passwordTooShort || passwordsMismatch) {
            Text(
                text = if (passwordTooShort) {
                    tr("Password must be at least 6 characters.")
                } else {
                    tr("Passwords do not match yet.")
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = AuthRed,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(8.dp))

        AuthRedButton(
            text = tr("SIGN-UP"),
            isLoading = isLoading,
            onClick = {
                onSignup(fullName, "", "", phone, password, confirmPassword, referralCode, true)
            },
            modifier = Modifier.testTag("signup_submit_button")
        )

        Spacer(Modifier.height(6.dp))

        AuthTextLink(
            text = tr("Login"),
            onClick = onBack,
            modifier = Modifier.testTag("signup_back_to_login_button")
        )
    }
}
