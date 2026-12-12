package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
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
    var contentVisible by remember { mutableStateOf(false) }
    val canAttemptUnlock = isSetupMode || (hasPersistedUnlockSession && !isLockedOut)

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.SECURITY,
                title = if (isSetupMode) "CONFIGURE MPIN" else "MPIN ACCESS",
                subtitle = if (isSetupMode) "Set Your 4-Digit Security PIN" else "Quick Member Unlock",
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
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(260)) + slideInVertically(
                    initialOffsetY = { it / 12 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ApiErrorBanner(
                        error = activeError,
                        onDismiss = onDismissError
                    )

                    AnimatedVisibility(
                        visible = !isSetupMode && (!hasPersistedUnlockSession || isLockedOut),
                        enter = fadeIn(tween(220)) + expandVertically(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                        ),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isLockedOut) RoseContainer else AmberContainer,
                            border = BorderStroke(
                                1.2.dp,
                                (if (isLockedOut) RoseError else AmberWarning).copy(alpha = 0.5f)
                            ),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (isLockedOut) RoseError else AmberWarning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isLockedOut) {
                                            "MPIN Locked ($maxAttempts/$maxAttempts Failed Attempts)"
                                        } else {
                                            "Primary Sign-In Required"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isLockedOut) RoseError else AmberWarning
                                    )
                                }
                                Text(
                                    text = if (isLockedOut) {
                                        "Quick MPIN unlock has been disabled for your protection. Sign in with Password or Phone OTP to restore access."
                                    } else {
                                        "No verified member session is linked on this device. Sign in with Password or Phone OTP first."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MainText
                                )
                                RoyalOutlinedButton(
                                    text = "Back to Password Login",
                                    onClick = onNavigatePasswordLogin,
                                    modifier = Modifier.testTag("mpin_lockout_login_button")
                                )
                            }
                        }
                    }

                    RoyalCard(contentPadding = PaddingValues(20.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold)
                                    .border(2.dp, BrightGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Pin,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isSetupMode) "Create New 4-Digit MPIN" else "Enter Your 4-Digit MPIN",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = DarkPurple,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            if (!isSetupMode && !linkedAccountLabel.isNullOrBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = SoftBackground,
                                    border = BorderStroke(1.dp, WarmOutline)
                                ) {
                                    Text(
                                        text = "Linked: $linkedAccountLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryPurple,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isSetupMode) {
                                        "Set an encrypted 4-digit PIN for quick access"
                                    } else {
                                        "Sign in first to link your member account"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }

                            AnimatedVisibility(
                                visible = !isSetupMode && failedAttempts in 1 until maxAttempts,
                                enter = fadeIn(tween(180)) + expandVertically(),
                                exit = fadeOut(tween(140)) + shrinkVertically()
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AmberContainer,
                                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Text(
                                        text = "Remaining attempts before lock: ${maxAttempts - failedAttempts}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AmberWarning,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            // Crisp 4-Digit PIN Slot Indicators
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(4) { index ->
                                    val filled = index < mpin.length
                                    val isNext = index == mpin.length
                                    val dotScale by animateFloatAsState(
                                        targetValue = if (filled) 1f else 0.4f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "mpin_dot_scale_$index"
                                    )
                                    val borderColor by animateColorAsState(
                                        targetValue = when {
                                            filled -> RoyalGold
                                            isNext -> MagentaGradientEnd
                                            else -> WarmOutline
                                        },
                                        animationSpec = tween(180),
                                        label = "mpin_border_$index"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (filled) CardBackground else SoftBackground,
                                        border = BorderStroke(if (filled || isNext) 2.dp else 1.2.dp, borderColor),
                                        shadowElevation = if (filled) 3.dp else 0.dp,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (filled) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .graphicsLayer {
                                                            scaleX = dotScale
                                                            scaleY = dotScale
                                                        }
                                                        .clip(CircleShape)
                                                        .background(RoyalButtonGradient)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(WarmOutline)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(22.dp))

                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("BIO", "0", "DEL")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEach { row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                                        Box(
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .clip(CircleShape)
                                                                .background(RoyalGold),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Fingerprint,
                                                                contentDescription = "Use Fingerprint",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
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
                                                            tint = PrimaryPurple,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                                else -> {
                                                    KeypadDigitKey(
                                                        digit = key,
                                                        enabled = canAttemptUnlock && !isLoading,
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
                                icon = if (isSetupMode) Icons.Rounded.CheckCircle else Icons.Rounded.LockOpen,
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
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (hasPersistedUnlockSession) {
                                        TextButton(onClick = onSignOutSession) {
                                            Text(
                                                text = "Switch Account",
                                                color = MagentaGradientEnd,
                                                fontWeight = FontWeight.Bold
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
}

@Composable
private fun KeypadDigitKey(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mpin_key_scale_$digit"
    )

    Surface(
        modifier = modifier
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (enabled) DarkPurple else SecondaryText.copy(alpha = 0.45f)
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mpin_action_scale"
    )

    Surface(
        modifier = modifier
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = SoftBackground,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
