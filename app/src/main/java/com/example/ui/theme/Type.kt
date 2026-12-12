package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.example.R

private val RoyalLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

// Android's native SansSerif ships real optical weight faces (400 Regular, 500 Medium,
// 600 SemiBold, 700 Bold, 900 Black), ensuring headings and Bold/Medium text render sharply
// instead of collapsing to a single 400 weight from single-file static TTFs.
val MontserratFontFamily: FontFamily = FontFamily.SansSerif

// Crisp UI sans-serif with full optical weight range and tabular numeral support
val InterFontFamily: FontFamily = FontFamily.SansSerif

// Flowing cursive script font exclusively for the brand banner tagline ("Welcome to Success")
val PacificoFontFamily = FontFamily(
    Font(R.font.pacifico, FontWeight.Normal)
)

// Crest emblem letter font exclusively for the stylized "R" inside the crown logo badge;
// declared at Normal weight so FontWeight.ExtraBold cleanly synthesizes bold stroke weight.
val RoyalCrestFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal)
)

val RoyalBalanceStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = "tnum",
    lineHeightStyle = RoyalLineHeightStyle
)

val RoyalNumericStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.15.sp,
    fontFeatureSettings = "tnum",
    lineHeightStyle = RoyalLineHeightStyle
)

val RoyalMarketTitleStyle = TextStyle(
    fontFamily = MontserratFontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 14.5.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.3.sp,
    lineHeightStyle = RoyalLineHeightStyle
)

val RoyalButtonTextStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 13.5.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.45.sp,
    lineHeightStyle = RoyalLineHeightStyle
)

// Small uppercase eyebrow label used above section titles and on hero cards.
val RoyalEyebrowStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 10.sp,
    lineHeight = 13.sp,
    letterSpacing = 1.4.sp,
    lineHeightStyle = RoyalLineHeightStyle
)

val RoyalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 29.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.6).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.15.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.35.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        lineHeightStyle = RoyalLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp,
        lineHeightStyle = RoyalLineHeightStyle
    )
)
