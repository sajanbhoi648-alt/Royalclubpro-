package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.i18n.tr

private const val OTP_LENGTH = 6

/** OTP verification, step two of the SMS sign-in. */
@Composable
fun OtpVerificationScreen(
    contact: String,
    flowType: String,
    isLoading: Boolean,
    otpCooldownSeconds: Int,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onVerifyOtp: (otpCode: String) -> Unit,
    onResendOtp: () -> Unit
) {
    var otpCode by rememberSaveable { mutableStateOf("") }
    val targetPhone = contact.trim()

    AuthLightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .systemBarsPadding()
            .imePadding()
            .testTag("screen_otp_verification"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthBrandTopBar(onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))

            Text(
                text = tr("OTP Verification"),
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
                text = tr("Please enter the verification code sent to your mobile number:"),
                style = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp),
                color = AuthLabelGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("otp_sent_to_banner")
            ) {
                IndiaFlagMark()
                Spacer(Modifier.height(0.dp))
                Text(
                    text = "  $targetPhone",
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = AuthInkGrey
                )
            }

            Spacer(Modifier.height(22.dp))

            ApiErrorBanner(
                error = activeError,
                onDismiss = onDismissError
            )

            Spacer(Modifier.height(6.dp))

            AuthCodeBoxes(
                value = otpCode,
                length = OTP_LENGTH,
                onValueChange = { next ->
                    otpCode = next
                    if (activeError != null) onDismissError()
                },
                isError = activeError != null,
                testTag = "otp_code_input"
            )

            Spacer(Modifier.height(18.dp))

            if (otpCooldownSeconds > 0) {
                Text(
                    text = tr("Resend in {0}s", otpCooldownSeconds),
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = AuthLabelGrey,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tr("Don't receive an OTP ?") + " ",
                        style = TextStyle(fontSize = 13.5.sp),
                        color = AuthLabelGrey
                    )
                    Text(
                        text = tr("Resend OTP"),
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AuthRed,
                        modifier = Modifier
                            .testTag("otp_resend_button")
                            .clickable(enabled = !isLoading, onClick = onResendOtp)
                            .padding(vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            AuthRedButton(
                text = tr("CONTINUE"),
                isLoading = isLoading,
                enabled = !isLoading && otpCode.length == OTP_LENGTH,
                onClick = { onVerifyOtp(otpCode) },
                modifier = Modifier.testTag("otp_verify_button")
            )

            Spacer(Modifier.height(22.dp))

            Text(
                text = tr("Need any help? Contact Support"),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = AuthInkGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .testTag("otp_contact_support")
                    .padding(vertical = 4.dp)
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
