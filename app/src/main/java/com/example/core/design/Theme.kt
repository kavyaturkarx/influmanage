package com.example.core.design

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

@Immutable
data class InflumanageExtendedColors(
    val champagneGold: Color,
    val mutedGold: Color,
    val goldTint: Color,
    val secondarySurface: Color,
    val mutedText: Color,
    val border: Color,
    val charcoal: Color,
    val onCharcoal: Color,
    val success: Color,
    val warning: Color,
    val error: Color
)

private val LightExtendedColors = InflumanageExtendedColors(
    champagneGold = ChampagneGold,
    mutedGold = MutedGold,
    goldTint = LightGoldTint,
    secondarySurface = LightSecondarySurface,
    mutedText = LightMutedText,
    border = LightBorder,
    charcoal = LightPrimaryCharcoal,
    onCharcoal = LightPrimarySurface,
    success = LightSuccess,
    warning = LightWarning,
    error = LightError
)

private val DarkExtendedColors = InflumanageExtendedColors(
    champagneGold = ChampagneGold,
    mutedGold = MutedGold,
    goldTint = DarkGoldTint,
    secondarySurface = DarkSecondarySurface,
    mutedText = DarkMutedText,
    border = DarkBorder,
    charcoal = DarkPrimaryText,
    onCharcoal = DarkPrimaryCharcoal,
    success = DarkSuccess,
    warning = DarkWarning,
    error = DarkError
)

val LocalInflumanageColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryCharcoal,
    onPrimary = LightPrimarySurface,
    primaryContainer = LightGoldTint,
    onPrimaryContainer = LightPrimaryText,
    secondary = ChampagneGold,
    onSecondary = LightPrimarySurface,
    secondaryContainer = LightSecondarySurface,
    onSecondaryContainer = LightPrimaryText,
    tertiary = MutedGold,
    onTertiary = LightPrimaryText,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightPrimarySurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightError,
    onError = LightPrimarySurface
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryText,
    onPrimary = DarkPrimaryCharcoal,
    primaryContainer = DarkGoldTint,
    onPrimaryContainer = DarkPrimaryText,
    secondary = ChampagneGold,
    onSecondary = DarkPrimaryCharcoal,
    secondaryContainer = DarkSecondarySurface,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = MutedGold,
    onTertiary = DarkPrimaryCharcoal,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkPrimarySurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkError,
    onError = DarkPrimaryCharcoal
)

val InflumanageShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

object InflumanageThemeTokens {
    val colors: InflumanageExtendedColors
        @Composable
        get() = LocalInflumanageColors.current
}

@Composable
fun InflumanageTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalInflumanageColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = InflumanageTypography,
            shapes = InflumanageShapes,
            content = content
        )
    }
}
