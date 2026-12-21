package com.example.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AccentPalette

@Immutable
data class MindfulExtendedColors(
    val accentGold: Color,
    val accentGoldText: Color,
    val accentGoldContainer: Color,
    val mutedText: Color,
    val subtleText: Color,
    val cardBorder: Color,
    val trackBackground: Color,
    val surfaceElevated: Color,
    val streakWarm: Color,
    val productiveSage: Color,
    val distractingWarm: Color,
    val neutralSlate: Color,
    val chartGradientStart: Color,
    val chartGradientEnd: Color,
    val isLavenderPalette: Boolean
)

private val LavenderDarkExtended = MindfulExtendedColors(
    accentGold = LavenderDarkAccent,
    accentGoldText = LavenderDarkAccentText,
    accentGoldContainer = Color(0xFF3A302A),
    mutedText = LavenderDarkMutedText,
    subtleText = LavenderDarkSubtleText,
    cardBorder = LavenderDarkBorder,
    trackBackground = LavenderDarkTrack,
    surfaceElevated = LavenderDarkSurfaceElevated,
    streakWarm = StreakWarmDark,
    productiveSage = ProductiveSageDark,
    distractingWarm = DistractingWarmDark,
    neutralSlate = NeutralSlateDark,
    chartGradientStart = LavenderDarkPrimary,
    chartGradientEnd = LavenderDarkPrimaryDeep,
    isLavenderPalette = true
)

private val LavenderLightExtended = MindfulExtendedColors(
    accentGold = LavenderLightAccent,
    accentGoldText = LavenderLightAccentText,
    accentGoldContainer = Color(0xFFFFF1D6),
    mutedText = LavenderLightMutedText,
    subtleText = LavenderLightSubtleText,
    cardBorder = LavenderLightBorder,
    trackBackground = LavenderLightTrack,
    surfaceElevated = LavenderLightSurfaceElevated,
    streakWarm = StreakWarmLight,
    productiveSage = ProductiveSageLight,
    distractingWarm = DistractingWarmLight,
    neutralSlate = NeutralSlateLight,
    chartGradientStart = LavenderLightPrimary,
    chartGradientEnd = Color(0xFF9B82E8),
    isLavenderPalette = true
)

private val SageLightExtended = MindfulExtendedColors(
    accentGold = LightAccent,
    accentGoldText = LightAccentDeep,
    accentGoldContainer = Color(0xFFF6EED4),
    mutedText = LightMutedText,
    subtleText = LightSubtleText,
    cardBorder = LightBorder,
    trackBackground = LightTrack,
    surfaceElevated = LightSurfaceElevated,
    streakWarm = StreakWarmLight,
    productiveSage = Color(0xFF5E8A67),
    distractingWarm = Color(0xFFC98A63),
    neutralSlate = Color(0xFF8B9990),
    chartGradientStart = LightPrimary,
    chartGradientEnd = LightSecondary,
    isLavenderPalette = false
)

private val SageDarkExtended = MindfulExtendedColors(
    accentGold = DarkAccent,
    accentGoldText = DarkAccentDeep,
    accentGoldContainer = Color(0xFF3E3A2B),
    mutedText = DarkMutedText,
    subtleText = DarkSubtleText,
    cardBorder = DarkBorder,
    trackBackground = DarkTrack,
    surfaceElevated = DarkSurfaceElevated,
    streakWarm = StreakWarmDark,
    productiveSage = Color(0xFF9AC59E),
    distractingWarm = Color(0xFFD99E78),
    neutralSlate = Color(0xFF8EA194),
    chartGradientStart = DarkPrimary,
    chartGradientEnd = DarkSecondary,
    isLavenderPalette = false
)

private val DuskDarkExtended = MindfulExtendedColors(
    accentGold = DuskDarkAccent, accentGoldText = DuskDarkSecondary, accentGoldContainer = Color(0xFF49362B),
    mutedText = DuskDarkMutedText, subtleText = DuskDarkSubtleText, cardBorder = DuskDarkBorder,
    trackBackground = DuskDarkTrack, surfaceElevated = DuskDarkSurfaceElevated,
    streakWarm = Color(0xFFFFA15C), productiveSage = Color(0xFFA8D77E), distractingWarm = DuskDarkPrimary,
    neutralSlate = Color(0xFFA6A8B8), chartGradientStart = DuskDarkPrimary, chartGradientEnd = DuskDarkSecondary,
    isLavenderPalette = true
)

