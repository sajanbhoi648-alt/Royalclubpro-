package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** True while the user has dark mode switched on. Screens read this to pick dark colors. */
val LocalDarkMode = staticCompositionLocalOf { false }

val DarkCanvasBrush = Brush.verticalGradient(listOf(Color(0xFF141A2A), Color(0xFF0D1226)))
val DarkCanvasColor = Color(0xFF141A2A)
val DarkCardColor = Color(0xFF1E2740)
val DarkCardAlt = Color(0xFF232C49)
val DarkBorderColor = Color(0xFF33405F)
val DarkDivider = Color(0xFF2E3A59)
val DarkInk = Color.White
val DarkMutedInk = Color(0xFFB9C2D8)
