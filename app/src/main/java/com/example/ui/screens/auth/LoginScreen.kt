package com.example.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalAuthTextField
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoyalGold
import kotlin.math.PI
import kotlin.math.sin

private data class CinematicParticle(
    val xFraction: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float
)

private val cinematicParticles = List(26) { index ->
    CinematicParticle(
        xFraction = ((index * 37) % 100) / 100f,
        radius = 1.2f + (index % 4) * 0.9f,
        speed = 0.35f + (index % 5) * 0.11f,
        phase = ((index * 53) % 100) / 100f
    )
}

private val cinematicBackdrop = Brush.verticalGradient(
    0.0f to Color(0xFF0B0620),
    0.28f to Color(0xFF241046),
    0.58f to Color(0xFF6A0F4D),
    0.82f to Color(0xFF8E1988),
    1.0f to Color(0xFF0B0620)
)

@Composable
fun LoginScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onNavigateSignup: () -> Unit,
    onNavigatePhoneLogin: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onNavigateMpin: () -> Unit,
    onNavigateBiometric: () -> Unit,
    onNavigateAdminPanel: () -> Unit
) {
    var loginId by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        intro.animateTo(1f, animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing))
    }

    val cinematic = rememberInfiniteTransition(label = "login_cinematic")
    val flow by cinematic.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow"
    )
    val breathe by cinematic.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val tilt by cinematic.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )
    val shine by cinematic.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shine"
    )

    DarkStatusBarIcons()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cinematicBackdrop)
            .testTag("login_cinematic_screen")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val focus = Offset(size.width / 2f, size.height * 0.29f)

            rotate(degrees = flow * 360f, pivot = focus) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.10f to Color.White.copy(alpha = 0.055f),
                        0.22f to Color.Transparent,
                        0.58f to Color.White.copy(alpha = 0.045f),
                        0.70f to Color.Transparent
                    ),
                    radius = size.maxDimension * 0.8f,
                    center = focus
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrightGold.copy(alpha = 0.30f * breathe),
                        RoyalGold.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = focus,
                    radius = size.minDimension * 0.46f
                ),
                radius = size.minDimension * 0.46f,
                center = focus
            )

            cinematicParticles.forEach { particle ->
                val progress = ((flow * particle.speed) + particle.phase) % 1f
                val y = size.height * (1.04f - progress * 1.12f)
                val drift = sin(progress * 5.5f * PI.toFloat()) * 11f * density
                drawCircle(
                    color = Color(0xFFFFE6B4).copy(alpha = (0.20f * (1f - progress)).coerceAtLeast(0.015f)),
                    radius = particle.radius * density,
                    center = Offset(size.width * particle.xFraction + drift, y)
                )
            }

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                    center = focus,
                    radius = size.maxDimension * 0.92f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                CinematicCrest(
                    intro = intro.value,
                    breathe = breathe,
                    tilt = tilt,
                    shine = shine
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = intro.value
                        translationY = (1f - intro.value) * 40f
                    }
                ) {
                    Text(
                        text = "ROYAL CLUB PRO",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 25.sp,
                            letterSpacing = 2.2.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "PREMIUM MEMBER PORTAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.sp,
                            fontSize = 9.5.sp
                        ),
                        color = BrightGold.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White.copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.35f)),
                    shadowElevation = 22.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = intro.value
                            translationY = (1f - intro.value) * 120f
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MEMBER SIGN IN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.8.sp,
                                    fontSize = 10.5.sp
                                ),
                                color = Color(0xFF5D616E)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFF3EBDD)
                            ) {
                                Text(
                                    text = "SECURE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        fontSize = 8.5.sp
                                    ),
                                    color = Color(0xFF7A4800),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        ApiErrorBanner(
                            error = activeError,
                            onDismiss = onDismissError
                        )

                        RoyalAuthTextField(
                            value = loginId,
                            onValueChange = { loginId = it },
                            placeholder = "Mobile number or email",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("login_identifier_input")
                        )

                        RoyalAuthTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "Password",
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingContent = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = if (passwordVisible) {
                                            "Hide password"
                                        } else {
                                            "Show password"
                                        },
                                        tint = Color(0xFF5D616E)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onSignIn(loginId, password) }
                            ),
                            modifier = Modifier.testTag("login_password_input")
                        )

                        RoyalPrimaryButton(
                            text = "LOGIN SECURELY",
                            isLoading = isLoading,
                            onClick = { onSignIn(loginId, password) },
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .testTag("login_submit_button")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onNavigateForgotPassword,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot password?",
                                    color = Color(0xFF2E0F5E),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = intro.value
                            translationY = (1f - intro.value) * 150f
                        },
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassAction(
                        label = "Login with OTP",
                        icon = Icons.Outlined.PhoneAndroid,
                        onClick = onNavigatePhoneLogin,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("go_to_phone_otp_button")
                    )
                    GlassAction(
                        label = "Create account",
                        icon = Icons.Rounded.PersonAdd,
                        onClick = onNavigateSignup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("go_to_signup_button")
                    )
                }

                Text(
                    text = "Encrypted sessions • Device lock • OTP verification",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        letterSpacing = 0.6.sp,
                        fontSize = 9.5.sp
                    ),
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CinematicCrest(
    intro: Float,
    breathe: Float,
    tilt: Float,
    shine: Float
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(196.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val entranceScale = 0.82f + 0.18f * intro
                scaleX = entranceScale * breathe
                scaleY = entranceScale * breathe
                rotationY = tilt * 12f
                rotationX = tilt * -6f
                cameraDistance = 16f * density
                translationY = (1f - intro) * 70f
                alpha = intro
            }
    ) {
        Box(
            modifier = Modifier
                .size(196.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrightGold.copy(alpha = 0.28f),
                            RoyalGold.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(176.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)))
        )

        Box(
            modifier = Modifier
                .size(158.dp)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_crest),
                contentDescription = "Royal Club Pro crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(52.dp)
                    .graphicsLayer {
                        rotationZ = 18f
                        translationX = shine * 240.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(158.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.16f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(170.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(
                        listOf(
                            BrightGold.copy(alpha = 0.95f),
                            Color.White.copy(alpha = 0.35f),
                            RoyalGold.copy(alpha = 0.9f),
                            BrightGold.copy(alpha = 0.95f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(184.dp)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun GlassAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        TextButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrightGold,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.size(7.dp))
            Text(
                text = label,
                color = Color.White,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun DarkStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val activity = view.context.findActivity()
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (previous != null) {
                controller?.isAppearanceLightStatusBars = previous
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
