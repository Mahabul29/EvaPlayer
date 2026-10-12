package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default EvaPlayer Theme Colors
val GreenAccent = Color(0xFFFFFFFF)
val GreenAccentDark = Color(0xFFE0E0E0)
val DarkBackground = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkSurfaceContainer = Color(0xFF252525)
val DarkSurfaceElevated = Color(0xFF2C2C2C)
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF121212)

// Text Colors
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFB0B0B0)
val TextTertiary = Color(0xFF757575)

// Divider / Border
val DividerDark = Color(0xFF2C2C2C)
val ProgressTrackDark = Color(0xFF383838)

// Accent Palette Options for Settings
val AccentWhite = Color(0xFFFFFFFF)
val AccentGreen = Color(0xFF00E676)
val AccentPurple = Color(0xFFB388FF)
val AccentBlue = Color(0xFF448AFF)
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
        else -> AccentWhite
    }
}
