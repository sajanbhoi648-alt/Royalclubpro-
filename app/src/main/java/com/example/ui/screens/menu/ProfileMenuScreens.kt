package com.example.ui.screens.menu

import com.example.ui.components.cinematicBackground
import com.example.ui.components.pageReveal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import com.example.ui.i18n.tr
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApiError
import com.example.domain.model.MemberProfile
import com.example.ui.components.ApiErrorBanner
import com.example.ui.screens.auth.SmsOtpAutofillEffect
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

/** "My Profile" screen from the side menu, filled from the live member record. */
@Composable
fun MyProfileMenuScreen(
    member: MemberProfile?,
    language: String,
    dark: Boolean,
    onBack: () -> Unit
) {
    val fullName = member?.fullName.orEmpty().trim()
    val nameParts = fullName.split(" ").filter { it.isNotBlank() }
    val firstName = nameParts.firstOrNull() ?: ""
    val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""
    val initials = buildString {
        nameParts.firstOrNull()?.firstOrNull()?.let { append(it.uppercaseChar()) }
        nameParts.getOrNull(1)?.firstOrNull()?.let { append(it.uppercaseChar()) }
    }.ifBlank { "R" }
    val phoneText = member?.phone.orEmpty().ifBlank { tr("Not linked") }
    val emailText = member?.email.orEmpty().trim().ifBlank { tr("Not linked") }
    val memberIdText = member?.memberId.orEmpty().trim().ifBlank { "-" }
    val memberSinceText = member?.memberSince.orEmpty().trim().ifBlank { "-" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_my_profile")
    ) {
        MenuTopBar(title = tr("My Profile"), icon = Icons.Outlined.Person, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar + phone pill
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(HomeIconGradient),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp
                    ),
                    color = Color.White
                )
            }
            Text(
                text = fullName.ifBlank { tr("Royal Member") },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                color = menuInk(dark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(menuSoftFill(dark))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = phoneText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (dark) Color(0xFFE7EAF3) else HomeBrandMid
                )
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = tr("Personal Details"), dark = dark, icon = Icons.Outlined.Person)
                MenuInfoRow(label = tr("First name"), value = firstName.ifBlank { "-" }, dark = dark)
                MenuInfoRow(label = tr("Last name"), value = lastName.ifBlank { "-" }, dark = dark)
                MenuInfoRow(label = tr("Language"), value = language, dark = dark, divider = false)
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = tr("Contact Details"), dark = dark, icon = Icons.Outlined.Phone)
                MenuInfoRow(label = tr("Email"), value = emailText, dark = dark)
                MenuInfoRow(label = tr("Phone"), value = phoneText, dark = dark)
                MenuInfoRow(label = tr("Member ID"), value = memberIdText, dark = dark)
                MenuInfoRow(label = tr("Member since"), value = memberSinceText, dark = dark, divider = false)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * "Change MPIN": a stepped card design with current MPIN, new MPIN and a
 * confirm box, plus a Forgot MPIN path that resets the MPIN with an OTP.
 */
