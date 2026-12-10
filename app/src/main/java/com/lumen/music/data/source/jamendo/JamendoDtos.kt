package com.lumen.music.data.source.jamendo

import com.lumen.music.data.network.LenientLongSerializer
import com.lumen.music.data.network.LenientStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JamendoHeadersDto(
    val status: String = "",
    val code: Int = 0,
    @SerialName("error_message") val errorMessage: String = "",
    @SerialName("results_count") val resultsCount: Int = 0,
    val next: String? = null,
)

@Serializable
data class JamendoEnvelope<T>(
    val headers: JamendoHeadersDto = JamendoHeadersDto(),
    val results: List<T> = emptyList(),
)

@Serializable
data class JamendoTagsDto(
    val genres: List<String> = emptyList(),
    val instruments: List<String> = emptyList(),
    val vartags: List<String> = emptyList(),
)

@Serializable
data class JamendoMusicInfoDto(
    val tags: JamendoTagsDto? = null,
)

@Serializable
data class JamendoStatsDto(
    @SerialName("rate_listened_total")
    @Serializable(with = LenientLongSerializer::class)
    val listened: Long = 0,
)

@Serializable
data class JamendoTrackDto(
    @Serializable(with = LenientStringSerializer::class) val id: String,
    val name: String = "",
    @Serializable(with = LenientLongSerializer::class) val duration: Long = 0,
    @SerialName("artist_id") @Serializable(with = LenientStringSerializer::class) val artistId: String = "",
    @SerialName("artist_name") val artistName: String? = null,
    @SerialName("album_id") @Serializable(with = LenientStringSerializer::class) val albumId: String = "",
    @SerialName("album_name") val albumName: String? = null,
    @SerialName("album_image") val albumImage: String? = null,
    val image: String? = null,
    val audio: String? = null,
    @SerialName("audiodownload") val audioDownload: String? = null,
    @SerialName("audiodownload_allowed") val downloadAllowed: Boolean = false,
    @SerialName("license_ccurl") val licenseUrl: String? = null,
    @SerialName("shareurl") val shareUrl: String? = null,
    @SerialName("releasedate") val releaseDate: String? = null,
    @Serializable(with = LenientLongSerializer::class) val position: Long = 0,
    val musicinfo: JamendoMusicInfoDto? = null,
    val stats: JamendoStatsDto? = null,
    val lyrics: String? = null,
)

@Serializable
data class JamendoArtistDto(
    @Serializable(with = LenientStringSerializer::class) val id: String,
    val name: String = "",
    val image: String? = null,
    val website: String? = null,
    @SerialName("shareurl") val shareUrl: String? = null,
)

@Serializable
data class JamendoArtistTracksDto(
    @Serializable(with = LenientStringSerializer::class) val id: String,
    val name: String = "",
    val image: String? = null,
    val tracks: List<JamendoTrackDto> = emptyList(),
)

@Serializable
data class JamendoAlbumDto(
    @Serializable(with = LenientStringSerializer::class) val id: String,
    val name: String = "",
    @SerialName("releasedate") val releaseDate: String? = null,
    @SerialName("artist_id") @Serializable(with = LenientStringSerializer::class) val artistId: String = "",
    @SerialName("artist_name") val artistName: String? = null,
    val image: String? = null,
    @SerialName("shareurl") val shareUrl: String? = null,
    val tracks: List<JamendoTrackDto> = emptyList(),
)

@Serializable
data class JamendoPlaylistDto(
    @Serializable(with = LenientStringSerializer::class) val id: String,
    val name: String = "",
    @SerialName("user_name") val userName: String? = null,
    @SerialName("shareurl") val shareUrl: String? = null,
    val tracks: List<JamendoTrackDto> = emptyList(),
)
