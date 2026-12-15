package com.lumen.music.data.releases

import com.lumen.music.data.local.db.FollowDao
import com.lumen.music.data.local.db.FollowedArtistEntity
import com.lumen.music.data.local.db.NotificationEntity
import com.lumen.music.data.local.db.ReleaseDao
import com.lumen.music.data.local.db.ReleaseWatchEntity
import com.lumen.music.data.local.db.SavedCollectionDao
import com.lumen.music.data.local.db.SavedCollectionEntity
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.data.repository.toUpdate
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.domain.releases.ReleaseFinder
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.time.Clock
import java.time.LocalDate

data class ReleaseCheckResult(
    val added: List<MusicUpdate> = emptyList(),
    val checked: Int = 0,
    val failed: Int = 0,
    val offline: Boolean = false,
) {
    val nothingReached: Boolean get() = offline || (checked == 0 && failed > 0)
}

class NewReleasesChecker(
    private val follows: FollowDao,
    private val saved: SavedCollectionDao,
    private val releases: ReleaseDao,
    private val catalog: CatalogRepository,
    private val connectivity: ConnectivityObserver,
    private val clock: Clock,
) {
    private val lock = Mutex()

    suspend fun check(): ReleaseCheckResult =
        lock.withLock {
            val artists = follows.all()
            val playlists = saved.observeAll().first().filter { it.kind == CollectionKind.Playlist.name }
            val watched = releases.owners().toSet()
            forgetRemoved(watched, artists, playlists)
            if (!connectivity.isOnline.value) return@withLock ReleaseCheckResult(offline = true)
            val permits = Semaphore(PARALLEL)
            val outcomes =
                coroutineScope {
                    val artistJobs =
                        artists
                            .filter { isEnabled(it.artistKey) }
                            .map { async { permits.withPermit { catching { checkArtist(it, watched) } } } }
                    val playlistJobs =
                        playlists
                            .filter { isEnabled(it.key) }
                            .map { async { permits.withPermit { catching { checkPlaylist(it, watched) } } } }
                    (artistJobs + playlistJobs).awaitAll()
                }
            releases.trimUpdates(KEEP_UPDATES)
            ReleaseCheckResult(
                added = outcomes.flatMap { it.getOrDefault(emptyList()) }.mapNotNull { it.toUpdate() },
                checked = outcomes.count { it.isSuccess },
                failed = outcomes.count { it.isFailure },
            )
        }

    private suspend fun checkArtist(
        artist: FollowedArtistEntity,
        watched: Set<String>,
    ): List<NotificationEntity> {
        val owner = artist.owner()
        val albums = catalog.artistAlbums(artist.artistKey, fresh = true)
        val singles = catalog.artistSingles(artist.artistKey, fresh = true)
        check(albums.isComplete && singles.isComplete) { "Releases unavailable for $owner" }
        val candidates = ReleaseFinder.candidates(artist.artistKey, albums.items, singles.items)
        if (candidates.isEmpty()) return emptyList()
        val now = clock.millis()
        val updates =
            ReleaseFinder
                .announce(candidates, releases.knownItems(owner).toSet(), owner !in watched, LocalDate.now(clock))
                .map { release ->
                    NotificationEntity(
                        type = release.kind.name,
                        title = release.title,
                        body = artist.name,
                        artKey = release.artworkUrl,
                        targetRoute = release.target.encoded,
                        createdAt = now,
                        read = false,
                    )
                }
        releases.record(ReleaseWatchEntity(owner, now), candidates.map { it.itemKey }, updates)
        return updates
    }

    private suspend fun checkPlaylist(
        collection: SavedCollectionEntity,
        watched: Set<String>,
    ): List<NotificationEntity> {
        val owner = collection.owner()
        val playlist = catalog.playlist(collection.key, fresh = true) ?: return emptyList()
        val keys = playlist.tracks.map { it.key.value }.distinct()
        if (keys.isEmpty()) return emptyList()
        val now = clock.millis()
        val added = if (owner in watched) keys - releases.knownItems(owner).toSet() else emptyList()
        val updates =
            if (added.isEmpty()) {
                emptyList()
            } else {
                listOf(
                    NotificationEntity(
                        type = UpdateKind.Playlist.name,
                        title = playlist.title,
                        body = playlist.owner.orEmpty(),
                        artKey = ReleaseFinder.artworkUrl(playlist.artwork) ?: collection.artworkUrl,
                        targetRoute = UpdateTarget(UpdateTargetKind.Playlist, collection.key).encoded,
                        createdAt = now,
                        read = false,
                        itemCount = added.size,
                    ),
                )
            }
        releases.record(ReleaseWatchEntity(owner, now), keys, updates)
        return updates
    }

    private suspend fun forgetRemoved(
        watched: Set<String>,
        artists: List<FollowedArtistEntity>,
        playlists: List<SavedCollectionEntity>,
    ) {
        val current = artists.map { it.owner() } + playlists.map { it.owner() }
        (watched - current.toSet()).forEach { releases.forget(it) }
    }

    private fun isEnabled(key: String): Boolean = ContentKey.sourceOf(key)?.let(catalog::isEnabled) == true

    private fun FollowedArtistEntity.owner(): String = UpdateTarget(UpdateTargetKind.Artist, artistKey).encoded

    private fun SavedCollectionEntity.owner(): String = UpdateTarget(UpdateTargetKind.Playlist, key).encoded

    private companion object {
        const val PARALLEL = 4
        const val KEEP_UPDATES = 100
    }
}
