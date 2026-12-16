package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.i18n.tr
import com.example.ui.theme.dk
import com.example.ui.theme.DarkBorderColor

/** Phone number entry, step one of the SMS OTP sign-in. */
@Composable
fun PhoneLoginScreen(
    isLoading: Boolean,
    otpCooldownSeconds: Int,
    otpSentContact: String?,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSendOtp: (countryCode: String, phone: String) -> Unit,
    onVerifyOtp: (contact: String, otp: String) -> Unit
) {
    var phoneInput by rememberSaveable { mutableStateOf("") }

    AuthLightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .systemBarsPadding()
            .imePadding()
            .testTag("screen_phone_login"),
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
            Spacer(Modifier.height(12.dp))

            Text(
                text = tr("Enter your phone number"),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = 0.2.sp
                ),
                color = AuthInkGrey,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = tr("We will send you a verification code on this number."),
                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                color = AuthLabelGrey,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            Image(
                painter = painterResource(id = R.drawable.img_launcher_crest),
                contentDescription = tr("Phone login illustration"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(124.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("phone_login_illustration")
            )

            Spacer(Modifier.height(22.dp))

            ApiErrorBanner(
                error = activeError,
                onDismiss = onDismissError
            )

            if (!otpSentContact.isNullOrBlank()) {
                Text(
                    text = tr("Code sent to {0}", otpSentContact),
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                    color = AuthInkGrey,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AuthInputFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndiaFlagMark()
                    Text(
                        text = "+91",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = AuthInkGrey
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(dk(Color(0xFFC9C9C9), DarkBorderColor))
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = phoneInput,
                            onValueChange = { next ->
                                phoneInput = next.filter(Char::isDigit).take(10)
                                if (activeError != null) onDismissError()
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuthInkGrey,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(AuthRed),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_login_input"),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (phoneInput.isEmpty()) {
                                        Text(
                                            text = tr("Enter your number"),
                                            style = TextStyle(fontSize = 15.sp),
                                            color = AuthLabelGrey,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            AuthRedButton(
                text = if (otpCooldownSeconds > 0) tr("RESEND IN {0}s", otpCooldownSeconds) else tr("CONTINUE"),
                isLoading = isLoading,
                enabled = !isLoading && phoneInput.length == 10 && otpCooldownSeconds == 0,
                onClick = { onSendOtp("+91", phoneInput) },
                modifier = Modifier.testTag("phone_send_otp_button")
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = tr("Standard SMS rates may apply."),
                style = TextStyle(fontSize = 12.sp),
                color = AuthLabelGrey,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
