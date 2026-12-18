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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.MemberProfile
import com.example.ui.theme.HomeBrandMid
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
                MenuInfoRow(label = tr("First name"), value = firstName, dark = dark)
                MenuInfoRow(label = tr("Last name"), value = lastName, dark = dark)
                MenuInfoRow(label = tr("Language"), value = language, dark = dark, divider = false)
            }

            MenuCard(dark = dark) {
                MenuCardTitle(title = tr("Account & Address Details"), dark = dark, icon = Icons.Outlined.LocationOn)
                MenuInfoRow(label = tr("PIN Code"), value = "", dark = dark)
                MenuInfoRow(label = tr("State"), value = "", dark = dark)
                MenuInfoRow(label = tr("City"), value = "", dark = dark, divider = false)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** "Change MPIN": old 4 digits, new 4 digits, then SAVE. */
@Composable
fun ChangeMpinMenuScreen(
    dark: Boolean,
    onBack: () -> Unit,
    onSave: (oldMpin: String, newMpin: String) -> Unit
) {
    var oldMpin by remember { mutableStateOf("") }
    var newMpin by remember { mutableStateOf("") }
    val canSave = oldMpin.length == 4 && newMpin.length == 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_change_mpin")
    ) {
        MenuTopBar(title = tr("Change MPIN"), icon = Icons.Outlined.VpnKey, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuFieldLabel(text = tr("Old MPIN"), dark = dark)
            MenuPinBoxes(
                value = oldMpin,
                length = 4,
                dark = dark,
                onValueChange = { oldMpin = it }
            )
            Spacer(Modifier.height(10.dp))
            MenuFieldLabel(text = tr("New MPIN"), dark = dark)
            MenuPinBoxes(
                value = newMpin,
                length = 4,
                dark = dark,
                onValueChange = { newMpin = it }
            )
            Spacer(Modifier.height(18.dp))
            MenuPrimaryButton(
                text = tr("SAVE"),
                enabled = canSave,
                onClick = {
                    // Clear the boxes at once so a double tap cannot send twice.
                    val old = oldMpin
                    val new = newMpin
                    oldMpin = ""
                    newMpin = ""
                    onSave(old, new)
                }
            )
        }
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
