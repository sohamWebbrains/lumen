package com.lumen.music.feature.home

import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.MixKind
import com.lumen.music.navigation.ContentTarget

object HomeFixtures {
    private val genres = GenreCatalog()

    private fun daily(
        number: Int,
        vararg ids: String,
    ) = Mix(
        Mix.dailyId(number),
        MixKind.Daily,
        number,
        genres.byIds(ids.toList()).sortedBy {
            ids.indexOf(it.id)
        },
        FixtureCatalog.Trending.shuffled(kotlin.random.Random(number)),
    )

    val Mixes: List<Mix> =
        listOf(
            daily(1, "ambient", "lofi"),
            daily(2, "indie", "acoustic"),
            daily(3, "electronic", "house"),
            daily(4, "jazz", "world"),
            Mix(Mix.idOf(MixKind.FreshFinds), MixKind.FreshFinds, 0, emptyList(), FixtureCatalog.FreshTracks),
            Mix(Mix.idOf(MixKind.NewForYou), MixKind.NewForYou, 0, emptyList(), FixtureCatalog.FreshTracks + FixtureCatalog.MidnightTracks),
            Mix(Mix.idOf(MixKind.Throwback), MixKind.Throwback, 0, emptyList(), FixtureCatalog.AmberFoldTracks),
            Mix(
                Mix.idOf(MixKind.OnRepeat),
                MixKind.OnRepeat,
                0,
                emptyList(),
                FixtureCatalog.AfterglowTracks + FixtureCatalog.MidnightTracks,
            ),
        )

    val Shortcuts: List<Shortcut> =
        FixtureCatalog.Playlists.take(3).map { playlist ->
            Shortcut(playlist.key, playlist.title, ShortcutKind.Artwork, ContentTarget.Playlist(playlist.key), playlist.artwork.thumbnail)
        } +
            Mixes.take(3).map { mix ->
                Shortcut(mix.playlistKey, mix.englishTitle, ShortcutKind.Mix, ContentTarget.Playlist(mix.playlistKey), mix = mix)
            }

    val RecentArtists: List<RecentArtist> =
        FixtureCatalog.Artists.take(5).map { RecentArtist(it.key, it.name, it.avatar.thumbnail) }

    val Ready: HomeUiState =
        HomeUiState(
            greeting = Greeting.Evening,
            shortcuts = SectionState.Ready(Shortcuts),
            mixes = SectionState.Ready(Mixes),
            trending = SectionState.Ready(FixtureCatalog.Trending),
            fresh = SectionState.Ready(FixtureCatalog.FreshTracks.take(3) + FixtureCatalog.FreshTracks.drop(3)),
            recentArtists = SectionState.Ready(RecentArtists),
            charts =
                SectionState.Ready(
                    FixtureCatalog.Playlists
                        .drop(3)
                        .ifEmpty { FixtureCatalog.Playlists }
                        .take(4),
                ),
        )
}
