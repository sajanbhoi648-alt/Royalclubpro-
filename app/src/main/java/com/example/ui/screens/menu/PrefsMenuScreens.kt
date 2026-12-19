package com.example.ui.screens.menu

import com.example.ui.components.cinematicBackground
import com.example.ui.components.pageReveal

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.NotificationItem
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import com.example.ui.components.RoyalEmptyState
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

private val MenuLanguageOptions = listOf("English", "हिन्दी", "ಕನ್ನಡ", "తెలుగు", "मराठी", "ગુજરાતી")

private data class SettingLabels(
    val title: String,
    val notificationTitle: String,
    val mainNotification: String,
    val marketNotification: String,
    val biometricTitle: String,
    val biometricRow: String,
    val biometricSubtitle: String,
    val languageTitle: String
)

private fun settingLabels(language: String): SettingLabels = when (language.trim().lowercase()) {
    "english" -> SettingLabels(
        title = "Settings",
        notificationTitle = "Notification Settings",
        mainNotification = "Main Notification",
        marketNotification = "Market Notification",
        biometricTitle = "Biometric Setting",
        biometricRow = "Biometric login / lock",
        biometricSubtitle = "Use your fingerprint to open the app",
        languageTitle = "Language Settings"
    )
    "हिन्दी", "हिंदी" -> SettingLabels(
        title = "सेटिंग",
        notificationTitle = "नोटिफिकेशन सेटिंग",
        mainNotification = "मेन नोटिफिकेशन",
        marketNotification = "मार्केट नोटिफिकेशन",
        biometricTitle = "बायोमेट्रिक सेटिंग",
        biometricRow = "बायोमेट्रिक लॉगिन / लॉक",
        biometricSubtitle = "ऐप खोलने के लिए अपना फिंगरप्रिंट इस्तेमाल करें",
        languageTitle = "भाषा सेटिंग"
    )
    "ಕನ್ನಡ" -> SettingLabels(
        title = "ಸೆಟ್ಟಿಂಗ್",
        notificationTitle = "ನೋಟಿಫಿಕೇಶನ್ ಸೆಟ್ಟಿಂಗ್",
        mainNotification = "ಮುಖ್ಯ ನೋಟಿಫಿಕೇಶನ್",
        marketNotification = "ಮಾರ್ಕೆಟ್ ನೋಟಿಫಿಕೇಶನ್",
        biometricTitle = "ಬಯೋಮೆಟ್ರಿಕ್ ಸೆಟ್ಟಿಂಗ್",
        biometricRow = "ಬಯೋಮೆಟ್ರಿಕ್ ಲಾಗಿನ್ / ಲಾಕ್",
        biometricSubtitle = "ಆ್ಯಪ್ ತೆರೆಯಲು ನಿಮ್ಮ ಫಿಂಗರ್‌ಪ್ರಿಂಟ್ ಬಳಸಿ",
        languageTitle = "ಭಾಷೆ ಸೆಟ್ಟಿಂಗ್"
    )
    "తెలుగు" -> SettingLabels(
        title = "సెట్టింగ్",
        notificationTitle = "నోటిఫికేషన్ సెట్టింగ్",
        mainNotification = "ప్రధాన నోటిఫికేషన్",
        marketNotification = "మార్కెట్ నోటిఫికేషన్",
        biometricTitle = "బయోమెట్రిక్ సెట్టింగ్",
        biometricRow = "బయోమెట్రిక్ లాగిన్ / లాక్",
        biometricSubtitle = "యాప్ తెరవడానికి మీ వేలిముద్రను ఉపయోగించండి",
        languageTitle = "భాష సెట్టింగ్"
    )
    "मराठी" -> SettingLabels(
        title = "सेटिंग",
        notificationTitle = "नोटिफिकेशन सेटिंग",
        mainNotification = "मुख्य नोटिफिकेशन",
        marketNotification = "मार्केट नोटिफिकेशन",
        biometricTitle = "बायोमेट्रिक सेटिंग",
        biometricRow = "बायोमेट्रिक लॉगिन / लॉक",
        biometricSubtitle = "अॅप उघडण्यासाठी तुमचे फिंगरप्रिंट वापरा",
        languageTitle = "भाषा सेटिंग"
    )
    "ગુજરાતી" -> SettingLabels(
        title = "સેટિંગ",
        notificationTitle = "નોટિફિકેશન સેટિંગ",
        mainNotification = "મુખ્ય નોટિફિકેશન",
        marketNotification = "માર્કેટ નોટિફિકેશન",
        biometricTitle = "બાયોમેટ્રિક સેટિંગ",
        biometricRow = "બાયોમેટ્રિક લોગિન / લૉક",
        biometricSubtitle = "ઍપ ખોલવા માટે તમારી ફિંગરપ્રિન્ટ વાપરો",
        languageTitle = "ભાષા સેટિંગ"
    )
    else -> SettingLabels(
        title = "Setting",
        notificationTitle = "Notification Setting",
        mainNotification = "Main Notification",
        marketNotification = "Market Notification",
        biometricTitle = "Biometric Setting",
        biometricRow = "Biometric login / lock",
        biometricSubtitle = "Use your fingerprint to open the app",
        languageTitle = "Language Settings"
    )
}

