package com.lumen.music.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.flow.first

class LibraryBrowseTree(
    private val history: HistoryRepository,
    private val library: LibraryRepository,
    private val mixes: MixRepository,
    private val trackDao: TrackDao,
) {
    val root: MediaItem = folder(ROOT, "Lumen", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)

    suspend fun children(
        parentId: String,
        page: Int,
        pageSize: Int,
    ): List<MediaItem>? {
        val all =
            when {
                parentId == ROOT -> {
                    listOf(
                        folder(RECENT, "Recent", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
                        folder(LIKED, "Liked Songs", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
                        folder(MIXES, "Mixes", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
                    )
                }

                parentId == RECENT -> {
                    playable(history.recentlyPlayed(LIMIT).first().map { it.track }, RECENT, "Recent")
                }

                parentId == LIKED -> {
                    playable(library.likedTracks.first(), LIKED, "Liked Songs")
                }

                parentId == MIXES -> {
                    mixes.cachedMixIds().map { folder(MIX_PREFIX + it, mixTitle(it), MediaMetadata.MEDIA_TYPE_PLAYLIST) }
                }

                parentId.startsWith(MIX_PREFIX) -> {
                    val mixId = parentId.removePrefix(MIX_PREFIX)
                    playable(mixes.cached(mixId).orEmpty(), PlaybackContext.TYPE_MIX, mixTitle(mixId), mixId)
                }

                else -> {
                    return null
                }
            }
        val size = pageSize.coerceAtLeast(1)
        return all.drop(page.coerceAtLeast(0) * size).take(size)
    }

    suspend fun item(mediaId: String): MediaItem? {
        if (mediaId == ROOT) return root
        return trackDao.get(mediaId)?.toDomain()?.let { MediaItemFactory.build(it) }
    }

    suspend fun tracks(keys: List<String>): List<Track> {
        val byKey = trackDao.getMany(keys).associateBy { it.key }
        return keys.mapNotNull { byKey[it]?.toDomain() }
    }

    private fun playable(
        tracks: List<Track>,
        type: String,
        title: String,
        key: String = type,
    ): List<MediaItem> {
        val context = PlaybackContext(type, key, title)
        return tracks.map { MediaItemFactory.build(it, context) }
    }

    private fun mixTitle(id: String): String =
        id
            .split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }

    private fun folder(
        id: String,
        title: String,
        type: Int,
    ): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(type)
                    .build(),
            ).build()

    companion object {
        const val ROOT = "lumen.root"
        const val RECENT = "lumen.recent"
        const val LIKED = "lumen.liked"
        const val MIXES = "lumen.mixes"
        const val MIX_PREFIX = "lumen.mix:"
        private const val LIMIT = 50
    }
}
