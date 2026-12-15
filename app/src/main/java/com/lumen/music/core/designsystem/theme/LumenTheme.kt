package com.lumen.music.core.designsystem.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.motion.LocalReduceMotion
import com.lumen.music.core.motion.LumenMotion
import com.lumen.music.core.motion.LumenOverscrollFactory
import com.lumen.music.core.motion.rememberSystemReduceMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState

enum class ThemeMode {
    Dark,
    Light,
    System,
}

val LocalLumenColors = compositionLocalOf { DarkLumenColors }
val LocalLumenTypography = staticCompositionLocalOf { DefaultLumenTypography }
val LocalLumenShapes = staticCompositionLocalOf { LumenShapes() }
val LocalLumenDimens = staticCompositionLocalOf { LumenDimens() }
val LocalGlassStyle = staticCompositionLocalOf { GlassStyle() }
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalLumenMotion = staticCompositionLocalOf { LumenMotion(reduceMotion = false) }
val LocalDynamicColor = staticCompositionLocalOf { true }

fun isBlurSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun LumenTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    glassIntensity: Float = GlassStyle.DEFAULT_INTENSITY,
    dynamicColor: Boolean = true,
    reduceMotion: Boolean = false,
    artworkPalette: ArtworkPalette = ArtworkPalette.Violet,
    blurEnabled: Boolean = isBlurSupported(),
    hazeState: HazeState = rememberHazeState(),
    content: @Composable () -> Unit,
) {
    val dark =
        when (themeMode) {
            ThemeMode.Dark -> true
            ThemeMode.Light -> false
            ThemeMode.System -> isSystemInDarkTheme()
        }
    val target = if (dark) DarkLumenColors else LightLumenColors
    val typography = DefaultLumenTypography
    val reduced = reduceMotion || rememberSystemReduceMotion()
    val colors = rememberCrossFadedColors(dark, animate = !reduced)
    val glass = remember(glassIntensity, blurEnabled) { GlassStyle(glassIntensity, blurEnabled) }
    val motion = remember(reduced) { LumenMotion(reduced) }
    val overscroll = remember(reduced) { LumenOverscrollFactory(stretchEnabled = !reduced, bouncy = !reduced) }
    val palette = if (dynamicColor) artworkPalette else ArtworkPalette.Violet
    val minimumTint = remember(palette, target) { GlassContrast.minimumTint(palette, target) }
    val density = LocalDensity.current
    val dimens = remember(density) { LumenDimens().withText(density) }
    val selection = remember(target) { TextSelectionColors(target.accent, target.accent.copy(alpha = SELECTION_ALPHA)) }
    MaterialTheme(
        colorScheme = remember(target) { target.toColorScheme() },
        typography = typography.toMaterialTypography(),
    ) {
        CompositionLocalProvider(
            LocalLumenColors provides colors,
            LocalLumenTypography provides typography,
            LocalGlassStyle provides glass,
            LocalLumenDimens provides dimens,
            LocalHazeState provides hazeState,
            LocalReduceMotion provides reduced,
            LocalLumenMotion provides motion,
            LocalDynamicColor provides dynamicColor,
            LocalArtworkPalette provides palette,
            LocalMinimumTint provides minimumTint,
            LocalOverscrollFactory provides overscroll,
            LocalContentColor provides colors.textPrimary,
            LocalTextSelectionColors provides selection,
            content = content,
        )
    }
}

@Composable
private fun rememberCrossFadedColors(
    dark: Boolean,
    animate: Boolean,
): LumenColors {
    val light by animateFloatAsState(
        targetValue = if (dark) 0f else 1f,
        animationSpec = if (animate) tween(THEME_FADE_MILLIS) else snap(),
        label = "themeFade",
    )
    return remember(light) { lerp(DarkLumenColors, LightLumenColors, light) }
}

object LumenTheme {
    val colors: LumenColors
        @Composable @ReadOnlyComposable
        get() = LocalLumenColors.current

    val typography: LumenTypography
        @Composable @ReadOnlyComposable
        get() = LocalLumenTypography.current

    val shapes: LumenShapes
        @Composable @ReadOnlyComposable
        get() = LocalLumenShapes.current

    val dimens: LumenDimens
        @Composable @ReadOnlyComposable
        get() = LocalLumenDimens.current

    val glass: GlassStyle
        @Composable @ReadOnlyComposable
        get() = LocalGlassStyle.current

    val motion: LumenMotion
        @Composable @ReadOnlyComposable
        get() = LocalLumenMotion.current

    val reduceMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReduceMotion.current
}

private fun LumenColors.toColorScheme(): ColorScheme =
    if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accentGlow,
            background = bgBase,
            onBackground = textPrimary,
            surface = bgDeep,
            onSurface = textPrimary,
            onSurfaceVariant = textSecondary,
            outline = glassBorderTop,
            error = danger,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accentGlow,
            background = bgBase,
            onBackground = textPrimary,
            surface = bgDeep,
            onSurface = textPrimary,
            onSurfaceVariant = textSecondary,
            outline = glassBorderBottom,
            error = danger,
        )
    }

private fun LumenTypography.toMaterialTypography(): Typography =
    Typography(
        displayLarge = display,
        headlineLarge = bigTitle,
        titleLarge = sectionTitle,
        titleMedium = rowTitle,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = button,
        labelMedium = navLabel,
        labelSmall = captionSmall,
    )

const val THEME_FADE_MILLIS = 400
private const val SELECTION_ALPHA = 0.35f