private val DuskLightExtended = MindfulExtendedColors(
    accentGold = DuskLightAccent, accentGoldText = DuskLightAccent, accentGoldContainer = Color(0xFFFFEBD8),
    mutedText = DuskLightMutedText, subtleText = DuskLightSubtleText, cardBorder = DuskLightBorder,
    trackBackground = DuskLightTrack, surfaceElevated = DuskLightSurfaceElevated,
    streakWarm = StreakWarmLight, productiveSage = ProductiveSageLight, distractingWarm = DuskLightPrimary,
    neutralSlate = NeutralSlateLight, chartGradientStart = DuskLightPrimary, chartGradientEnd = DuskLightSecondary,
    isLavenderPalette = true
)

val LocalMindfulColors = staticCompositionLocalOf { LavenderDarkExtended }

private val LavenderDarkColorScheme = darkColorScheme(
    primary = LavenderDarkPrimary,
    onPrimary = LavenderDarkOnPrimary,
    primaryContainer = LavenderDarkPrimaryContainer,
    onPrimaryContainer = LavenderDarkOnPrimaryContainer,
    secondary = LavenderDarkSecondary,
    onSecondary = LavenderDarkOnSecondary,
    secondaryContainer = LavenderDarkSecondaryContainer,
    onSecondaryContainer = LavenderDarkOnSecondaryContainer,
    tertiary = LavenderDarkAccent,
    onTertiary = LavenderDarkBackground,
    background = LavenderDarkBackground,
    onBackground = LavenderDarkText,
    surface = LavenderDarkSurface,
    onSurface = LavenderDarkText,
    surfaceVariant = LavenderDarkSurfaceVariant,
    onSurfaceVariant = LavenderDarkMutedText,
    outline = LavenderDarkBorder,
    outlineVariant = LavenderDarkTrack
)

private val LavenderLightColorScheme = lightColorScheme(
    primary = LavenderLightPrimary,
    onPrimary = LavenderLightOnPrimary,
    primaryContainer = LavenderLightPrimaryContainer,
    onPrimaryContainer = LavenderLightOnPrimaryContainer,
    secondary = LavenderLightSecondary,
    onSecondary = LavenderLightOnSecondary,
    secondaryContainer = LavenderLightSecondaryContainer,
    onSecondaryContainer = LavenderLightOnSecondaryContainer,
    tertiary = LavenderLightAccent,
    onTertiary = LavenderLightText,
    background = LavenderLightBackground,
    onBackground = LavenderLightText,
    surface = LavenderLightSurface,
    onSurface = LavenderLightText,
    surfaceVariant = LavenderLightSurfaceVariant,
    onSurfaceVariant = LavenderLightMutedText,
    outline = LavenderLightBorder,
    outlineVariant = LavenderLightTrack
)

private val SageLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightAccent,
    onTertiary = LightText,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    outline = LightBorder,
    outlineVariant = LightTrack
)

private val SageDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkAccent,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkBorder,
    outlineVariant = DarkTrack
)

private val DuskDarkColorScheme = darkColorScheme(
    primary = DuskDarkPrimary, onPrimary = DuskDarkOnPrimary, primaryContainer = DuskDarkPrimaryContainer, onPrimaryContainer = DuskDarkOnPrimaryContainer,
    secondary = DuskDarkSecondary, onSecondary = DuskDarkOnSecondary, secondaryContainer = DuskDarkSecondaryContainer, onSecondaryContainer = DuskDarkOnSecondaryContainer,
    tertiary = DuskDarkAccent, onTertiary = DuskDarkBackground, background = DuskDarkBackground, onBackground = DuskDarkText,
    surface = DuskDarkSurface, onSurface = DuskDarkText, surfaceVariant = DuskDarkSurfaceVariant, onSurfaceVariant = DuskDarkMutedText,
    outline = DuskDarkBorder, outlineVariant = DuskDarkTrack
)

private val DuskLightColorScheme = lightColorScheme(
    primary = DuskLightPrimary, onPrimary = DuskLightOnPrimary, primaryContainer = DuskLightPrimaryContainer, onPrimaryContainer = DuskLightOnPrimaryContainer,
    secondary = DuskLightSecondary, onSecondary = DuskLightOnSecondary, secondaryContainer = DuskLightSecondaryContainer, onSecondaryContainer = DuskLightOnSecondaryContainer,
    tertiary = DuskLightAccent, onTertiary = DuskLightText, background = DuskLightBackground, onBackground = DuskLightText,
    surface = DuskLightSurface, onSurface = DuskLightText, surfaceVariant = DuskLightSurfaceVariant, onSurfaceVariant = DuskLightMutedText,
    outline = DuskLightBorder, outlineVariant = DuskLightTrack
)

object MindfulTheme {
    val colors: MindfulExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMindfulColors.current
}

