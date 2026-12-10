package com.lumen.music.playback

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import java.time.LocalDate
import java.time.format.DateTimeParseException

@OptIn(UnstableApi::class)
object MediaItemFactory {
    private const val EXTRA_SOURCE = "lumen.source"
    private const val EXTRA_ARTIST_KEY = "lumen.artistKey"
    private const val EXTRA_ALBUM_KEY = "lumen.albumKey"
    private const val EXTRA_DURATION = "lumen.durationMs"
    private const val EXTRA_ART_SMALL = "lumen.artSmall"
    private const val EXTRA_ART_MEDIUM = "lumen.artMedium"
    private const val EXTRA_ART_LARGE = "lumen.artLarge"
    private const val EXTRA_ART_MIRRORS = "lumen.artMirrors"
    private const val EXTRA_GENRE = "lumen.genre"
    private const val EXTRA_PLAY_COUNT = "lumen.playCount"
    private const val EXTRA_LICENSE_NAME = "lumen.licenseName"
    private const val EXTRA_LICENSE_URL = "lumen.licenseUrl"
    private const val EXTRA_SHARE_URL = "lumen.shareUrl"
    private const val EXTRA_RELEASE = "lumen.releaseDate"
    private const val EXTRA_CONTEXT_TYPE = "lumen.contextType"
    private const val EXTRA_CONTEXT_KEY = "lumen.contextKey"
    private const val EXTRA_CONTEXT_TITLE = "lumen.contextTitle"
    private const val EXTRA_QUEUED = "lumen.queued"

    fun build(
        track: Track,
        context: PlaybackContext? = null,
        queued: Boolean = false,
    ): MediaItem {
        val extras =
            Bundle().apply {
                if (queued) putBoolean(EXTRA_QUEUED, true)
                putString(EXTRA_SOURCE, track.source.name)
                putString(EXTRA_ARTIST_KEY, track.artist.key)
                track.album?.let { putString(EXTRA_ALBUM_KEY, it.key) }
                putLong(EXTRA_DURATION, track.durationMs)
                putString(EXTRA_ART_SMALL, track.artwork.small)
                putString(EXTRA_ART_MEDIUM, track.artwork.medium)
                putString(EXTRA_ART_LARGE, track.artwork.large)
                putStringArrayList(EXTRA_ART_MIRRORS, ArrayList(track.artwork.mirrors))
                putString(EXTRA_GENRE, track.genre)
                track.playCount?.let { putLong(EXTRA_PLAY_COUNT, it) }
                putString(EXTRA_LICENSE_NAME, track.license?.name)
                putString(EXTRA_LICENSE_URL, track.license?.url)
                putString(EXTRA_SHARE_URL, track.shareUrl)
                putString(EXTRA_RELEASE, track.releaseDate?.toString())
                context?.let {
                    putString(EXTRA_CONTEXT_TYPE, it.type)
                    putString(EXTRA_CONTEXT_KEY, it.key)
                    putString(EXTRA_CONTEXT_TITLE, it.title)
                }
            }
        val metadata =
            MediaMetadata
                .Builder()
                .setTitle(track.title)
                .setArtist(track.artist.name)
                .setAlbumTitle(track.album?.title)
                .setAlbumArtist(track.artist.name)
                .setGenre(track.genre)
                .setArtworkUri(track.artwork.best?.toUri())
                .setDurationMs(track.durationMs.takeIf { it > 0 })
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setExtras(extras)
                .build()
        return MediaItem
            .Builder()
            .setMediaId(track.key.value)
            .setUri(LumenUri.forTrack(track.key))
            .setCustomCacheKey(track.key.value)
            .setMediaMetadata(metadata)
            .build()
    }

    fun withPlaybackUri(item: MediaItem): MediaItem {
        if (item.localConfiguration != null) return item
        val key = TrackKey(item.mediaId)
        if (key.source == null) return item
        return item
            .buildUpon()
            .setUri(LumenUri.forTrack(key).toUri())
            .setCustomCacheKey(key.value)
            .build()
    }

    fun track(item: MediaItem?): Track? {
        if (item == null || item.mediaId.isBlank()) return null
        val key = TrackKey(item.mediaId)
        val metadata = item.mediaMetadata
        val extras = metadata.extras ?: Bundle.EMPTY
        val source =
            extras.getString(EXTRA_SOURCE)?.let { name -> SourceId.entries.firstOrNull { it.name == name } }
                ?: key.source
                ?: SourceId.LOCAL
        val artistName = metadata.artist?.toString().orEmpty()
        return Track(
            key = key,
            source = source,
            title = metadata.title?.toString().orEmpty(),
            artist = ArtistRef(extras.getString(EXTRA_ARTIST_KEY).orEmpty(), artistName),
            album =
                extras.getString(EXTRA_ALBUM_KEY)?.let { AlbumRef(it, metadata.albumTitle?.toString().orEmpty()) },
            durationMs = extras.getLong(EXTRA_DURATION, metadata.durationMs ?: 0L),
            artwork =
                Artwork(
                    small = extras.getString(EXTRA_ART_SMALL),
                    medium = extras.getString(EXTRA_ART_MEDIUM),
                    large = extras.getString(EXTRA_ART_LARGE) ?: metadata.artworkUri?.toString(),
                    mirrors = extras.getStringArrayList(EXTRA_ART_MIRRORS).orEmpty(),
                ),
            genre = extras.getString(EXTRA_GENRE) ?: metadata.genre?.toString(),
            playCount = if (extras.containsKey(EXTRA_PLAY_COUNT)) extras.getLong(EXTRA_PLAY_COUNT) else null,
            license = extras.getString(EXTRA_LICENSE_NAME)?.let { License(it, extras.getString(EXTRA_LICENSE_URL)) },
            shareUrl = extras.getString(EXTRA_SHARE_URL),
            releaseDate = extras.getString(EXTRA_RELEASE)?.let(::parseDate),
        )
    }

    fun isQueued(item: MediaItem?): Boolean = item?.mediaMetadata?.extras?.getBoolean(EXTRA_QUEUED, false) == true

    fun context(item: MediaItem?): PlaybackContext? {
        val extras = item?.mediaMetadata?.extras ?: return null
        val type = extras.getString(EXTRA_CONTEXT_TYPE)
        val key = extras.getString(EXTRA_CONTEXT_KEY)
        return if (type == null || key == null) null else PlaybackContext(type, key, extras.getString(EXTRA_CONTEXT_TITLE))
    }

    private fun parseDate(value: String): LocalDate? =
        try {
            LocalDate.parse(value)
        } catch (error: DateTimeParseException) {
            null
        }
}
