package com.example.ui.screens.auth

import com.example.ui.components.cinematicBackground

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.ui.theme.HomePeachWash
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.dk
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.LocalDarkMode
import com.example.ui.i18n.tr

internal val AuthRed = Color(0xFFD40000)
internal val AuthPageWhite: Color get() = dk(Color(0xFFFFFFFF), DarkCardColor)
internal val AuthInputFill: Color get() = dk(Color(0xFFEDEDED), DarkCardAlt)
internal val AuthLabelGrey: Color get() = dk(Color(0xFF6B6B6B), DarkMutedInk)
internal val AuthInkGrey: Color get() = dk(Color(0xFF2F2F2F), Color.White)
internal val AuthTitleInk: Color get() = dk(PrimaryPurple, Color(0xFFC7D2FE))

/**
 * Plain white page used by Login, Sign-Up and Forget PIN, with vertical scroll
 * and centred content, as in the reference design.
 */
@Composable
internal fun AuthPage(verticalPadding: Int = 18, content: @Composable ColumnScope.() -> Unit) {
    AuthLightStatusBarIcons()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = verticalPadding.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}

/** App logo on a soft square, centred near the top of the auth screens. */
@Composable
internal fun AuthLogo(size: Int = 96) {
    Image(
        painter = painterResource(id = R.drawable.img_launcher_crest),
        contentDescription = tr("App logo"),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(14.dp))
    )
}

/** Page title with the short red bar on its left, as in the reference design. */
@Composable
internal fun AuthBarTitle(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(7.dp)
                .height(34.dp)
                .background(AuthRed)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = tr(title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = 0.5.sp
            ),
            color = dk(Color(0xFF5A5A5A), DarkMutedInk)
        )
    }
}

@Composable
internal fun AuthFieldLabel(text: String) {
    Text(
        text = tr(text),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        color = AuthLabelGrey,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp, start = 2.dp)
    )
}

/** Flat grey rounded input with the placeholder inside, no outline. */
@Composable
internal fun AuthInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingContent: (@Composable () -> Unit)? = null
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 15.sp,
            color = AuthInkGrey
        ),
        cursorBrush = SolidColor(AuthRed),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AuthInputFill)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = tr(placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = AuthLabelGrey,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                trailingContent?.invoke()
            }
        }
    )
}

/** Solid red full width action button. */
@Composable
internal fun AuthRedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AuthRed,
            contentColor = Color.White,
            disabledContainerColor = AuthRed.copy(alpha = 0.55f),
            disabledContentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Text(
                text = tr(text),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Centred plain text link used below the red button. */
@Composable
internal fun AuthTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = AuthInkGrey
) {
    Text(
        text = tr(text),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
internal fun AuthLightStatusBarIcons(forceLight: Boolean = false) {
    val view = LocalView.current
    val darkMode = LocalDarkMode.current
    DisposableEffect(view, darkMode, forceLight) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = forceLight || !darkMode
        onDispose {
            if (previous != null) {
                controller?.isAppearanceLightStatusBars = previous
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

/* ------------------------------------------------------------------------- */
/* Auth flow shared pieces (splash, phone login, OTP, MPIN)                   */
/* ------------------------------------------------------------------------- */

/** Top bar with a left back arrow and the centred logo + app name. */
@Composable
internal fun AuthBrandTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.example.ui.components.RoyalBackButton(
            onClick = onBack,
            testTag = "auth_back_button"
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_crest),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "ROYAL CLUB PRO",
                style = TextStyle(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 0.7.sp
                ),
                color = AuthTitleInk,
                maxLines = 1
            )
        }
        Spacer(Modifier.size(40.dp))
    }
}

/** Small India flag mark (saffron, white, green with the navy chakra ring). */
@Composable
internal fun IndiaFlagMark(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(width = 22.dp, height = 15.dp)
            .clip(RoundedCornerShape(2.dp))
    ) {
        val band = size.height / 3f
        drawRect(Color(0xFFFF9933), size = Size(size.width, band))
        drawRect(Color.White, topLeft = Offset(0f, band), size = Size(size.width, band))
        drawRect(Color(0xFF138808), topLeft = Offset(0f, band * 2f), size = Size(size.width, band))
        drawCircle(
            color = Color(0xFF000080),
            radius = band * 0.28f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 1f)
        )
    }
}

/**
 * Row of rounded PIN/OTP boxes backed by one invisible text field, so the
 * keyboard, paste and SMS autofill all keep working.
 */
@Composable
internal fun AuthCodeBoxes(
    value: String,
    length: Int,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    obscured: Boolean = false,
    isError: Boolean = false,
    testTag: String = "auth_code_boxes"
) {
    val focusRequester = remember { FocusRequester() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(length) { index ->
                val char = value.getOrNull(index)?.toString().orEmpty()
                val isNext = index == value.length
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = AuthInputFill,
                    border = BorderStroke(
                        width = if (isNext) 1.8.dp else 1.dp,
                        color = when {
                            isError && char.isNotEmpty() -> AuthRed
                            isNext -> AuthRed
                            else -> dk(Color(0xFFDCDCDC), DarkBorderColor)
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                char.isEmpty() -> ""
                                obscured -> "•"
                                else -> char
                            },
                            style = TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = AuthInkGrey
                        )
                    }
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = { next -> onValueChange(next.filter(Char::isDigit).take(length)) },
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .alpha(0.02f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp)
        )
    }
}
