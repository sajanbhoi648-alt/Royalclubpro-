package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** True while the user has dark mode switched on. Screens read this to pick dark colors. */
val LocalDarkMode = staticCompositionLocalOf { false }

/**
 * App-wide dark flag. Colour tokens in Color.kt read this, so every screen that
 * uses a theme token switches to its dark colour at once.
 */
object RoyalThemeMode {
    var dark: Boolean by mutableStateOf(false)
}

/** Picks the dark colour when dark mode is on, otherwise the light one. */
fun dk(light: Color, dark: Color): Color = if (RoyalThemeMode.dark) dark else light

val DarkCanvasBrush = Brush.verticalGradient(
    0.0f to Color(0xFF050814),
    0.30f to Color(0xFF0B1230),
    0.62f to Color(0xFF161244),
    0.86f to Color(0xFF261048),
    1.0f to Color(0xFF0A081C)
)
val DarkCanvasColor = Color(0xFF070B18)
val DarkCardColor = Color(0xFF1E2740)
val DarkCardAlt = Color(0xFF232C49)
val DarkBorderColor = Color(0xFF33405F)
val DarkDivider = Color(0xFF2E3A59)
val DarkInk = Color.White
val DarkMutedInk = Color(0xFFB9C2D8)
