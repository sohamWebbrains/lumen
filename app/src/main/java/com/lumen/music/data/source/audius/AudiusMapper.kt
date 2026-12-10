package com.lumen.music.data.source.audius

import com.lumen.music.data.source.common.parseLeadingIsoDate
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey

object AudiusMapper {
    private const val MS_PER_SECOND = 1000L
    const val WEB_BASE = "https://audius.co"

    fun AudiusTrackDto.isPlayable(): Boolean = !isDelete && isStreamable && !isStreamGated && access?.stream != false

    fun track(dto: AudiusTrackDto): Track =
        Track(
            key = TrackKey.of(SourceId.AUDIUS, dto.id),
            source = SourceId.AUDIUS,
            title = dto.title.trim(),
            artist = artistRef(dto.user),
            album = null,
            durationMs = dto.duration * MS_PER_SECOND,
            artwork = artwork(dto.artwork),
            genre = dto.genre?.takeIf { it.isNotBlank() },
            playCount = dto.playCount,
            license = dto.license?.takeIf { it.isNotBlank() }?.let { License(it, null) },
            shareUrl = dto.permalink?.let { WEB_BASE + it },
            releaseDate = parseLeadingIsoDate(dto.releaseDate),
        )

    fun tracks(items: List<AudiusTrackDto>?): List<Track> = items.orEmpty().filter { it.isPlayable() }.map(::track)

    fun artist(dto: AudiusUserDto): Artist =
        Artist(
            key = ContentKey.of(SourceId.AUDIUS, dto.id),
            source = SourceId.AUDIUS,
            name = dto.name.ifBlank { dto.handle.orEmpty() },
            avatar = artwork(dto.profilePicture),
            cover =
                dto.coverPhoto
                    ?.let { Artwork(small = it.medium, medium = it.medium, large = it.large, mirrors = it.mirrors) }
                    ?.takeUnless { it.isEmpty },
            followers = dto.followerCount,
            bio = dto.bio?.takeIf { it.isNotBlank() },
            shareUrl = dto.handle?.takeIf { it.isNotBlank() }?.let { "$WEB_BASE/$it" },
        )

    fun artists(items: List<AudiusUserDto>?): List<Artist> = items.orEmpty().filterNot { it.isDeactivated }.map(::artist)

    fun album(dto: AudiusPlaylistDto): Album =
        Album(
            key = ContentKey.of(SourceId.AUDIUS, dto.id),
            source = SourceId.AUDIUS,
            title = dto.name.trim(),
            artist = artistRef(dto.user),
            artwork = artwork(dto.artwork),
            releaseDate = parseLeadingIsoDate(dto.releaseDate),
            tracks = tracks(dto.tracks),
            trackCount = dto.trackCount ?: dto.tracks.size,
            shareUrl = dto.permalink?.let { WEB_BASE + it },
        )

    fun playlist(dto: AudiusPlaylistDto): Playlist =
        Playlist(
            key = ContentKey.of(SourceId.AUDIUS, dto.id),
            source = SourceId.AUDIUS,
            title = dto.name.trim(),
            owner = dto.user?.name?.takeIf { it.isNotBlank() },
            artwork = artwork(dto.artwork),
            description = dto.description?.takeIf { it.isNotBlank() },
            tracks = tracks(dto.tracks),
            trackCount = dto.trackCount ?: dto.tracks.size,
            ownerAvatar = artwork(dto.user?.profilePicture),
            shareUrl = dto.permalink?.let { WEB_BASE + it },
        )

    fun visible(items: List<AudiusPlaylistDto>?): List<AudiusPlaylistDto> = items.orEmpty().filterNot { it.isDelete || it.isPrivate }

    fun artwork(dto: AudiusImageDto?): Artwork =
        if (dto == null) {
            Artwork.None
        } else {
            Artwork(small = dto.small, medium = dto.medium, large = dto.large, mirrors = dto.mirrors)
        }

    private fun artistRef(user: AudiusUserDto?): ArtistRef =
        if (user == null) {
            ArtistRef(ContentKey.of(SourceId.AUDIUS, ""), "Unknown artist")
        } else {
            ArtistRef(ContentKey.of(SourceId.AUDIUS, user.id), user.name.ifBlank { user.handle.orEmpty() })
        }
}
