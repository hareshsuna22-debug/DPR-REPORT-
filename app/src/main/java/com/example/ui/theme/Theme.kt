package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = IndustrialAmber,
    secondary = IndustrialNavy,
    tertiary = IndustrialGreen,
    background = IndustrialBg,
    surface = IndustrialPanel,
    onPrimary = Color(0xFF1A1305),
    onSecondary = Color.White,
    onBackground = IndustrialText,
    onSurface = IndustrialText,
    surfaceVariant = IndustrialPanel2,
    outline = IndustrialLine,
    error = IndustrialRed
)

private val LightColorScheme = lightColorScheme(
    primary = IndustrialAmber,
    secondary = IndustrialNavy,
    tertiary = IndustrialGreen,
    background = Color(0xFFF4F6F9),
    surface = Color.White,
    onPrimary = Color(0xFF1A1305),
    onSecondary = Color.White,
    onBackground = Color(0xFF12161D),
    onSurface = Color(0xFF12161D),
    surfaceVariant = Color(0xFFE9EDF2),
    outline = Color(0xFFD0D7DE),
    error = IndustrialRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // We enforce the beautiful industrial dark theme by default since it matches the original CSS style perfectly!
    val colors = if (darkTheme) DarkColorScheme else DarkColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}
