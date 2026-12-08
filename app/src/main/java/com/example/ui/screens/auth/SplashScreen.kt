package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CinematicBackdrop
import com.example.ui.components.CinematicCrestMedallion
import com.example.ui.components.CinematicVariant
import com.example.ui.theme.BrightGold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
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
    val intro = remember { Animatable(0f) }

    val cinematic = rememberInfiniteTransition(label = "splash_cinematic")
    val breathe by cinematic.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_breathe"
    )
    val tilt by cinematic.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_tilt"
    )
    val shine by cinematic.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shine"
    )

    val latestSessionChecking by rememberUpdatedState(isSessionChecking)
    val latestAuthenticated by rememberUpdatedState(isAuthenticated)
    val latestPendingQuickUnlock by rememberUpdatedState(pendingQuickUnlock)
    val latestPreferBiometric by rememberUpdatedState(preferBiometricUnlock)
    var hasNavigated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        intro.animateTo(1f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f))
    }

    LaunchedEffect(Unit) {
        if (hasNavigated) return@LaunchedEffect
        delay(420L)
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
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        CinematicBackdrop(
            modifier = Modifier.fillMaxSize(),
            variant = CinematicVariant.DARK,
            particleCount = 28
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            CinematicCrestMedallion(
                logoSize = 150.dp,
                intro = intro.value,
                breathe = breathe,
                tilt = tilt,
                shine = shine
            )

            Spacer(Modifier.height(26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = intro.value
                    translationY = (1f - intro.value) * 30f
                }
            ) {
                Surface(
                    shape = CircleShape,
                    color = BrightGold.copy(alpha = 0.14f)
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
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.4.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Exclusive Concierge, Security & Announcements",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(40.dp))

                Box(
                    modifier = Modifier
                        .width(168.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RoyalGold.copy(alpha = 0.10f))
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(150.dp)
                            .height(4.dp)
                            .clip(CircleShape),
                        color = BrightGold,
                        trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f)
                    )
                }
            }
        }

        Text(
            text = "SECURE EDITION",
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
        )
    }
}
