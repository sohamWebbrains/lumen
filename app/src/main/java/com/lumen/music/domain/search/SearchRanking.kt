package com.lumen.music.domain.search

import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.TextNormalizer

enum class MatchLevel {
    None,
    Contains,
    Prefix,
    Exact,
}

data class Scored<T>(
    val item: T,
    val level: MatchLevel,
    val popularity: Long,
)

sealed interface TopResult {
    val primaryLevel: MatchLevel
    val popularity: Long

    data class Song(
        val track: Track,
        override val primaryLevel: MatchLevel,
        override val popularity: Long,
    ) : TopResult

    data class ArtistResult(
        val artist: Artist,
        override val primaryLevel: MatchLevel,
        override val popularity: Long,
    ) : TopResult

    data class AlbumResult(
        val album: Album,
        override val primaryLevel: MatchLevel,
        override val popularity: Long,
    ) : TopResult

    data class PlaylistResult(
        val playlist: Playlist,
        override val primaryLevel: MatchLevel,
        override val popularity: Long,
    ) : TopResult
}

data class TopSearchResults(
    val query: String,
    val top: TopResult? = null,
    val songs: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val failedSources: Set<SourceId> = emptySet(),
    val offline: Boolean = false,
    val allFailed: Boolean = false,
) {
    val isEmpty: Boolean get() = songs.isEmpty() && artists.isEmpty() && albums.isEmpty() && playlists.isEmpty()
}

object SearchRanking {
    fun level(
        query: String,
        fields: List<String>,
    ): MatchLevel {
        val needle = TextNormalizer.normalize(query)
        if (needle.isEmpty()) return MatchLevel.None
        return fields.maxOfOrNull { levelOf(needle, TextNormalizer.normalize(it)) } ?: MatchLevel.None
    }

    fun <T> rank(
        items: List<T>,
        query: String,
        fields: (T) -> List<String>,
        popularity: (T) -> Long,
    ): List<Scored<T>> =
        items
            .map { Scored(it, level(query, fields(it)), popularity(it)) }
            .sortedWith(compareByDescending<Scored<T>> { it.level }.thenByDescending { it.popularity })

    fun rankTracks(
        tracks: List<Track>,
        query: String,
    ): List<Track> = rank(tracks, query, ::trackFields, ::trackPopularity).map { it.item }

    fun rankArtists(
        artists: List<Artist>,
        query: String,
    ): List<Artist> = rank(artists, query, { listOf(it.name) }, { it.followers ?: 0L }).map { it.item }

    fun rankAlbums(
        albums: List<Album>,
        query: String,
    ): List<Album> = rank(albums, query, { listOf(it.title, it.artist.name) }, { 0L }).map { it.item }

    fun rankPlaylists(
        playlists: List<Playlist>,
        query: String,
    ): List<Playlist> = rank(playlists, query, { listOfNotNull(it.title, it.owner) }, { it.trackCount.toLong() }).map { it.item }

    fun results(
        query: String,
        tracks: List<Track>,
        artists: List<Artist>,
        albums: List<Album>,
        playlists: List<Playlist>,
    ): TopSearchResults {
        val songs = rankTracks(tracks, query)
        val rankedArtists = rankArtists(artists, query)
        val rankedAlbums = rankAlbums(albums, query)
        val rankedPlaylists = rankPlaylists(playlists, query)
        return TopSearchResults(
            query = query,
            top = pickTop(query, songs, rankedArtists, rankedAlbums, rankedPlaylists),
            songs = songs,
            artists = rankedArtists,
            albums = rankedAlbums,
            playlists = rankedPlaylists,
        )
    }

    fun pickTop(
        query: String,
        songs: List<Track>,
        artists: List<Artist>,
        albums: List<Album>,
        playlists: List<Playlist>,
    ): TopResult? {
        val candidates =
            listOfNotNull(
                songs.firstOrNull()?.let { TopResult.Song(it, level(query, listOf(it.title)), trackPopularity(it)) },
                artists.firstOrNull()?.let { TopResult.ArtistResult(it, level(query, listOf(it.name)), it.followers ?: 0L) },
                albums.firstOrNull()?.let { TopResult.AlbumResult(it, level(query, listOf(it.title)), 0L) },
                playlists.firstOrNull()?.let { TopResult.PlaylistResult(it, level(query, listOf(it.title)), 0L) },
            )
        return candidates.maxWithOrNull(compareBy<TopResult> { it.primaryLevel }.thenBy { if (it is TopResult.Song) 1 else 0 })
    }

    private fun trackFields(track: Track): List<String> = listOf(track.title, track.artist.name)

    private fun trackPopularity(track: Track): Long = track.playCount ?: 0L

    private fun levelOf(
        needle: String,
        haystack: String,
    ): MatchLevel =
        when {
            haystack == needle -> MatchLevel.Exact
            haystack.startsWith(needle) -> MatchLevel.Prefix
            haystack.contains(needle) -> MatchLevel.Contains
            else -> MatchLevel.None
        }
}
