package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.cinematicBackground
import com.example.ui.i18n.tr
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.CardBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline

private enum class FastSignupStep {
    MOBILE, OTP, PROFILE, MPIN, COMPLETE
}

private const val MPIN_LENGTH = 4
private const val OTP_LENGTH = 6
private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
private val PINCODE_REGEX = Regex("^[1-9][0-9]{5}$")
private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
private val INVITE_CODE_REGEX = Regex("^RC[A-Z0-9]{6}$")

/**
 * Fast signup flow: Mobile -> OTP -> Profile -> MPIN -> Complete.
 * Replaces the old name/mobile/password signup form and uses the app brand colours.
 */
@Composable
fun FastSignupScreen(
    isLoading: Boolean,
    otpCooldownSeconds: Int,
    biometricEnabled: Boolean,
    activeError: ApiError?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onRequestOtp: (phone: String, onSent: () -> Unit) -> Unit,
    onVerifyOtp: (contact: String, otp: String, onVerified: () -> Unit) -> Unit,
    onSendEmailOtp: (email: String, onSent: () -> Unit) -> Unit,
    onVerifyEmailOtp: (email: String, otp: String, onVerified: () -> Unit) -> Unit,
    onSaveProfile: (
        fullName: String,
        email: String,
        phone: String,
        address: String,
        pincode: String,
        city: String,
        state: String,
        inviteCode: String,
        password: String,
        onSaved: () -> Unit
    ) -> Unit,
    onSubmitMpin: (mpin: String, onSuccess: () -> Unit) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onLookupPincode: (pincode: String, onFound: (city: String, state: String) -> Unit) -> Unit = { _, _ -> },
    appLanguage: String = "English",
    onSelectLanguage: (String) -> Unit = {}
) {
    var stepName by rememberSaveable { mutableStateOf(FastSignupStep.MOBILE.name) }
    val step = runCatching { FastSignupStep.valueOf(stepName) }.getOrDefault(FastSignupStep.MOBILE)

    var phone by rememberSaveable { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var otp by rememberSaveable { mutableStateOf("") }

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pincode by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("") }
    var inviteCode by rememberSaveable { mutableStateOf("") }
    var emailVerified by rememberSaveable { mutableStateOf(false) }
    var emailOtpSent by rememberSaveable { mutableStateOf(false) }
    var emailOtp by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }

    var mpin by rememberSaveable { mutableStateOf("") }
    var confirmMpin by rememberSaveable { mutableStateOf("") }
    var mpinConfirming by rememberSaveable { mutableStateOf(false) }
    var mpinError by remember { mutableStateOf<String?>(null) }
    var autoCity by rememberSaveable { mutableStateOf("") }
    var autoState by rememberSaveable { mutableStateOf("") }
    var autoVerifyOtp by remember { mutableStateOf(false) }

    val contact = "+91${phone.filter(Char::isDigit).takeLast(10)}"

    val handleStepBack: () -> Unit = {
        onDismissError()
        when (step) {
            FastSignupStep.MOBILE -> onBack()
            FastSignupStep.OTP -> stepName = FastSignupStep.MOBILE.name
            FastSignupStep.PROFILE -> {
                profileError = tr("Please complete your profile to continue.")
            }
            FastSignupStep.MPIN -> {
                mpinConfirming = false
                confirmMpin = ""
                mpin = ""
                mpinError = null
                stepName = FastSignupStep.PROFILE.name
            }
            FastSignupStep.COMPLETE -> onFinish()
        }
    }

    BackHandler(onBack = handleStepBack)

    val scrollState = rememberScrollState()
    LaunchedEffect(step) {
        scrollState.scrollTo(0)
    }
    // Clear the filled code boxes after a wrong OTP so the member can type a new code.
    LaunchedEffect(activeError, step) {
        if (activeError != null) {
            if (step == FastSignupStep.OTP) otp = ""
            if (step == FastSignupStep.PROFILE && emailOtpSent) emailOtp = ""
        }
    }
    // Read the OTP from the SMS on this phone while the signup OTP step is open.
    SmsOtpAutofillEffect(enabled = step == FastSignupStep.MOBILE || step == FastSignupStep.OTP) { code ->
        if (stepName == FastSignupStep.OTP.name) {
            otp = code
            autoVerifyOtp = true
        }
    }
    LaunchedEffect(step) {
        if (step != FastSignupStep.OTP) autoVerifyOtp = false
    }
    LaunchedEffect(autoVerifyOtp, otp, isLoading, step) {
        if (autoVerifyOtp && step == FastSignupStep.OTP && otp.length == OTP_LENGTH && !isLoading) {
            autoVerifyOtp = false
            onVerifyOtp(contact, otp) {
                stepName = FastSignupStep.PROFILE.name
            }
        }
    }
    // Fill city and state when the member enters a 6-digit PIN code.
    LaunchedEffect(pincode) {
        val pin = pincode.trim()
        if (step == FastSignupStep.PROFILE && PINCODE_REGEX.matches(pin)) {
            onLookupPincode(pin) { foundCity, foundState ->
                if (pincode.trim() == pin) {
                    if (foundCity.isNotBlank()) {
                        city = foundCity
                        autoCity = foundCity
                    }
                    if (foundState.isNotBlank()) {
                        state = foundState
                        autoState = foundState
                    }
                }
            }
        }
    }

    AuthLightStatusBarIcons()
    val darkMode = LocalDarkMode.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (darkMode) Modifier.cinematicBackground()
                else Modifier.background(HomePeachWash)
            )
            .systemBarsPadding()
            .imePadding()
            .testTag("screen_signup")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (step != FastSignupStep.COMPLETE) {
                        AuthHomeBrandHero(
                            tagline = when (step) {
                                FastSignupStep.MOBILE -> "~ Create your account ~"
                                FastSignupStep.OTP -> "~ Verify your number ~"
                                FastSignupStep.PROFILE -> "~ Complete your profile ~"
                                FastSignupStep.MPIN -> "~ Secure your MPIN ~"
                                FastSignupStep.COMPLETE -> "~ Welcome aboard ~"
                            },
                            compact = true
                        )
                        Spacer(Modifier.height(10.dp))
                        FastSignupStepper(step)
                        Spacer(Modifier.height(14.dp))
                    }

                    if (activeError != null) {
                        ApiErrorBanner(
                            error = activeError,
                            onDismiss = onDismissError
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 14 }) togetherWith
                                (fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { -it / 14 })
                        },
                        label = "fast_signup_step"
                    ) { current ->
                        when (current) {
                            FastSignupStep.MOBILE -> FastSignupMobileStep(
                                phone = phone,
                                onPhoneChange = { next ->
                                    phone = next.filter(Char::isDigit).take(10)
                                    if (activeError != null) onDismissError()
                                },
                                acceptedTerms = acceptedTerms,
                                onAcceptTermsChange = { acceptedTerms = it },
                                isLoading = isLoading,
                                onSendOtp = {
                                    if (phone.length == 10 && acceptedTerms && !isLoading) {
                                        onRequestOtp(phone) {
                                            otp = ""
                                            stepName = FastSignupStep.OTP.name
                                        }
                                    }
                                },
                                onOpenTerms = onOpenTerms,
                                onOpenPrivacy = onOpenPrivacy
                            )

                            FastSignupStep.OTP -> FastSignupOtpStep(
                                contact = contact,
                                otp = otp,
                                onOtpChange = { next ->
                                    otp = next.filter(Char::isDigit).take(OTP_LENGTH)
                                    if (activeError != null) onDismissError()
                                },
                                cooldownSeconds = otpCooldownSeconds,
                                isLoading = isLoading,
                                onVerify = {
                                    if (otp.length == OTP_LENGTH && !isLoading) {
                                        onVerifyOtp(contact, otp) {
                                            stepName = FastSignupStep.PROFILE.name
                                        }
                                    }
                                },
                                onResend = {
                                    if (phone.length == 10 && !isLoading && otpCooldownSeconds == 0) {
                                        onRequestOtp(phone) {}
                                    }
                                },
                                onChangeNumber = {
                                    onDismissError()
                                    otp = ""
                                    stepName = FastSignupStep.MOBILE.name
                                }
                            )

                            FastSignupStep.PROFILE -> FastSignupProfileStep(
                                fullName = fullName,
                                onFullNameChange = { fullName = it; profileError = null },
                                email = email,
                                onEmailChange = {
                                    email = it
                                    emailVerified = false
                                    emailOtpSent = false
                                    emailOtp = ""
                                    profileError = null
                                },
                                emailVerified = emailVerified,
                                emailOtpSent = emailOtpSent,
                                emailOtp = emailOtp,
                                onEmailOtpChange = { emailOtp = it.filter(Char::isDigit).take(6); profileError = null },
                                onSendEmailOtp = {
                                    if (!isLoading) {
                                        if (!EMAIL_REGEX.matches(email.trim())) {
                                            profileError = "Enter a valid email address."
                                        } else {
                                            profileError = null
                                            onSendEmailOtp(email.trim()) {
                                                emailOtp = ""
                                                emailOtpSent = true
                                            }
                                        }
                                    }
                                },
                                onVerifyEmailOtp = {
                                    if (!isLoading) {
                                        profileError = null
                                        onVerifyEmailOtp(email.trim(), emailOtp) {
                                            emailVerified = true
                                        }
                                    }
                                },
                                language = appLanguage,
                                onSelectLanguage = onSelectLanguage,
                                pincode = pincode,
                                onPincodeChange = { next ->
                                    pincode = next.filter(Char::isDigit).take(6)
                                    // Clear a city/state that came from the old PIN code.
                                    if (autoCity.isNotEmpty() && city == autoCity) {
                                        city = ""
                                        autoCity = ""
                                    }
                                    if (autoState.isNotEmpty() && state == autoState) {
                                        state = ""
                                        autoState = ""
                                    }
                                    profileError = null
                                },
                                city = city,
                                onCityChange = { city = it; profileError = null },
                                state = state,
                                onStateChange = { state = it; profileError = null },
                                inviteCode = inviteCode,
                                onInviteCodeChange = {
                                    inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8)
                                    profileError = null
                                },
                                password = password,
                                onPasswordChange = { password = it; profileError = null },
                                confirmPassword = confirmPassword,
                                onConfirmPasswordChange = { confirmPassword = it; profileError = null },
                                passwordVisible = passwordVisible,
                                onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                errorMessage = profileError,
                                isLoading = isLoading,
                                onContinue = {
                                    val validationError = validateProfile(
                                        fullName, email, pincode, city, state, inviteCode,
                                        emailVerified, password, confirmPassword
                                    )
                                    if (validationError != null) {
                                        profileError = validationError
                                    } else if (!isLoading) {
                                        profileError = null
                                        onSaveProfile(
                                            fullName,
                                            email,
                                            phone.filter(Char::isDigit).takeLast(10),
                                            "",
                                            pincode,
                                            city,
                                            state,
                                            inviteCode,
                                            password
                                        ) {
                                            mpin = ""
                                            confirmMpin = ""
                                            mpinConfirming = false
                                            mpinError = null
                                            stepName = FastSignupStep.MPIN.name
                                        }
                                    }
                                }
                            )

                            FastSignupStep.MPIN -> {
                                val activeValue = if (mpinConfirming) confirmMpin else mpin
                                val easyPin = !mpinConfirming && mpin.length == MPIN_LENGTH && isEasyMpin(mpin)
                                val shownError = mpinError ?: if (easyPin) {
                                    tr("This MPIN is too easy to guess. Avoid 1234, 1111 and similar.")
                                } else {
                                    null
                                }
                                AuthMpinSetupCard(
                                    value = activeValue,
                                    confirming = mpinConfirming,
                                    errorMessage = shownError,
                                    isLoading = isLoading,
                                    onKey = { key ->
                                        if (!isLoading) {
                                            mpinError = null
                                            val current = if (mpinConfirming) confirmMpin else mpin
                                            when (key) {
                                                "C" -> if (mpinConfirming) confirmMpin = "" else mpin = ""
                                                "BACK" -> if (mpinConfirming) {
                                                    confirmMpin = confirmMpin.dropLast(1)
                                                } else {
                                                    mpin = mpin.dropLast(1)
                                                }
                                                else -> if (current.length < MPIN_LENGTH) {
                                                    if (mpinConfirming) confirmMpin = current + key
                                                    else mpin = current + key
                                                }
                                            }
                                        }
                                    },
                                    onPrimary = {
                                        if (mpinConfirming) {
                                            if (confirmMpin == mpin && confirmMpin.length == MPIN_LENGTH) {
                                                mpinError = null
                                                onSubmitMpin(mpin) {
                                                    stepName = FastSignupStep.COMPLETE.name
                                                }
                                            } else {
                                                mpinError = tr("MPIN does not match. Please try again.")
                                                confirmMpin = ""
                                            }
                                        } else if (mpin.length == MPIN_LENGTH && !isEasyMpin(mpin)) {
                                            mpinConfirming = true
                                            confirmMpin = ""
                                            mpinError = null
                                        }
                                    }
                                )
                            }

                            FastSignupStep.COMPLETE -> FastSignupCompleteStep(
                                fullName = fullName.ifBlank { "Royal Member" },
                                phone = contact,
                                biometricEnabled = biometricEnabled,
                                onBiometricChange = onBiometricChange,
                                onFinish = onFinish
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Shared pieces                                                             */
/* ------------------------------------------------------------------------- */

@Composable
private fun FastSignupStepper(activeStep: FastSignupStep) {
    val labels = listOf("Mobile", "OTP", "Profile", "MPIN")
    val activeIndex = when (activeStep) {
        FastSignupStep.MOBILE -> 0
        FastSignupStep.OTP -> 1
        FastSignupStep.PROFILE -> 2
        FastSignupStep.MPIN -> 3
        FastSignupStep.COMPLETE -> 4
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        labels.forEachIndexed { index, label ->
            val done = index < activeIndex
            val active = index == activeIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (done || active) HomeActionGradient else SolidColor(SoftBackground)
                        )
                        .border(
                            width = 1.dp,
                            color = if (done || active) HomeGold.copy(alpha = 0.65f) else HomeOutline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = tr("Completed"),
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = if (active) Color.White else SecondaryText
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(label),
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (active || done) HomeInk else HomeMutedInk,
                    maxLines = 1
                )
            }
            if (index < labels.lastIndex) {
                Box(
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .weight(0.6f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (index < activeIndex) HomeGold else HomeOutline)
                )
            }
        }
    }
}

