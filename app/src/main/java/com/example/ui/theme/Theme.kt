package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RoyalLightColorScheme = lightColorScheme(
    primary = PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = PurpleContainer,
    onPrimaryContainer = OnPurpleContainer,
    secondary = MagentaAccent,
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

val RoyalShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoyalClubProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalLightColorScheme,
        typography = RoyalTypography,
        shapes = RoyalShapes,
        content = content
    )
}
