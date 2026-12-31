package com.example.ui.theme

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

@Immutable
data class StatusColors(
    val ready: Color,
    val readyContainer: Color,
    val onReadyContainer: Color,
    val active: Color,
    val activeContainer: Color,
    val onActiveContainer: Color,
    val attention: Color,
    val attentionContainer: Color,
    val onAttentionContainer: Color,
    val removed: Color,
    val removedContainer: Color,
    val onRemovedContainer: Color,
    val heroBackground: Color,
    val heroCard: Color,
    val heroContent: Color,
    val heroSubtle: Color
)

private val LightStatusColors = StatusColors(
    ready = Emerald600,
    readyContainer = Emerald100,
    onReadyContainer = Emerald900,
    active = Cobalt600,
    activeContainer = Cobalt100,
    onActiveContainer = Cobalt900,
    attention = Amber600,
    attentionContainer = Amber100,
    onAttentionContainer = Amber900,
    removed = Coral600,
    removedContainer = Coral100,
    onRemovedContainer = Coral900,
    heroBackground = HeroObsidian,
    heroCard = HeroObsidianCard,
    heroContent = Color(0xFFF8FAFC),
    heroSubtle = Color(0xFF94A3B8)
)

private val DarkStatusColors = StatusColors(
    ready = Emerald500,
    readyContainer = Emerald900.copy(alpha = 0.65f),
    onReadyContainer = Emerald100,
    active = Cobalt500,
    activeContainer = Cobalt900.copy(alpha = 0.65f),
    onActiveContainer = Cobalt100,
    attention = Amber500,
    attentionContainer = Amber900.copy(alpha = 0.6f),
    onAttentionContainer = Amber100,
    removed = Coral500,
    removedContainer = Coral900.copy(alpha = 0.65f),
    onRemovedContainer = Coral100,
    heroBackground = HeroObsidian,
    heroCard = HeroObsidianCard,
    heroContent = Color(0xFFF8FAFC),
    heroSubtle = Color(0xFF94A3B8)
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

private val LightColors = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Cobalt600,
    onSecondary = Color.White,
    secondaryContainer = Cobalt100,
    onSecondaryContainer = Cobalt900,
    tertiary = Amber600,
    onTertiary = Color.White,
    tertiaryContainer = Amber100,
    onTertiaryContainer = Amber900,
    error = Coral600,
    onError = Color.White,
    errorContainer = Coral100,
    onErrorContainer = Coral900,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColors = darkColorScheme(
    primary = Emerald500,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Emerald900,
    onPrimaryContainer = Emerald100,
    secondary = Cobalt500,
    onSecondary = Color.White,
    secondaryContainer = Cobalt900,
    onSecondaryContainer = Cobalt100,
    tertiary = Amber500,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Amber900,
    onTertiaryContainer = Amber100,
    error = Coral500,
    onError = Color.White,
    errorContainer = Coral900,
    onErrorContainer = Coral100,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun BetaTrackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColors else LightColors
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
