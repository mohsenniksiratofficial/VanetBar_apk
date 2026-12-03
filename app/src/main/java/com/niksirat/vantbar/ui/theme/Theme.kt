package com.niksirat.vantbar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.niksirat.vantbar.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = VantOrangeLight,
    onPrimary = Color.White,
    primaryContainer = VantOrangeContainerLight,
    onPrimaryContainer = VantOnOrangeContainerLight,
    secondary = VantTealLight,
    onSecondary = Color.White,
    secondaryContainer = VantTealContainerLight,
    onSecondaryContainer = VantOnTealContainerLight,
    tertiary = VantHeaderDarkGreen,
    onTertiary = Color.White,
    background = VantBgLight,
    onBackground = VantInkLight,
    surface = VantSurfaceLight,
    onSurface = VantInkLight,
    surfaceVariant = VantSurfaceVariantLight,
    onSurfaceVariant = VantMutedLight,
    outline = VantOutlineLight,
    outlineVariant = VantOutlineLight,
    error = VantErrorLight,
    onError = Color.White,
    errorContainer = VantErrorContainerLight,
    onErrorContainer = VantErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = VantOrangeDark,
    onPrimary = Color.White,
    primaryContainer = VantOrangeContainerDark,
    onPrimaryContainer = VantOnOrangeContainerDark,
    secondary = VantTealDark,
    onSecondary = Color(0xFF04211C),
    secondaryContainer = VantTealContainerDark,
    onSecondaryContainer = VantOnTealContainerDark,
    tertiary = VantSurfaceVariantDark,
    onTertiary = VantInkDark,
    background = VantBgDark,
    onBackground = VantInkDark,
    surface = VantSurfaceDark,
    onSurface = VantInkDark,
    surfaceVariant = VantSurfaceVariantDark,
    onSurfaceVariant = VantMutedDark,
    outline = VantOutlineDark,
    outlineVariant = VantOutlineDark,
    error = VantErrorDark,
    onError = Color(0xFF2B0707),
    errorContainer = VantErrorContainerDark,
    onErrorContainer = VantErrorDark
)

val VantBarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

data class VantExtendedColors(
    val headerStart: Color,
    val headerEnd: Color,
    val headerContent: Color,
    val headerMuted: Color,
    val warning: Color,
    val warningContainer: Color,
    val isDark: Boolean
)

val LocalVantColors = staticCompositionLocalOf {
    VantExtendedColors(
        headerStart = VantHeaderDarkGreen,
        headerEnd = VantHeaderDarkGreenEnd,
        headerContent = Color.White,
        headerMuted = Color(0xFFB5C7BF),
        warning = VantWarningLight,
        warningContainer = VantWarningContainerLight,
        isDark = false
    )
}

@Composable
fun VantBarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = VantExtendedColors(
        headerStart = if (darkTheme) Color(0xFF101915) else VantHeaderDarkGreen,
        headerEnd = if (darkTheme) Color(0xFF182520) else VantHeaderDarkGreenEnd,
        headerContent = Color.White,
        headerMuted = Color(0xFFB7C9C0),
        warning = if (darkTheme) VantWarningDark else VantWarningLight,
        warningContainer = if (darkTheme) VantWarningContainerDark else VantWarningContainerLight,
        isDark = darkTheme
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalVantColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VantBarTypography,
            shapes = VantBarShapes,
            content = content
        )
    }
}
