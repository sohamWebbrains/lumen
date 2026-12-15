package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import coil3.decode.DataSource
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.designsystem.theme.GenrePalette
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ArtworkImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.xs,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: MixArtSpec? = null,
) {
    var covered by remember(model) { mutableStateOf(false) }
    val backdrop = if (placeholder == null) Modifier.background(paletteGradient()) else Modifier.mixArt(placeholder, covered)
    Box(
        modifier
            .then(if (contentDescription == null) Modifier else Modifier.imageLabel(contentDescription))
            .clip(shape)
            .then(backdrop),
    ) {
        if (model != null) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val request =
                remember(context, model) {
                    ImageRequest
                        .Builder(context)
                        .data(model)
                        .crossfade(CROSSFADE_MILLIS)
                        .build()
                }
            AsyncImage(
                model = request,
                onSuccess = { success ->
                    if (success.result.dataSource == DataSource.MEMORY_CACHE) {
                        covered = true
                    } else {
                        scope.launch {
                            delay(CROSSFADE_MILLIS * 2L)
                            covered = true
                        }
                    }
                },
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private const val CROSSFADE_MILLIS = 150

@Composable
private fun paletteGradient(): Brush {
    val palette = LocalArtworkPalette.current
    return remember(palette) { Brush.linearGradient(listOf(palette.vibrant, palette.darkVibrant)) }
}

private fun Modifier.imageLabel(label: String): Modifier =
    semantics {
        contentDescription = label
        role = Role.Image
    }

@Composable
fun rememberArtworkPlaceholder(
    seed: String,
    genre: String?,
): MixArtSpec {
    val palette = GenrePalette.forTrackGenre(genre) ?: GenrePalette.forSeed(seed)
    return rememberMixArtSpec(seed, palette, GenrePalette.forSeed(seed + genre))
}
