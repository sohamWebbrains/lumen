package com.lumen.music.data.source

import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track

@Suppress("TooManyFunctions")
interface MusicSource {
    val id: SourceId

    suspend fun search(
        query: String,
        page: Int,
    ): List<Track>

    suspend fun trending(page: Int): List<Track>

    suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track>

    suspend fun freshFinds(page: Int): List<Track> = emptyList()

    suspend fun newReleases(
        genres: List<Genre>,
        page: Int,
    ): List<Track> = emptyList()

    suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> = emptyList()

    suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> = emptyList()

    suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> = emptyList()

    suspend fun popularArtists(
        genre: Genre?,
        page: Int,
    ): List<Artist> = emptyList()

    suspend fun track(id: String): Track?

    suspend fun artist(id: String): Artist?

    suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track>

    suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> = emptyList()

    suspend fun artistSingles(
        id: String,
        page: Int,
    ): List<Track> = emptyList()

    suspend fun relatedArtists(id: String): List<Artist> = emptyList()

    suspend fun album(id: String): Album? = null

    suspend fun playlist(id: String): Playlist?

    suspend fun lyrics(track: Track): Lyrics? = null

    suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String?

    suspend fun downloadUri(
        track: Track,
        quality: AudioQuality,
    ): String? = streamUri(track, quality)

    suspend fun homeFeed(): List<HomeShelf> = emptyList()

    suspend fun charts(region: String): List<Playlist> = emptyList()

    suspend fun radio(seed: Track): List<Track> = emptyList()

    suspend fun searchSuggestions(query: String): List<String> = emptyList()

    suspend fun importPlaylist(url: String): Playlist? = null

    fun canImport(url: String): Boolean = false

    companion object {
        const val PAGE_SIZE = 20
    }
}
