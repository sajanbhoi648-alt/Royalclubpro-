package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val RoyalLightColorScheme = lightColorScheme(
    primary = PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = PurpleContainer,
    onPrimaryContainer = OnPurpleContainer,
    secondary = VioletGradientStart,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = RoyalGold,
    onTertiary = Color.White,
    tertiaryContainer = BrightGold,
    onTertiaryContainer = MainText,
    background = MainBackground,
    onBackground = MainText,
    surface = CardBackground,
    onSurface = MainText,
    surfaceVariant = SoftBackground,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = CardBackground,
    surfaceContainerLow = HeaderPeach,
    surfaceContainer = SoftBackground,
    surfaceContainerHigh = TickerPeach,
    surfaceContainerHighest = PurpleContainer,
    outline = WarmOutline,
    outlineVariant = WarmDivider,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainer,
    onErrorContainer = RoseError
)

// Softer, larger geometry reads as a modern product surface instead of a boxy legacy grid.
val RoyalShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RoyalClubProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalLightColorScheme,
        typography = RoyalTypography,
        shapes = RoyalShapes
    ) {
        // Every text and number in the app is bold by default.
        CompositionLocalProvider(
            LocalTextStyle provides RoyalTypography.bodyMedium.copy(
                fontWeight = FontWeight.Bold
            )
        ) {
            content()
        }
    }
}