@Composable
fun MindfulTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentPalette: AccentPalette = AccentPalette.TWILIGHT_LAVENDER,
    content: @Composable () -> Unit
) {
    val targetColorScheme = when (accentPalette) {
        AccentPalette.TWILIGHT_LAVENDER -> if (darkTheme) LavenderDarkColorScheme else LavenderLightColorScheme
        AccentPalette.NORDIC_SAGE -> if (darkTheme) SageDarkColorScheme else SageLightColorScheme
        AccentPalette.DUSK -> if (darkTheme) DuskDarkColorScheme else DuskLightColorScheme
    }
    val targetExtendedColors = when (accentPalette) {
        AccentPalette.TWILIGHT_LAVENDER -> if (darkTheme) LavenderDarkExtended else LavenderLightExtended
        AccentPalette.NORDIC_SAGE -> if (darkTheme) SageDarkExtended else SageLightExtended
        AccentPalette.DUSK -> if (darkTheme) DuskDarkExtended else DuskLightExtended
    }
    val transitionMillis = if (ValueAnimator.areAnimatorsEnabled()) 420 else 0
    val colorAnimationSpec = tween<Color>(transitionMillis, easing = FastOutSlowInEasing)
    val colorScheme = targetColorScheme.copy(
        primary = animateColorAsState(targetColorScheme.primary, colorAnimationSpec, label = "theme_primary").value,
        onPrimary = animateColorAsState(targetColorScheme.onPrimary, colorAnimationSpec, label = "theme_on_primary").value,
        primaryContainer = animateColorAsState(targetColorScheme.primaryContainer, colorAnimationSpec, label = "theme_primary_container").value,
        onPrimaryContainer = animateColorAsState(targetColorScheme.onPrimaryContainer, colorAnimationSpec, label = "theme_on_primary_container").value,
        secondary = animateColorAsState(targetColorScheme.secondary, colorAnimationSpec, label = "theme_secondary").value,
        onSecondary = animateColorAsState(targetColorScheme.onSecondary, colorAnimationSpec, label = "theme_on_secondary").value,
        secondaryContainer = animateColorAsState(targetColorScheme.secondaryContainer, colorAnimationSpec, label = "theme_secondary_container").value,
        onSecondaryContainer = animateColorAsState(targetColorScheme.onSecondaryContainer, colorAnimationSpec, label = "theme_on_secondary_container").value,
        background = animateColorAsState(targetColorScheme.background, colorAnimationSpec, label = "theme_background").value,
        onBackground = animateColorAsState(targetColorScheme.onBackground, colorAnimationSpec, label = "theme_on_background").value,
        surface = animateColorAsState(targetColorScheme.surface, colorAnimationSpec, label = "theme_surface").value,
        onSurface = animateColorAsState(targetColorScheme.onSurface, colorAnimationSpec, label = "theme_on_surface").value,
        surfaceVariant = animateColorAsState(targetColorScheme.surfaceVariant, colorAnimationSpec, label = "theme_surface_variant").value,
        onSurfaceVariant = animateColorAsState(targetColorScheme.onSurfaceVariant, colorAnimationSpec, label = "theme_on_surface_variant").value,
        error = animateColorAsState(targetColorScheme.error, colorAnimationSpec, label = "theme_error").value,
        outline = animateColorAsState(targetColorScheme.outline, colorAnimationSpec, label = "theme_outline").value
    )
    val extendedColors = targetExtendedColors.copy(
        accentGold = animateColorAsState(targetExtendedColors.accentGold, colorAnimationSpec, label = "theme_gold").value,
        accentGoldText = animateColorAsState(targetExtendedColors.accentGoldText, colorAnimationSpec, label = "theme_gold_text").value,
        accentGoldContainer = animateColorAsState(targetExtendedColors.accentGoldContainer, colorAnimationSpec, label = "theme_gold_container").value,
        mutedText = animateColorAsState(targetExtendedColors.mutedText, colorAnimationSpec, label = "theme_muted").value,
        subtleText = animateColorAsState(targetExtendedColors.subtleText, colorAnimationSpec, label = "theme_subtle").value,
        cardBorder = animateColorAsState(targetExtendedColors.cardBorder, colorAnimationSpec, label = "theme_border").value,
        trackBackground = animateColorAsState(targetExtendedColors.trackBackground, colorAnimationSpec, label = "theme_track").value,
        surfaceElevated = animateColorAsState(targetExtendedColors.surfaceElevated, colorAnimationSpec, label = "theme_elevated").value,
        chartGradientStart = animateColorAsState(targetExtendedColors.chartGradientStart, colorAnimationSpec, label = "theme_chart_start").value,
        chartGradientEnd = animateColorAsState(targetExtendedColors.chartGradientEnd, colorAnimationSpec, label = "theme_chart_end").value
    )

    CompositionLocalProvider(LocalMindfulColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MindfulTypography,
            shapes = MindfulShapes,
            content = content
        )
    }
}
