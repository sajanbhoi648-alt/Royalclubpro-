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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.i18n.tr

private const val MPIN_LENGTH = 4

/** MPIN registration (two steps) and MPIN login, in the auth flow style. */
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
    onNavigatePasswordLogin: () -> Unit,
    onSignOutSession: () -> Unit,
    isSetupSaved: Boolean = false,
    onGoToLogin: () -> Unit = {}
) {
    var mpin by rememberSaveable { mutableStateOf("") }
    var confirmMpin by rememberSaveable { mutableStateOf("") }
    var mismatch by rememberSaveable { mutableStateOf(false) }

    val canAttemptUnlock = isSetupMode || (hasPersistedUnlockSession && !isLockedOut)
    val canSubmit = mpin.length == MPIN_LENGTH &&
        (!isSetupMode || confirmMpin.length == MPIN_LENGTH) &&
        canAttemptUnlock &&
        !isLoading

    AuthLightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .systemBarsPadding()
            .imePadding()
            .testTag(if (isSetupMode) "screen_mpin_registration" else "screen_mpin_login"),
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
                text = if (isSetupMode) tr("MPIN Registration") else tr("MPIN Login"),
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
                text = if (isSetupMode) {
                    tr("Please provide a 4 digit numeric MPIN to protect your account.")
                } else {
                    tr("Please enter your 4-digit MPIN to login to your account.")
                },
                style = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp),
                color = AuthLabelGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isSetupMode && !linkedAccountLabel.isNullOrBlank()) {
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

            if (!isSetupMode && isLockedOut) {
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
            } else if (!isSetupMode && failedAttempts in 1 until maxAttempts) {
                Text(
                    text = tr("Remaining attempts: {0}", maxAttempts - failedAttempts),
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                    color = RoseError,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            if (isSetupMode) {
                Text(
                    text = tr("Enter MPIN"),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                    color = AuthInkGrey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                AuthCodeBoxes(
                    value = mpin,
                    length = MPIN_LENGTH,
                    obscured = true,
                    isError = mismatch,
                    onValueChange = {
                        mpin = it
                        mismatch = false
                        if (activeError != null) onDismissError()
                    },
                    testTag = "mpin_new_input"
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = tr("Re-enter MPIN"),
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                    color = AuthInkGrey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                AuthCodeBoxes(
                    value = confirmMpin,
                    length = MPIN_LENGTH,
                    obscured = true,
                    isError = mismatch,
                    onValueChange = {
                        confirmMpin = it
                        mismatch = false
                    },
                    testTag = "mpin_confirm_input"
                )

                if (mismatch) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("MPIN does not match. Please try again."),
                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                        color = RoseError,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(24.dp))

                AuthRedButton(
                    text = tr("SAVE"),
                    isLoading = isLoading,
                    enabled = canSubmit,
                    onClick = {
                        if (mpin == confirmMpin) {
                            mismatch = false
                            onSubmitMpin(mpin)
                        } else {
                            mismatch = true
                        }
                    },
                    modifier = Modifier.testTag("mpin_submit_button")
                )
            } else {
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
                        .clickable(onClick = onNavigatePasswordLogin)
                        .padding(vertical = 6.dp)
                )

                Spacer(Modifier.height(18.dp))

                AuthRedButton(
                    text = tr("LOGIN"),
                    isLoading = isLoading,
                    enabled = canSubmit,
                    onClick = { onSubmitMpin(mpin) },
                    modifier = Modifier.testTag("mpin_submit_button")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Use Fingerprint"),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = AuthLabelGrey,
                        modifier = Modifier
                            .clickable(onClick = onNavigateBiometric)
                            .padding(vertical = 6.dp)
                    )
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
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (isSetupSaved) {
        Dialog(onDismissRequest = {}) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .testTag("mpin_setup_success_dialog"),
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
                        text = tr("GO TO LOGIN"),
                        onClick = onGoToLogin,
                        modifier = Modifier.testTag("mpin_success_login_button")
                    )
                }
            }
        }
    }
}
