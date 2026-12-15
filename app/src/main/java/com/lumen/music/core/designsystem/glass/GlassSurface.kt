package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.backdrop.LocalSharedBackdrop
import com.lumen.music.core.designsystem.backdrop.sharedBackdrop
import com.lumen.music.core.designsystem.theme.GlassStyle
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LocalMinimumTint
import com.lumen.music.core.designsystem.theme.LumenColors
import com.lumen.music.core.designsystem.theme.LumenTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.lg,
    tone: GlassTone = GlassTone.Regular,
    shadow: Boolean = true,
    border: Boolean = true,
    sheen: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = LumenTheme.colors
    val glass = LumenTheme.glass
    val hazeState = LocalHazeState.current
    val layersBelow = LocalGlassLayersBelow.current
    val tint = glass.tintFor(tone, colors, LocalMinimumTint.current)
    val sharedBackdrop = LocalSharedBackdrop.current
    val backdrop =
        when {
            !GlassLayers.isBlurred(layersBelow) -> Modifier.background(tint)
            sharedBackdrop != null && glass.blurEnabled -> Modifier.sharedBackdrop(sharedBackdrop).background(tint)
            hazeState != null -> liveBlur(hazeState, rememberGlassBlurStyle(glass, tint))
            else -> Modifier.background(tint)
        }
    val shadowModifier =
        if (shadow) {
            Modifier.dropShadow(shape, Shadow(radius = SHADOW_RADIUS, color = colors.glassShadow))
        } else {
            Modifier
        }
    val accentModifier = if (tone == GlassTone.Accent) Modifier.background(accentFill(colors)) else Modifier
    val sheenColor = if (colors.isDark) DARK_SHEEN else LIGHT_SHEEN
    val sheenModifier =
        if (sheen) {
            Modifier.drawBehind {
                val radius = maxOf(size.width, size.height) * SHEEN_RADIUS
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = sheenColor), Color.Transparent),
                        center = Offset(size.width * SHEEN_X, 0f),
                        radius = radius,
                    ),
                )
            }
        } else {
            Modifier
        }
    val borderModifier = if (border) Modifier.border(BORDER_WIDTH, colors.glassBorder, shape) else Modifier
    Box(
        modifier =
            modifier
                .then(shadowModifier)
                .clip(shape)
                .then(backdrop)
                .then(accentModifier)
                .then(sheenModifier)
                .then(borderModifier),
        contentAlignment = contentAlignment,
    ) {
        GlassLayer(layersBelow + 1) { content() }
    }
}

fun liveBlur(
    state: HazeState,
    style: HazeBlurStyle,
): Modifier = Modifier.hazeBlur(HazeInput.Sources(state), style, HazePerformanceMode.Performance)

@Composable
fun rememberGlassBlurStyle(
    glass: GlassStyle,
    tint: Color,
): HazeBlurStyle =
    remember(glass, tint) {
        HazeBlurStyle {
            blurEnabled(glass.blurEnabled)
            blurRadius(glass.blurRadius)
            noiseFactor(GlassStyle.NOISE_FACTOR)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            fallbackColorEffect(HazeColorEffect.tint(tint))
        }
    }

fun accentFill(colors: LumenColors): Brush =
    Brush.linearGradient(
        listOf(
            colors.accentFillStart.copy(alpha = ACCENT_ALPHA),
            colors.accentFillEnd.copy(alpha = ACCENT_ALPHA),
        ),
    )

private val SHADOW_RADIUS = 24.dp
private val BORDER_WIDTH = 1.dp
private const val SHEEN_RADIUS = 0.9f
private const val SHEEN_X = 0.15f
private const val DARK_SHEEN = 0.18f
private const val LIGHT_SHEEN = 0.45f
private const val ACCENT_ALPHA = 0.82f
