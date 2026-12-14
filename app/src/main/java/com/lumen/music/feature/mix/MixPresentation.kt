package com.lumen.music.feature.mix

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.component.rememberMixArtSpec
import com.lumen.music.core.designsystem.theme.ArtPalette
import com.lumen.music.core.designsystem.theme.GenrePalette
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.MixKind

fun Mix.artPalette(): ArtPalette =
    when (kind) {
        MixKind.Daily -> GenrePalette.forGenre(genres.firstOrNull()?.id)
        MixKind.FreshFinds -> GenrePalette.FreshFinds
        MixKind.NewForYou -> GenrePalette.NewForYou
        MixKind.Throwback -> GenrePalette.Throwback
        MixKind.OnRepeat -> GenrePalette.OnRepeat
        MixKind.Similar -> GenrePalette.forSeed(id)
    }

fun Mix.secondaryPalette(): ArtPalette = if (kind == MixKind.Daily && genres.size > 1) GenrePalette.forGenre(genres[1].id) else artPalette()

@Composable
fun Mix.title(): String =
    when (kind) {
        MixKind.Daily -> stringResource(R.string.mix_daily, number)
        MixKind.FreshFinds -> stringResource(R.string.mix_fresh_finds)
        MixKind.NewForYou -> stringResource(R.string.mix_new_for_you)
        MixKind.Throwback -> stringResource(R.string.mix_throwback)
        MixKind.OnRepeat -> stringResource(R.string.mix_on_repeat)
        MixKind.Similar -> stringResource(R.string.mix_similar, Mix.similarArtistOf(id))
    }

@Composable
fun Mix.subtitle(): String =
    when (kind) {
        MixKind.Daily -> genres.joinToString(stringResource(R.string.mix_genre_separator)) { it.title }
        MixKind.FreshFinds -> stringResource(R.string.mix_fresh_finds_subtitle)
        MixKind.NewForYou -> stringResource(R.string.mix_new_for_you_subtitle)
        MixKind.Throwback -> stringResource(R.string.mix_throwback_subtitle)
        MixKind.OnRepeat -> stringResource(R.string.mix_on_repeat_subtitle)
        MixKind.Similar -> stringResource(R.string.mix_similar_subtitle, Mix.similarArtistOf(id))
    }

@Composable
fun rememberMixArt(
    mix: Mix,
    orbCenterX: Float = 0.5f,
): MixArtSpec = rememberMixArtSpec(mix.id + mix.genres.joinToString { it.id }, mix.artPalette(), mix.secondaryPalette(), orbCenterX)
