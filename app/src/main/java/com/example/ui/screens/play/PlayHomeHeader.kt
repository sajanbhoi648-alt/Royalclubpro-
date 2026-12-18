package com.example.ui.screens.play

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldDeep
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RobotoFontFamily

private val PlayHeaderNavy = listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))

/**
 * Home-style navy-gold header used on the Play and Bid screens.
 * Gold outline back button, optional PLAY badge, gold title, wallet pill and bell.
 */
@Composable
internal fun PlayHomeHeader(
    title: String,
    walletDisplay: String,
    onBack: () -> Unit,
    onWalletClick: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    unreadCount: Int = 0
) {
    val goldBrush = Brush.linearGradient(listOf(HomeGoldLight, HomeGold, HomeGoldDeep))
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF2A3554),
            shadowElevation = 6.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, HomeGold.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(PlayHeaderNavy))
                    .padding(start = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(12.dp), ambientColor = HomeGold, spotColor = HomeGold)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(HomeGoldLight.copy(alpha = 0.5f), HomeGold.copy(alpha = 0.26f))
                            )
                        )
                        .border(1.dp, HomeGold.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
                        .clickable(onClick = onBack)
                        .testTag("play_header_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Back"),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))

                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(HomeIconGradient)
                            .border(1.dp, HomeGoldLight.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tr(badgeText).uppercase(),
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(title).uppercase(),
                        style = TextStyle(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = if (badgeText.isNullOrBlank()) 14.5.sp else 13.5.sp,
                            letterSpacing = 0.5.sp,
                            brush = goldBrush
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = tr(subtitle).uppercase(),
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = HomeGoldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(5.dp))

                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(9.dp))
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, HomeGold.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onWalletClick)
                        .padding(horizontal = 8.dp)
                        .testTag("header_wallet_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = tr("Wallet"),
                        tint = HomeGoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = walletDisplay,
                        style = TextStyle(
                            fontFamily = RobotoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNotificationClick)
                        .testTag("header_notification_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = tr("Notifications"),
                        tint = HomeGoldLight,
                        modifier = Modifier.size(21.dp)
                    )
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 4.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                        )
                    }
                }
            }
        }
    }
}
