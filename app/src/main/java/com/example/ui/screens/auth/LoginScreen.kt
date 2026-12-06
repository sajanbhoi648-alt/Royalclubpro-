package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RcpLogoBadge
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.theme.CardBackground
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.HeaderPeach
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline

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
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainBackground)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Warm Peach + Royal Header Banner
            Surface(
                color = HeaderPeach,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    RcpLogoBadge(size = 66.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "ROYAL CLUB PRO",
                        color = DarkPurple,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = GoldContainer,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "RCP • MEMBER ACCESS PORTAL",
                            color = OnGoldContainer,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(260)) + slideInVertically(
                    initialOffsetY = { it / 10 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ApiErrorBanner(
                        error = activeError,
                        onDismiss = onDismissError
                    )

                    RoyalCard(contentPadding = PaddingValues(20.dp)) {
                        Text(
                            text = "Member Login",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = DarkPurple
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sign in with your Phone Number, Username, or Email and Password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        Spacer(Modifier.height(16.dp))

                        RoyalTextField(
                            value = loginId,
                            onValueChange = { loginId = it },
                            label = "Phone or Username",
                            placeholder = "Phone number, Username, or Email",
                            leadingIcon = Icons.Outlined.Badge,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("login_identifier_input")
                        )

                        Spacer(Modifier.height(12.dp))

                        RoyalTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            placeholder = "Enter password",
                            leadingIcon = Icons.Outlined.Lock,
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
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = SecondaryText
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onNavigateForgotPassword,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    color = MagentaGradientEnd,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }

                        RoyalPrimaryButton(
                            text = "Login",
                            icon = Icons.Rounded.Login,
                            isLoading = isLoading,
                            onClick = { onSignIn(loginId, password) },
                            modifier = Modifier.testTag("login_submit_button")
                        )

                        Spacer(Modifier.height(18.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = WarmDivider)
                            Text(
                                text = "QUICK ACCESS",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = SecondaryText,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = WarmDivider)
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AuthMethodTile(
                                label = "Phone Login",
                                icon = Icons.Outlined.PhoneAndroid,
                                onClick = onNavigatePhoneLogin,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("login_phone_button")
                            )
                            AuthMethodTile(
                                label = "MPIN Login",
                                icon = Icons.Outlined.Pin,
                                onClick = onNavigateMpin,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("login_mpin_button")
                            )
                            AuthMethodTile(
                                label = "Fingerprint",
                                icon = Icons.Outlined.Fingerprint,
                                onClick = onNavigateBiometric,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("login_biometric_button")
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RoyalOutlinedButton(
                                text = "Signup",
                                onClick = onNavigateSignup,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("go_to_signup_button")
                            )
                            RoyalOutlinedButton(
                                text = "Admin Panel",
                                icon = Icons.Outlined.AdminPanelSettings,
                                borderColor = DarkPurple,
                                contentColor = DarkPurple,
                                onClick = onNavigateAdminPanel,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("login_admin_panel_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthMethodTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "auth_tile_scale"
    )

    Surface(
        modifier = modifier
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
        color = CardBackground,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(RoyalGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryPurple,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
