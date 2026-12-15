package com.lumen.music.data.repository

import com.lumen.music.data.network.LumenJson
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.time.Clock
import java.time.Duration

@Serializable
data class HomeSnapshot(
    val savedAtMs: Long = 0L,
    val trending: List<Track> = emptyList(),
    val fresh: List<Track> = emptyList(),
    val charts: List<Playlist> = emptyList(),
    val shelves: List<HomeShelf> = emptyList(),
) {
    fun only(sources: Set<SourceId>): HomeSnapshot =
        copy(
            trending = trending.filter { it.source in sources },
            fresh = fresh.filter { it.source in sources },
            charts = charts.filter { it.source in sources },
            shelves = shelves.filter { it.source in sources },
        )
}

interface HomeSnapshotStore {
    suspend fun load(): HomeSnapshot?

    suspend fun save(snapshot: HomeSnapshot)

    object None : HomeSnapshotStore {
        override suspend fun load(): HomeSnapshot? = null

        override suspend fun save(snapshot: HomeSnapshot) = Unit
    }
}

class FileHomeSnapshotStore(
    private val file: File,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HomeSnapshotStore {
    private val lock = Mutex()

    override suspend fun load(): HomeSnapshot? =
        withContext(ioDispatcher) {
            lock.withLock {
                runCatching { LumenJson.decodeFromString(HomeSnapshot.serializer(), file.readText()) }
                    .getOrNull()
                    ?.takeIf { clock.millis() - it.savedAtMs in 0..MaxAge.toMillis() }
            }
        }

    override suspend fun save(snapshot: HomeSnapshot) {
        withContext(ioDispatcher) {
            lock.withLock {
                runCatching {
                    val pending = File(file.parentFile, "${file.name}.tmp")
                    pending.writeText(LumenJson.encodeToString(HomeSnapshot.serializer(), snapshot.copy(savedAtMs = clock.millis())))
                    pending.renameTo(file)
                }
            }
        }
    }

    companion object {
        const val FILE_NAME = "home.json"
        val MaxAge: Duration = Duration.ofDays(3)
    }
}