@Composable
private fun SignupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.38f)),
        shadowElevation = 6.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            content = content
        )
    }
}

@Composable
private fun SignupPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    val active = enabled && !isLoading
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .alpha(if (active) 1f else 0.45f)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = HomeBrandMid.copy(alpha = 0.35f),
                spotColor = HomeBrandMid.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(HomeActionGradient)
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(text),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White
                )
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientIconBadge(
    icon: ImageVector,
    size: Int = 52,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(HomeActionGradient)
            .border(1.5.dp, HomeGold.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((size * 0.5f).dp)
        )
    }
}

@Composable
private fun SignupLinkButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftBackground,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = tr(text),
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (enabled) HomeBrandMid else SecondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun SignupLanguageField(
    language: String,
    onSelectLanguage: (String) -> Unit
) {
    val languages = listOf("English", "हिन्दी", "ಕನ್ನಡ", "తెలుగు", "मराठी", "ગુજરાતી")
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().testTag("signup_profile_language")) {
        Text(
            text = tr("Select your language"),
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            color = HomeMutedInk,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Box {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftBackground,
                border = BorderStroke(1.dp, HomeOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(HomeActionGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = language,
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeInk
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = tr("Select your language"),
                        tint = HomeMutedInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                languages.forEach { lang ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = lang,
                                style = TextStyle(
                                    fontSize = 14.5.sp,
                                    fontWeight = if (lang == language) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = HomeInk
                            )
                        },
                        trailingIcon = if (lang == language) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = HomeBrandMid,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            onSelectLanguage(lang)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SignupField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier = modifier) {
        Text(
            text = tr(label),
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            color = HomeMutedInk,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SoftBackground,
            border = BorderStroke(1.dp, HomeOutline),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HomeActionGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = tr(placeholder),
                            style = TextStyle(fontSize = 14.5.sp),
                            color = HomeMutedInk.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = visualTransformation,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeInk
                        ),
                        cursorBrush = SolidColor(HomeBrandMid),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions
                    )
                }
                if (trailingContent != null) {
                    trailingContent()
                }
            }
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Step 1: Mobile                                                            */
/* ------------------------------------------------------------------------- */

@Composable
private fun FastSignupMobileStep(
    phone: String,
    onPhoneChange: (String) -> Unit,
    acceptedTerms: Boolean,
    onAcceptTermsChange: (Boolean) -> Unit,
    isLoading: Boolean,
    onSendOtp: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(HomeActionGradient)
                    .border(2.dp, HomeGold.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("FAST SIGNUP"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    ),
                    color = HomeBrandDeep
                )
                Text(
                    text = tr("Verify your mobile number"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 24.sp
                    ),
                    color = HomeInk
                )
                Text(
                    text = tr("4 easy steps. Safe and quick."),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = HomeMutedInk
                )
            }
        }

        SignupCard {
            Text(
                text = tr("Mobile number"),
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = HomeMutedInk,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftBackground,
                border = BorderStroke(1.dp, HomeOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndiaFlagMark()
                    Text(
                        text = "+91",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = HomeInk
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(HomeOutline)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = phone,
                            onValueChange = onPhoneChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = HomeInk,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(HomeBrandMid),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onSendOtp() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_phone_input")
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("A 6-digit OTP will be sent to this number."),
                style = TextStyle(fontSize = 12.sp),
                color = SecondaryText,
                modifier = Modifier.padding(start = 4.dp)
            )

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .then(
                            if (acceptedTerms) Modifier.background(RoyalButtonGradient)
                            else Modifier.background(SoftBackground)
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (acceptedTerms) RoyalGold else WarmOutline,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .testTag("signup_terms_checkbox")
                        .clickable { onAcceptTermsChange(!acceptedTerms) },
                    contentAlignment = Alignment.Center
                ) {
                    if (acceptedTerms) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tr("I agree to the Terms & Conditions and Privacy Policy."),
                        style = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = MainText
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = tr("Terms & Conditions"),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            ),
                            color = PurpleInk,
                            modifier = Modifier
                                .testTag("signup_terms_link")
                                .clickable(onClick = onOpenTerms)
                        )
                        Text(
                            text = tr("Privacy Policy"),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            ),
                            color = PurpleInk,
                            modifier = Modifier
                                .testTag("signup_privacy_link")
                                .clickable(onClick = onOpenPrivacy)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            SignupPrimaryButton(
                text = "Send OTP",
                icon = Icons.Rounded.ArrowForward,
                enabled = phone.length == 10 && acceptedTerms && !isLoading,
                isLoading = isLoading,
                onClick = onSendOtp,
                modifier = Modifier.testTag("signup_send_otp_button")
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = SecondaryText,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Your number is used only to secure your account."),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Step 2: OTP                                                               */
/* ------------------------------------------------------------------------- */

@Composable
private fun FastSignupOtpStep(
    contact: String,
    otp: String,
    onOtpChange: (String) -> Unit,
    cooldownSeconds: Int,
    isLoading: Boolean,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onChangeNumber: () -> Unit
) {
    SignupCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GradientIconBadge(icon = Icons.Rounded.Sms, size = 56)
            Spacer(Modifier.height(14.dp))
            Text(
                text = tr("Enter OTP"),
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MainText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("A 6-digit code was sent to {0}.", contact),
                style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                color = SecondaryText,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(20.dp))

        FastSignupOtpBoxes(
            value = otp,
            onValueChange = onOtpChange
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (cooldownSeconds > 0) {
                Text(
                    text = tr("Resend OTP in {0}s", cooldownSeconds),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = SecondaryText
                )
            } else {
                Text(
                    text = tr("Didn't receive the code?"),
                    style = TextStyle(fontSize = 13.sp),
                    color = SecondaryText
                )
                Spacer(Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("signup_resend_button")
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isLoading && cooldownSeconds == 0, onClick = onResend)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = PurpleInk,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = tr("Resend OTP"),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = PurpleInk
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        SignupPrimaryButton(
            text = "Verify & Continue",
            icon = Icons.Rounded.ArrowForward,
            enabled = otp.length == OTP_LENGTH && !isLoading,
            isLoading = isLoading,
            onClick = onVerify,
            modifier = Modifier.testTag("signup_verify_button")
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = tr("Change mobile number"),
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = PurpleInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("signup_change_number")
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !isLoading, onClick = onChangeNumber)
                .padding(vertical = 6.dp)
        )
    }
}

@Composable
private fun FastSignupOtpBoxes(
    value: String,
    onValueChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("signup_otp_input")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(OTP_LENGTH) { index ->
                val char = value.getOrNull(index)?.toString().orEmpty()
                val isNext = index == value.length
                val isFilled = char.isNotEmpty()
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isFilled) PurpleContainer else SoftBackground,
                    border = BorderStroke(
                        width = if (isNext) 1.8.dp else 1.dp,
                        color = when {
                            isNext -> RoyalGold
                            isFilled -> PrimaryPurple.copy(alpha = 0.35f)
                            else -> WarmOutline
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = char,
                            style = TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MainText
                        )
                    }
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = { next -> onValueChange(next.filter(Char::isDigit).take(OTP_LENGTH)) },
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .alpha(0.02f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp)
        )
    }
}

/* ------------------------------------------------------------------------- */
/* Step 3: Profile                                                           */
/* ------------------------------------------------------------------------- */

private fun validateProfile(
    fullName: String,
    email: String,
    pincode: String,
    city: String,
    state: String,
    inviteCode: String,
    emailVerified: Boolean,
    password: String,
    confirmPassword: String
): String? {
    return when {
        fullName.trim().length < 3 -> "Enter your full name."
        !EMAIL_REGEX.matches(email.trim()) -> "Enter a valid email address."
        !emailVerified -> "Verify your email with OTP first."
        !PINCODE_REGEX.matches(pincode.trim()) -> "Enter a valid 6-digit PIN code."
        city.trim().length < 2 -> "Enter your city."
        state.trim().length < 2 -> "Enter your state."
        inviteCode.isNotBlank() && !INVITE_CODE_REGEX.matches(inviteCode.trim()) ->
            "Enter a valid invite code (for example RC123456)."
        password.length < 6 -> "Password must be at least 6 characters."
        password != confirmPassword -> "Passwords do not match."
        else -> null
    }
}

@Composable
private fun FastSignupProfileStep(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    language: String,
    onSelectLanguage: (String) -> Unit,
    pincode: String,
    onPincodeChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    state: String,
    onStateChange: (String) -> Unit,
    emailVerified: Boolean,
    emailOtpSent: Boolean,
    emailOtp: String,
    onEmailOtpChange: (String) -> Unit,
    onSendEmailOtp: () -> Unit,
    onVerifyEmailOtp: () -> Unit,
    inviteCode: String,
    onInviteCodeChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    errorMessage: String?,
    isLoading: Boolean,
    onContinue: () -> Unit
) {
    SignupCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GradientIconBadge(icon = Icons.Outlined.Person, size = 46)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = tr("Profile details"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MainText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tr("Tell us a little about you."),
                    style = TextStyle(fontSize = 12.5.sp),
                    color = SecondaryText
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SignupField(
                value = fullName,
                onValueChange = onFullNameChange,
                label = "Full name",
                placeholder = "e.g. Rahul Sharma",
                icon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag("signup_profile_name")
            )
            SignupField(
                value = email,
                onValueChange = onEmailChange,
                label = "Email (for withdrawals)",
                placeholder = "you@example.com",
                icon = Icons.Outlined.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                trailingContent = if (emailVerified) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.testTag("signup_profile_email")
            )
            if (emailVerified) {
                Text(
                    text = tr("Email verified and locked. Only admin can change it."),
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = SecondaryText,
                    modifier = Modifier.padding(start = 4.dp)
                )
            } else if (!emailOtpSent) {
                SignupLinkButton(
                    text = "Verify email with OTP",
                    onClick = onSendEmailOtp,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("signup_send_email_otp")
                )
            } else {
                SignupField(
                    value = emailOtp,
                    onValueChange = onEmailOtpChange,
                    label = "Email OTP",
                    placeholder = "6-digit code sent to your email",
                    icon = Icons.Outlined.Email,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.testTag("signup_profile_email_otp")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SignupLinkButton(
                        text = "Verify email",
                        onClick = onVerifyEmailOtp,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).testTag("signup_verify_email_otp")
                    )
                    SignupLinkButton(
                        text = "Resend OTP",
                        onClick = onSendEmailOtp,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).testTag("signup_resend_email_otp")
                    )
                }
            }
            SignupLanguageField(
                language = language,
                onSelectLanguage = onSelectLanguage
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SignupField(
                    value = pincode,
                    onValueChange = onPincodeChange,
                    label = "PIN code",
                    placeholder = "6 digits",
                    icon = Icons.Outlined.Pin,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signup_profile_pincode")
                )
                SignupField(
                    value = city,
                    onValueChange = onCityChange,
                    label = "City",
                    placeholder = "City",
                    icon = Icons.Outlined.LocationCity,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signup_profile_city")
                )
            }
            SignupField(
                value = state,
                onValueChange = onStateChange,
                label = "State",
                placeholder = "State",
                icon = Icons.Outlined.Place,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag("signup_profile_state")
            )
            SignupField(
                value = password,
                onValueChange = onPasswordChange,
                label = "Password",
                placeholder = "At least 6 characters",
                icon = Icons.Outlined.Lock,
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingContent = {
                    IconButton(
                        onClick = onTogglePasswordVisible,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (passwordVisible) {
                                tr("Hide password")
                            } else {
                                tr("Show password")
                            },
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag("signup_profile_password")
            )
            SignupField(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = "Confirm password",
                placeholder = "Re-enter password",
                icon = Icons.Outlined.Lock,
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onContinue() }),
                modifier = Modifier.testTag("signup_profile_confirm_password")
            )
            SignupField(
                value = inviteCode,
                onValueChange = onInviteCodeChange,
                label = "Invite code (optional)",
                placeholder = "e.g. RC123456",
                icon = Icons.Outlined.Shield,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onContinue() }),
                modifier = Modifier.testTag("signup_profile_invite_code")
            )
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoseContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_profile_error")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = RoseError,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(errorMessage),
                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = RoseError
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        SignupPrimaryButton(
            text = "Continue",
            icon = Icons.Rounded.ArrowForward,
            isLoading = isLoading,
            enabled = !isLoading,
            onClick = onContinue,
            modifier = Modifier.testTag("signup_profile_continue_button")
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = tr("Your details are encrypted and safe."),
                style = TextStyle(fontSize = 11.5.sp),
                color = SecondaryText
            )
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Step 4: MPIN                                                              */
/* ------------------------------------------------------------------------- */

