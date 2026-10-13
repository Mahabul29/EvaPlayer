package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default EvaPlayer Theme Colors
val GreenAccent = Color(0xFF2F80FF)
val GreenAccentDark = Color(0xFF1B5FD1)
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
        "green" -> AccentGreen
        "purple" -> AccentPurple
        "blue" -> AccentBlue
        "red" -> AccentRed
        "orange" -> AccentOrange
        "pink" -> AccentPink
        else -> AccentBlue
    }
}

