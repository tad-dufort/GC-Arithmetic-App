package com.example.arithmeticapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand colours, taken from the app icon
val LilacBrand = Color(0xFFD4C4F7)
val VioletBrand = Color(0xFF3B2478)

// ---------- Light ----------
val LightLilacColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF5E43A8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = LilacBrand,
    onPrimaryContainer = VioletBrand,

    secondary = Color(0xFF635B77),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9DFFA),
    onSecondaryContainer = Color(0xFF1F182F),

    tertiary = Color(0xFF7A4F6D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EE),
    onTertiaryContainer = Color(0xFF2E1127),

    background = Color(0xFFFDF8FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFDF8FF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F2FB),
    surfaceContainer = Color(0xFFF2ECF6),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0EA),

    outline = Color(0xFF7A757F),
    outlineVariant = Color(0xFFCAC4CF),

    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

// ---------- Dark ----------
val DarkLilacColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFCFBFFF),
    onPrimary = Color(0xFF34187F),
    primaryContainer = Color(0xFF4A3790),
    onPrimaryContainer = LilacBrand,

    secondary = Color(0xFFCDC2DB),
    onSecondary = Color(0xFF342D41),
    secondaryContainer = Color(0xFF4B4358),
    onSecondaryContainer = Color(0xFFE9DFFA),

    tertiary = Color(0xFFE9B9D6),
    onTertiary = Color(0xFF46263A),
    tertiaryContainer = Color(0xFF5F3C52),
    onTertiaryContainer = Color(0xFFFFD8EE),

    background = Color(0xFF141318),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF141318),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF49454E),
    onSurfaceVariant = Color(0xFFCAC4CF),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B292F),
    surfaceContainerHighest = Color(0xFF36343A),

    outline = Color(0xFF948F99),
    outlineVariant = Color(0xFF49454E),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

// ---------- Feedback colours (correct / incorrect) ----------
val CorrectLight = Color(0xFF2E7D52)
val CorrectDark = Color(0xFF7FD9A4)
val IncorrectLight = Color(0xFFBA1A1A)
val IncorrectDark = Color(0xFFFFB4AB)