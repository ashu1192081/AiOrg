package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeOption

@Immutable
data class FocusExtendedColors(
    val allowed: Color,
    val allowedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val strict: Color,
    val strictContainer: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val heroTextPrimary: Color,
    val heroTextSecondary: Color,
    val surfaceElevated: Color,
    val auraViolet: Color,
    val auraMint: Color,
    val auraCoral: Color,
    val dotGridColor: Color
)

private val LightExtendedColors = FocusExtendedColors(
    allowed = JadeSecondaryLight,
    allowedContainer = JadeContainerLight,
    warning = AmberTertiaryLight,
    warningContainer = AmberContainerLight,
    strict = CrimsonErrorLight,
    strictContainer = CrimsonContainerLight,
    heroScrimStart = Color(0xEC0B0D17),
    heroScrimEnd = Color(0x5E0B0D17),
    heroTextPrimary = Color(0xFFF6F7FC),
    heroTextSecondary = Color(0xFFC8CCE6),
    surfaceElevated = LightSurfaceElevated,
    auraViolet = AuraVioletLight,
    auraMint = AuraMintLight,
    auraCoral = AuraCoralLight,
    dotGridColor = Color(0x145B47FF)
)

private val DarkExtendedColors = FocusExtendedColors(
    allowed = JadeSecondaryDark,
    allowedContainer = JadeContainerDark,
    warning = AmberTertiaryDark,
    warningContainer = AmberContainerDark,
    strict = CrimsonErrorDark,
    strictContainer = CrimsonContainerDark,
    heroScrimStart = Color(0xEE0B0D17),
    heroScrimEnd = Color(0x4D0B0D17),
    heroTextPrimary = Color(0xFFF6F7FC),
    heroTextSecondary = Color(0xFFC8CCE6),
    surfaceElevated = DarkSurfaceElevated,
    auraViolet = AuraVioletDark,
    auraMint = AuraMintDark,
    auraCoral = AuraCoralDark,
    dotGridColor = Color(0x1AFFFFFF)
)

val LocalFocusColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = Color(0xFF0A1438),
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = OnCobaltContainerDark,
    secondary = JadeSecondaryDark,
    onSecondary = Color(0xFF06251C),
    secondaryContainer = JadeContainerDark,
    onSecondaryContainer = Color(0xFFB4F8DF),
    tertiary = AmberTertiaryDark,
    onTertiary = Color(0xFF2B1C02),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFFE1A3),
    error = CrimsonErrorDark,
    onError = Color(0xFF33060C),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFFCED2),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F293B)
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = OnCobaltContainerLight,
    secondary = JadeSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = JadeContainerLight,
    onSecondaryContainer = Color(0xFF06392C),
    tertiary = AmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF472500),
    error = CrimsonErrorLight,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF5A0A11),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7E5DC)
)

private val FocusShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    themeOption: ThemeOption = ThemeOption.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeOption) {
        ThemeOption.SYSTEM -> isSystemInDarkTheme()
        ThemeOption.LIGHT -> false
        ThemeOption.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFocusColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = FocusShapes,
            content = content
        )
    }
}

object FocusTheme {
    val colors: FocusExtendedColors
        @Composable get() = LocalFocusColors.current
}
