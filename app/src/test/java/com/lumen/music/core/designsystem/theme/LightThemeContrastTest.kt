package com.lumen.music.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class LightThemeContrastTest {
    private val colors = LightLumenColors

    private fun contrast(
        text: Color,
        background: Color,
    ): Float {
        val first = text.compositeOver(background).luminance() + OFFSET
        val second = background.luminance() + OFFSET
        return maxOf(first, second) / minOf(first, second)
    }

    private val pages = listOf(colors.bgBase, colors.bgDeep) + colors.meshBlobs
    private val surfaces =
        pages +
            pages.flatMap { page ->
                listOf(GlassTone.Thin, GlassTone.Regular, GlassTone.Thick).map {
                    GlassStyle(intensity = 0f).tintFor(it, colors).compositeOver(page)
                }
            }

    @Test
    fun given_lightTheme_when_textShown_then_meetsAaOnEverySurface() {
        val texts =
            mapOf(
                "textPrimary" to colors.textPrimary,
                "textSecondary" to colors.textSecondary,
                "textTertiary" to colors.textTertiary,
                "eyebrow" to colors.eyebrow,
                "accent" to colors.accent,
                "active" to colors.active,
                "danger" to colors.danger,
            )
        texts.forEach { (name, color) ->
            surfaces.forEach { surface -> assertWithMessage("$name on $surface").that(contrast(color, surface)).isAtLeast(AA) }
        }
    }

    @Test
    fun given_lightTheme_when_accentButtonShown_then_labelMeetsAa() {
        listOf(colors.accentFillStart, colors.accentFillEnd).forEach { fill ->
            assertWithMessage("onAccent on $fill").that(contrast(colors.onAccent, fill)).isAtLeast(AA)
        }
    }

    @Test
    fun given_lightTheme_when_controlShown_then_edgeMeetsNonTextContrast() {
        surfaces.forEach { surface ->
            assertWithMessage("outline on $surface").that(contrast(colors.outline, surface)).isAtLeast(CONTROL)
        }
    }

    @Test
    fun given_lightTheme_when_genreTileShown_then_whiteTitleMeetsAa() {
        val tints =
            with(GenreTileColors) {
                listOf(Lofi, Electronic, Ambient, Indie, Jazz, Acoustic, Chill, Cinematic, Hiphop, House, Rnb, World)
            }
        tints.forEach { tint ->
            val tile = tint.copy(alpha = TILE_ALPHA).compositeOver(Color.White)
            assertWithMessage("title on $tint").that(contrast(Color.White, tile)).isAtLeast(AA)
        }
    }

    @Test
    fun given_themeFade_when_halfway_then_mixesColorsAndLandsExactly() {
        assertWithMessage("start").that(lerp(DarkLumenColors, LightLumenColors, 0f)).isSameInstanceAs(DarkLumenColors)
        assertWithMessage("end").that(lerp(DarkLumenColors, LightLumenColors, 1f)).isSameInstanceAs(LightLumenColors)
        val middle = lerp(DarkLumenColors, LightLumenColors, 0.5f).bgBase.luminance()
        assertWithMessage("middle").that(middle).isGreaterThan(DarkLumenColors.bgBase.luminance())
        assertWithMessage("middle").that(middle).isLessThan(LightLumenColors.bgBase.luminance())
    }

    private companion object {
        const val AA = 4.5f
        const val CONTROL = 3f
        const val TILE_ALPHA = 0.82f
        const val OFFSET = 0.05f
    }
}
