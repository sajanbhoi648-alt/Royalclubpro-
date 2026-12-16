package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmDivider
import com.example.ui.i18n.tr

/**
 * Recreates activity_mpin_fingerprint.xml:
 * Combined MPIN verification and Android BiometricPrompt fingerprint interface.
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
    onBack: () -> Unit,
    onVerifyMpin: (String) -> Unit,
    onAuthenticated: () -> Unit,
    onNavigateMpinKeypad: () -> Unit,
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
    var mpinInput by rememberSaveable { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }

    val pulse by rememberInfiniteTransition(label = "bio_pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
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

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.SECURITY,
                title = tr("MPIN & FINGERPRINT"),
                subtitle = tr("Dual Security Verification"),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                RoyalCard(contentPadding = PaddingValues(22.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .scale(pulse)
                                .size(104.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(PurpleContainer, PrimaryPurple.copy(alpha = 0.16f))
                                    )
                                )
                                .border(2.dp, RoyalGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(RoyalButtonGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = tr("Fingerprint Sensor"),
                                    tint = BrightGold,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = tr("Fingerprint & MPIN Verification"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MainText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))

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
                            border = BorderStroke(1.dp, badgeTextColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeTextColor
                                )
                            }
                        }

                        if (!statusMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isErrorStatus) RoseContainer else EmeraldContainer
                            ) {
                                Text(
                                    text = statusMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isErrorStatus) RoseError else EmeraldSuccess,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        RoyalPrimaryButton(
                            text = tr("Authenticate with Fingerprint"),
                            icon = Icons.Outlined.Fingerprint,
                            enabled = isBiometricReady && hasPersistedUnlockSession && !isLockedOut && !isLoading,
                            onClick = { launchBiometricPrompt() },
                            modifier = Modifier.testTag("biometric_scan_button")
                        )

                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider(color = WarmDivider)
                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = if (failedAttempts in 1 until maxAttempts) {
                                tr("Or Verify 4-Digit MPIN ({0} attempts left)", maxAttempts - failedAttempts)
                            } else {
                                tr("Or Verify 4-Digit MPIN")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MainText
                        )
                        Spacer(Modifier.height(10.dp))

                        RoyalTextField(
                            value = mpinInput,
                            onValueChange = { mpinInput = it.filter(Char::isDigit).take(4) },
                            label = "4-Digit MPIN",
                            placeholder = "••••",
                            leadingIcon = Icons.Outlined.Pin,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.testTag("bio_mpin_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        RoyalPrimaryButton(
                            text = tr("Verify MPIN"),
                            isLoading = isLoading,
                            enabled = mpinInput.length == 4 && hasPersistedUnlockSession && !isLockedOut,
                            onClick = { onVerifyMpin(mpinInput) },
                            modifier = Modifier.testTag("bio_mpin_verify_button")
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = onNavigateMpinKeypad) {
                                Text(tr("MPIN Keypad"), color = PurpleInk, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onNavigatePasswordLogin) {
                                Text(tr("Password Login"), color = PurpleInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
