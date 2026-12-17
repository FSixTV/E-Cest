package com.ecest.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ECestLightColorScheme = lightColorScheme(
    primary = ECestPrimary,
    onPrimary = Color.White,
    primaryContainer = ECestInfoSoft,
    onPrimaryContainer = ECestPrimary,
    secondary = ECestSecondary,
    onSecondary = Color.White,
    tertiary = ECestAccent,
    onTertiary = Color.White,
    background = ECestSurface,
    onBackground = ECestTextPrimary,
    surface = ECestCardBg,
    onSurface = ECestTextPrimary,
    surfaceVariant = ECestSurface,
    onSurfaceVariant = ECestTextSecondary,
    outline = ECestBorder,
    error = ECestDanger,
    onError = Color.White
)

@Composable
fun ECestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ECestLightColorScheme,
        typography = ECestTypography,
        content = content
    )
}