@Composable
fun ChangeMpinMenuScreen(
    dark: Boolean,
    onBack: () -> Unit,
    onSave: (oldMpin: String, newMpin: String) -> Unit,
    phone: String = "",
    isLoading: Boolean = false,
    otpSentContact: String? = null,
    otpCooldownSeconds: Int = 0,
    activeError: ApiError? = null,
    onDismissError: () -> Unit = {},
    onSendResetCode: (String) -> Unit = {},
    onResetMpin: (phone: String, otp: String, newMpin: String, confirmMpin: String) -> Unit = { _, _, _, _ -> },
    onClearResetState: () -> Unit = {},
    initialForgotMode: Boolean = false
) {
    var forgotMode by rememberSaveable { mutableStateOf(initialForgotMode) }
    var oldMpin by remember { mutableStateOf("") }
    var newMpin by remember { mutableStateOf("") }
    var confirmMpin by remember { mutableStateOf("") }

    // Forgot MPIN (OTP reset) state.
    var resetPhone by rememberSaveable { mutableStateOf(phone.filter(Char::isDigit).takeLast(10)) }
    var resetOtp by remember { mutableStateOf("") }
    var resetNewMpin by remember { mutableStateOf("") }
    var resetConfirmMpin by remember { mutableStateOf("") }

    val sentContact = otpSentContact?.takeIf { it.isNotBlank() }
    val otpSent = sentContact != null
    val resetContact = sentContact ?: resetPhone

    val currentSentContact by rememberUpdatedState(sentContact)
    SmsOtpAutofillEffect(enabled = forgotMode && otpSent) { code ->
        if (!currentSentContact.isNullOrBlank()) {
            resetOtp = code
            if (activeError != null) onDismissError()
        }
    }

    val canSave = oldMpin.length == 4 && newMpin.length == 4 && confirmMpin.length == 4
    val mpinMismatch = confirmMpin.length == 4 && newMpin != confirmMpin
    val canReset = resetNewMpin.length == 4 && resetConfirmMpin.length == 4
    val resetMismatch = resetConfirmMpin.length == 4 && resetNewMpin != resetConfirmMpin
    val errorRed = if (dark) Color(0xFFF87171) else HomeClosedRed

    fun leaveForgotMode() {
        onClearResetState()
        resetOtp = ""
        resetNewMpin = ""
        resetConfirmMpin = ""
        forgotMode = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_change_mpin")
    ) {
        MenuTopBar(
            title = tr(if (forgotMode) "Forgot MPIN" else "Change MPIN"),
            icon = if (forgotMode) Icons.Outlined.Lock else Icons.Outlined.VpnKey,
            onBack = { if (forgotMode) leaveForgotMode() else onBack() },
            dark = dark
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!forgotMode) {
                // ---- Change MPIN ----------------------------------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(HomeActionGradient)
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Secure your account"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp
                                ),
                                color = Color.White
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tr("Keep your MPIN private and never share it with anyone."),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }

                MenuCard(dark = dark) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuGradientBadge(text = "1", size = 28)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Current MPIN"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = menuInk(dark)
                            )
                            Text(
                                text = tr("Enter your old 4-digit MPIN"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp
                                ),
                                color = menuMuted(dark)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    MenuPinBoxes(
                        value = oldMpin,
                        length = 4,
                        dark = dark,
                        onValueChange = { oldMpin = it },
                        modifier = Modifier.testTag("change_mpin_old_input"),
                        autoFocus = true
                    )
                }

                MenuCard(dark = dark) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuGradientBadge(text = "2", size = 28)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("New MPIN"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = menuInk(dark)
                            )
                            Text(
                                text = tr("Choose a new 4-digit MPIN and confirm it"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp
                                ),
                                color = menuMuted(dark)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    MenuFieldLabel(text = tr("New MPIN"), dark = dark)
                    MenuPinBoxes(
                        value = newMpin,
                        length = 4,
                        dark = dark,
                        onValueChange = { newMpin = it },
                        modifier = Modifier.testTag("change_mpin_new_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    MenuFieldLabel(text = tr("Confirm New MPIN"), dark = dark)
                    MenuPinBoxes(
                        value = confirmMpin,
                        length = 4,
                        dark = dark,
                        onValueChange = { confirmMpin = it },
                        modifier = Modifier.testTag("change_mpin_confirm_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = menuMuted(dark),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr("4 digits • Avoid 1234, 1111 or repeated numbers"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp
                            ),
                            color = menuMuted(dark)
                        )
                    }
                    if (mpinMismatch) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tr("New MPIN and confirmation do not match."),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = errorRed
                        )
                    }
                }

                MenuPrimaryButton(
                    text = tr("SAVE NEW MPIN"),
                    enabled = canSave && !mpinMismatch && !isLoading,
                    onClick = {
                        // Clear the boxes at once so a double tap cannot send twice.
                        val old = oldMpin
                        val new = newMpin
                        oldMpin = ""
                        newMpin = ""
                        confirmMpin = ""
                        onSave(old, new)
                    },
                    modifier = Modifier.testTag("change_mpin_save_button")
                )

                // Forgot MPIN entry point.
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = menuSurface(dark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onClearResetState()
                            resetPhone = phone.filter(Char::isDigit).takeLast(10)
                            forgotMode = true
                        }
                        .testTag("change_mpin_forgot_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (dark) Color(0xFF232C49) else Color(0xFFFBEBDA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (dark) BrightGold else HomeBrandMid,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("Forgot MPIN? Reset with OTP"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = if (dark) BrightGold else HomeBrandMid
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            } else {
                // ---- Forgot MPIN: OTP reset ------------------------------
                MenuCard(dark = dark) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(HomeIconGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (otpSent) Icons.Rounded.Sms else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Forgot MPIN"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                ),
                                color = menuInk(dark)
                            )
                            Text(
                                text = tr("Verify with OTP and set a new 4-digit MPIN."),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp
                                ),
                                color = menuMuted(dark)
                            )
                        }
                    }

                    if (activeError != null) {
                        Spacer(Modifier.height(12.dp))
                        ApiErrorBanner(error = activeError, onDismiss = onDismissError)
                    }

                    Spacer(Modifier.height(14.dp))

                    if (!otpSent) {
                        MenuFieldLabel(text = tr("Registered Mobile Number"), dark = dark)
                        MenuTextInput(
                            value = resetPhone,
                            onValueChange = { resetPhone = it.filter(Char::isDigit).take(10) },
                            placeholder = tr("Registered mobile number"),
                            icon = Icons.Outlined.Phone,
                            keyboardType = KeyboardType.Phone,
                            dark = dark,
                            modifier = Modifier.testTag("change_mpin_reset_phone_input")
                        )
                        Spacer(Modifier.height(14.dp))
                        MenuPrimaryButton(
                            text = tr("SEND OTP"),
                            enabled = resetPhone.length == 10 && !isLoading,
                            onClick = { onSendResetCode(resetPhone) },
                            modifier = Modifier.testTag("change_mpin_send_otp_button")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("OTP sent to {0}", resetContact),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = menuMuted(dark),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = tr("Change number"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = if (dark) BrightGold else HomeBrandMid,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onClearResetState()
                                        resetOtp = ""
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        MenuFieldLabel(text = tr("Enter OTP"), dark = dark)
                        MenuTextInput(
                            value = resetOtp,
                            onValueChange = { resetOtp = it.filter(Char::isDigit).take(6) },
                            placeholder = tr("6-digit OTP"),
                            icon = Icons.Rounded.Sms,
                            keyboardType = KeyboardType.NumberPassword,
                            dark = dark,
                            modifier = Modifier.testTag("change_mpin_reset_otp_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        MenuFieldLabel(text = tr("New MPIN"), dark = dark)
                        MenuPinBoxes(
                            value = resetNewMpin,
                            length = 4,
                            dark = dark,
                            onValueChange = { resetNewMpin = it },
                            modifier = Modifier.testTag("change_mpin_reset_new_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        MenuFieldLabel(text = tr("Confirm New MPIN"), dark = dark)
                        MenuPinBoxes(
                            value = resetConfirmMpin,
                            length = 4,
                            dark = dark,
                            onValueChange = { resetConfirmMpin = it },
                            modifier = Modifier.testTag("change_mpin_reset_confirm_input")
                        )
                        if (resetMismatch) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr("New MPIN and confirmation do not match."),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = errorRed
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        MenuPrimaryButton(
                            text = tr("SAVE NEW MPIN"),
                            enabled = canReset && !resetMismatch && !isLoading,
                            onClick = {
                                val otp = resetOtp
                                val new = resetNewMpin
                                val confirm = resetConfirmMpin
                                resetOtp = ""
                                resetNewMpin = ""
                                resetConfirmMpin = ""
                                onResetMpin(resetContact, otp, new, confirm)
                            },
                            modifier = Modifier.testTag("change_mpin_reset_save_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    enabled = !isLoading && otpCooldownSeconds == 0,
                                    onClick = {
                                        if (!isLoading && otpCooldownSeconds == 0) onSendResetCode(resetContact)
                                    }
                                )
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (otpCooldownSeconds > 0) {
                                Text(
                                    text = tr(
                                        "Resend OTP in 00:{0}",
                                        otpCooldownSeconds.toString().padStart(2, '0')
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = menuMuted(dark)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = if (isLoading) menuMuted(dark) else if (dark) BrightGold else HomeBrandMid,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tr("Resend OTP"),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = if (isLoading) menuMuted(dark) else if (dark) BrightGold else HomeBrandMid
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr("Back to Change MPIN"),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = if (dark) BrightGold else HomeBrandMid,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { leaveForgotMode() }
                            .padding(vertical = 8.dp)
                            .testTag("change_mpin_back_to_change")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (dark) BrightGold else HomeBrandMid,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tr("Secure reset • Your details stay encrypted"),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = menuMuted(dark)
                    )
                }
            }
        }
    }
}

/** Rounded input with a leading icon, used by the Forgot MPIN form. */
@Composable
private fun MenuTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(menuSoftFill(dark))
            .border(1.dp, menuHairline(dark), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (dark) BrightGold else HomeBrandMid,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = menuInk(dark),
                fontFeatureSettings = "tnum"
            ),
            cursorBrush = SolidColor(HomeBrandMid),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 14.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                color = menuMuted(dark)
                            )
                        )
                    }
                    inner()
                }
            }
        )
    }
}

/** Small reusable circular initial badge. */
@Composable
fun MenuInitialBadge(text: String, size: Int, dark: Boolean) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(HomeIconGradient)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size / 3).sp
            ),
            color = Color.White
        )
    }
}