private fun sameLanguage(a: String, b: String): Boolean {
    fun norm(value: String) = value.trim().lowercase().replace("हिंदी", "हिन्दी")
    return norm(a) == norm(b)
}

/** "Setting" screen from the side menu. */
@Composable
fun MenuSettingScreen(
    dark: Boolean,
    onBack: () -> Unit,
    mainNotification: Boolean,
    marketNotification: Boolean,
    biometricEnabled: Boolean,
    language: String,
    onToggleMainNotification: (Boolean) -> Unit,
    onToggleMarketNotification: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    val labels = settingLabels(language)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_settings")
    ) {
        MenuTopBar(title = labels.title, icon = Icons.Outlined.Settings, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MenuCard(dark = dark) {
                MenuCardTitle(title = labels.notificationTitle, dark = dark, icon = Icons.Outlined.NotificationsNone)
                MenuToggleRow(
                    title = labels.mainNotification,
                    checked = mainNotification,
                    dark = dark,
                    onCheckedChange = onToggleMainNotification
                )
                MenuToggleRow(
                    title = labels.marketNotification,
                    checked = marketNotification,
                    dark = dark,
                    onCheckedChange = onToggleMarketNotification,
                    showDivider = false
                )
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = labels.biometricTitle, dark = dark, icon = Icons.Outlined.Fingerprint)
                MenuToggleRow(
                    title = labels.biometricRow,
                    subtitle = labels.biometricSubtitle,
                    checked = biometricEnabled,
                    dark = dark,
                    onCheckedChange = onToggleBiometric,
                    showDivider = false
                )
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = labels.languageTitle, dark = dark, icon = Icons.Outlined.Language)
                MenuLanguageOptions.forEachIndexed { index, option ->
                    val selected = sameLanguage(option, language)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(option) }
                            .padding(vertical = 10.dp)
                            .testTag("language_option_$option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (selected) MenuBase else menuHairline(dark)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = InterFontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = menuInk(dark)
                        )
                    }
                    if (index != MenuLanguageOptions.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(menuHairline(dark))
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MenuToggleRow(
    title: String,
    checked: Boolean,
    dark: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    showDivider: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = menuInk(dark)
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp
                    ),
                    color = menuMuted(dark)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MenuBase,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (dark) HomeNavyLight else HomeOutline,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
    if (showDivider) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(menuHairline(dark))
        )
    }
}

/** "Notifications" screen from the side menu. */
@Composable
fun NotificationsMenuScreen(
    notifications: List<NotificationItem>,
    isLoading: Boolean,
    dark: Boolean,
    onBack: () -> Unit,
    onOpenSupportChat: (String) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_notifications")
    ) {
        MenuTopBar(title = tr("Notifications"), icon = Icons.Outlined.NotificationsNone, onBack = onBack, dark = dark)

        if (isLoading && notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = if (dark) BrightGold else MenuBase, strokeWidth = 3.dp)
            }
        } else if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                RoyalEmptyState(
                    title = tr("No Notifications Yet"),
                    message = tr("We'll notify you as soon as there's something new to share."),
                    dark = dark
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .pageReveal(delayMillis = 70)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                notifications.forEach { item ->
                    MenuCard(
                        dark = dark,
                        modifier = if (item.threadId.isNotBlank()) {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenSupportChat(item.threadId) }
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.HomeIconGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = trServer(item.title),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = menuInk(dark)
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = trServer(item.description),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            ),
                            color = menuMuted(dark)
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = "${item.dateLabel}  •  ${item.timeLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp
                            ),
                            color = menuMuted(dark)
                        )
                        if (item.threadId.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = tr("Tap to open chat"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = if (dark) BrightGold else HomeNavyLight
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

