package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NyayaLightColorScheme = lightColorScheme(
    primary = NyayaNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3ECFA),
    onPrimaryContainer = NyayaNavyDeep,
    secondary = NyayaGold,
    onSecondary = NyayaNavyDeep,
    secondaryContainer = NyayaGoldLight,
    onSecondaryContainer = Color(0xFF4A3506),
    tertiary = NyayaNavySoft,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = NyayaNavyDeep,
    background = NyayaIvory,
    onBackground = NyayaCharcoal,
    surface = NyayaWhite,
    onSurface = NyayaCharcoal,
    surfaceVariant = NyayaSurfaceSoft,
    onSurfaceVariant = NyayaSlate,
    outline = NyayaBorderLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = NyayaError,
    onError = Color.White,
    errorContainer = NyayaErrorContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val NyayaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9EC0F7),
    onPrimary = NyayaNavyDeep,
    primaryContainer = NyayaNavySoft,
    onPrimaryContainer = Color(0xFFE3ECFC),
    secondary = NyayaGoldBright,
    onSecondary = NyayaNavyDeep,
    secondaryContainer = Color(0xFF4A3811),
    onSecondaryContainer = NyayaGoldLight,
    tertiary = Color(0xFF93C5FD),
    onTertiary = NyayaNavyDeep,
    tertiaryContainer = Color(0xFF1E3252),
    onTertiaryContainer = NyayaDarkText,
    background = NyayaDarkBg,
    onBackground = NyayaDarkText,
    surface = NyayaDarkSurface,
    onSurface = NyayaDarkText,
    surfaceVariant = NyayaDarkSurfaceHigh,
    onSurfaceVariant = NyayaDarkTextMuted,
    outline = NyayaDarkBorder,
    outlineVariant = Color(0xFF1B2B47),
    error = NyayaErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = NyayaErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val NyayaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemePreference {
    LIGHT,
    DARK,
    SYSTEM
}

@Composable
fun NyayaTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) NyayaDarkColorScheme else NyayaLightColorScheme,
        typography = NyayaTypography,
        shapes = NyayaShapes,
        content = content
    )
}
