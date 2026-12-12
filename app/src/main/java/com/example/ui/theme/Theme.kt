package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage { EN, AR }

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }
val LocalSeniorMode = staticCompositionLocalOf { false }

private val PharmacyDarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    error = StatusError,
    onError = DawakWhite
)

private val PharmacyLightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = StatusError,
    onError = DawakWhite
)

private val SeniorDarkColorScheme = darkColorScheme(
    primary = DawakBrightBlue,
    onPrimary = DawakWhite,
    primaryContainer = DawakPrimaryBlue,
    onPrimaryContainer = DawakWhite,
    secondary = DawakSkyBlue,
    onSecondary = DawakDarkNavy,
    secondaryContainer = DawakPrimaryBlue,
    onSecondaryContainer = DawakWhite,
    tertiary = AccentTurquoise,
    onTertiary = DawakDeepestNavy,
    tertiaryContainer = Color(0xFF0A4F59),
    onTertiaryContainer = DawakWhite,
    background = DawakDeepestNavy,
    onBackground = DawakWhite,
    surface = DawakTokens.SeniorDarkSurface,
    onSurface = DawakWhite,
    surfaceVariant = Color(0xFF0C3B6E),
    onSurfaceVariant = DawakSkyBlue,
    outline = DawakTokens.SeniorDarkBorder,
    outlineVariant = Color(0xFF93C5FD),
    error = Color(0xFFFF6B7F),
    onError = DawakDeepestNavy
)

private val SeniorLightColorScheme = lightColorScheme(
    primary = DawakPrimaryBlue,
    onPrimary = DawakWhite,
    primaryContainer = DawakSkyBlue,
    onPrimaryContainer = DawakDarkNavy,
    secondary = DawakDarkNavy,
    onSecondary = DawakWhite,
    secondaryContainer = DawakSkyBlue,
    onSecondaryContainer = DawakDarkNavy,
    tertiary = Color(0xFF0A5C55),
    onTertiary = DawakWhite,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = DawakDarkNavy,
    background = DawakWhite,
    onBackground = DawakDarkNavy,
    surface = DawakTokens.SeniorLightSurface,
    onSurface = DawakDarkNavy,
    surfaceVariant = DawakSkyBlue,
    onSurfaceVariant = DawakDarkNavy,
    outline = DawakTokens.SeniorLightBorder,
    outlineVariant = DawakPrimaryBlue,
    error = Color(0xFFB4233C),
    onError = DawakWhite
)

val PharmacyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animateThemeColor(target: Color, label: String, durationMillis: Int): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = label
    )
    return animated
}

@Composable
private fun rememberAnimatedColorScheme(isDark: Boolean, seniorMode: Boolean): ColorScheme {
    val target = when {
        seniorMode && isDark -> SeniorDarkColorScheme
        seniorMode -> SeniorLightColorScheme
        isDark -> PharmacyDarkColorScheme
        else -> PharmacyLightColorScheme
    }
    val duration = if (seniorMode) 520 else 300
    return target.copy(
        primary = animateThemeColor(target.primary, "primary", duration),
        onPrimary = animateThemeColor(target.onPrimary, "onPrimary", duration),
        primaryContainer = animateThemeColor(target.primaryContainer, "primaryContainer", duration),
        onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "onPrimaryContainer", duration),
        secondary = animateThemeColor(target.secondary, "secondary", duration),
        onSecondary = animateThemeColor(target.onSecondary, "onSecondary", duration),
        secondaryContainer = animateThemeColor(target.secondaryContainer, "secondaryContainer", duration),
        onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "onSecondaryContainer", duration),
        tertiary = animateThemeColor(target.tertiary, "tertiary", duration),
        onTertiary = animateThemeColor(target.onTertiary, "onTertiary", duration),
        tertiaryContainer = animateThemeColor(target.tertiaryContainer, "tertiaryContainer", duration),
        onTertiaryContainer = animateThemeColor(target.onTertiaryContainer, "onTertiaryContainer", duration),
        background = animateThemeColor(target.background, "background", duration),
        onBackground = animateThemeColor(target.onBackground, "onBackground", duration),
        surface = animateThemeColor(target.surface, "surface", duration),
        onSurface = animateThemeColor(target.onSurface, "onSurface", duration),
        surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant", duration),
        onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant", duration),
        outline = animateThemeColor(target.outline, "outline", duration)
    )
}

@Composable
fun PharmacyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.AR,
    seniorMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = rememberAnimatedColorScheme(isDark = isDark, seniorMode = seniorMode)
    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildPharmacyTypography(isArabic = language == AppLanguage.AR, seniorMode = seniorMode)
    val baseDensity = LocalDensity.current
    val effectiveDensity = remember(baseDensity, seniorMode) {
        if (seniorMode) {
            Density(
                density = baseDensity.density,
                fontScale = (baseDensity.fontScale * SENIOR_FONT_SCALE_MULTIPLIER).coerceAtMost(2.2f)
            )
        } else {
            baseDensity
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalIsDarkTheme provides isDark,
        LocalAppLanguage provides language,
        LocalSeniorMode provides seniorMode,
        LocalDensity provides effectiveDensity,
        LocalMinimumInteractiveComponentSize provides if (seniorMode) 56.dp else 48.dp
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PharmacyShapes,
            content = content
        )
    }
}
