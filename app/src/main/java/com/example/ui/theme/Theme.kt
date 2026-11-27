package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

@Immutable
data class AppExtendedColors(
    val isDark: Boolean,
    val backgroundSubtle: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textAccentNavy: Color,
    val textMuted: Color,
    val redSoftContainer: Color,
    val redOnSoftContainer: Color,
    val redText: Color,
    val redBorder: Color,
    val navySoftContainer: Color,
    val navyOnSoftContainer: Color,
    val success: Color,
    val successSoftContainer: Color,
    val infoBlue: Color,
    val infoSoftContainer: Color,
    val warningAmber: Color,
    val warningSoftContainer: Color,
    val aiPurple: Color,
    val aiSoftContainer: Color,
    val heroIllustrationBg: Color,
    val heroBubbleSurface: Color
)

private val LightExtendedColors = AppExtendedColors(
    isDark = false,
    backgroundSubtle = Color(0xFFF8FAFC),
    cardSurface = Color(0xFFFFFFFF),
    cardSurfaceElevated = Color(0xFFF1F5F9),
    borderSubtle = Color(0xFFE2E8F0),
    borderStrong = Color(0xFFCBD5E1),
    textPrimary = NavyDark,
    textSecondary = TextDark,
    textAccentNavy = NavyPrimary,
    textMuted = TextMuted,
    redSoftContainer = RedLight,
    redOnSoftContainer = RedDark,
    redText = RedPrimary,
    redBorder = RedBorder,
    navySoftContainer = NavyLight,
    navyOnSoftContainer = NavyDark,
    success = SuccessGreen,
    successSoftContainer = Color(0xFFE8F5E9),
    infoBlue = Color(0xFF1D4ED8),
    infoSoftContainer = Color(0xFFEFF6FF),
    warningAmber = Color(0xFFB45309),
    warningSoftContainer = Color(0xFFFFFBEB),
    aiPurple = Color(0xFF7C3AED),
    aiSoftContainer = Color(0xFFF5F3FF),
    heroIllustrationBg = Color(0xFFE9F2FA),
    heroBubbleSurface = Color(0xFFFFFFFF)
)

private val DarkExtendedColors = AppExtendedColors(
    isDark = true,
    backgroundSubtle = Color(0xFF0B1220),
    cardSurface = Color(0xFF131C2E),
    cardSurfaceElevated = Color(0xFF1B263B),
    borderSubtle = Color(0xFF2A3950),
    borderStrong = Color(0xFF3B4D6B),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFE2E8F0),
    textAccentNavy = Color(0xFF93C5FD),
    textMuted = Color(0xFF94A3B8),
    redSoftContainer = Color(0xFF3D1518),
    redOnSoftContainer = Color(0xFFFCA5A5),
    redText = Color(0xFFF87171),
    redBorder = Color(0xFF7F1D1D),
    navySoftContainer = Color(0xFF1E293B),
    navyOnSoftContainer = Color(0xFFE2E8F0),
    success = Color(0xFF4ADE80),
    successSoftContainer = Color(0xFF0F2E1B),
    infoBlue = Color(0xFF60A5FA),
    infoSoftContainer = Color(0xFF13233F),
    warningAmber = Color(0xFFFBBF24),
    warningSoftContainer = Color(0xFF2D220B),
    aiPurple = Color(0xFFA78BFA),
    aiSoftContainer = Color(0xFF24193D),
    heroIllustrationBg = Color(0xFF162235),
    heroBubbleSurface = Color(0xFF1E293B)
)

val LocalAppColors = compositionLocalOf { LightExtendedColors }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalThemeMode = compositionLocalOf { ThemeMode.SYSTEM }

val MaterialTheme.appColors: AppExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppColors.current

val MaterialTheme.isDarkTheme: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalIsDarkTheme.current

val MaterialTheme.themeMode: ThemeMode
    @Composable
    @ReadOnlyComposable
    get() = LocalThemeMode.current

private val LightColorScheme = lightColorScheme(
    primary = RedPrimary,
    onPrimary = WhitePure,
    primaryContainer = RedLight,
    onPrimaryContainer = RedDark,
    secondary = NavyPrimary,
    onSecondary = WhitePure,
    secondaryContainer = NavyLight,
    onSecondaryContainer = NavyDark,
    tertiary = GoldBadge,
    onTertiary = NavyDark,
    background = Color(0xFFF8FAFC),
    onBackground = TextDark,
    surface = WhitePure,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = WhitePure,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = ErrorRed,
    onError = WhitePure,
    errorContainer = RedLight,
    onErrorContainer = RedDark
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFEF5350),
    onPrimary = WhitePure,
    primaryContainer = Color(0xFF3D1518),
    onPrimaryContainer = Color(0xFFFCA5A5),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF0A192F),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = GoldBadge,
    onTertiary = NavyDark,
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B263B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0B1220),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF1B263B),
    surfaceContainerHigh = Color(0xFF24324B),
    surfaceContainerHighest = Color(0xFF2D3E5C),
    outline = Color(0xFF3B4D6B),
    outlineVariant = Color(0xFF2A3950),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3D1518),
    onErrorContainer = Color(0xFFFCA5A5)
)

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
}

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = resolveDarkTheme(themeMode)
    ApplyApplicationTheme(
        darkTheme = isDark,
        themeMode = themeMode,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    ApplyApplicationTheme(
        darkTheme = darkTheme,
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content
    )
}

@Composable
private fun ApplyApplicationTheme(
    darkTheme: Boolean,
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalAppColors provides extendedColors,
        LocalIsDarkTheme provides darkTheme,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
