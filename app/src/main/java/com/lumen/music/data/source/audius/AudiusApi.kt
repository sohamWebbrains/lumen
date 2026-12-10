package com.lumen.music.data.source.audius

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AudiusApi {
    @GET("v1/tracks/trending")
    suspend fun trending(
        @Query("genre") genre: String? = null,
        @Query("time") time: String? = null,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusTrackDto>>

    @GET("v1/tracks/trending/underground")
    suspend fun undergroundTrending(
        @Query("genre") genre: String? = null,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusTrackDto>>

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusTrackDto>>

    @GET("v1/users/search")
    suspend fun searchUsers(
        @Query("query") query: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusUserDto>>

    @GET("v1/playlists/search")
    suspend fun searchPlaylists(
        @Query("query") query: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusPlaylistDto>>

    @GET("v1/search/autocomplete")
    suspend fun autocomplete(
        @Query("query") query: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<AudiusAutocompleteDto>

    @GET("v1/tracks/{id}")
    suspend fun track(
        @Path("id") id: String,
    ): AudiusEnvelope<AudiusTrackDto>

    @GET("v1/users/{id}")
    suspend fun user(
        @Path("id") id: String,
    ): AudiusEnvelope<AudiusUserDto>

    @GET("v1/users/{id}/tracks")
    suspend fun userTracks(
        @Path("id") id: String,
        @Query("sort") sort: String? = null,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusTrackDto>>

    @GET("v1/users/{id}/albums")
    suspend fun userAlbums(
        @Path("id") id: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusPlaylistDto>>

    @GET("v1/users/{id}/related")
    suspend fun relatedUsers(
        @Path("id") id: String,
        @Query("limit") limit: Int,
    ): AudiusEnvelope<List<AudiusUserDto>>

    @GET("v1/playlists/{id}")
    suspend fun playlist(
        @Path("id") id: String,
    ): AudiusEnvelope<List<AudiusPlaylistDto>>

    @GET("v1/playlists/{id}/tracks")
    suspend fun playlistTracks(
        @Path("id") id: String,
    ): AudiusEnvelope<List<AudiusTrackDto>>

    companion object {
        const val PLACEHOLDER_BASE_URL = "https://api.audius.co/"
        const val SORT_PLAYS = "plays"
        const val SORT_DATE = "date"
        const val TIME_WEEK = "week"
    }
}
