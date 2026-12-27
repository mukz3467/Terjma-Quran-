package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

private val TarjumaDarkScheme = darkColorScheme(
    primary = StudioGold,
    onPrimary = Color(0xFF171204),
    primaryContainer = StudioGoldContainer,
    onPrimaryContainer = StudioGoldSoft,
    secondary = StudioTeal,
    onSecondary = Color(0xFF04201C),
    secondaryContainer = StudioTealContainer,
    onSecondaryContainer = StudioTealSoft,
    tertiary = StudioGoldDeep,
    onTertiary = Color(0xFF171204),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF080A0E),
    surfaceContainerLow = Color(0xFF10141C),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF283142),
    outline = DarkOutline,
    outlineVariant = Color(0xFF202736),
    error = Color(0xFFFF8994),
    onError = Color(0xFF3E0A12),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD9)
)

private val TarjumaLightScheme = lightColorScheme(
    primary = Color(0xFF0E6E5E),
    onPrimary = Color.White,
    primaryContainer = StudioTealSoft,
    onPrimaryContainer = Color(0xFF052B25),
    secondary = Color(0xFFA87E22),
    onSecondary = Color.White,
    secondaryContainer = StudioGoldSoft,
    onSecondaryContainer = Color(0xFF3B2A07),
    tertiary = Color(0xFF165B82),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDBD6C9),
    outline = LightOutline,
    outlineVariant = Color(0xFFE6E2D8),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E14)
)

val TarjumaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TarjumaStudioTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (darkTheme) TarjumaDarkScheme else TarjumaLightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TarjumaTypography,
        shapes = TarjumaShapes,
        content = content
    )
}
