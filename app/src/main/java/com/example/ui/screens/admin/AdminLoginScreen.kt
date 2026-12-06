package com.example.ui.screens.admin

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError

/**
 * Exact 1:1 recreation of #loginView (.login-screen / .login-card) from RoyalClub Admin Panel HTML.
 */
@Composable
fun AdminLoginScreen(
    isLoading: Boolean,
    backendConfigured: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSignInAdmin: (identifier: String, password: String) -> Unit
) {
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var infoMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.BgPage)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("admin_login_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 390.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(vertical = 4.dp)
                    .testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AdminColors.TextSecondary
                )
                Text(
                    text = "Back",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AdminColors.TextSecondary
                )
            }

            // .login-card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = AdminColors.BgSurface,
                border = BorderStroke(1.dp, AdminColors.Border),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Text(
                        text = "Login",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.TextPrimary
                    )

                    if (activeError != null) {
                        Spacer(Modifier.height(14.dp))
                        AdminErrorBannerStrip(error = activeError, onDismiss = onDismissError)
                    } else if (infoMessage != null) {
                        Spacer(Modifier.height(14.dp))
                        AdminNoticeBanner(
                            message = infoMessage!!,
                            isError = false,
                            onDismiss = { infoMessage = null }
                        )
                    } else {
                        Spacer(Modifier.height(20.dp))
                    }

                    AdminInputField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = "Phone/Username",
                        placeholder = "Enter phone or username",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("admin_email_input")
                    )

                    Spacer(Modifier.height(14.dp))

                    AdminInputField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        placeholder = "Enter password",
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingContent = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = AdminColors.TextMuted
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.testTag("admin_password_input")
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Forgot Password?",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = AdminColors.Primary,
                            modifier = Modifier
                                .clickable {
                                    onDismissError()
                                    infoMessage =
                                        "Contact your super administrator to reset administrator credentials."
                                }
                                .padding(vertical = 2.dp)
                                .testTag("admin_forgot_password_button")
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    AdminPrimaryButton(
                        text = "Login",
                        fullWidth = true,
                        isLoading = isLoading,
                        onClick = { onSignInAdmin(identifier, password) },
                        modifier = Modifier.testTag("admin_sign_in_button")
                    )
                }
            }
        }
    }
}
