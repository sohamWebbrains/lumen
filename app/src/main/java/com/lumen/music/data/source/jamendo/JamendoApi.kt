package com.lumen.music.data.source.jamendo

import retrofit2.http.GET
import retrofit2.http.Query

interface JamendoApi {
    @Suppress("LongParameterList")
    @GET("tracks/")
    suspend fun tracks(
        @Query("id") id: String? = null,
        @Query("search") search: String? = null,
        @Query("tags") tags: String? = null,
        @Query("fuzzytags") fuzzyTags: String? = null,
        @Query("order") order: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("album_id") albumId: String? = null,
        @Query("type") type: String? = null,
        @Query("datebetween") dateBetween: String? = null,
        @Query("include") include: String? = INCLUDE_DEFAULT,
        @Query("audioformat") audioFormat: String? = FORMAT_STREAM,
        @Query("imagesize") imageSize: Int? = IMAGE_SIZE,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int = 0,
        @Query("audiodlformat") downloadFormat: String? = null,
    ): JamendoEnvelope<JamendoTrackDto>

    @GET("artists/")
    suspend fun artists(
        @Query("id") id: String? = null,
        @Query("namesearch") nameSearch: String? = null,
        @Query("order") order: String? = null,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int = 0,
    ): JamendoEnvelope<JamendoArtistDto>

    @GET("albums/")
    suspend fun albums(
        @Query("id") id: String? = null,
        @Query("artist_id") artistId: String? = null,
        @Query("namesearch") nameSearch: String? = null,
        @Query("order") order: String? = null,
        @Query("imagesize") imageSize: Int? = IMAGE_SIZE,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int = 0,
    ): JamendoEnvelope<JamendoAlbumDto>

    @GET("albums/tracks/")
    suspend fun albumTracks(
        @Query("id") id: String,
        @Query("audioformat") audioFormat: String? = FORMAT_STREAM,
        @Query("imagesize") imageSize: Int? = IMAGE_SIZE,
        @Query("track_type") trackType: String? = null,
    ): JamendoEnvelope<JamendoAlbumDto>

    @GET("playlists/")
    suspend fun playlists(
        @Query("id") id: String? = null,
        @Query("namesearch") nameSearch: String? = null,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int = 0,
    ): JamendoEnvelope<JamendoPlaylistDto>

    @GET("playlists/tracks/")
    suspend fun playlistTracks(
        @Query("id") id: String,
        @Query("audioformat") audioFormat: String? = FORMAT_STREAM,
        @Query("imagesize") imageSize: Int? = IMAGE_SIZE,
    ): JamendoEnvelope<JamendoPlaylistDto>

    companion object {
        const val BASE_URL = "https://api.jamendo.com/v3.0/"
        const val INCLUDE_DEFAULT = "musicinfo licenses stats"
        const val INCLUDE_LYRICS = "lyrics"
        const val FORMAT_LOW = "mp31"
        const val FORMAT_STREAM = "mp32"
        const val FORMAT_FLAC = "flac"
        const val IMAGE_SIZE = 600
        const val ORDER_POPULARITY_WEEK = "popularity_week"
        const val ORDER_POPULARITY_TOTAL = "popularity_total"
        const val ORDER_RELEASE_DESC = "releasedate_desc"
        const val TYPE_SINGLE = "single"
        const val MAX_LIMIT = 200
    }
}
