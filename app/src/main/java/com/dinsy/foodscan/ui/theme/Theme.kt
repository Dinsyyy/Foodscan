package com.dinsy.foodscan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CustomColors(
    val primary: Color,
    val primaryDark: Color,
    val primaryLight: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val allergen: Color,
    val allergenBg: Color,
    val allergenBorder: Color,
    val hazardous: Color,
    val hazardousBg: Color,
    val hazardousBorder: Color,
    val additive: Color,
    val additiveBg: Color,
    val additiveBorder: Color,
    val safe: Color,
    val safeBg: Color,
    val safeBorder: Color,
    val isDark: Boolean,
)

val LightCustomColors = CustomColors(
    primary = Forest,
    primaryDark = ForestDark,
    primaryLight = ForestLight,
    primaryContainer = SageContainer,
    secondary = Clay,
    secondaryContainer = ClayContainer,
    background = LightBg,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    allergen = RiskAllergen,
    allergenBg = RiskAllergenBg,
    allergenBorder = RiskAllergenBorder,
    hazardous = RiskHazardous,
    hazardousBg = RiskHazardousBg,
    hazardousBorder = RiskHazardousBorder,
    additive = RiskAdditive,
    additiveBg = RiskAdditiveBg,
    additiveBorder = RiskAdditiveBorder,
    safe = RiskSafe,
    safeBg = RiskSafeBg,
    safeBorder = RiskSafeBorder,
    isDark = false,
)

val DarkCustomColors = CustomColors(
    primary = DarkSafe,
    primaryDark = ForestLight,
    primaryLight = Color(0xFFA4E0C0),
    primaryContainer = Color(0xFF1C3A2A),
    secondary = Color(0xFFE3A075),
    secondaryContainer = Color(0xFF3A281D),
    background = DarkBg,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    allergen = DarkAllergen,
    allergenBg = DarkAllergenBg,
    allergenBorder = DarkAllergenBorder,
    hazardous = DarkHazardous,
    hazardousBg = DarkHazardousBg,
    hazardousBorder = DarkHazardousBorder,
    additive = DarkAdditive,
    additiveBg = DarkAdditiveBg,
    additiveBorder = DarkAdditiveBorder,
    safe = DarkSafe,
    safeBg = DarkSafeBg,
    safeBorder = DarkSafeBorder,
    isDark = true,
)

val LocalFoodScanColors = staticCompositionLocalOf { LightCustomColors }

object FoodScanTheme {
    val colors: CustomColors
        @Composable
        get() = LocalFoodScanColors.current
}

private val MaterialDarkColorScheme = darkColorScheme(
    primary = DarkSafe,
    onPrimary = Color(0xFF062014),
    primaryContainer = Color(0xFF1C3A2A),
    onPrimaryContainer = Color(0xFFA4E0C0),
    secondary = Color(0xFFE3A075),
    onSecondary = Color(0xFF2A160A),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
)

private val MaterialLightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = ForestDark,
    secondary = Clay,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
)

@Composable
fun FoodscanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val customColors = if (darkTheme) DarkCustomColors else LightCustomColors
    val materialScheme = if (darkTheme) MaterialDarkColorScheme else MaterialLightColorScheme

    CompositionLocalProvider(LocalFoodScanColors provides customColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = Typography,
            content = content
        )
    }
}
