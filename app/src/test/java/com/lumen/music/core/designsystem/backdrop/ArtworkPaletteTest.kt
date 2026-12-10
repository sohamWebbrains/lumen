package com.lumen.music.core.designsystem.backdrop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkPaletteTest {
    private val red = Color(0xFFE53935).toArgb()
    private val navy = Color(0xFF1A237E).toArgb()
    private val olive = Color(0xFF827717).toArgb()
    private val sky = Color(0xFF81D4FA).toArgb()

    @Test
    fun given_tooFewSwatches_when_fromSwatches_then_fallback() {
        val result = ArtworkPalette.fromSwatches(red, navy, olive, sky, swatchCount = 2)

        assertThat(result).isEqualTo(ArtworkPalette.Violet)
    }

    @Test
    fun given_noUsableSwatch_when_fromSwatches_then_fallback() {
        val custom = ArtworkPalette(Color.Red, Color.Green, Color.Blue, Color.White)

        val result = ArtworkPalette.fromSwatches(null, null, null, null, swatchCount = 8, fallback = custom)

        assertThat(result).isEqualTo(custom)
    }

    @Test
    fun given_allSwatches_when_fromSwatches_then_mapsEachRole() {
        val result = ArtworkPalette.fromSwatches(red, navy, olive, sky, swatchCount = 6)

        assertThat(result).isEqualTo(ArtworkPalette(Color(red), Color(navy), Color(olive), Color(sky)))
    }

    @Test
    fun given_missingRoles_when_fromSwatches_then_borrowsFromNeighbours() {
        val result = ArtworkPalette.fromSwatches(null, null, olive, sky, swatchCount = 4)

        assertThat(result.vibrant).isEqualTo(Color(sky))
        assertThat(result.darkVibrant).isEqualTo(Color(olive))
        assertThat(result.muted).isEqualTo(Color(olive))
        assertThat(result.lightVibrant).isEqualTo(Color(sky))
    }

    @Test
    fun given_solidColorBitmap_when_toArtworkPalette_then_fallback() {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.GRAY)

        assertThat(bitmap.toArtworkPalette()).isEqualTo(ArtworkPalette.Violet)
    }

    @Test
    fun given_colorfulBitmap_when_toArtworkPalette_then_extractsColors() {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        listOf(red, navy, olive, sky).forEachIndexed { index, color ->
            paint.color = color
            canvas.drawRect(0f, index * 16f, 64f, (index + 1) * 16f, paint)
        }

        val result = bitmap.toArtworkPalette()

        assertThat(result).isNotEqualTo(ArtworkPalette.Violet)
    }
}
