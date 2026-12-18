package com.example.ui.screens.menu

import com.example.ui.components.cinematicBackground
import com.example.ui.components.cinematicHeaderBar
import com.example.ui.components.pageReveal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.DarkCanvasBrush
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldDeep
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeIconGradientMuted
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeNavyDeep
import com.example.ui.theme.HomeNavyLight
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachBottom
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

// Side-menu screens read the Home theme only, so every page matches Home.
val MenuBase = HomeBrandMid
val MenuBaseDeep = HomeBrandDeep
val MenuBaseMid = HomeBrandMid
val MenuAccentRed = HomeClosedRed

// Getter, not a stored value: the peach brush must follow the current theme on every draw.
val MenuHeaderBrush: Brush get() = HomePeachWash

fun menuCanvas(dark: Boolean): Color = if (dark) HomeNavyDeep else HomePeachTop

/** Dark mode uses the animated cinematic backdrop; light mode keeps the peach canvas. */
@Composable
fun Modifier.menuCanvasBg(dark: Boolean): Modifier =
    if (dark) cinematicBackground() else background(menuCanvas(dark))
fun menuSurface(dark: Boolean): Color = if (dark) HomeNavyLight else Color.White
fun menuInk(dark: Boolean): Color = if (dark) Color.White else HomeInk
fun menuMuted(dark: Boolean): Color = if (dark) Color(0xFFB9C2D8) else HomeMutedInk
fun menuHairline(dark: Boolean): Color = if (dark) HomeNavyLight else HomeOutline
fun menuSoftFill(dark: Boolean): Color = if (dark) HomeNavyLight else HomePeachTop
fun menuAccent(dark: Boolean): Color = if (dark) BrightGold else MenuBase

/**
 * Same header shape as the Home screen top bar: one deep navy card with a gold
 * border, a gold-ringed crest, the gold brand title and a gold back box.
 */
@Composable
fun MenuTopBar(
    title: String,
    icon: ImageVector,
    onBack: () -> Unit,
    dark: Boolean,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val goldBrush = Brush.linearGradient(listOf(HomeGoldLight, HomeGold, HomeGoldDeep))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pageReveal(slideDp = -10, durationMillis = 340)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("menu_top_bar"),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2A3554),
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3B4A72), Color(0xFF2A3554), Color(0xFF1A2238))
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 7.dp, end = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(HomeGoldLight.copy(alpha = 0.5f), HomeGold.copy(alpha = 0.26f))
                                )
                            )
                            .border(1.dp, HomeGold.copy(alpha = 0.85f), RoundedCornerShape(11.dp))
                            .clickable(onClick = onBack)
                            .testTag("top_bar_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = com.example.ui.i18n.tr("Back"),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    // Page-related icon in the gold ring (same ring as the Home crest).
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(goldBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(25.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = HomeBrandMid,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = com.example.ui.i18n.tr(title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 0.4.sp,
                            brush = goldBrush
                        ),
                        color = HomeGoldLight,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    trailing()
                }
            }
        }
    }
}

/** Home-style white card: rounded corners, warm outline, soft shadow. */
@Composable
fun MenuCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = menuSurface(dark),
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.14f) else HomeOutline),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            content = content
        )
    }
}

/** Card title with an optional round purple gradient icon, like the Home cards. */
@Composable
fun MenuCardTitle(title: String, dark: Boolean, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(HomeIconGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = com.example.ui.i18n.tr(title),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            ),
            color = menuInk(dark)
        )
    }
}

/** Round purple gradient badge that shows a step number, like Home icon buttons. */
@Composable
fun MenuGradientBadge(text: String, size: Int = 28) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(HomeIconGradient),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size / 2.2).sp
            ),
            color = Color.White
        )
    }
}

/** Label on the left, value on the right. */
@Composable
fun MenuInfoRow(
    label: String,
    value: String,
    dark: Boolean,
    divider: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = com.example.ui.i18n.tr(label),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = menuMuted(dark),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.ifBlank { com.example.ui.i18n.tr("Not set") },
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            ),
            color = menuInk(dark),
            textAlign = TextAlign.End
        )
    }
    if (divider) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(menuHairline(dark))
        )
    }
}

/** Four (or more) numeric MPIN boxes with one hidden text field behind them. */
@Composable
fun MenuPinBoxes(
    value: String,
    length: Int,
    dark: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false
) {
    val focusRequester = androidx.compose.runtime.remember { FocusRequester() }
    // Only the first box of a form takes focus, so two pin rows never fight for the keypad.
    androidx.compose.runtime.LaunchedEffect(autoFocus) {
        if (autoFocus) runCatching { focusRequester.requestFocus() }
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(length) { index ->
                val filled = index < value.length
                // Empty rows stay calm; only a typing row or the auto-focused row shows the cursor box.
                val active = index == value.length && (value.isNotEmpty() || autoFocus)
                val focusColor = if (dark) BrightGold else HomeBrandMid
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                filled -> if (dark) Color(0xFF232C49) else Color(0xFFFFF7EE)
                                active -> focusColor.copy(alpha = 0.08f)
                                else -> menuSurface(dark)
                            }
                        )
                        .border(
                            width = if (filled || active) 1.9.dp else 1.2.dp,
                            color = if (filled || active) focusColor else menuHairline(dark),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (filled) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(focusColor)
                        )
                    } else if (active) {
                        Box(
                            modifier = Modifier
                                .size(width = 2.dp, height = 22.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(focusColor.copy(alpha = 0.7f))
                        )
                    }
                }
            }
        }
        // Hidden field on top: a tap anywhere on the boxes opens the number keypad.
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(length)
                if (digits != value) onValueChange(digits)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
        )
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
fun MenuFieldLabel(text: String, dark: Boolean) {
    Text(
        text = com.example.ui.i18n.tr(text),
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        ),
        color = menuMuted(dark),
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

/** Full-width base-colour action button. */
@Composable
fun MenuPrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(
                elevation = if (enabled) 3.dp else 0.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color(0xFF8E1C8C),
                spotColor = Color(0xFF8E1C8C)
            )
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) HomeActionGradient else HomeIconGradientMuted)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    letterSpacing = 0.6.sp
                ),
                color = Color.White
            )
        }
    }
}

/** Scrollable page body for a menu screen. */
@Composable
fun MenuPageBody(
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/** Simple white/dark list row used by the menu screens. */
@Composable
fun MenuActionRow(
    title: String,
    subtitle: String? = null,
    dark: Boolean,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = com.example.ui.i18n.tr(title),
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
                    text = com.example.ui.i18n.tr(subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp
                    ),
                    color = menuMuted(dark)
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun MenuEmptyNote(text: String, dark: Boolean) {
    Text(
        text = com.example.ui.i18n.tr(text),
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            lineHeight = 19.sp
        ),
        color = menuMuted(dark),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    )
}

@Suppress("unused")
private val unusedPinWidth = 0.dp
