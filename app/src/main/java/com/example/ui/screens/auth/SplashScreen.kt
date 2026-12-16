package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import com.example.ui.i18n.tr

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

    val latestSessionChecking by rememberUpdatedState(isSessionChecking)
    val latestAuthenticated by rememberUpdatedState(isAuthenticated)
    val latestPendingQuickUnlock by rememberUpdatedState(pendingQuickUnlock)
    val latestPreferBiometric by rememberUpdatedState(preferBiometricUnlock)
    var hasNavigated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        intro.animateTo(1f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f))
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

    // The loading page always stays in the light peach theme, even in dark mode.
    AuthLightStatusBarIcons(forceLight = true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFBD9AF), Color(0xFFF7C38D))))
            .testTag("splash_screen")
    ) {
        // Large outline rupee watermark in the upper-left area.
        Text(
            text = "₹",
            style = TextStyle(
                fontSize = 240.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 240.sp,
                drawStyle = Stroke(
                    width = 3f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            ),
            color = PrimaryPurple.copy(alpha = 0.06f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-36).dp, y = (-10).dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = intro.value
                    translationY = (1f - intro.value) * 26f
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_crest),
                contentDescription = tr("ROYAL CLUB PRO logo"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .testTag("splash_logo")
            )

            Spacer(Modifier.height(22.dp))

            Text(
                text = "ROYAL CLUB PRO",
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    letterSpacing = 2.2.sp
                ),
                color = PrimaryPurple,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(26.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PrimaryPurple,
                trackColor = PrimaryPurple.copy(alpha = 0.12f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 30.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tr("Enjoy the game"),
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    ),
                    color = Color(0xFF5A6178)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = Color(0xFF5A6178).copy(alpha = 0.7f)
            )
        }
    }
}
