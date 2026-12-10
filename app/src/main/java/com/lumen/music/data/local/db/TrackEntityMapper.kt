package com.lumen.music.data.local.db

import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import java.time.LocalDate
import java.time.format.DateTimeParseException

private const val MIRROR_SEPARATOR = "\n"

fun Track.toEntity(updatedAt: Long): TrackEntity =
    TrackEntity(
        key = key.value,
        source = source.name,
        rawId = key.rawId,
        title = title,
        artistKey = artist.key,
        artistName = artist.name,
        albumKey = album?.key,
        albumTitle = album?.title,
        durationMs = durationMs,
        artSmall = artwork.small,
        artMedium = artwork.medium,
        artLarge = artwork.large,
        artMirrors = artwork.mirrors.joinToString(MIRROR_SEPARATOR),
        genre = genre,
        playCount = playCount,
        licenseName = license?.name,
        licenseUrl = license?.url,
        shareUrl = shareUrl,
        releaseDate = releaseDate?.toString(),
        updatedAt = updatedAt,
    )

fun TrackEntity.toDomain(): Track =
    Track(
        key = TrackKey(key),
        source = SourceId.entries.firstOrNull { it.name == source } ?: SourceId.LOCAL,
        title = title,
        artist = ArtistRef(artistKey, artistName),
        album = albumKey?.let { AlbumRef(it, albumTitle.orEmpty()) },
        durationMs = durationMs,
        artwork =
            Artwork(
                small = artSmall,
                medium = artMedium,
                large = artLarge,
                mirrors = artMirrors.split(MIRROR_SEPARATOR).filter { it.isNotBlank() },
            ),
        genre = genre,
        playCount = playCount,
        license = licenseName?.let { License(it, licenseUrl) },
        shareUrl = shareUrl,
        releaseDate =
            releaseDate?.let {
                try {
                    LocalDate.parse(it)
                } catch (error: DateTimeParseException) {
                    null
                }
            },
    )
