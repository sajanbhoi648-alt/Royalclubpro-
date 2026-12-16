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

val DarkCanvasBrush = Brush.verticalGradient(listOf(Color(0xFF141A2A), Color(0xFF0D1226)))
val DarkCanvasColor = Color(0xFF141A2A)
val DarkCardColor = Color(0xFF1E2740)
val DarkCardAlt = Color(0xFF232C49)
val DarkBorderColor = Color(0xFF33405F)
val DarkDivider = Color(0xFF2E3A59)
val DarkInk = Color.White
val DarkMutedInk = Color(0xFFB9C2D8)
