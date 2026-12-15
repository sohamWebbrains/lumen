@file:UseSerializers(LocalDateSerializer::class)

package com.lumen.music.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

@Serializable
data class Artwork(
    val small: String?,
    val medium: String?,
    val large: String?,
    val mirrors: List<String> = emptyList(),
) {
    val best: String? get() = large ?: medium ?: small

    val thumbnail: String? get() = small ?: medium ?: large

    val isEmpty: Boolean get() = small == null && medium == null && large == null

    companion object {
        val None = Artwork(null, null, null)

        fun single(url: String?): Artwork = if (url.isNullOrBlank()) None else Artwork(url, url, url)
    }
}

@Serializable
data class ArtistRef(
    val key: String,
    val name: String,
)

@Serializable
data class AlbumRef(
    val key: String,
    val title: String,
)

@Serializable
data class License(
    val name: String,
    val url: String?,
)

@Serializable
data class TrackCredits(
    val writtenBy: List<String> = emptyList(),
    val producedBy: List<String> = emptyList(),
)

@Serializable
data class Track(
    val key: TrackKey,
    val source: SourceId,
    val title: String,
    val artist: ArtistRef,
    val album: AlbumRef?,
    val durationMs: Long,
    val artwork: Artwork,
    val genre: String?,
    val playCount: Long?,
    val license: License?,
    val shareUrl: String?,
    val releaseDate: LocalDate? = null,
    val credits: TrackCredits? = null,
)

@Serializable
data class Artist(
    val key: String,
    val source: SourceId,
    val name: String,
    val avatar: Artwork,
    val cover: Artwork?,
    val followers: Long?,
    val bio: String?,
    val shareUrl: String? = null,
)

@Serializable
data class Album(
    val key: String,
    val source: SourceId,
    val title: String,
    val artist: ArtistRef,
    val artwork: Artwork,
    val releaseDate: LocalDate?,
    val tracks: List<Track>,
    val trackCount: Int = tracks.size,
    val shareUrl: String? = null,
)

@Serializable
data class Playlist(
    val key: String,
    val source: SourceId,
    val title: String,
    val owner: String?,
    val artwork: Artwork,
    val description: String?,
    val tracks: List<Track>,
    val trackCount: Int = tracks.size,
    val ownerAvatar: Artwork = Artwork.None,
    val shareUrl: String? = null,
)

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val provider: String? = null,
)

data class Genre(
    val id: String,
    val title: String,
    val audiusGenre: String?,
    val jamendoTags: List<String>,
    val artRes: Int? = null,
)

enum class AudioQuality {
    Low,
    Normal,
    High,
    VeryHigh,
}
