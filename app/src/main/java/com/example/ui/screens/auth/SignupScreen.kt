package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline

@Composable
fun SignupScreen(
    isLoading: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onSignup: (
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        referralCode: String,
        acceptedTerms: Boolean
    ) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    val passwordsMismatch = confirmPassword.isNotEmpty() && confirmPassword != password
    val passwordTooShort = password.isNotEmpty() && password.length < 6

    Scaffold(
        containerColor = MainBackground,
        topBar = {
            RoyalTopBar(
                title = "SIGNUP",
                subtitle = "ROYAL CLUB PRO Registration",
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
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ApiErrorBanner(
                        error = activeError,
                        onDismiss = onDismissError
                    )

                    RoyalCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Create Your Account",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = CinzelFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = DarkPurple
                                )
                                Text(
                                    text = "Register with your name, mobile number, and password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        RoyalTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = "Full Name",
                            placeholder = "Enter full name",
                            leadingIcon = Icons.Outlined.Person,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_name_input")
                        )
                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = phone,
                            onValueChange = { next ->
                                phone = next.filter { it.isDigit() || it == '+' || it == ' ' }.take(16)
                            },
                            label = "Mobile Number",
                            placeholder = "+91 9876543210",
                            leadingIcon = Icons.Outlined.PhoneAndroid,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_phone_input")
                        )
                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = "Username (Optional)",
                            placeholder = "Choose a login username",
                            leadingIcon = Icons.Outlined.Badge,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.testTag("signup_username_input")
                        )
                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email Address (Optional)",
                            placeholder = "member@example.com",
                            leadingIcon = Icons.Outlined.Email,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_email_input")
                        )
                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            placeholder = "Minimum 6 characters",
                            leadingIcon = Icons.Outlined.Lock,
                            isError = passwordTooShort,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingContent = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = SecondaryText
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_password_input")
                        )
                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = "Confirm Password",
                            placeholder = "Re-enter password",
                            leadingIcon = Icons.Outlined.Lock,
                            isError = passwordsMismatch,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_confirm_password_input")
                        )

                        AnimatedVisibility(
                            visible = passwordTooShort || passwordsMismatch,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoseContainer,
                                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Text(
                                    text = when {
                                        passwordTooShort -> "Password must be at least 6 characters."
                                        else -> "Passwords do not match yet."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoseError,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(11.dp))

                        RoyalTextField(
                            value = referralCode,
                            onValueChange = { referralCode = it.trim().take(24) },
                            label = "Referral Code (Optional)",
                            placeholder = "Enter referral or invite code",
                            leadingIcon = Icons.Outlined.CardGiftcard,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onSignup(
                                        fullName,
                                        username,
                                        email,
                                        phone,
                                        password,
                                        confirmPassword,
                                        referralCode,
                                        acceptedTerms
                                    )
                                }
                            ),
                            modifier = Modifier.testTag("signup_referral_input")
                        )

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SoftBackground,
                            border = BorderStroke(1.dp, if (acceptedTerms) EmeraldSuccess.copy(alpha = 0.45f) else WarmOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MagentaGradientEnd,
                                        uncheckedColor = SecondaryText
                                    ),
                                    modifier = Modifier.testTag("signup_terms_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "I accept ROYAL CLUB PRO policies:",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MainText
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = onOpenTerms,
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(
                                                "Terms & Conditions",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = PrimaryPurple
                                            )
                                        }
                                        Text(
                                            text = "  &  ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryText
                                        )
                                        TextButton(
                                            onClick = onOpenPrivacy,
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(
                                                "Privacy Policy",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = PrimaryPurple
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        RoyalPrimaryButton(
                            text = "Sign Up",
                            icon = Icons.Rounded.PersonAdd,
                            isLoading = isLoading,
                            onClick = {
                                onSignup(
                                    fullName,
                                    username,
                                    email,
                                    phone,
                                    password,
                                    confirmPassword,
                                    referralCode,
                                    acceptedTerms
                                )
                            },
                            modifier = Modifier.testTag("signup_submit_button")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Already have an account?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MainText
                        )
                        Spacer(Modifier.width(4.dp))
                        TextButton(onClick = onBack) {
                            Text(
                                text = "Login",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = DarkPurple
                            )
                        }
                    }
                }
            }
        }
    }
}
