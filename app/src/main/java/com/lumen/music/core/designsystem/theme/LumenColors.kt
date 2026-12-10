package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class LumenColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgDeep: Color,
    val accent: Color,
    val accentGlow: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val progressStart: Color,
    val progressEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val glassTint: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassHighlight: Color,
    val glassShadow: Color,
    val trackInactive: Color,
    val eyebrow: Color,
    val danger: Color,
    val scrim: Color,
    val onAccent: Color,
    val meshBlobs: List<Color>,
) {
    val accentGradient: Brush
        get() = Brush.linearGradient(listOf(accentGradientStart, accentGradientEnd))

    val progressGradient: Brush
        get() = Brush.horizontalGradient(listOf(progressStart, progressEnd))

    val glassBorder: Brush
        get() = Brush.verticalGradient(listOf(glassBorderTop, glassBorderBottom))
}

private val Ink = Color(0xFF17132B)

val DarkLumenColors =
    LumenColors(
        isDark = true,
        bgBase = Color(0xFF0B0B12),
        bgDeep = Color(0xFF140F24),
        accent = Color(0xFF8B7CFF),
        accentGlow = Color(0xFF5EE6FF),
        accentGradientStart = Color(0xFF9A8CFF),
        accentGradientEnd = Color(0xFF6A5AE0),
        progressStart = Color(0xFF8B7CFF),
        progressEnd = Color(0xFF5EE6FF),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.70f),
        textTertiary = Color.White.copy(alpha = 0.45f),
        glassTint = Color.Black.copy(alpha = 0.45f),
        glassBorderTop = Color.White.copy(alpha = 0.28f),
        glassBorderBottom = Color.White.copy(alpha = 0.08f),
        glassHighlight = Color.White.copy(alpha = 0.30f),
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
        accent = Color(0xFF6C5CE7),
        accentGlow = Color(0xFF2FB8D8),
        accentGradientStart = Color(0xFF9A8CFF),
        accentGradientEnd = Color(0xFF6A5AE0),
        progressStart = Color(0xFF8B7CFF),
        progressEnd = Color(0xFF5EE6FF),
        textPrimary = Ink,
        textSecondary = Ink.copy(alpha = 0.68f),
        textTertiary = Ink.copy(alpha = 0.45f),
        glassTint = Color.White.copy(alpha = 0.55f),
        glassBorderTop = Color.White.copy(alpha = 0.90f),
        glassBorderBottom = Color.White.copy(alpha = 0.50f),
        glassHighlight = Color.White.copy(alpha = 0.90f),
        glassShadow = Color.Black.copy(alpha = 0.08f),
        trackInactive = Ink.copy(alpha = 0.12f),
        eyebrow = Color(0xFF6C5CE7),
        danger = Color(0xFFE0446A),
        scrim = Ink.copy(alpha = 0.25f),
        onAccent = Color.White,
        meshBlobs = listOf(Color(0xFFDCD3FF), Color(0xFFCDEBFF), Color(0xFFFFE0CF)),
    )
