package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.components.RoyalPopupDialogFrame

private const val MPIN_LENGTH = 4

/**
 * MPIN login (quick unlock) in the auth flow style.
 * Setup mode uses the same MPIN keypad card as the signup flow, so there is
 * only one MPIN setup design in the app.
 */
@Composable
fun MpinScreen(
    isSetupMode: Boolean,
    isLoading: Boolean,
    hasPersistedUnlockSession: Boolean,
    linkedAccountLabel: String?,
    failedAttempts: Int,
    maxAttempts: Int,
    isLockedOut: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSubmitMpin: (String) -> Unit,
    onNavigateBiometric: () -> Unit,
    onNavigateForgotMpin: () -> Unit,
    onSignOutSession: () -> Unit,
    isPendingVerify: Boolean = false,
    isSetupSaved: Boolean = false,
    onGoToLogin: () -> Unit = {}
) {
    var mpin by remember { mutableStateOf("") }
    var confirmMpin by remember { mutableStateOf("") }
    var mpinConfirming by remember { mutableStateOf(false) }
    var mismatch by remember { mutableStateOf(false) }
    var mismatchMessage by remember { mutableStateOf<String?>(null) }

    if (isSetupMode) {
        val activeValue = if (mpinConfirming) confirmMpin else mpin
        val easyPin = !mpinConfirming && mpin.length == MPIN_LENGTH && isEasyMpin(mpin)
        val shownError = mismatchMessage ?: if (easyPin) {
            tr("This MPIN is too easy to guess. Avoid 1234, 1111 and similar.")
        } else {
            null
        }

        AuthLightStatusBarIcons()

        AuthHomeBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
                    .testTag("screen_mpin_registration"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthHomeBrandHero(tagline = "~ Secure your MPIN ~", compact = true)
                    Spacer(Modifier.height(10.dp))

                    if (activeError != null) {
                        ApiErrorBanner(
                            error = activeError,
                            onDismiss = onDismissError
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    AuthMpinSetupCard(
                        value = activeValue,
                        confirming = mpinConfirming,
                        errorMessage = shownError,
                        isLoading = isLoading,
                        onKey = { key ->
                            if (!isLoading) {
                                mismatch = false
                                mismatchMessage = null
                                val current = if (mpinConfirming) confirmMpin else mpin
                                when (key) {
                                    "C" -> if (mpinConfirming) confirmMpin = "" else mpin = ""
                                    "BACK" -> if (mpinConfirming) {
                                        confirmMpin = confirmMpin.dropLast(1)
                                    } else {
                                        mpin = mpin.dropLast(1)
                                    }
                                    else -> if (current.length < MPIN_LENGTH) {
                                        if (mpinConfirming) confirmMpin = current + key
                                        else mpin = current + key
                                    }
                                }
                            }
                        },
                        onPrimary = {
                            if (mpinConfirming) {
                                if (confirmMpin == mpin && confirmMpin.length == MPIN_LENGTH) {
                                    mismatch = false
                                    mismatchMessage = null
                                    onSubmitMpin(mpin)
                                } else {
                                    mismatch = true
                                    mismatchMessage = tr("MPIN does not match. Please try again.")
                                    confirmMpin = ""
                                }
                            } else if (mpin.length == MPIN_LENGTH && !isEasyMpin(mpin)) {
                                mpinConfirming = true
                                confirmMpin = ""
                                mismatch = false
                                mismatchMessage = null
                            }
                        }
                    )
                }
            }
        }

        if (isSetupSaved) {
            RoyalPopupDialogFrame(onDismissRequest = {}) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .testTag("mpin_setup_success_dialog"),
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(18.dp),
                    color = AuthPageWhite
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(29.dp))
                                .background(RoseContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✓",
                                style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                color = RoseError
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = tr("Congrats"),
                            style = TextStyle(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            ),
                            color = AuthInkGrey
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = tr("Your MPIN registration successfully completed"),
                            style = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp),
                            color = AuthLabelGrey,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        AuthRedButton(
                            text = tr("CONTINUE"),
                            onClick = onGoToLogin,
                            modifier = Modifier.testTag("mpin_success_login_button")
                        )
                    }
                }
            }
        }
        return
    }

    val canAttemptUnlock = hasPersistedUnlockSession && !isLockedOut
    val canSubmit = mpin.length == MPIN_LENGTH && canAttemptUnlock && !isLoading

    AuthLightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .systemBarsPadding()
            .imePadding()
            .testTag("screen_mpin_login"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthBrandTopBar(onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))

            Text(
                text = if (isPendingVerify) tr("Verify MPIN") else tr("MPIN Login"),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    letterSpacing = 0.2.sp
                ),
                color = AuthInkGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (isPendingVerify) {
                    tr("Enter your 4-digit MPIN to finish login.")
                } else {
                    tr("Please enter your 4-digit MPIN to login to your account.")
                },
                style = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp),
                color = AuthLabelGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (!linkedAccountLabel.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Linked: {0}", linkedAccountLabel),
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                    color = AuthLabelGrey,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Spacer(Modifier.height(16.dp))

            ApiErrorBanner(
                error = activeError,
                onDismiss = onDismissError
            )

            if (isLockedOut) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseContainer,
                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = tr("MPIN locked after {0} failed attempts. Sign in with OTP to unlock.", maxAttempts),
                        style = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp),
                        color = RoseError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (failedAttempts in 1 until maxAttempts) {
                Text(
                    text = tr("Remaining attempts: {0}", maxAttempts - failedAttempts),
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                    color = RoseError,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            AuthCodeBoxes(
                value = mpin,
                length = MPIN_LENGTH,
                obscured = true,
                onValueChange = {
                    mpin = it
                    if (activeError != null) onDismissError()
                },
                testTag = "mpin_input"
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = tr("Forgot MPIN ?"),
                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                color = AuthInkGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .testTag("mpin_forgot_link")
                    .clickable(onClick = onNavigateForgotMpin)
                    .padding(vertical = 6.dp)
            )

            Spacer(Modifier.height(18.dp))

            AuthRedButton(
                text = if (isPendingVerify) tr("VERIFY MPIN") else tr("LOGIN"),
                isLoading = isLoading,
                enabled = canSubmit,
                onClick = { onSubmitMpin(mpin) },
                modifier = Modifier.testTag("mpin_submit_button")
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isPendingVerify) {
                    Text(
                        text = tr("Use Fingerprint"),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = AuthLabelGrey,
                        modifier = Modifier
                            .clickable(onClick = onNavigateBiometric)
                            .padding(vertical = 6.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (hasPersistedUnlockSession) {
                    Text(
                        text = tr("Switch Account"),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = AuthLabelGrey,
                        modifier = Modifier
                            .clickable(onClick = onSignOutSession)
                            .padding(vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
