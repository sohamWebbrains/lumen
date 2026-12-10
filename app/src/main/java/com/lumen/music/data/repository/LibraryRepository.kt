package com.lumen.music.data.repository

import com.lumen.music.data.local.db.FollowDao
import com.lumen.music.data.local.db.FollowedArtistEntity
import com.lumen.music.data.local.db.HiddenTrackDao
import com.lumen.music.data.local.db.HiddenTrackEntity
import com.lumen.music.data.local.db.LikeDao
import com.lumen.music.data.local.db.LikedTrackEntity
import com.lumen.music.data.local.db.PlaylistDao
import com.lumen.music.data.local.db.PlaylistEntity
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.FollowedArtist
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID

@Suppress("TooManyFunctions")
class LibraryRepository(
    private val trackDao: TrackDao,
    private val likeDao: LikeDao,
    private val playlistDao: PlaylistDao,
    private val followDao: FollowDao,
    private val hiddenTrackDao: HiddenTrackDao,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    val likedTracks: Flow<List<Track>> = likeDao.observeLikedTracks().map { rows -> rows.map { it.toDomain() } }

    val likedCount: Flow<Int> = likeDao.observeCount()

    val likedKeys: Flow<Set<String>> = likeDao.observeLikedKeys().map { it.toSet() }

    val playlists: Flow<List<LocalPlaylistSummary>> =
        playlistDao.observeSummaries().map { rows ->
            rows.map { row ->
                LocalPlaylistSummary(
                    id = row.playlist.id,
                    title = row.playlist.title,
                    description = row.playlist.description,
                    coverUri = row.playlist.coverUri,
                    artwork = Artwork.single(row.playlist.coverUri ?: row.firstTrackArt),
                    trackCount = row.trackCount,
                    pinned = row.playlist.pinned,
                    updatedAt = row.playlist.updatedAt,
                )
            }
        }

    val followedArtists: Flow<List<FollowedArtist>> =
        followDao.observeAll().map { rows -> rows.map { FollowedArtist(it.artistKey, it.name, it.avatarUrl, it.followedAt) } }

    val hiddenKeys: Flow<Set<String>> = hiddenTrackDao.observeKeys().map { it.toSet() }

    fun isLiked(key: TrackKey): Flow<Boolean> = likeDao.observeIsLiked(key.value).distinctUntilChanged()

    suspend fun like(track: Track) {
        rememberTrack(track)
        likeDao.like(LikedTrackEntity(track.key.value, clock.millis()))
    }

    suspend fun unlike(key: TrackKey) = likeDao.unlike(key.value)

    suspend fun toggleLike(track: Track): Boolean {
        val liked = likeDao.isLiked(track.key.value)
        if (liked) unlike(track.key) else like(track)
        return !liked
    }

    fun playlist(id: String): Flow<Playlist?> =
        combine(playlistDao.observe(id), playlistDao.observeTracks(id)) { entity, tracks ->
            entity?.let {
                val domainTracks = tracks.map { row -> row.toDomain() }
                Playlist(
                    key = localKey(it.id),
                    source = SourceId.LOCAL,
                    title = it.title,
                    owner = null,
                    artwork = Artwork.single(it.coverUri ?: domainTracks.firstOrNull()?.artwork?.best),
                    description = it.description,
                    tracks = domainTracks,
                )
            }
        }

    fun playlistsContaining(key: TrackKey): Flow<Set<String>> = playlistDao.observePlaylistsContaining(key.value).map { it.toSet() }

    suspend fun createPlaylist(
        title: String,
        description: String? = null,
        tracks: List<Track> = emptyList(),
    ): String {
        val id = newId()
        val now = clock.millis()
        playlistDao.insert(
            PlaylistEntity(
                id = id,
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                coverUri = null,
                createdAt = now,
                updatedAt = now,
                pinned = false,
            ),
        )
        if (tracks.isNotEmpty()) addToPlaylist(id, tracks)
        return id
    }

    suspend fun updatePlaylist(
        id: String,
        title: String,
        description: String?,
        coverUri: String?,
    ) {
        val existing = playlistDao.get(id) ?: return
        playlistDao.update(
            existing.copy(
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                coverUri = coverUri,
                updatedAt = clock.millis(),
            ),
        )
    }

    suspend fun setPinned(
        id: String,
        pinned: Boolean,
    ) {
        val existing = playlistDao.get(id) ?: return
        playlistDao.update(existing.copy(pinned = pinned))
    }

    suspend fun deletePlaylist(id: String) = playlistDao.delete(id)

    suspend fun savePlaylistEdits(
        id: String,
        title: String,
        description: String?,
        coverUri: String?,
        trackKeys: List<String>,
    ): Boolean {
        val existing = playlistDao.get(id) ?: return false
        playlistDao.saveEdits(
            existing.copy(
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                coverUri = coverUri,
                updatedAt = clock.millis(),
            ),
            trackKeys,
        )
        return true
    }

    suspend fun addToPlaylist(
        id: String,
        tracks: List<Track>,
    ): Int {
        if (tracks.isEmpty()) return 0
        trackDao.upsert(tracks.map { it.toEntity(clock.millis()) })
        return playlistDao.appendTracks(id, tracks.map { it.key.value }, clock.millis())
    }

    suspend fun removeFromPlaylist(
        id: String,
        position: Int,
    ) = playlistDao.removeAt(id, position, clock.millis())

    suspend fun movePlaylistTrack(
        id: String,
        from: Int,
        to: Int,
    ) = playlistDao.move(id, from, to, clock.millis())

    fun isFollowing(artistKey: String): Flow<Boolean> = followDao.observeIsFollowing(artistKey).distinctUntilChanged()

    suspend fun follow(artist: Artist) = followDao.follow(artist.toFollowEntity(clock.millis()))

    suspend fun followAll(artists: List<Artist>) {
        val now = clock.millis()
        followDao.followAll(artists.map { it.toFollowEntity(now) })
    }

    suspend fun unfollow(artistKey: String) = followDao.unfollow(artistKey)

    suspend fun hideTrack(key: TrackKey) = hiddenTrackDao.hide(HiddenTrackEntity(key.value, clock.millis()))

    suspend fun unhideTrack(key: TrackKey) = hiddenTrackDao.unhide(key.value)

    suspend fun rememberTrack(track: Track) = trackDao.upsert(listOf(track.toEntity(clock.millis())))

    private fun Artist.toFollowEntity(now: Long) = FollowedArtistEntity(key, name, avatar.thumbnail, now)

    companion object {
        fun localKey(id: String): String = ContentKey.of(SourceId.LOCAL, id)
    }
}
