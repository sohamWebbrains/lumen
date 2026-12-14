package com.lumen.music.data.source.lrclib

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class LrclibLyricsDto(
    val id: Long = 0,
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("albumName") val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
)

interface LrclibApi {
    @GET("api/get")
    suspend fun get(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") durationSeconds: Long? = null,
    ): Response<LrclibLyricsDto>

    @GET("api/get/{id}")
    suspend fun byId(
        @Path("id") id: Long,
    ): Response<LrclibLyricsDto>

    @GET("api/search")
    suspend fun search(
        @Query("q") query: String? = null,
        @Query("track_name") trackName: String? = null,
        @Query("artist_name") artistName: String? = null,
    ): Response<List<LrclibLyricsDto>>

    companion object {
        const val BASE_URL = "https://lrclib.net/"
    }
}
