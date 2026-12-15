package com.lumen.music.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette
import org.junit.Test

class GlassContrastTest {
    private val themes = listOf(DarkLumenColors, LightLumenColors)
    private val tones = listOf(GlassTone.Thin, GlassTone.Regular, GlassTone.Thick)
    private val covers =
        listOf(Color.White, Color.Black, Color.Yellow, Color.Cyan, Color.Red, Color.Green, Color.Blue, Color.Magenta, Color.Gray).map {
            ArtworkPalette(vibrant = it, darkVibrant = it, muted = it, lightVibrant = it)
        }

    @Test
    fun given_anyArtwork_when_glassSitsOnIt_then_secondaryTextMeetsAa() {
        for (colors in themes) {
            val cover = if (colors.isDark) 0.5f else 0.4f
            for (palette in covers) {
                val behind = palette.vibrant.copy(alpha = cover).compositeOver(colors.bgBase)
                val minimum = GlassContrast.minimumTint(palette, colors)
                for (tone in tones) {
                    for (intensity in listOf(0f, GlassStyle.DEFAULT_INTENSITY, 1f)) {
                        val glass = GlassStyle(intensity).tintFor(tone, colors, minimum).compositeOver(behind)
                        assertWithMessage("$tone at $intensity on ${palette.vibrant}, dark=${colors.isDark}")
                            .that(GlassContrast.ratio(colors.textSecondary, glass))
                            .isAtLeast(GlassContrast.AA)
                    }
                }
            }
        }
    }

    @Test
    fun given_brightArtwork_when_tinted_then_moreOpaqueThanTheDesign() {
        val plain = GlassStyle().tintFor(GlassTone.Thin, DarkLumenColors)
        val raised = GlassStyle().tintFor(GlassTone.Thin, DarkLumenColors, GlassContrast.minimumTint(covers.first(), DarkLumenColors))

        assertThat(raised.alpha).isGreaterThan(plain.alpha)
    }

    @Test
    fun given_defaultPalette_when_tinted_then_designValuesStay() {
        for (colors in themes) {
            val minimum = GlassContrast.minimumTint(ArtworkPalette.Violet, colors)
            assertThat(GlassStyle().tintFor(GlassTone.Thin, colors, minimum)).isEqualTo(GlassStyle().tintFor(GlassTone.Thin, colors))
        }
    }

    @Test
    fun given_brightWash_when_textSitsDirectlyOnIt_then_washIsTonedDown() {
        val alpha = GlassContrast.readableWash(Color.White, 0.38f, DarkLumenColors)

        assertThat(alpha).isLessThan(0.38f)
        assertThat(
            GlassContrast.ratio(DarkLumenColors.textSecondary, Color.White.copy(alpha = alpha).compositeOver(DarkLumenColors.bgBase)),
        ).isAtLeast(GlassContrast.AA)
        assertThat(GlassContrast.readableWash(ArtworkPalette.Violet.vibrant, 0.38f, DarkLumenColors)).isEqualTo(0.38f)
    }
}
