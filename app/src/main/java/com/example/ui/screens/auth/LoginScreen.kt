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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.firebase.onGoogleSignInClicked
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.HeaderPeach
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.TickerPeach
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.google.firebase.auth.FirebaseUser

@Composable
fun LoginScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit = {},
    onGoogleAuthError: (String) -> Unit = {},
    onNavigateSignup: () -> Unit,
    onNavigatePhoneLogin: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onNavigateMpin: () -> Unit,
    onNavigateBiometric: () -> Unit,
    onNavigateAdminPanel: () -> Unit
) {
    var loginId by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var googleLoading by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = androidx.compose.runtime.remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Original Peach + Royal Header Banner
            Surface(
                color = HeaderPeach,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    RcpLogoBadge(size = 64.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "ROYAL CLUB PRO",
                        color = DarkPurple,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    )
                    Text(
                        text = "RCP • Member Access Portal",
                        color = PrimaryPurple,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                RoyalCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Instant Google Sync",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DarkPurple
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sign in with Google to sync your wallet, bids, passbook, and support tickets to Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (credentialManager == null) {
                                onGoogleAuthError("Google Sign-In is unavailable on this device.")
                                return@Button
                            }
                            googleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { user ->
                                    googleLoading = false
                                    onGoogleAuthSuccess(user)
                                },
                                onAuthError = { msg ->
                                    googleLoading = false
                                    onGoogleAuthError(msg)
                                },
                                scope = coroutineScope,
                                onAuthCancelled = { googleLoading = false }
                            )
                        },
                        enabled = !googleLoading && !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MainText
                        ),
                        border = BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.35f)),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (googleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PrimaryPurple,
                                strokeWidth = 2.2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Connecting Google...",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryPurple
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PurpleContainer,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "G",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = PrimaryPurple
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MainText
                            )
                        }
                    }
                }

                RoyalCard(contentPadding = PaddingValues(20.dp)) {
                    Text(
                        text = "Member Login",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MainText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sign in directly with your Phone or Username and password — no OTP required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Spacer(Modifier.height(16.dp))

                    RoyalTextField(
                        value = loginId,
                        onValueChange = { loginId = it },
                        label = "Phone or Username",
                        placeholder = "Phone number, Username, or Email",
                        leadingIcon = Icons.Outlined.Badge,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("login_identifier_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    RoyalTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        placeholder = "Enter password",
                        leadingIcon = Icons.Outlined.Lock,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingContent = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = SecondaryText
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.testTag("login_password_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onNavigateForgotPassword,
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text(
                                text = "Forgot Password?",
                                color = PrimaryPurple,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    RoyalPrimaryButton(
                        text = "Login",
                        icon = Icons.Rounded.Login,
                        isLoading = isLoading,
                        onClick = { onSignIn(loginId, password) },
                        modifier = Modifier.testTag("login_submit_button")
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = WarmDivider)
                        Text(
                            text = "QUICK ACCESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = WarmDivider)
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthMethodTile(
                            label = "Phone Login",
                            icon = Icons.Outlined.PhoneAndroid,
                            onClick = onNavigatePhoneLogin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_phone_button")
                        )
                        AuthMethodTile(
                            label = "MPIN Login",
                            icon = Icons.Outlined.Pin,
                            onClick = onNavigateMpin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_mpin_button")
                        )
                        AuthMethodTile(
                            label = "Fingerprint",
                            icon = Icons.Outlined.Fingerprint,
                            onClick = onNavigateBiometric,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_biometric_button")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalOutlinedButton(
                            text = "Signup",
                            onClick = onNavigateSignup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("go_to_signup_button")
                        )
                        RoyalOutlinedButton(
                            text = "Admin Panel",
                            icon = Icons.Outlined.AdminPanelSettings,
                            borderColor = DarkPurple,
                            contentColor = DarkPurple,
                            onClick = onNavigateAdminPanel,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_admin_panel_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthMethodTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SoftBackground,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(RoyalGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MainText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
