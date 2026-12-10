package com.lumen.music.data.source.fixture

import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSource.Companion.PAGE_SIZE
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.TextNormalizer
import javax.inject.Inject

class FixtureMusicSource
    @Inject
    constructor() : MusicSource {
        override val id: SourceId = SourceId.FIXTURE

        override suspend fun search(
            query: String,
            page: Int,
        ): List<Track> = FixtureCatalog.AllTracks.filter { matches(query, it.title, it.artist.name) }.page(page)

        override suspend fun trending(page: Int): List<Track> = FixtureCatalog.Trending.page(page)

        override suspend fun trendingByGenre(
            genre: Genre,
            page: Int,
        ): List<Track> = FixtureCatalog.AllTracks.filter { it.genre.equals(genre.title, ignoreCase = true) }.page(page)

        override suspend fun freshFinds(page: Int): List<Track> = FixtureCatalog.FreshTracks.page(page)

        override suspend fun newReleases(
            genres: List<Genre>,
            page: Int,
        ): List<Track> = (FixtureCatalog.FreshTracks + FixtureCatalog.AmberFoldTracks).page(page)

        override suspend fun searchArtists(
            query: String,
            page: Int,
        ): List<Artist> = FixtureCatalog.Artists.filter { matches(query, it.name) }.page(page)

        override suspend fun searchAlbums(
            query: String,
            page: Int,
        ): List<Album> = FixtureCatalog.Albums.filter { matches(query, it.title, it.artist.name) }.page(page)

        override suspend fun searchPlaylists(
            query: String,
            page: Int,
        ): List<Playlist> =
            FixtureCatalog.Playlists.filter { matches(query, it.title, it.owner.orEmpty(), it.description.orEmpty()) }.page(page)

        override suspend fun popularArtists(
            genre: Genre?,
            page: Int,
        ): List<Artist> = FixtureCatalog.Artists.page(page)

        override suspend fun track(id: String): Track? = FixtureCatalog.AllTracks.firstOrNull { it.key.rawId == id }

        override suspend fun artist(id: String): Artist? = FixtureCatalog.Artists.firstOrNull { ContentKey.rawIdOf(it.key) == id }

        override suspend fun artistTracks(
            id: String,
            page: Int,
        ): List<Track> =
            FixtureCatalog.AllTracks
                .filter { ContentKey.rawIdOf(it.artist.key) == id }
                .sortedByDescending { it.playCount }
                .page(page)

        override suspend fun artistAlbums(
            id: String,
            page: Int,
        ): List<Album> = FixtureCatalog.Albums.filter { ContentKey.rawIdOf(it.artist.key) == id }.page(page)

        override suspend fun artistSingles(
            id: String,
            page: Int,
        ): List<Track> =
            listOf(FixtureCatalog.WireGardenEtude, FixtureCatalog.PeachGeometry)
                .filter {
                    ContentKey.rawIdOf(it.artist.key) ==
                        id
                }.page(page)

        override suspend fun relatedArtists(id: String): List<Artist> =
            FixtureCatalog.Artists
                .filterNot {
                    ContentKey.rawIdOf(it.key) == id
                }.take(RELATED)

        override suspend fun album(id: String): Album? = FixtureCatalog.Albums.firstOrNull { ContentKey.rawIdOf(it.key) == id }

        override suspend fun playlist(id: String): Playlist? = FixtureCatalog.Playlists.firstOrNull { ContentKey.rawIdOf(it.key) == id }

        override suspend fun lyrics(track: Track): Lyrics? =
            FixtureCatalog.ApricotLyrics.takeIf {
                track.key ==
                    FixtureCatalog.ApricotReceiver.key
            }

        override suspend fun streamUri(
            track: Track,
            quality: AudioQuality,
        ): String? = null

        private fun matches(
            query: String,
            vararg fields: String,
        ): Boolean {
            val needle = TextNormalizer.normalize(query)
            return needle.isEmpty() || fields.any { TextNormalizer.normalize(it).contains(needle) }
        }

        private fun <T> List<T>.page(page: Int): List<T> = drop(page.coerceAtLeast(0) * PAGE_SIZE).take(PAGE_SIZE)

        private companion object {
            const val RELATED = 4
        }
    }
