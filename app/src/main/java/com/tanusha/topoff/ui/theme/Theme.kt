package com.tanusha.topoff.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = Navy900,
    secondary = Mint,
    tertiary = Coral,
    background = Navy900,
    onBackground = Cloud,
    surface = Navy800,
    onSurface = Cloud,
    surfaceVariant = Navy700,
    onSurfaceVariant = Slate
)

private val LightColorScheme = lightColorScheme(
    primary = Amber,
    onPrimary = Navy900,
    secondary = Mint,
    tertiary = Coral,
    background = Cloud,
    onBackground = Navy900,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = Navy900,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Navy700
)

@Composable
fun TopoffTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
