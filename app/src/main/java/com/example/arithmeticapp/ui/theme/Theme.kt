package com.example.arithmeticapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Colours Material 3 doesn't provide. Read them via MaterialTheme.extendedColors. */
@Immutable
data class ExtendedColors(
    val correct: Color,
    val incorrect: Color,
)

private val LightExtendedColors = ExtendedColors(
    correct = CorrectLight,
    incorrect = IncorrectLight,
)

private val DarkExtendedColors = ExtendedColors(
    correct = CorrectDark,
    incorrect = IncorrectDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

@Composable
fun ArithmeticAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Material You: uses the wallpaper-derived palette on Android 12+ (API 31+).
    // Set to false to always use the lilac scheme.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkLilacColors
        else -> LightLilacColors
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}