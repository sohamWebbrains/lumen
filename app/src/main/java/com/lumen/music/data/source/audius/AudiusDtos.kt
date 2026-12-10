package com.lumen.music.data.source.audius

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudiusEnvelope<T>(
    val data: T? = null,
)

@Serializable
data class AudiusImageDto(
    @SerialName("150x150") val small: String? = null,
    @SerialName("480x480") val medium: String? = null,
    @SerialName("1000x1000") val large: String? = null,
    val mirrors: List<String> = emptyList(),
)

@Serializable
data class AudiusCoverDto(
    @SerialName("640x") val medium: String? = null,
    @SerialName("2000x") val large: String? = null,
    val mirrors: List<String> = emptyList(),
)

@Serializable
data class AudiusUserDto(
    val id: String,
    val name: String = "",
    val handle: String? = null,
    @SerialName("profile_picture") val profilePicture: AudiusImageDto? = null,
    @SerialName("cover_photo") val coverPhoto: AudiusCoverDto? = null,
    @SerialName("follower_count") val followerCount: Long? = null,
    val bio: String? = null,
    @SerialName("track_count") val trackCount: Int? = null,
    @SerialName("is_deactivated") val isDeactivated: Boolean = false,
)

@Serializable
data class AudiusAccessDto(
    val stream: Boolean = true,
)

@Serializable
data class AudiusTrackDto(
    val id: String,
    val title: String = "",
    val duration: Long = 0,
    val genre: String? = null,
    @SerialName("play_count") val playCount: Long? = null,
    val permalink: String? = null,
    val artwork: AudiusImageDto? = null,
    val license: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val user: AudiusUserDto? = null,
    @SerialName("is_streamable") val isStreamable: Boolean = true,
    @SerialName("is_delete") val isDelete: Boolean = false,
    @SerialName("is_stream_gated") val isStreamGated: Boolean = false,
    val access: AudiusAccessDto? = null,
)

@Serializable
data class AudiusPlaylistDto(
    val id: String,
    @SerialName("playlist_name") val name: String = "",
    @SerialName("is_album") val isAlbum: Boolean = false,
    val artwork: AudiusImageDto? = null,
    val description: String? = null,
    val user: AudiusUserDto? = null,
    val tracks: List<AudiusTrackDto> = emptyList(),
    @SerialName("track_count") val trackCount: Int? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val permalink: String? = null,
    @SerialName("is_delete") val isDelete: Boolean = false,
    @SerialName("is_private") val isPrivate: Boolean = false,
)

@Serializable
data class AudiusAutocompleteDto(
    val albums: List<AudiusPlaylistDto> = emptyList(),
    val playlists: List<AudiusPlaylistDto> = emptyList(),
    val tracks: List<AudiusTrackDto> = emptyList(),
    val users: List<AudiusUserDto> = emptyList(),
)

@Serializable
data class AudiusHostsDto(
    val data: List<String> = emptyList(),
)
