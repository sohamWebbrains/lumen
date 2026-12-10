package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.designsystem.theme.GenrePalette
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun ArtworkImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.xs,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: MixArtSpec? = null,
) {
    val palette = LocalArtworkPalette.current
    val gradient = Brush.linearGradient(listOf(palette.vibrant, palette.darkVibrant))
    Box(
        modifier
            .clip(shape)
            .then(if (placeholder == null) Modifier.background(gradient) else Modifier.drawBehind { drawMixArt(placeholder) }),
    ) {
        if (model != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(model)
                        .crossfade(true)
                        .build(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun rememberArtworkPlaceholder(
    seed: String,
    genre: String?,
): MixArtSpec {
    val palette = GenrePalette.forTrackGenre(genre) ?: GenrePalette.forSeed(seed)
    return rememberMixArtSpec(seed, palette, GenrePalette.forSeed(seed + genre))
}
