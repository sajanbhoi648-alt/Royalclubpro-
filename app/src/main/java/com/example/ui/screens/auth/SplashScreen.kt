package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.RoyalGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal enum class SplashTarget {
    DASHBOARD,
    BIOMETRIC_UNLOCK,
    MPIN_UNLOCK,
    LOGIN
}

internal fun resolveSplashTarget(
    isSessionChecking: Boolean,
    isAuthenticated: Boolean,
    pendingQuickUnlock: Boolean,
    preferBiometricUnlock: Boolean
): SplashTarget = when {
    !isSessionChecking && isAuthenticated -> SplashTarget.DASHBOARD
    !isSessionChecking && pendingQuickUnlock && preferBiometricUnlock -> SplashTarget.BIOMETRIC_UNLOCK
    !isSessionChecking && pendingQuickUnlock -> SplashTarget.MPIN_UNLOCK
    else -> SplashTarget.LOGIN
}

@Composable
fun SplashScreen(
    isSessionChecking: Boolean,
    isAuthenticated: Boolean,
    pendingQuickUnlock: Boolean,
    preferBiometricUnlock: Boolean,
    onNavigateDashboard: () -> Unit,
    onNavigateMpinUnlock: () -> Unit,
    onNavigateBiometricUnlock: () -> Unit,
    onNavigateLogin: () -> Unit
) {
    val logoScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splash_ring")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    val latestSessionChecking by rememberUpdatedState(isSessionChecking)
    val latestAuthenticated by rememberUpdatedState(isAuthenticated)
    val latestPendingQuickUnlock by rememberUpdatedState(pendingQuickUnlock)
    val latestPreferBiometric by rememberUpdatedState(preferBiometricUnlock)
    var hasNavigated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f))
        }
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(280))
        }
    }

    LaunchedEffect(Unit) {
        if (hasNavigated) return@LaunchedEffect
        // Short branded intro dwell; avoids restarting timers when flows emit
        delay(380L)
        if (latestSessionChecking) {
            withTimeoutOrNull(2500L) {
                snapshotFlow { latestSessionChecking }.first { !it }
            }
        }
        if (hasNavigated) return@LaunchedEffect
        hasNavigated = true

        when (
            resolveSplashTarget(
                isSessionChecking = latestSessionChecking,
                isAuthenticated = latestAuthenticated,
                pendingQuickUnlock = latestPendingQuickUnlock,
                preferBiometricUnlock = latestPreferBiometric
            )
        ) {
            SplashTarget.DASHBOARD -> onNavigateDashboard()
            SplashTarget.BIOMETRIC_UNLOCK -> onNavigateBiometricUnlock()
            SplashTarget.MPIN_UNLOCK -> onNavigateMpinUnlock()
            SplashTarget.LOGIN -> onNavigateLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkPurple, PrimaryPurple, MagentaAccent.copy(alpha = 0.9f), DarkPurple)
                )
            )
            .systemBarsPadding()
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            val baseRadius = size.minDimension * 0.28f * ringScale
            drawCircle(
                color = BrightGold.copy(alpha = 0.14f),
                radius = baseRadius * 1.45f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = RoyalGold.copy(alpha = 0.22f),
                radius = baseRadius * 1.15f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(132.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(DarkPurple)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(listOf(BrightGold, RoyalGold)),
                        shape = RoundedCornerShape(34.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_crest),
                    contentDescription = "Royal Club Pro Crest",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(contentAlpha.value)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalGold.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "RCP • MEMBER PORTAL",
                        color = BrightGold,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "ROYAL CLUB PRO",
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Exclusive Concierge, Security & Announcements",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(42.dp))

                LinearProgressIndicator(
                    modifier = Modifier
                        .width(150.dp)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = BrightGold,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }
        }

        Text(
            text = "v1.0 • SECURE EDITION",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}
