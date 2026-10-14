package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Live accent colour. EvaPlayerTheme updates it whenever the user picks a new accent in Settings.
 * Because it is Compose snapshot state, every composable that reads [GreenAccent] recomposes
 * automatically, so the old hard-coded blue is replaced everywhere without touching call sites.
 */
object AccentState {
    var color: Color by mutableStateOf(Color(0xFF2F80FF))
    var colorDark: Color by mutableStateOf(Color(0xFF1B5FD1))
}

// Default EvaPlayer Theme Colors
/** Name kept for compatibility; this now returns the accent the user chose (see [AccentState]). */
val GreenAccent: Color get() = AccentState.color
val GreenAccentDark: Color get() = AccentState.colorDark
val DarkBackground = Color(0xFF0F1117)
val DarkSurface = Color(0xFF161922)
val DarkSurfaceContainer = Color(0xFF1E222D)
val DarkSurfaceElevated = Color(0xFF282D3A)
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF121212)

// Text Colors
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF9BA3B4)
val TextTertiary = Color(0xFF757575)

// Divider / Border
val DividerDark = Color(0xFF2B3040)
val ProgressTrackDark = Color(0xFF343B4D)

// Accent Palette Options for Settings
val AccentWhite = Color(0xFFFFFFFF)
val AccentGreen = Color(0xFF00E676)
val AccentPurple = Color(0xFFB388FF)
val AccentBlue = Color(0xFF2F80FF)
val AccentRed = Color(0xFFFF5252)
val AccentOrange = Color(0xFFFF9100)
val AccentPink = Color(0xFFFF4081)

fun getAccentColor(name: String): Color {
    return when (name.lowercase()) {
        "white" -> AccentWhite
        "green" -> AccentGreen
        "purple" -> AccentPurple
        "blue" -> AccentBlue
        "red" -> AccentRed
        "orange" -> AccentOrange
        "pink" -> AccentPink
        else -> AccentBlue
    }
}

