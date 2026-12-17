package com.ecest.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ecest.app.data.model.ThemeMode

@Immutable
data class ECestColors(
    val isDark: Boolean,
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val cardBg: Color,
    val surfaceMuted: Color,
    val headerBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val border: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val infoSoft: Color
)

private val LightECestColors = ECestColors(
    isDark = false,
    primary = ECestPrimary,
    secondary = ECestSecondary,
    background = ECestSurface,
    cardBg = ECestCardBg,
    surfaceMuted = ECestSurface,
    headerBg = ECestPrimary,
    textPrimary = ECestTextPrimary,
    textSecondary = ECestTextSecondary,
    accent = ECestAccent,
    accentSoft = ECestAccentSoft,
    border = ECestBorder,
    success = ECestSuccess,
    successSoft = ECestSuccessSoft,
    danger = ECestDanger,
    dangerSoft = ECestDangerSoft,
    infoSoft = ECestInfoSoft
)

private val DarkECestColors = ECestColors(
    isDark = true,
    primary = ECestDarkPrimary,
    secondary = ECestDarkSecondary,
    background = ECestDarkBackground,
    cardBg = ECestDarkCardBg,
    surfaceMuted = Color(0xFF101827),
    headerBg = ECestDarkHeaderBg,
    textPrimary = ECestDarkTextPrimary,
    textSecondary = ECestDarkTextSecondary,
    accent = ECestDarkAccent,
    accentSoft = ECestDarkAccentSoft,
    border = ECestDarkBorder,
    success = ECestDarkSuccess,
    successSoft = ECestDarkSuccessSoft,
    danger = ECestDarkDanger,
    dangerSoft = ECestDarkDangerSoft,
    infoSoft = ECestDarkInfoSoft
)

val LocalECestColors = staticCompositionLocalOf { LightECestColors }

val ECestThemeColors: ECestColors
    @Composable
    @ReadOnlyComposable
    get() = LocalECestColors.current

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

private val ECestDarkColorScheme = darkColorScheme(
    primary = ECestDarkPrimary,
    onPrimary = Color(0xFF071326),
    primaryContainer = ECestDarkInfoSoft,
    onPrimaryContainer = ECestDarkTextPrimary,
    secondary = ECestDarkSecondary,
    onSecondary = Color.White,
    tertiary = ECestDarkAccent,
    onTertiary = Color(0xFF1E1302),
    background = ECestDarkBackground,
    onBackground = ECestDarkTextPrimary,
    surface = ECestDarkCardBg,
    onSurface = ECestDarkTextPrimary,
    surfaceVariant = Color(0xFF101827),
    onSurfaceVariant = ECestDarkTextSecondary,
    outline = ECestDarkBorder,
    error = ECestDarkDanger,
    onError = Color(0xFF28080B)
)

@Composable
fun ECestTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ECestDarkColorScheme else ECestLightColorScheme
    val extendedColors = if (isDark) DarkECestColors else LightECestColors

    CompositionLocalProvider(LocalECestColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ECestTypography,
            content = content
        )
    }
}
