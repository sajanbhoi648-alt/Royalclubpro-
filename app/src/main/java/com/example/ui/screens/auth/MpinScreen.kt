package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Pin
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CardBackground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline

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
    onSignOutSession: () -> Unit
) {
    var mpin by rememberSaveable { mutableStateOf("") }
    val canAttemptUnlock = isSetupMode || (hasPersistedUnlockSession && !isLockedOut)

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                title = if (isSetupMode) "CONFIGURE MPIN" else "MPIN ACCESS",
                subtitle = if (isSetupMode) "Set Your 4-Digit Security PIN" else "Quick Member Unlock",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainBackground)
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ApiErrorBanner(
                    error = activeError,
                    onDismiss = onDismissError
                )

                if (!isSetupMode && (!hasPersistedUnlockSession || isLockedOut)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLockedOut) RoseContainer else AmberContainer,
                        border = BorderStroke(
                            1.dp,
                            (if (isLockedOut) RoseError else AmberWarning).copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isLockedOut) {
                                    "MPIN Locked ($maxAttempts/$maxAttempts Failed Attempts)"
                                } else {
                                    "Primary Sign-In Required"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isLockedOut) RoseError else AmberWarning
                            )
                            Text(
                                text = if (isLockedOut) {
                                    "Quick MPIN unlock has been disabled for your protection. Sign in with Password, Phone OTP, or Google."
                                } else {
                                    "No verified member session is linked on this device. Sign in with Google, Password, or Phone OTP first."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                            RoyalOutlinedButton(
                                text = "Sign In with Primary Credentials",
                                onClick = onNavigatePasswordLogin
                            )
                        }
                    }
                }

                RoyalCard(contentPadding = PaddingValues(22.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(PurpleContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Pin,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (isSetupMode) "Create New 4-Digit MPIN" else "Enter Your 4-Digit MPIN",
                            style = MaterialTheme.typography.titleLarge,
                            color = MainText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                isSetupMode -> "Set an encrypted 4-digit PIN for quick access"
                                !linkedAccountLabel.isNullOrBlank() -> "Linked account: $linkedAccountLabel"
                                else -> "Sign in first to link your account"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText,
                            textAlign = TextAlign.Center
                        )
                        if (!isSetupMode && failedAttempts in 1 until maxAttempts) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Remaining attempts before lock: ${maxAttempts - failedAttempts}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning
                            )
                        }

                        Spacer(Modifier.height(22.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { index ->
                                val filled = index < mpin.length
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) PrimaryPurple else SoftBackground)
                                        .border(
                                            width = 2.dp,
                                            color = if (filled) RoyalGold else WarmOutline,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("BIO", "0", "DEL")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { key ->
                                        when (key) {
                                            "BIO" -> {
                                                KeypadActionKey(
                                                    modifier = Modifier.weight(1f),
                                                    onClick = onNavigateBiometric
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Fingerprint,
                                                        contentDescription = "Use Fingerprint",
                                                        tint = PrimaryPurple
                                                    )
                                                }
                                            }
                                            "DEL" -> {
                                                KeypadActionKey(
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        if (mpin.isNotEmpty()) mpin = mpin.dropLast(1)
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                                        contentDescription = "Backspace",
                                                        tint = SecondaryText
                                                    )
                                                }
                                            }
                                            else -> {
                                                KeypadDigitKey(
                                                    digit = key,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("mpin_key_$key"),
                                                    onClick = {
                                                        if (mpin.length < 4) mpin += key
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        RoyalPrimaryButton(
                            text = if (isSetupMode) "Save MPIN" else "Unlock with MPIN",
                            isLoading = isLoading,
                            enabled = mpin.length == 4 && canAttemptUnlock,
                            onClick = { onSubmitMpin(mpin) },
                            modifier = Modifier.testTag("mpin_submit_button")
                        )

                        if (!isSetupMode) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = onNavigatePasswordLogin) {
                                    Text(
                                        text = "Use Password Login",
                                        color = PrimaryPurple,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (hasPersistedUnlockSession) {
                                    TextButton(onClick = onSignOutSession) {
                                        Text(
                                            text = "Switch Account",
                                            color = SecondaryText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitKey(
    digit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SoftBackground,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MainText
            )
        }
    }
}

@Composable
private fun KeypadActionKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
