package com.lumen.music.domain.releases

import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.domain.text.TextNormalizer
import java.time.LocalDate

data class ReleaseCandidate(
    val itemKey: String,
    val kind: UpdateKind,
    val title: String,
    val artworkUrl: String?,
    val target: UpdateTarget,
    val releaseDate: LocalDate?,
)

object ReleaseFinder {
    const val MAX_PER_ARTIST = 3
    private const val FIRST_CHECK_DAYS = 30L
    private const val LATER_CHECK_DAYS = 90L

    fun candidates(
        artistKey: String,
        albums: List<Album>,
        singles: List<Track>,
    ): List<ReleaseCandidate> {
        val albumKeys = albums.mapTo(HashSet()) { it.key }
        val albumTrackKeys = albums.flatMapTo(HashSet()) { album -> album.tracks.map { it.key } }
        val albumTitles = albums.mapTo(HashSet()) { TextNormalizer.normalize(it.title) }
        val loose =
            singles.filterNot { track ->
                track.key in albumTrackKeys || track.album?.key in albumKeys || TextNormalizer.normalize(track.title) in albumTitles
            }
        return albums.map(::fromAlbum) + loose.map { fromTrack(it, artistKey) }
    }

    fun announce(
        candidates: List<ReleaseCandidate>,
        known: Set<String>,
        firstCheck: Boolean,
        today: LocalDate,
    ): List<ReleaseCandidate> =
        candidates
            .filterNot { it.itemKey in known }
            .filter { if (firstCheck) isRecentlyDated(it, today) else isNotOld(it, today) }
            .sortedWith(compareByDescending<ReleaseCandidate> { it.releaseDate ?: LocalDate.MIN }.thenBy { it.kind })
            .take(if (firstCheck) 1 else MAX_PER_ARTIST)

    fun artworkUrl(artwork: Artwork): String? = artwork.medium ?: artwork.best

    private fun isRecentlyDated(
        candidate: ReleaseCandidate,
        today: LocalDate,
    ): Boolean {
        val date = candidate.releaseDate ?: return false
        return !date.isYearOnly() && date >= today.minusDays(FIRST_CHECK_DAYS)
    }

    private fun isNotOld(
        candidate: ReleaseCandidate,
        today: LocalDate,
    ): Boolean {
        val date = candidate.releaseDate ?: return true
        val cutoff = today.minusDays(LATER_CHECK_DAYS)
        return if (date.isYearOnly()) date.year >= cutoff.year else date >= cutoff
    }

    private fun LocalDate.isYearOnly(): Boolean = dayOfYear == 1

    private fun fromAlbum(album: Album): ReleaseCandidate =
        ReleaseCandidate(
            itemKey = UpdateTarget(UpdateTargetKind.Album, album.key).encoded,
            kind = if (album.trackCount == 1) UpdateKind.Single else UpdateKind.Album,
            title = album.title,
            artworkUrl = artworkUrl(album.artwork),
            target = UpdateTarget(UpdateTargetKind.Album, album.key),
            releaseDate = album.releaseDate,
        )

    private fun fromTrack(
        track: Track,
        artistKey: String,
    ): ReleaseCandidate {
        val albumKey = track.album?.key?.takeIf { ContentKey.rawIdOf(it).isNotBlank() }
        return ReleaseCandidate(
            itemKey = "track/${track.key.value}",
            kind = UpdateKind.Single,
            title = track.title,
            artworkUrl = artworkUrl(track.artwork),
            target =
                if (albumKey != null) {
                    UpdateTarget(UpdateTargetKind.Album, albumKey)
                } else {
                    UpdateTarget(UpdateTargetKind.Artist, artistKey)
                },
            releaseDate = track.releaseDate,
        )
    }
}
