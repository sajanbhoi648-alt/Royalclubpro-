package com.example.ui.screens.menu

import com.example.ui.components.cinematicBackground
import com.example.ui.components.cinematicHeaderBar
import com.example.ui.components.pageReveal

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

/** Base-colour page header with a back arrow and a centred title. */
@Composable
fun MenuTopBar(
    title: String,
    onBack: () -> Unit,
    dark: Boolean,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pageReveal(slideDp = -10, durationMillis = 340)
            .then(
                if (dark) Modifier.cinematicHeaderBar(true)
                else Modifier.background(Brush.verticalGradient(listOf(HomePeachTop, HomePeachBottom)))
            )
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.example.ui.components.RoyalBackButton(onClick = onBack)
        Spacer(Modifier.width(4.dp))
        com.example.ui.components.RcpLogoBadge(size = 30.dp)
        Text(
            text = com.example.ui.i18n.tr(title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MontserratFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            ),
            color = menuInk(dark),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        )
        trailing()
    }
}

/** Clean white section card on the menu canvas. */
@Composable
fun MenuCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = menuSurface(dark),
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

@Composable
fun MenuCardTitle(title: String, dark: Boolean) {
    Text(
        text = com.example.ui.i18n.tr(title),
        style = MaterialTheme.typography.titleSmall.copy(
            fontFamily = MontserratFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        ),
        color = if (dark) BrightGold else HomeBrandMid,
        modifier = Modifier.padding(bottom = 6.dp)
    )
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
    modifier: Modifier = Modifier
) {
    val focusRequester = androidx.compose.runtime.remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(length) { index ->
                val filled = index < value.length
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(menuSurface(dark))
                        .border(
                            width = 1.4.dp,
                            color = if (filled) MenuBase else menuHairline(dark),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filled) "•" else "",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = menuInk(dark)
                    )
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) HomeActionGradient else HomeIconGradientMuted)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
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
