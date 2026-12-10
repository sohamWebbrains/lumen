package com.lumen.music.data.source.jamendo

import com.lumen.music.data.source.common.parseLeadingIsoDate
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

object JamendoMapper {
    const val WEB_BASE = "https://www.jamendo.com"
    private const val MS_PER_SECOND = 1000L
    private const val WIDTH_SMALL = "200"
    private const val WIDTH_MEDIUM = "400"
    private const val WIDTH_LARGE = "600"

    fun track(
        dto: JamendoTrackDto,
        fallbackArtist: ArtistRef? = null,
        fallbackAlbum: AlbumRef? = null,
        fallbackImage: String? = null,
    ): Track {
        val artist =
            if (dto.artistId.isNotBlank()) {
                ArtistRef(ContentKey.of(SourceId.JAMENDO, dto.artistId), dto.artistName.orEmpty())
            } else {
                fallbackArtist ?: ArtistRef(ContentKey.of(SourceId.JAMENDO, ""), dto.artistName.orEmpty())
            }
        val album =
            if (dto.albumId.isNotBlank() && dto.albumId != "0") {
                AlbumRef(ContentKey.of(SourceId.JAMENDO, dto.albumId), dto.albumName.orEmpty())
            } else {
                fallbackAlbum
            }
        return Track(
            key = TrackKey.of(SourceId.JAMENDO, dto.id),
            source = SourceId.JAMENDO,
            title = dto.name.trim(),
            artist = artist,
            album = album,
            durationMs = dto.duration * MS_PER_SECOND,
            artwork = artwork(dto.image ?: dto.albumImage ?: fallbackImage),
            genre =
                dto.musicinfo
                    ?.tags
                    ?.genres
                    ?.firstOrNull()
                    ?.let(::prettyTag),
            playCount = dto.stats?.listened,
            license = license(dto.licenseUrl),
            shareUrl = dto.shareUrl ?: "$WEB_BASE/track/${dto.id}",
            releaseDate = parseLeadingIsoDate(dto.releaseDate),
        )
    }

    fun tracks(items: List<JamendoTrackDto>): List<Track> = items.filter { !it.audio.isNullOrBlank() }.map { track(it) }

    fun artist(dto: JamendoArtistDto): Artist =
        Artist(
            key = ContentKey.of(SourceId.JAMENDO, dto.id),
            source = SourceId.JAMENDO,
            name = dto.name,
            avatar = artwork(dto.image),
            cover = null,
            followers = null,
            bio = null,
            shareUrl = dto.shareUrl ?: "$WEB_BASE/artist/${dto.id}",
        )

    fun album(dto: JamendoAlbumDto): Album {
        val artistRef = ArtistRef(ContentKey.of(SourceId.JAMENDO, dto.artistId), dto.artistName.orEmpty())
        val albumRef = AlbumRef(ContentKey.of(SourceId.JAMENDO, dto.id), dto.name)
        val tracks =
            dto.tracks
                .filter { !it.audio.isNullOrBlank() }
                .sortedBy { it.position }
                .map { track(it, artistRef, albumRef, dto.image) }
        return Album(
            key = albumRef.key,
            source = SourceId.JAMENDO,
            title = dto.name,
            artist = artistRef,
            artwork = artwork(dto.image),
            releaseDate = parseLeadingIsoDate(dto.releaseDate),
            tracks = tracks,
            trackCount = tracks.size,
            shareUrl = dto.shareUrl ?: "$WEB_BASE/album/${dto.id}",
        )
    }

    fun playlist(dto: JamendoPlaylistDto): Playlist {
        val tracks =
            dto.tracks
                .filter { !it.audio.isNullOrBlank() }
                .sortedBy { it.position }
                .map { track(it) }
        return Playlist(
            key = ContentKey.of(SourceId.JAMENDO, dto.id),
            source = SourceId.JAMENDO,
            title = dto.name,
            owner = displayOwner(dto.userName),
            artwork = tracks.firstOrNull()?.artwork ?: Artwork.None,
            description = null,
            tracks = tracks,
            trackCount = tracks.size,
            shareUrl = dto.shareUrl ?: "$WEB_BASE/playlist/${dto.id}",
        )
    }

    fun license(url: String?): License? {
        if (url.isNullOrBlank()) return null
        val segments =
            url
                .toHttpUrlOrNull()
                ?.pathSegments
                ?.filter { it.isNotBlank() }
                .orEmpty()
        val index = segments.indexOf("licenses")
        val name =
            when {
                index >= 0 && segments.size > index + 1 -> {
                    val kind = segments[index + 1].uppercase(Locale.ROOT)
                    val version = segments.getOrNull(index + 2)
                    listOfNotNull("CC", kind, version).joinToString(" ")
                }

                segments.firstOrNull() == "publicdomain" -> {
                    listOfNotNull("CC0", segments.getOrNull(2)).joinToString(" ")
                }

                else -> {
                    "Creative Commons"
                }
            }
        return License(name, url)
    }

    fun artwork(url: String?): Artwork {
        if (url.isNullOrBlank()) return Artwork.None
        val parsed = url.toHttpUrlOrNull()
        if (parsed == null || parsed.queryParameter("width") == null) return Artwork.single(url)

        fun sized(width: String) =
            parsed
                .newBuilder()
                .setQueryParameter("width", width)
                .build()
                .toString()
        return Artwork(small = sized(WIDTH_SMALL), medium = sized(WIDTH_MEDIUM), large = sized(WIDTH_LARGE))
    }

    fun displayOwner(name: String?): String? {
        val value = name?.trim().orEmpty()
        if (value.isEmpty()) return null
        return if ('@' in value) value.substringBefore('@') else value
    }

    private fun prettyTag(tag: String): String =
        when (tag.lowercase(Locale.ROOT)) {
            "hiphop" -> "Hip-Hop"
            "rnb" -> "R&B"
            "lofi" -> "Lo-fi"
            else -> tag.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
}
