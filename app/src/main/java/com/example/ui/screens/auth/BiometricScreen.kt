package com.example.ui.screens.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.i18n.tr
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.WarmDivider

/**
 * Fingerprint and MPIN quick unlock, in the same Home-matched style as
 * Login, Signup and Set Password. No top back button; the system back works.
 */
@Composable
fun BiometricScreen(
    isLoading: Boolean = false,
    hasPersistedUnlockSession: Boolean = false,
    isLockedOut: Boolean = false,
    failedAttempts: Int = 0,
    maxAttempts: Int = 5,
    activeError: ApiError? = null,
    onDismissError: () -> Unit = {},
    onVerifyMpin: (String) -> Unit,
    onAuthenticated: () -> Unit,
    onNavigatePasswordLogin: () -> Unit
) {
    val context = LocalContext.current
    val biometricManager = remember(context) { BiometricManager.from(context) }
    val capabilityCode = remember(biometricManager) {
        biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
    }

    val isBiometricReady = capabilityCode == BiometricManager.BIOMETRIC_SUCCESS
    var mpinInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }

    val pulse by rememberInfiniteTransition(label = "bio_pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bio_scale"
    )

    fun launchBiometricPrompt() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            isErrorStatus = true
            statusMessage = "Biometric prompt requires a FragmentActivity host."
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isErrorStatus = false
                    statusMessage = tr("Fingerprint verified successfully.")
                    onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    isErrorStatus = true
                    statusMessage = errString.toString()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    isErrorStatus = true
                    statusMessage = tr("Fingerprint not recognized. Please try again.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(tr("ROYAL CLUB PRO Unlock"))
            .setSubtitle(tr("Verify your identity using your enrolled fingerprint"))
            .setNegativeButtonText(tr("Use MPIN"))
            .build()

        prompt.authenticate(promptInfo)
    }

    AuthHomeBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .testTag("screen_biometric")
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
                AuthHomeBrandHero(tagline = "~ Quick & secure login ~")

                AuthHomePill(text = "Fingerprint and MPIN • Safe unlock")

                AuthHomeCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .scale(pulse)
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(PurpleContainer, PrimaryPurple.copy(alpha = 0.16f))
                                    )
                                )
                                .border(2.dp, HomeGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(RoyalButtonGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = tr("Fingerprint Sensor"),
                                    tint = BrightGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Fingerprint & MPIN Verification"),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp
                                ),
                                color = HomeInk
                            )
                            Text(
                                text = tr("Dual Security Verification"),
                                style = TextStyle(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = HomeMutedInk
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val (badgeBg, badgeTextColor, badgeText) = when {
                        isLockedOut -> Triple(
                            RoseContainer,
                            RoseError,
                            tr("Quick unlock locked after {0} failed attempts", maxAttempts)
                        )
                        !hasPersistedUnlockSession -> Triple(
                            AmberContainer,
                            AmberWarning,
                            tr("Sign in with Password or Phone OTP first")
                        )
                        capabilityCode == BiometricManager.BIOMETRIC_SUCCESS -> Triple(
                            EmeraldContainer,
                            EmeraldSuccess,
                            tr("Biometric hardware ready & linked to your session")
                        )
                        capabilityCode == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Triple(
                            AmberContainer,
                            AmberWarning,
                            tr("No fingerprint enrolled in Android Settings")
                        )
                        else -> Triple(
                            AmberContainer,
                            AmberWarning,
                            tr("Biometric hardware unavailable on this device")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeTextColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = badgeText,
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                color = badgeTextColor
                            )
                        }
                    }

                    if (activeError != null) {
                        Spacer(Modifier.height(10.dp))
                        ApiErrorBanner(
                            error = activeError,
                            onDismiss = onDismissError
                        )
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isErrorStatus) RoseContainer else EmeraldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage ?: "",
                                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                color = if (isErrorStatus) RoseError else EmeraldSuccess,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    AuthHomeButton(
                        text = "Authenticate with Fingerprint",
                        enabled = isBiometricReady && hasPersistedUnlockSession && !isLockedOut,
                        isLoading = isLoading,
                        onClick = { launchBiometricPrompt() },
                        modifier = Modifier.testTag("biometric_scan_button")
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = WarmDivider)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = if (failedAttempts in 1 until maxAttempts) {
                            tr("Or Verify 4-Digit MPIN ({0} attempts left)", maxAttempts - failedAttempts)
                        } else {
                            tr("Or Verify 4-Digit MPIN")
                        },
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = HomeInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))

                    AuthHomeInput(
                        value = mpinInput,
                        onValueChange = { mpinInput = it.filter(Char::isDigit).take(4) },
                        placeholder = tr("4-Digit MPIN"),
                        icon = Icons.Outlined.Pin,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.testTag("bio_mpin_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    AuthHomeButton(
                        text = "Verify MPIN",
                        isLoading = isLoading,
                        enabled = mpinInput.length == 4 && hasPersistedUnlockSession && !isLockedOut,
                        onClick = { onVerifyMpin(mpinInput) },
                        modifier = Modifier.testTag("bio_mpin_verify_button")
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = tr("Forgot MPIN ?"),
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = HomeBrandDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .testTag("bio_forgot_mpin_link")
                            .clickable(onClick = onNavigatePasswordLogin)
                            .padding(vertical = 6.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = HomeBrandMid,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tr("Secure unlock • Your details stay encrypted"),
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
