package com.example.ui.screens.profile

import com.example.ui.components.cinematicBackground
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.ApiError
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

@Composable
fun ProfileScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onDismissError: () -> Unit,
    onUpdateProfile: (fullName: String, email: String, phone: String) -> Unit,
    onAvatarPicked: (String?) -> Unit,
    onOpenMpinSetup: () -> Unit,
    onOpenBiometric: () -> Unit,
    onOpenSettings: () -> Unit,
    onVerifyPhone: ((String) -> Unit)? = null,
    onSignOut: () -> Unit
) {
    val member = uiState.memberProfile
    var fullName by rememberSaveable(member?.fullName) { mutableStateOf(member?.fullName ?: "") }
    var email by rememberSaveable(member?.email) { mutableStateOf(member?.email ?: "") }
    var phone by rememberSaveable(member?.phone) { mutableStateOf(member?.phone ?: "") }

    // Zero-permission Android Photo Picker per Play Policy compliance
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { onAvatarPicked(it.toString()) }
        }
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.PROFILE,
                title = tr("MEMBER PROFILE"),
                subtitle = member?.memberId ?: "ROYAL CLUB PRO",
                walletDisplay = uiState.walletDisplay,
                unreadCount = uiState.unreadNotificationCount,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)

                // Profile Identity Header Card
                RoyalCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker")
                        ) {
                            val avatarUri = member?.localAvatarUri
                            if (!avatarUri.isNullOrBlank()) {
                                val context = LocalContext.current
                                val avatarRequest = remember(context, avatarUri) {
                                    ImageRequest.Builder(context)
                                        .data(avatarUri)
                                        .size(256)
                                        .crossfade(true)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build()
                                }
                                AsyncImage(
                                    model = avatarRequest,
                                    contentDescription = tr("Member Avatar"),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(2.5.dp, RoyalGold, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_member_avatar),
                                    contentDescription = tr("Member Avatar"),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(2.5.dp, RoyalGold, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryPurple)
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = tr("Change Photo"),
                                    tint = BrightGold,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = member?.fullName ?: tr("Member Name"),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MainText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = member?.memberId ?: "RCP-0000-VIP",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PurpleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VerificationChip(
                                    label = tr("Email"),
                                    verified = member?.isEmailVerified == true
                                )
                                VerificationChip(
                                    label = tr("Mobile"),
                                    verified = member?.isPhoneVerified == true
                                )
                            }
                        }
                    }
                }

                // Editable Member Information
                RoyalCard(contentPadding = PaddingValues(20.dp)) {
                    SectionHeader(title = tr("Personal Details"))
                    Spacer(Modifier.height(14.dp))

                    RoyalTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = tr("Full Name"),
                        leadingIcon = Icons.Outlined.Person,
                        modifier = Modifier.testTag("profile_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    RoyalTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = tr("Email Address"),
                        leadingIcon = Icons.Outlined.Email,
                        modifier = Modifier.testTag("profile_email_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    RoyalTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = tr("Mobile Number"),
                        leadingIcon = Icons.Outlined.PhoneAndroid,
                        modifier = Modifier.testTag("profile_phone_input")
                    )
                    Spacer(Modifier.height(18.dp))

                    RoyalPrimaryButton(
                        text = tr("Save Profile Changes"),
                        icon = Icons.Rounded.Save,
                        isLoading = uiState.isLoading,
                        onClick = { onUpdateProfile(fullName, email, phone) },
                        modifier = Modifier.testTag("profile_save_button")
                    )
                }

                // Security & Account Shortcuts
                RoyalCard(contentPadding = PaddingValues(18.dp)) {
                    SectionHeader(title = tr("Security & Access"))
                    Spacer(Modifier.height(12.dp))
                    if (member?.isPhoneVerified != true && phone.isNotBlank() && onVerifyPhone != null) {
                        ProfileActionRow(
                            icon = Icons.Outlined.PhoneAndroid,
                            title = tr("Verify Mobile via OTP"),
                            subtitle = tr("Send SMS code to {0}", phone),
                            onClick = { onVerifyPhone(phone) },
                            modifier = Modifier.testTag("profile_verify_phone_button")
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    ProfileActionRow(
                        icon = Icons.Outlined.Pin,
                        title = tr("Configure 4-Digit MPIN"),
                        subtitle = if (uiState.preferences.mpinConfigured) tr("MPIN configured") else "Not set",
                        onClick = onOpenMpinSetup
                    )
                    Spacer(Modifier.height(10.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = tr("Fingerprint Authentication"),
                        subtitle = if (uiState.preferences.biometricEnabled) tr("Enabled") else tr("Tap to test & manage"),
                        onClick = onOpenBiometric
                    )
                    Spacer(Modifier.height(10.dp))
                    ProfileActionRow(
                        icon = Icons.Outlined.Settings,
                        title = tr("Account Settings"),
                        subtitle = tr("Notifications, connectivity & legal"),
                        onClick = onOpenSettings
                    )
                }

                RoyalOutlinedButton(
                    text = tr("Sign Out of ROYAL CLUB PRO"),
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    borderColor = RoseError,
                    contentColor = RoseError,
                    onClick = onSignOut,
                    modifier = Modifier.testTag("profile_sign_out_button")
                )

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun VerificationChip(label: String, verified: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (verified) EmeraldContainer else SoftBackground,
        border = BorderStroke(
            1.dp,
            if (verified) EmeraldSuccess.copy(alpha = 0.35f) else WarmOutline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (verified) Icons.Rounded.Verified else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (verified) EmeraldSuccess else SecondaryText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (verified) tr("{0} Verified", label) else tr("{0} Unverified", label),
                style = MaterialTheme.typography.labelSmall,
                color = if (verified) EmeraldSuccess else SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SoftBackground,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PurpleContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = PurpleInk, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MainText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = SecondaryText)
        }
    }
}
