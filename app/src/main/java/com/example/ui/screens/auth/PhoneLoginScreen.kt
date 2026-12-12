package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline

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
    val countryCodes = listOf("+91" to "IN", "+1" to "US", "+44" to "UK", "+971" to "UAE", "+65" to "SG")
    var selectedCode by rememberSaveable { mutableStateOf("+91") }
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var otpInput by rememberSaveable { mutableStateOf("") }
    var codeMenuExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.LOGIN,
                title = "PHONE LOGIN",
                subtitle = "SMS OTP Authentication",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .cinematicBackground()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                if (!otpSentContact.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Verification OTP requested for $otpSentContact. Enter the 6-digit SMS code below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                RoyalCard(contentPadding = PaddingValues(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RcpLogoBadge(size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Phone Number & OTP",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MainText
                            )
                            Text(
                                text = "Request an OTP and verify to sign in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { codeMenuExpanded = true }
                                    .testTag("country_code_selector"),
                                shape = RoundedCornerShape(14.dp),
                                color = SoftBackground,
                                border = BorderStroke(1.dp, WarmOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedCode,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = InterFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = PrimaryPurple
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Select country code",
                                        tint = SecondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = codeMenuExpanded,
                                onDismissRequest = { codeMenuExpanded = false }
                            ) {
                                countryCodes.forEach { (code, region) ->
                                    DropdownMenuItem(
                                        text = { Text("$region ($code)") },
                                        onClick = {
                                            selectedCode = code
                                            codeMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        RoyalTextField(
                            value = phoneInput,
                            onValueChange = { next ->
                                phoneInput = next.filter { it.isDigit() || it == ' ' }.take(15)
                            },
                            label = "Phone Number",
                            placeholder = "Enter mobile number",
                            leadingIcon = Icons.Outlined.PhoneAndroid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_login_input")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    RoyalPrimaryButton(
                        text = if (otpCooldownSeconds > 0) "Resend OTP in ${otpCooldownSeconds}s" else "Send OTP",
                        icon = Icons.Outlined.Sms,
                        isLoading = isLoading,
                        enabled = !isLoading && otpCooldownSeconds == 0,
                        onClick = { onSendOtp(selectedCode, phoneInput) },
                        modifier = Modifier.testTag("phone_send_otp_button")
                    )

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(18.dp))

                    RoyalTextField(
                        value = otpInput,
                        onValueChange = { next ->
                            otpInput = next.filter(Char::isDigit).take(6)
                        },
                        label = "Verification Code",
                        placeholder = "Enter Verification Code",
                        leadingIcon = Icons.Outlined.Password,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.testTag("phone_otp_input")
                    )

                    Spacer(Modifier.height(14.dp))

                    RoyalPrimaryButton(
                        text = "Verify",
                        icon = Icons.Rounded.CheckCircle,
                        isLoading = isLoading,
                        onClick = { onVerifyOtp("$selectedCode$phoneInput".trim(), otpInput) },
                        modifier = Modifier.testTag("phone_verify_otp_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onBack) {
                        Text(
                            text = "Back to Login",
                            color = PrimaryPurple,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
