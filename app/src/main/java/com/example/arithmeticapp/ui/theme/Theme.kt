package com.example.arithmeticapp.ui.theme // change to your package

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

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

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
