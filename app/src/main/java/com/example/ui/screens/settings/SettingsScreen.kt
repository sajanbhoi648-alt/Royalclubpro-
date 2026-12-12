package com.example.ui.screens.settings

import com.example.ui.components.cinematicBackground
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState

@Composable
fun SettingsScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenAddFunds: () -> Unit = {},
    onSelectLanguage: (String) -> Unit = {},
    onToggleBiometric: (Boolean) -> Unit,
    onToggleAnnouncementsPush: (Boolean) -> Unit,
    onToggleSecurityAlertsPush: (Boolean) -> Unit,
    onToggleCompactDashboard: (Boolean) -> Unit,
    onToggleSimulatedOffline: (Boolean) -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenMpinSetup: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    var notifPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> notifPermissionGranted = granted }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_settings")
    ) {
        RoyalVipStickyBar(
            badge = RoyalPageBadge.SETTINGS,
            title = "SETTINGS",
            subtitle = "LANGUAGE & APP PREFERENCES",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // App Preferences Card (Section 6)
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "App Preferences")
                    Spacer(Modifier.height(10.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Translate,
                        title = "Language",
                        subtitle = "App interface display language",
                        trailingBadge = uiState.preferences.appLanguage,
                        onClick = { showLanguageDialog = true },
                        testTag = "settings_language_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = "Updates, alerts & announcements (${uiState.unreadNotificationCount} unread)",
                        onClick = onOpenNotifications,
                        testTag = "settings_notifications_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Lock,
                        title = "App Lock",
                        subtitle = "MPIN & fingerprint security",
                        onClick = onOpenMpinSetup,
                        testTag = "settings_app_lock_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Person,
                        title = "User Profile",
                        subtitle = "Manage name, mobile & member card",
                        onClick = onOpenProfile,
                        testTag = "settings_user_profile_row"
                    )
                }

                // Security Preferences
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Security & Lock")
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Fingerprint Unlock",
                        subtitle = "Use Android BiometricPrompt for quick access",
                        checked = uiState.preferences.biometricEnabled,
                        onCheckedChange = onToggleBiometric,
                        testTag = "settings_biometric_switch"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Pin,
                        title = "Change 4-Digit MPIN",
                        subtitle = "Update your quick-unlock security PIN",
                        onClick = onOpenMpinSetup,
                        testTag = "settings_change_mpin_row"
                    )
                }

                // Notification & FCM Settings
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(
                        title = "Notifications & FCM",
                        actionLabel = "Inbox",
                        onActionClick = onOpenNotifications
                    )
                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (notifPermissionGranted) EmeraldContainer else RoseContainer,
                        border = BorderStroke(
                            1.dp,
                            (if (notifPermissionGranted) EmeraldSuccess else RoseError).copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (notifPermissionGranted) EmeraldSuccess else RoseError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (notifPermissionGranted) "System Push Permission Granted" else "Push Permission Required",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MainText
                                )
                            }
                            if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Text("Allow", color = PrimaryPurple, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                val openSettings = Intent(
                                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                runCatching { context.startActivity(openSettings) }
                            }
                        ) {
                            Text(
                                "Open phone notification settings",
                                color = PrimaryPurple,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = {
                                val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                                .setData(android.net.Uri.parse("package:${context.packageName}"))
                                        )
                                    }
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        )
                                    }
                                }
                            }
                        ) {
                            Text(
                                "Allow notifications when app is closed",
                                color = PrimaryPurple,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.Campaign,
                        title = "General Announcements",
                        subtitle = "Club events, seasonal invitations & updates",
                        checked = uiState.preferences.announcementsPushEnabled,
                        onCheckedChange = onToggleAnnouncementsPush,
                        testTag = "settings_announcements_switch"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.Security,
                        title = "Account & Security Alerts",
                        subtitle = "Sign-in notices, MPIN & device changes",
                        checked = uiState.preferences.securityAlertsPushEnabled,
                        onCheckedChange = onToggleSecurityAlertsPush,
                        testTag = "settings_security_alerts_switch"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftBackground,
                        border = BorderStroke(1.dp, WarmOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Firebase Cloud Messaging Status",
                                style = MaterialTheme.typography.labelMedium,
                                color = MainText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.preferences.fcmTokenPreview,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SecondaryText,
                                maxLines = 2
                            )
                        }
                    }
                }

                // Display & Diagnostics
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Display & Diagnostics")
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.ViewCompact,
                        title = "Compact Dashboard Spacing",
                        subtitle = "Denser card spacing on Market Board",
                        checked = uiState.preferences.compactDashboardMode,
                        onCheckedChange = onToggleCompactDashboard,
                        testTag = "settings_compact_switch"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.WifiOff,
                        title = "Simulate Offline Error Screen",
                        subtitle = "Test the full offline/network error recovery UI",
                        checked = uiState.simulatedOfflineMode,
                        onCheckedChange = onToggleSimulatedOffline,
                        testTag = "settings_simulate_offline_switch"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (uiState.isOnline) "Network: Online" else "Network: Offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isOnline) EmeraldSuccess else RoseError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Support & Legal
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Support & Legal")
                    Spacer(Modifier.height(10.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.SupportAgent,
                        title = "Customer Support",
                        subtitle = "Concierge desk, WhatsApp & Telegram",
                        onClick = onOpenSupport,
                        testTag = "settings_support_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Help & FAQ",
                        subtitle = "Answers on login, MPIN & notifications",
                        onClick = onOpenFaq,
                        testTag = "settings_faq_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "How member data and FCM tokens are handled",
                        onClick = onOpenPrivacyPolicy,
                        testTag = "settings_privacy_row"
                    )
                    HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsLinkRow(
                        icon = Icons.Outlined.Description,
                        title = "Terms & Conditions",
                        subtitle = "Membership terms & acceptable usage",
                        onClick = onOpenTerms,
                        testTag = "settings_terms_row"
                    )
                }

                RoyalOutlinedButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    borderColor = RoseError,
                    contentColor = RoseError,
                    onClick = onSignOut,
                    modifier = Modifier.testTag("settings_sign_out_button")
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showLanguageDialog) {
        val languages = listOf("हिन्दी", "English", "मराठी", "ગુજરાતી")
        ProModalDialog(
            badge = "LANGUAGE",
            title = "Select App Language",
            description = "Choose your preferred display language label.",
            confirmText = "Done",
            showCancel = false,
            onDismiss = { showLanguageDialog = false },
            onConfirm = { showLanguageDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { lang ->
                    val selected = uiState.preferences.appLanguage == lang
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PurpleContainer else SoftBackground,
                        border = BorderStroke(1.dp, if (selected) PrimaryPurple else WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectLanguage(lang)
                                showLanguageDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) PrimaryPurple else MainText
                            )
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PrimaryPurple)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PurpleContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MainText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = PrimaryPurple
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PurpleContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MainText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        }
        if (!trailingBadge.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(8.dp), color = PurpleContainer) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryPurple,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = SecondaryText)
    }
}
