package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class LumenColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgDeep: Color,
    val accent: Color,
    val accentGlow: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val accentFillStart: Color,
    val accentFillEnd: Color,
    val active: Color,
    val thumb: Color,
    val progressStart: Color,
    val progressEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val glassTint: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassHighlight: Color,
    val outline: Color,
    val divider: Color,
    val glassShadow: Color,
    val trackInactive: Color,
    val eyebrow: Color,
    val danger: Color,
    val scrim: Color,
    val onAccent: Color,
    val meshBlobs: List<Color>,
) {
    val accentFill: Brush
        get() = Brush.linearGradient(listOf(accentFillStart, accentFillEnd))

    val progressGradient: Brush
        get() = Brush.horizontalGradient(listOf(progressStart, progressEnd))

    val glassBorder: Brush
        get() = Brush.verticalGradient(listOf(glassBorderTop, glassBorderBottom))
}

private val Ink = Color(0xFF17132B)
private val DeepViolet = Color(0xFF4C369B)

val DarkLumenColors =
    LumenColors(
        isDark = true,
        bgBase = Color(0xFF0B0B12),
        bgDeep = Color(0xFF140F24),
        accent = Color(0xFF8B7CFF),
        accentGlow = Color(0xFF5EE6FF),
        accentGradientStart = Color(0xFF9A8CFF),
        accentGradientEnd = Color(0xFF6A5AE0),
        accentFillStart = Color(0xFF9A8CFF),
        accentFillEnd = Color(0xFF6A5AE0),
        active = Color(0xFF5EE6FF),
        thumb = Color.White,
        progressStart = Color(0xFF8B7CFF),
        progressEnd = Color(0xFF5EE6FF),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.70f),
        textTertiary = Color.White.copy(alpha = 0.45f),
        glassTint = Color.Black.copy(alpha = 0.45f),
        glassBorderTop = Color.White.copy(alpha = 0.28f),
        glassBorderBottom = Color.White.copy(alpha = 0.08f),
        glassHighlight = Color.White.copy(alpha = 0.30f),
        outline = Color.Transparent,
        divider = Color.White.copy(alpha = 0.28f),
        glassShadow = Color(0xFF8B7CFF).copy(alpha = 0.12f),
        trackInactive = Color.White.copy(alpha = 0.18f),
        eyebrow = Color(0xFFB9B0FF),
        danger = Color(0xFFFF6B8B),
        scrim = Color.Black.copy(alpha = 0.45f),
        onAccent = Color.White,
        meshBlobs = listOf(Color(0xFF6A3FD0), Color(0xFFB0408F), Color(0xFF2A6FB8)),
    )

val LightLumenColors =
    LumenColors(
        isDark = false,
        bgBase = Color(0xFFF4F1FA),
        bgDeep = Color(0xFFE9E4F7),
        accent = Color(0xFF4F3CBF),
        accentGlow = Color(0xFF2FB8D8),
        accentGradientStart = Color(0xFF9A8CFF),
        accentGradientEnd = Color(0xFF6A5AE0),
        accentFillStart = Color(0xFFDACDFC),
        accentFillEnd = Color(0xFFBDBDF8),
        active = DeepViolet,
        thumb = Color(0xFF5A429C),
        progressStart = Color(0xFF8B7CFF),
        progressEnd = Color(0xFF5EE6FF),
        textPrimary = Ink,
        textSecondary = Ink.copy(alpha = 0.76f),
        textTertiary = Ink.copy(alpha = 0.68f),
        glassTint = Color.White.copy(alpha = 0.55f),
        glassBorderTop = Color.White.copy(alpha = 0.90f),
        glassBorderBottom = Ink.copy(alpha = 0.12f),
        glassHighlight = Color.White.copy(alpha = 0.90f),
        outline = Ink.copy(alpha = 0.55f),
        divider = Ink.copy(alpha = 0.14f),
        glassShadow = Color.Black.copy(alpha = 0.08f),
        trackInactive = Ink.copy(alpha = 0.26f),
        eyebrow = DeepViolet,
        danger = Color(0xFFA81A40),
        scrim = Ink.copy(alpha = 0.25f),
        onAccent = Ink,
        meshBlobs = listOf(Color(0xFFDCD3FF), Color(0xFFCDEBFF), Color(0xFFFFE0CF)),
    )

fun lerp(
    start: LumenColors,
    stop: LumenColors,
    fraction: Float,
): LumenColors {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop

    fun mix(pick: (LumenColors) -> Color): Color = lerp(pick(start), pick(stop), fraction)
    return LumenColors(
        isDark = if (fraction < HALFWAY) start.isDark else stop.isDark,
        bgBase = mix { it.bgBase },
        bgDeep = mix { it.bgDeep },
        accent = mix { it.accent },
        accentGlow = mix { it.accentGlow },
        accentGradientStart = mix { it.accentGradientStart },
        accentGradientEnd = mix { it.accentGradientEnd },
        accentFillStart = mix { it.accentFillStart },
        accentFillEnd = mix { it.accentFillEnd },
        active = mix { it.active },
        thumb = mix { it.thumb },
        progressStart = mix { it.progressStart },
        progressEnd = mix { it.progressEnd },
        textPrimary = mix { it.textPrimary },
        textSecondary = mix { it.textSecondary },
        textTertiary = mix { it.textTertiary },
        glassTint = mix { it.glassTint },
        glassBorderTop = mix { it.glassBorderTop },
        glassBorderBottom = mix { it.glassBorderBottom },
        glassHighlight = mix { it.glassHighlight },
        outline = mix { it.outline },
        divider = mix { it.divider },
        glassShadow = mix { it.glassShadow },
        trackInactive = mix { it.trackInactive },
        eyebrow = mix { it.eyebrow },
        danger = mix { it.danger },
        scrim = mix { it.scrim },
        onAccent = mix { it.onAccent },
        meshBlobs = start.meshBlobs.zip(stop.meshBlobs) { from, to -> lerp(from, to, fraction) },
    )
}

private const val HALFWAY = 0.5f
