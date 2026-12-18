package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.activity.compose.BackHandler
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandBright
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.SoftBackground

@Composable
fun LoginScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onNavigateSignup: () -> Unit,
    onNavigateSetPassword: () -> Unit,
    onNavigateMpin: () -> Unit,
    onNavigateBiometric: () -> Unit,
    onNavigateAdminPanel: () -> Unit,
    pendingMpinVerify: Boolean = false,
    linkedAccountLabel: String? = null,
    mpinFailedAttempts: Int = 0,
    mpinMaxAttempts: Int = 5,
    mpinLockedOut: Boolean = false,
    onSubmitMpin: (String) -> Unit = {},
    onNavigateForgotMpin: () -> Unit = {},
    onCancelPendingMpin: () -> Unit = {}
) {
    var loginId by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    BackHandler(enabled = pendingMpinVerify) {
        onCancelPendingMpin()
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
                AuthHomeBrandHero(tagline = "~ Play. Win. Withdraw. ~")

                AuthHomePill(
                    text = "India's trusted Matka app • Safe payouts",
                    modifier = Modifier.testTag("login_hero_pill")
                )

                AuthHomeCard {
                    if (pendingMpinVerify) {
                        InlineMpinVerifyContent(
                            isLoading = isLoading,
                            activeError = activeError,
                            onDismissError = onDismissError,
                            linkedAccountLabel = linkedAccountLabel,
                            failedAttempts = mpinFailedAttempts,
                            maxAttempts = mpinMaxAttempts,
                            isLockedOut = mpinLockedOut,
                            onSubmitMpin = onSubmitMpin,
                            onNavigateForgotMpin = onNavigateForgotMpin,
                            onCancel = onCancelPendingMpin
                        )
                    } else {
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
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Member Login"),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = HomeInk
                            )
                            Text(
                                text = tr("Welcome back! Enter your mobile and password."),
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

                    Spacer(Modifier.height(14.dp))

                    AuthHomeInput(
                        value = loginId,
                        onValueChange = { loginId = it },
                        placeholder = tr("Enter Mobile"),
                        icon = Icons.Outlined.Person,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("login_identifier_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    AuthHomeInput(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = tr("Enter Password"),
                        icon = Icons.Outlined.Lock,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingContent = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(32.dp)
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
                                    tint = HomeMutedInk,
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

                    Spacer(Modifier.height(16.dp))

                    AuthHomeButton(
                        text = "LOGIN",
                        isLoading = isLoading,
                        onClick = { onSignIn(loginId, password) },
                        modifier = Modifier.testTag("login_submit_button")
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = tr("Forgot MPIN ?"),
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = HomeBrandMid,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_forgot_mpin_link")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateForgotMpin)
                            .padding(vertical = 6.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(HomeOutline)
                        )
                        Text(
                            text = tr("New here?"),
                            style = TextStyle(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = HomeMutedInk
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(HomeOutline)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(HomeActionGradient)
                                .clickable(onClick = onNavigateSignup)
                                .testTag("go_to_signup_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr("Sign-Up"),
                                    style = TextStyle(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SoftBackground)
                                .border(1.dp, HomeGold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onNavigateSetPassword)
                                .testTag("go_to_set_password_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("Set password"),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = HomeBrandMid,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    }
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
                        text = tr("Secure login • Your details stay encrypted"),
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

@Composable
private fun InlineMpinVerifyContent(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    linkedAccountLabel: String?,
    failedAttempts: Int,
    maxAttempts: Int,
    isLockedOut: Boolean,
    onSubmitMpin: (String) -> Unit,
    onNavigateForgotMpin: () -> Unit,
    onCancel: () -> Unit
) {
    var mpin by remember { mutableStateOf("") }
    val canSubmit = mpin.length == 4 && !isLoading && !isLockedOut

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_inline_mpin_panel")
    ) {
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
                    text = tr("Verify MPIN"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    ),
                    color = HomeInk
                )
                Text(
                    text = tr("Enter your 4-digit MPIN to finish login."),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = HomeMutedInk
                )
            }
        }

        if (!linkedAccountLabel.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr("Linked: {0}", linkedAccountLabel),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = HomeMutedInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeError != null) {
            Spacer(Modifier.height(12.dp))
            ApiErrorBanner(
                error = activeError,
                onDismiss = onDismissError
            )
        }

        if (isLockedOut) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr("MPIN locked after {0} failed attempts. Sign in with OTP to unlock.", maxAttempts),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = HomeBrandDeep,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (failedAttempts in 1 until maxAttempts) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr("Remaining attempts: {0}", maxAttempts - failedAttempts),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = HomeBrandDeep,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(14.dp))

        AuthCodeBoxes(
            value = mpin,
            length = 4,
            obscured = true,
            onValueChange = {
                mpin = it
                if (activeError != null) onDismissError()
            },
            testTag = "login_inline_mpin_input"
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = tr("Forgot MPIN ?"),
            style = TextStyle(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = HomeInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_inline_mpin_forgot")
                .clickable(onClick = onNavigateForgotMpin)
                .padding(vertical = 6.dp)
        )

        Spacer(Modifier.height(10.dp))

        AuthHomeButton(
            text = tr("VERIFY MPIN"),
            isLoading = isLoading,
            enabled = canSubmit,
            onClick = {
                val entered = mpin
                mpin = ""
                onSubmitMpin(entered)
            },
            modifier = Modifier.testTag("login_inline_mpin_submit")
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = tr("Cancel and use another account"),
            style = TextStyle(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            ),
            color = HomeMutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_inline_mpin_cancel")
                .clickable(onClick = onCancel)
                .padding(vertical = 6.dp)
        )
    }
}
