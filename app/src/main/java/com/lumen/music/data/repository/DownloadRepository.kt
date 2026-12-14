package com.lumen.music.data.repository

import com.lumen.music.data.local.db.DownloadCollectionEntity
import com.lumen.music.data.local.db.DownloadDao
import com.lumen.music.data.local.db.DownloadMetaEntity
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.DownloadedCollection
import com.lumen.music.domain.model.DownloadedSong
import com.lumen.music.domain.model.DownloadsSnapshot
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.playback.DownloadEngine
import com.lumen.music.playback.DownloadEngineState
import com.lumen.music.playback.DownloadJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

@Suppress("TooManyFunctions")
class DownloadRepository(
    private val dao: DownloadDao,
    private val trackDao: TrackDao,
    private val engine: DownloadEngine,
    private val preferences: UserPreferencesRepository,
    private val artwork: ArtworkPrefetcher,
    private val clock: Clock,
) {
    private val lock = Mutex()

    val waitingForNetwork: Boolean get() = engine.state.value.waitingForNetwork

    val snapshot: Flow<DownloadsSnapshot> =
        combine(
            dao.observeCollections(),
            dao.observeMembers(),
            dao.observePinnedTracks(),
            engine.state,
        ) { collections, members, pinned, state ->
            val keysByCollection = members.groupBy({ it.collectionKey }, { it.trackKey })
            DownloadsSnapshot(
                collections =
                    collections.mapNotNull { entity ->
                        val keys = keysByCollection[entity.key].orEmpty()
                        entity.toDomain()?.let { DownloadedCollection(it, keys, state.summaryOf(keys)) }
                    },
                songs = pinned.map { DownloadedSong(it.toDomain(), state.summaryOf(listOf(it.key))) },
            )
        }.distinctUntilChanged()

    fun summaryFor(
        collectionKey: String,
        displayed: Flow<List<Track>>,
    ): Flow<DownloadSummary> =
        combine(dao.observeMemberKeys(collectionKey), displayed, engine.state) { members, tracks, state ->
            val keys = tracks.map { it.key.value }.distinct()
            if (keys.isEmpty() || !members.containsAll(keys)) DownloadSummary.None else state.summaryOf(keys)
        }.distinctUntilChanged()

    fun songSummary(key: TrackKey): Flow<DownloadSummary> =
        combine(dao.observePinned(key.value), engine.state) { pinned, state ->
            if (pinned == true) state.summaryOf(listOf(key.value)) else DownloadSummary.None
        }.distinctUntilChanged()

    val syncedKeys: Flow<List<String>> =
        dao
            .observeCollections()
            .map { rows ->
                rows
                    .filter { it.kind == DownloadKind.Liked.name || (it.kind == DownloadKind.Playlist.name && it.isLocal()) }
                    .map { it.key }
            }.distinctUntilChanged()

    fun isSaved(collectionKey: String): Flow<Boolean> =
        dao.observeCollections().map { rows -> rows.any { it.key == collectionKey } }.distinctUntilChanged()

    suspend fun collection(key: String): DownloadCollection? = dao.collection(key)?.toDomain()

    suspend fun collectionTracks(key: String): List<Track> = dao.collectionTracks(key).map { it.toDomain() }

    suspend fun downloadTrack(track: Track) =
        lock.withLock {
            val key = track.key.value
            trackDao.upsert(listOf(track.toEntity(clock.millis())))
            val existing = dao.meta(key)
            dao.upsertMeta(
                listOf(
                    existing?.copy(pinned = true, requestedAt = clock.millis())
                        ?: DownloadMetaEntity(key, clock.millis(), quality().name, pinned = true),
                ),
            )
            enqueueMissing(listOf(key))
        }

    suspend fun removeTrack(key: TrackKey) =
        lock.withLock {
            dao.unpin(key.value)
            prune()
        }

    suspend fun downloadCollection(
        collection: DownloadCollection,
        tracks: List<Track>,
    ) = lock.withLock {
        val requestedAt = dao.collection(collection.key)?.requestedAt ?: clock.millis()
        val unique = tracks.distinctBy { it.key }
        trackDao.upsert(unique.map { it.toEntity(clock.millis()) })
        store(collection.toEntity(requestedAt), unique.map { it.key.value })
        collection.artworkUrl?.let { artwork.prefetch(listOf(it)) }
    }

    suspend fun syncCollection(
        key: String,
        title: String?,
        artworkUrl: String?,
        trackKeys: List<String>,
    ) = lock.withLock {
        val existing = dao.collection(key) ?: return@withLock
        val updated = existing.copy(title = title ?: existing.title, artworkUrl = artworkUrl ?: existing.artworkUrl)
        if (updated != existing || dao.memberKeys(key) != trackKeys.distinct()) store(updated, trackKeys.distinct())
    }

    private suspend fun store(
        entity: DownloadCollectionEntity,
        keys: List<String>,
    ) {
        val now = clock.millis()
        val known = dao.allMeta().map { it.trackKey }.toSet()
        val quality = quality().name
        dao.upsertMeta(keys.filterNot { it in known }.map { DownloadMetaEntity(it, now, quality) })
        dao.saveCollection(entity, keys)
        prune()
        enqueueMissing(keys)
    }

    suspend fun removeCollection(key: String) =
        lock.withLock {
            dao.deleteCollection(key)
            prune()
        }

    suspend fun pause(keys: List<String>) = engine.setPaused(keys.filterNot { isComplete(it) }, paused = true)

    suspend fun resume(keys: List<String>) =
        lock.withLock {
            val statuses = loadedState().statuses
            engine.setPaused(keys.filter { statuses[it]?.state == DownloadState.Paused }, paused = false)
            enqueueMissing(keys)
        }

    suspend fun retryFailed() = lock.withLock { enqueueMissing(dao.allMeta().map { it.trackKey }) }

    suspend fun reconcile() =
        lock.withLock {
            prune()
            val wanted = dao.allMeta()
            val known = loadedState().statuses
            engine.remove(known.keys - wanted.map { it.trackKey }.toSet())
            engine.enqueue(wanted.filterNot { it.trackKey in known }.map { it.toJob() })
            if (known.values.any { it.state != DownloadState.Completed && it.state != DownloadState.Failed }) engine.resumeUnfinished()
        }

    private suspend fun enqueueMissing(keys: List<String>) {
        val statuses = loadedState().statuses
        val meta = dao.allMeta().associateBy { it.trackKey }
        val missing = keys.filter { statuses[it] == null || statuses[it]?.state == DownloadState.Failed }
        engine.enqueue(missing.mapNotNull { meta[it]?.toJob() })
    }

    private suspend fun prune() {
        engine.remove(dao.takeOrphans())
    }

    private suspend fun loadedState(): DownloadEngineState = engine.state.first { it.loaded }

    private fun isComplete(key: String): Boolean =
        engine.state.value.statuses[key]
            ?.state == DownloadState.Completed

    private suspend fun quality(): AudioQuality = preferences.current().downloadQuality

    private fun DownloadEngineState.summaryOf(keys: List<String>): DownloadSummary =
        if (loaded) DownloadSummary.of(keys.map { statuses[it] }, waitingForNetwork) else DownloadSummary.None

    private fun DownloadMetaEntity.toJob(): DownloadJob =
        DownloadJob(TrackKey(trackKey), AudioQuality.entries.firstOrNull { it.name == quality } ?: AudioQuality.High)

    private fun DownloadCollectionEntity.isLocal(): Boolean = source == SourceId.LOCAL.name

    private fun DownloadCollection.toEntity(requestedAt: Long) =
        DownloadCollectionEntity(key, kind.name, title, subtitle, artworkUrl, source.name, requestedAt)

    private fun DownloadCollectionEntity.toDomain(): DownloadCollection? {
        val kind = DownloadKind.entries.firstOrNull { it.name == kind } ?: return null
        return DownloadCollection(key, kind, title, subtitle, artworkUrl, SourceId.fromName(source) ?: SourceId.LOCAL)
    }

    companion object {
        const val LIKED_KEY = "liked"
    }
}
