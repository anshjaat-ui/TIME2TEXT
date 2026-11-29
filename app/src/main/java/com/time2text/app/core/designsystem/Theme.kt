package com.time2text.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.time2text.app.domain.model.ThemePreference

private val PremiumLightColorScheme = lightColorScheme(
    primary = Time2TextColors.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Time2TextColors.PrimaryBlueSoft,
    onPrimaryContainer = Time2TextColors.DarkNavy,
    secondary = Time2TextColors.DarkNavy,
    onSecondary = Color.White,
    secondaryContainer = Time2TextColors.SurfaceMuted,
    onSecondaryContainer = Time2TextColors.PrimaryText,
    tertiary = Time2TextColors.Success,
    onTertiary = Color.White,
    tertiaryContainer = Time2TextColors.SuccessSoft,
    onTertiaryContainer = Time2TextColors.Success,
    background = Time2TextColors.AppBackground,
    onBackground = Time2TextColors.PrimaryText,
    surface = Time2TextColors.CardBackground,
    onSurface = Time2TextColors.PrimaryText,
    surfaceVariant = Time2TextColors.SurfaceMuted,
    onSurfaceVariant = Time2TextColors.SecondaryText,
    outline = Time2TextColors.Border,
    outlineVariant = Time2TextColors.Border,
    error = Time2TextColors.Error,
    onError = Color.White,
    errorContainer = Time2TextColors.ErrorSoft,
    onErrorContainer = Time2TextColors.Error
)

private val PremiumDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4A9AF0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A3A5C),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFF93B4D8),
    onSecondary = Color(0xFF0F1724),
    secondaryContainer = Time2TextColors.DarkSurfaceVariant,
    onSecondaryContainer = Time2TextColors.DarkPrimaryText,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF062E1F),
    tertiaryContainer = Color(0xFF0F3D2A),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = Time2TextColors.DarkBackground,
    onBackground = Time2TextColors.DarkPrimaryText,
    surface = Time2TextColors.DarkSurface,
    onSurface = Time2TextColors.DarkPrimaryText,
    surfaceVariant = Time2TextColors.DarkSurfaceVariant,
    onSurfaceVariant = Time2TextColors.DarkSecondaryText,
    outline = Time2TextColors.DarkBorder,
    outlineVariant = Time2TextColors.DarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4C1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

val Time2TextShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Time2TextTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) PremiumDarkColorScheme else PremiumLightColorScheme,
        typography = Time2TextTypography,
        shapes = Time2TextShapes,
        content = content
    )
}
