package com.lumen.music.core.designsystem.theme

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GlassStyleTest {
    @Test
    fun given_higherIntensity_when_tintFor_then_moreOpaqueAndBlurrier() {
        val low = GlassStyle(intensity = 0f)
        val high = GlassStyle(intensity = 1f)
        assertThat(high.tintFor(GlassTone.Regular, DarkLumenColors).alpha)
            .isGreaterThan(low.tintFor(GlassTone.Regular, DarkLumenColors).alpha)
        assertThat(low.blurRadius).isEqualTo(8.dp)
        assertThat(high.blurRadius).isEqualTo(48.dp)
    }

    @Test
    fun given_blurUnavailable_when_tintFor_then_fallbackIsMoreOpaque() {
        val blurred = GlassStyle(blurEnabled = true).tintFor(GlassTone.Thin, DarkLumenColors).alpha
        val fallback = GlassStyle(blurEnabled = false).tintFor(GlassTone.Thin, DarkLumenColors).alpha
        assertThat(fallback - blurred).isWithin(EPSILON).of(GlassStyle.FALLBACK_BOOST)
    }

    @Test
    fun given_tones_when_tintFor_then_thickerTonesAreMoreOpaque() {
        val style = GlassStyle()
        val thin = style.tintFor(GlassTone.Thin, DarkLumenColors).alpha
        val regular = style.tintFor(GlassTone.Regular, DarkLumenColors).alpha
        val thick = style.tintFor(GlassTone.Thick, DarkLumenColors).alpha
        assertThat(regular).isGreaterThan(thin)
        assertThat(thick).isGreaterThan(regular)
    }

    @Test
    fun given_lightTheme_when_tintFor_then_frostedHarder() {
        val style = GlassStyle()
        assertThat(style.tintFor(GlassTone.Regular, LightLumenColors).alpha)
            .isGreaterThan(style.tintFor(GlassTone.Regular, DarkLumenColors).alpha)
    }

    @Test
    fun given_extremeIntensity_when_tintFor_then_alphaStaysInRange() {
        val alpha = GlassStyle(intensity = 5f, blurEnabled = false).tintFor(GlassTone.Thick, LightLumenColors).alpha
        assertThat(alpha).isAtMost(1f)
    }

    private companion object {
        const val EPSILON = 1e-3f
    }
}
