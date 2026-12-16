package com.example.ui.screens.settings

import com.example.ui.components.cinematicBackground

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.PeachScreenHeader
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalOutlinedButton
import com.example.ui.theme.CardBackground
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PeachCanvasBrush
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline
import com.example.ui.theme.PeachInk
import com.example.ui.theme.PeachMutedInk
import com.example.ui.theme.PeachSoftFill
import com.example.ui.theme.RoseError
import com.example.ui.theme.dk
import com.example.ui.viewmodel.RoyalClubUiState
import com.example.ui.i18n.tr

private val SettingsSwitchOn = Color(0xFFF2A94E)
private val SettingsSwitchOff = Color(0xFFF3E2CE)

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
        PeachScreenHeader(
            title = tr("Setting"),
            onBack = onBack,
            walletDisplay = uiState.walletDisplay,
            onWalletClick = onOpenAddFunds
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
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PeachSectionTitle(tr("Notification Settings"))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PeachToggleRow(
                            title = tr("General Notification"),
                            checked = uiState.preferences.announcementsPushEnabled,
                            onCheckedChange = onToggleAnnouncementsPush,
                            testTag = "settings_announcements_switch"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachToggleRow(
                            title = tr("Account & Security Alerts"),
                            checked = uiState.preferences.securityAlertsPushEnabled,
                            onCheckedChange = onToggleSecurityAlertsPush,
                            testTag = "settings_security_alerts_switch"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachToggleRow(
                            title = tr("Fingerprint Unlock"),
                            checked = uiState.preferences.biometricEnabled,
                            onCheckedChange = onToggleBiometric,
                            testTag = "settings_biometric_switch"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachToggleRow(
                            title = tr("App Lock"),
                            checked = uiState.preferences.biometricEnabled,
                            onCheckedChange = onOpenMpinSetup.let { { _: Boolean -> it() } },
                            testTag = "settings_app_lock_switch"
                        )
                    }
                }

                PeachSectionTitle(tr("App Preferences"))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PeachLinkRow(
                            icon = Icons.Outlined.Translate,
                            title = tr("Language"),
                            subtitle = tr("App interface display language"),
                            trailingBadge = uiState.preferences.appLanguage,
                            onClick = { showLanguageDialog = true },
                            testTag = "settings_language_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.Outlined.Notifications,
                            title = tr("Notifications"),
                            subtitle = tr("Updates, alerts & announcements ({0} unread)", uiState.unreadNotificationCount),
                            onClick = onOpenNotifications,
                            testTag = "settings_notifications_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.Outlined.Person,
                            title = tr("User Profile"),
                            subtitle = tr("Manage name, mobile & member card"),
                            onClick = onOpenProfile,
                            testTag = "settings_user_profile_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.Outlined.Pin,
                            title = tr("Change 4-Digit MPIN"),
                            subtitle = tr("Update your quick-unlock security PIN"),
                            onClick = onOpenMpinSetup,
                            testTag = "settings_change_mpin_row"
                        )
                    }
                }

                PeachSectionTitle(tr("Display & Diagnostics"))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PeachToggleRow(
                            title = tr("Compact Dashboard Spacing"),
                            checked = uiState.preferences.compactDashboardMode,
                            onCheckedChange = onToggleCompactDashboard,
                            testTag = "settings_compact_switch"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachToggleRow(
                            title = tr("Simulate Offline Error Screen"),
                            checked = uiState.simulatedOfflineMode,
                            onCheckedChange = onToggleSimulatedOffline,
                            testTag = "settings_simulate_offline_switch"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = PeachGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (uiState.isOnline) tr("Network: Online") else tr("Network: Offline"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (uiState.isOnline) EmeraldSuccess else RoseError
                            )
                        }
                    }
                }

                PeachSectionTitle(tr("Push Permission"))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (notifPermissionGranted) EmeraldSuccess else RoseError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (notifPermissionGranted) tr("System Push Permission Granted") else tr("Push Permission Required"),
                                style = MaterialTheme.typography.labelMedium,
                                color = PeachInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Text(tr("Allow"), color = PeachGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        TextButton(
                            onClick = {
                                val openSettings = Intent(
                                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                runCatching { context.startActivity(openSettings) }
                            },
                            modifier = Modifier.padding(0.dp)
                        ) {
                            Text(
                                tr("Open phone notification settings"),
                                color = PeachInk,
                                fontWeight = FontWeight.Bold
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
                            },
                            modifier = Modifier.padding(0.dp)
                        ) {
                            Text(
                                tr("Allow notifications when app is closed"),
                                color = PeachInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = uiState.preferences.fcmTokenPreview,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PeachMutedInk,
                            maxLines = 2
                        )
                    }
                }

                PeachSectionTitle(tr("Support & Legal"))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PeachLinkRow(
                            icon = Icons.Outlined.SupportAgent,
                            title = tr("Customer Support"),
                            subtitle = tr("Concierge desk, WhatsApp & Telegram"),
                            onClick = onOpenSupport,
                            testTag = "settings_support_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            title = tr("Help & FAQ"),
                            subtitle = tr("Answers on login, MPIN & notifications"),
                            onClick = onOpenFaq,
                            testTag = "settings_faq_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.Outlined.PrivacyTip,
                            title = tr("Privacy Policy"),
                            subtitle = tr("How member data and FCM tokens are handled"),
                            onClick = onOpenPrivacyPolicy,
                            testTag = "settings_privacy_row"
                        )
                        HorizontalDivider(color = PeachHairline, thickness = 1.dp)
                        PeachLinkRow(
                            icon = Icons.Outlined.Description,
                            title = tr("Terms & Conditions"),
                            subtitle = tr("Membership terms & acceptable usage"),
                            onClick = onOpenTerms,
                            testTag = "settings_terms_row"
                        )
                    }
                }

                RoyalOutlinedButton(
                    text = tr("Sign Out"),
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    borderColor = RoseError,
                    contentColor = RoseError,
                    onClick = onSignOut,
                    modifier = Modifier.testTag("settings_sign_out_button")
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "हिन्दी", "ಕನ್ನಡ", "తెలుగు", "मराठी", "ગુજરાતી")
        ProModalDialog(
            badge = tr("LANGUAGE"),
            title = tr("Select App Language"),
            description = tr("Choose your preferred display language label."),
            confirmText = tr("Done"),
            showCancel = false,
            onDismiss = { showLanguageDialog = false },
            onConfirm = { showLanguageDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { lang ->
                    val selected = uiState.preferences.appLanguage == lang
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PeachSoftFill else CardBackground,
                        border = BorderStroke(1.dp, if (selected) PeachGold else PeachHairline),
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
                                color = PeachInk
                            )
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PeachGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeachSectionTitle(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = dk(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            ),
            color = PeachInk,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun PeachToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            color = PeachInk,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = dk(Color.White, Color(0xFFE7EAF3)),
                checkedTrackColor = SettingsSwitchOn,
                checkedBorderColor = SettingsSwitchOn,
                uncheckedThumbColor = dk(Color.White, Color(0xFFE7EAF3)),
                uncheckedTrackColor = dk(SettingsSwitchOff, Color(0xFF3A4565)),
                uncheckedBorderColor = dk(SettingsSwitchOff, Color(0xFF3A4565))
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PeachLinkRow(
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
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(PeachSoftFill),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PeachGold, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp
                ),
                color = PeachInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp
                ),
                color = PeachMutedInk
            )
        }
        if (!trailingBadge.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(8.dp), color = PeachSoftFill) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PeachInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = PeachMutedInk)
    }
}