internal fun isEasyMpin(mpin: String): Boolean {
    if (mpin.length != MPIN_LENGTH || mpin.any { !it.isDigit() }) return false
    if (mpin.toSet().size == 1) return true
    val digits = mpin.map { it - '0' }
    val ascending = digits.zipWithNext().all { (a, b) -> b == a + 1 }
    val descending = digits.zipWithNext().all { (a, b) -> b == a - 1 }
    return ascending || descending
}

@Composable
internal fun AuthMpinSetupCard(
    value: String,
    confirming: Boolean,
    errorMessage: String?,
    isLoading: Boolean,
    onKey: (String) -> Unit,
    onPrimary: () -> Unit
) {
    SignupCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GradientIconBadge(icon = Icons.Outlined.Lock, size = 46)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (confirming) tr("Confirm your MPIN") else tr("Create your MPIN"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MainText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (confirming) {
                        tr("Re-enter your 4-digit MPIN to confirm.")
                    } else {
                        tr("Choose a 4-digit MPIN. Do not use easy PINs like 1234 or 1111.")
                    },
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp),
                    color = SecondaryText
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(MPIN_LENGTH) { index ->
                val filled = index < value.length
                val active = index == value.length && !isLoading
                Box(
                    modifier = Modifier
                        .padding(horizontal = 7.dp)
                        .size(width = 56.dp, height = 62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (filled) PurpleContainer else SoftBackground)
                        .border(
                            width = if (active) 1.8.dp else 1.dp,
                            color = when {
                                errorMessage != null && filled -> RoseError
                                active -> RoyalGold
                                filled -> PrimaryPurple.copy(alpha = 0.35f)
                                else -> WarmOutline
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("signup_mpin_dot_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filled) "●" else "",
                        style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = if (errorMessage != null) RoseError else PrimaryPurple
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoseContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_mpin_error")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = RoseError,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = errorMessage,
                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = RoseError
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = SecondaryText,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Never share your MPIN with anyone."),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = SecondaryText
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        val keyRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "BACK")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keyRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isAction = key == "C" || key == "BACK"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isAction) PurpleContainer else SoftBackground,
                            border = BorderStroke(1.dp, WarmOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("signup_mpin_key_$key")
                                .clickable(enabled = !isLoading) { onKey(key) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = when (key) {
                                        "BACK" -> "⌫"
                                        else -> key
                                    },
                                    style = TextStyle(
                                        fontFamily = MontserratFontFamily,
                                        fontSize = if (key == "BACK") 20.sp else 21.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isAction) PurpleInk else MainText
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        val primaryEnabled = if (confirming) {
            value.length == MPIN_LENGTH && !isLoading
        } else {
            value.length == MPIN_LENGTH && !isEasyMpin(value) && !isLoading
        }

        SignupPrimaryButton(
            text = if (confirming) "Confirm MPIN" else "Continue",
            icon = if (confirming) Icons.Rounded.Check else Icons.Rounded.ArrowForward,
            isLoading = isLoading,
            enabled = primaryEnabled,
            onClick = onPrimary,
            modifier = Modifier.testTag("signup_mpin_submit_button")
        )
    }
}

/* ------------------------------------------------------------------------- */
/* Step 5: Complete                                                          */
/* ------------------------------------------------------------------------- */

private fun formatPhone(digits: String): String {
    val clean = digits.filter(Char::isDigit).takeLast(10)
    return if (clean.length == 10) "+91 ${clean.take(5)} ${clean.drop(5)}" else "+91 $clean"
}

@Composable
private fun FastSignupCompleteStep(
    fullName: String,
    phone: String,
    biometricEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    onFinish: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.testTag("signup_complete_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(RoyalButtonGradient)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-36).dp)
                    .size(140.dp)
                    .clip(CircleShape)
                    .background(BrightGold.copy(alpha = 0.16f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-30).dp, y = 34.dp)
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(2.dp, BrightGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(RoyalGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr("Account created successfully!"),
                    style = TextStyle(
                        fontFamily = MontserratFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Welcome, {0}", fullName),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = BrightGold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("You can now log in with your MPIN."),
                    style = TextStyle(fontSize = 12.5.sp),
                    color = Color.White.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center
                )
            }
        }

        SignupCard {
            CompleteSummaryRow(
                icon = Icons.Outlined.Pin,
                title = tr("Mobile"),
                value = formatPhone(phone),
                badge = tr("Verified")
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(WarmDivider)
            )
            Spacer(Modifier.height(12.dp))
            CompleteSummaryRow(
                icon = Icons.Outlined.Person,
                title = tr("Profile"),
                value = fullName,
                badge = tr("Complete")
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(WarmDivider)
            )
            Spacer(Modifier.height(12.dp))
            CompleteSummaryRow(
                icon = Icons.Outlined.Lock,
                title = tr("MPIN"),
                value = tr("4-digit MPIN set"),
                badge = tr("Secured")
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, WarmOutline),
            shadowElevation = 2.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(RoyalButtonGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tr("Enable fingerprint login"),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MainText
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Unlock the app quickly and safely on this phone."),
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = SecondaryText
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = onBiometricChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PrimaryPurple,
                        checkedBorderColor = RoyalGold,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = WarmOutline,
                        uncheckedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.testTag("signup_biometric_switch")
                )
            }
        }

        SignupPrimaryButton(
            text = "Done",
            icon = Icons.Rounded.LockOpen,
            onClick = onFinish,
            modifier = Modifier.testTag("signup_done_button")
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CompleteSummaryRow(
    icon: ImageVector,
    title: String,
    value: String,
    badge: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(GoldContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OnGoldContainer,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                color = SecondaryText
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = MainText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = EmeraldContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = badge,
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = EmeraldSuccess
                )
            }
        }
    }
}
