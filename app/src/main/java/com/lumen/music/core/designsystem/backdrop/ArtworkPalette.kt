package com.lumen.music.core.designsystem.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.lumen.music.core.designsystem.theme.BrandColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ArtworkPalette(
    val vibrant: Color,
    val darkVibrant: Color,
    val muted: Color,
    val lightVibrant: Color,
) {
    companion object {
        const val MIN_SWATCHES = 3

        val Violet =
            ArtworkPalette(
                vibrant = BrandColors.Violet,
                darkVibrant = BrandColors.DeepViolet,
                muted = BrandColors.Orchid,
                lightVibrant = BrandColors.Cyan,
            )

        fun fromSwatches(
            vibrant: Int?,
            darkVibrant: Int?,
            muted: Int?,
            lightVibrant: Int?,
            swatchCount: Int,
            fallback: ArtworkPalette = Violet,
        ): ArtworkPalette {
            if (swatchCount < MIN_SWATCHES) return fallback
            val primary = vibrant ?: lightVibrant ?: muted ?: darkVibrant ?: return fallback
            return ArtworkPalette(
                vibrant = Color(primary),
                darkVibrant = Color(darkVibrant ?: muted ?: primary),
                muted = Color(muted ?: darkVibrant ?: primary),
                lightVibrant = Color(lightVibrant ?: vibrant ?: primary),
            )
        }

        fun from(
            palette: Palette,
            fallback: ArtworkPalette = Violet,
        ): ArtworkPalette =
            fromSwatches(
                vibrant = palette.vibrantSwatch?.rgb,
                darkVibrant = palette.darkVibrantSwatch?.rgb,
                muted = palette.mutedSwatch?.rgb,
                lightVibrant = palette.lightVibrantSwatch?.rgb,
                swatchCount = palette.swatches.size,
                fallback = fallback,
            )
    }
}

val LocalArtworkPalette = staticCompositionLocalOf { ArtworkPalette.Violet }

fun Bitmap.toArtworkPalette(fallback: ArtworkPalette = ArtworkPalette.Violet): ArtworkPalette =
    ArtworkPalette.from(Palette.from(this).maximumColorCount(PALETTE_COLORS).generate(), fallback)

object ArtworkPaletteCache {
    private const val MAX_ENTRIES = 64
    private val cache = LruCache<String, ArtworkPalette>(MAX_ENTRIES)

    operator fun get(key: String): ArtworkPalette? = cache.get(key)

    operator fun set(
        key: String,
        palette: ArtworkPalette,
    ) {
        cache.put(key, palette)
    }

    fun clear() {
        cache.evictAll()
    }
}

suspend fun extractArtworkPalette(
    context: Context,
    model: Any,
    fallback: ArtworkPalette = ArtworkPalette.Violet,
): ArtworkPalette {
    val key = model.toString()
    ArtworkPaletteCache[key]?.let { return it }
    val request =
        ImageRequest
            .Builder(context)
            .data(model)
            .size(SAMPLE_SIZE)
            .allowHardware(false)
            .build()
    val result = SingletonImageLoader.get(context).execute(request)
    val bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return fallback
    val palette = withContext(Dispatchers.Default) { bitmap.toArtworkPalette(fallback) }
    ArtworkPaletteCache[key] = palette
    return palette
}

@Composable
fun rememberArtworkPalette(
    model: Any?,
    fallback: ArtworkPalette = ArtworkPalette.Violet,
): ArtworkPalette {
    val context = LocalContext.current
    var palette by remember(model) { mutableStateOf(model?.let { ArtworkPaletteCache[it.toString()] } ?: fallback) }
    LaunchedEffect(model) {
        if (model != null) palette = extractArtworkPalette(context, model, fallback)
    }
    return palette
}

private const val PALETTE_COLORS = 16
private const val SAMPLE_SIZE = 128
