package com.lumen.music.feature.genre

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.GenreTileColors
import com.lumen.music.domain.model.Genre

@Immutable
data class GenreLook(
    @param:DrawableRes val art: Int,
    val tint: Color,
    @param:StringRes val pageTitle: Int,
    @param:StringRes val tagline: Int,
)

object GenrePresentation {
    private val Looks: Map<String, GenreLook> =
        mapOf(
            "lofi" to GenreLook(R.drawable.genre_lofi, GenreTileColors.Lofi, R.string.genre_page_lofi, R.string.genre_tagline_lofi),
            "electronic" to
                GenreLook(
                    R.drawable.genre_electronic,
                    GenreTileColors.Electronic,
                    R.string.genre_page_electronic,
                    R.string.genre_tagline_electronic,
                ),
            "ambient" to
                GenreLook(
                    R.drawable.genre_ambient,
                    GenreTileColors.Ambient,
                    R.string.genre_page_ambient,
                    R.string.genre_tagline_ambient,
                ),
            "indie" to GenreLook(R.drawable.genre_indie, GenreTileColors.Indie, R.string.genre_page_indie, R.string.genre_tagline_indie),
            "jazz" to GenreLook(R.drawable.genre_jazz, GenreTileColors.Jazz, R.string.genre_page_jazz, R.string.genre_tagline_jazz),
            "acoustic" to
                GenreLook(
                    R.drawable.genre_acoustic,
                    GenreTileColors.Acoustic,
                    R.string.genre_page_acoustic,
                    R.string.genre_tagline_acoustic,
                ),
            "chill" to GenreLook(R.drawable.genre_chill, GenreTileColors.Chill, R.string.genre_page_chill, R.string.genre_tagline_chill),
            "cinematic" to
                GenreLook(
                    R.drawable.genre_cinematic,
                    GenreTileColors.Cinematic,
                    R.string.genre_page_cinematic,
                    R.string.genre_tagline_cinematic,
                ),
            "hiphop" to
                GenreLook(R.drawable.genre_hiphop, GenreTileColors.Hiphop, R.string.genre_page_hiphop, R.string.genre_tagline_hiphop),
            "house" to GenreLook(R.drawable.genre_house, GenreTileColors.House, R.string.genre_page_house, R.string.genre_tagline_house),
            "rnb" to GenreLook(R.drawable.genre_rnb, GenreTileColors.Rnb, R.string.genre_page_rnb, R.string.genre_tagline_rnb),
            "world" to GenreLook(R.drawable.genre_world, GenreTileColors.World, R.string.genre_page_world, R.string.genre_tagline_world),
        )

    private val Fallback = GenreLook(R.drawable.genre_lofi, GenreTileColors.Lofi, R.string.genre_page_lofi, R.string.genre_tagline_lofi)

    fun lookOrNull(genre: Genre): GenreLook? = Looks[genre.id]

    fun look(genre: Genre): GenreLook = lookOrNull(genre) ?: Fallback
}

@Composable
fun Genre.pageTitle(): String {
    val look = GenrePresentation.lookOrNull(this) ?: return title
    return stringResource(look.pageTitle)
}

@Composable
fun Genre.tagline(): String? {
    val look = GenrePresentation.lookOrNull(this) ?: return null
    return stringResource(look.tagline)
}
