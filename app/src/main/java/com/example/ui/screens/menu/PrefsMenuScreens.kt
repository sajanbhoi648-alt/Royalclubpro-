package com.example.ui.screens.menu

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
import androidx.compose.material.icons.outlined.NotificationsNone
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
import com.example.ui.components.RoyalEmptyState
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

private val MenuLanguageOptions = listOf("English", "हिंदी", "ಕನ್ನಡ", "తెలుగు", "मराठी", "ગુજરાતી")

/** "Setting" screen from the side menu. */
@Composable
fun MenuSettingScreen(
    dark: Boolean,
    onBack: () -> Unit,
    mainNotification: Boolean,
    marketNotification: Boolean,
    starlineNotification: Boolean,
    jackpotNotification: Boolean,
    biometricEnabled: Boolean,
    language: String,
    onToggleMainNotification: (Boolean) -> Unit,
    onToggleMarketNotification: (Boolean) -> Unit,
    onToggleStarlineNotification: (Boolean) -> Unit,
    onToggleJackpotNotification: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(menuCanvas(dark))
            .testTag("screen_settings")
    ) {
        MenuTopBar(title = "Setting", onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MenuCard(dark = dark) {
                MenuCardTitle(title = "Notification Setting", dark = dark)
                MenuToggleRow(
                    title = "Main Notification",
                    checked = mainNotification,
                    dark = dark,
                    onCheckedChange = onToggleMainNotification
                )
                MenuToggleRow(
                    title = "Market Notification",
                    checked = marketNotification,
                    dark = dark,
                    onCheckedChange = onToggleMarketNotification
                )
                MenuToggleRow(
                    title = "Starline Notification",
                    checked = starlineNotification,
                    dark = dark,
                    onCheckedChange = onToggleStarlineNotification
                )
                MenuToggleRow(
                    title = "Jackpot Notification",
                    checked = jackpotNotification,
                    dark = dark,
                    onCheckedChange = onToggleJackpotNotification,
                    showDivider = false
                )
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = "Biometric Setting", dark = dark)
                MenuToggleRow(
                    title = "Biometric login / lock",
                    subtitle = "Use your fingerprint to open the app",
                    checked = biometricEnabled,
                    dark = dark,
                    onCheckedChange = onToggleBiometric,
                    showDivider = false
                )
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = "Language Settings", dark = dark)
                MenuLanguageOptions.forEachIndexed { index, option ->
                    val selected = option == language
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
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
                    fontWeight = FontWeight.Medium,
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
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(menuCanvas(dark))
            .testTag("screen_notifications")
    ) {
        MenuTopBar(title = "Notifications", onBack = onBack, dark = dark)

        if (isLoading && notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MenuBase, strokeWidth = 3.dp)
            }
        } else if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                RoyalEmptyState(
                    title = "No Notifications Yet",
                    message = "We'll notify you as soon as there's something new to share.",
                    dark = dark
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                notifications.forEach { item ->
                    MenuCard(dark = dark) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = menuInk(dark)
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = item.description,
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
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

