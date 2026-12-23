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

private val MyTargetLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = StatusInProgressFg,
    onSecondary = Color.White,
    secondaryContainer = StatusInProgressBgLight,
    onSecondaryContainer = Color(0xFF052C65),
    tertiary = StatusPendingFg,
    onTertiary = Color.White,
    tertiaryContainer = StatusPendingBgLight,
    onTertiaryContainer = Color(0xFF663C00),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = DangerColor,
    onError = Color.White,
    errorContainer = DangerBgLight,
    onErrorContainer = Color(0xFF58151C),
)

private val MyTargetDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = Color(0xFF062516),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = StatusInProgressFgDark,
    onSecondary = Color(0xFF04224A),
    secondaryContainer = StatusInProgressBgDark,
    onSecondaryContainer = Color(0xFFC8E0FF),
    tertiary = StatusPendingFgDark,
    onTertiary = Color(0xFF3E2200),
    tertiaryContainer = StatusPendingBgDark,
    onTertiaryContainer = Color(0xFFFFDFB3),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF2B3530),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFEA868F),
    onError = Color(0xFF470D14),
    errorContainer = DangerBgDark,
    onErrorContainer = Color(0xFFF8CDD1),
)

private val MyTargetShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Immutable
data class ExtendedColors(
    val isDark: Boolean,
    val notStartedFg: Color,
    val notStartedBg: Color,
    val inProgressFg: Color,
    val inProgressBg: Color,
    val successFg: Color,
    val successBg: Color,
    val pendingFg: Color,
    val pendingBg: Color,
    val warningFg: Color,
    val warningBg: Color,
)

private val LightExtendedColors = ExtendedColors(
    isDark = false,
    notStartedFg = StatusNotStartedFg,
    notStartedBg = StatusNotStartedBgLight,
    inProgressFg = StatusInProgressFg,
    inProgressBg = StatusInProgressBgLight,
    successFg = StatusSuccessFg,
    successBg = StatusSuccessBgLight,
    pendingFg = StatusPendingFg,
    pendingBg = StatusPendingBgLight,
    warningFg = WarningTextLight,
    warningBg = WarningBgLight,
)

private val DarkExtendedColors = ExtendedColors(
    isDark = true,
    notStartedFg = StatusNotStartedFgDark,
    notStartedBg = StatusNotStartedBgDark,
    inProgressFg = StatusInProgressFgDark,
    inProgressBg = StatusInProgressBgDark,
    successFg = StatusSuccessFgDark,
    successBg = StatusSuccessBgDark,
    pendingFg = StatusPendingFgDark,
    pendingBg = StatusPendingBgDark,
    warningFg = WarningColor,
    warningBg = WarningBgDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object MyTargetTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}

@Composable
fun MyTargetAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MyTargetDarkColorScheme else MyTargetLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = MyTargetShapes,
            content = content,
        )
    }
}
