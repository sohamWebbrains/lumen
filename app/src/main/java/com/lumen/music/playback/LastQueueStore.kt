package com.lumen.music.playback

import android.content.Context
import androidx.core.content.edit
import com.lumen.music.data.network.LumenJson
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class SavedQueue(
    val trackKeys: List<String>,
    val index: Int,
    val positionMs: Long,
    val contextType: String? = null,
    val contextKey: String? = null,
    val contextTitle: String? = null,
)

interface LastQueueStore {
    fun save(queue: SavedQueue)

    fun load(): SavedQueue?
}

class SharedPrefsLastQueueStore(
    context: Context,
) : LastQueueStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun save(queue: SavedQueue) {
        prefs.edit { putString(KEY, LumenJson.encodeToString(SavedQueue.serializer(), queue)) }
    }

    override fun load(): SavedQueue? {
        val raw = prefs.getString(KEY, null) ?: return null
        return runCatching { LumenJson.decodeFromString(SavedQueue.serializer(), raw) }
            .getOrNull()
            ?.takeIf { it.trackKeys.isNotEmpty() }
    }

    private companion object {
        const val PREFS = "lumen_playback"
        const val KEY = "last_queue"
    }
}

data class RestoredQueue(
    val tracks: List<Track>,
    val index: Int,
    val positionMs: Long,
    val context: PlaybackContext?,
)

fun SavedQueue.resolve(available: List<Track>): RestoredQueue? {
    if (available.isEmpty()) return null
    val currentKey = trackKeys.getOrNull(index)
    val found = available.indexOfFirst { it.key.value == currentKey }
    val context = contextType?.let { type -> PlaybackContext(type, contextKey.orEmpty(), contextTitle) }
    return RestoredQueue(
        tracks = available,
        index = found.coerceAtLeast(0),
        positionMs = if (found >= 0) positionMs.coerceAtLeast(0) else 0L,
        context = context,
    )
}

class LastQueueRestorer(
    private val store: LastQueueStore,
    private val controller: PlayerController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val lookup: suspend (List<String>) -> List<Track>,
) {
    suspend fun restore(): Boolean {
        val saved = withContext(ioDispatcher) { store.load() } ?: return false
        val restored = saved.resolve(lookup(saved.trackKeys)) ?: return false
        controller.restore(restored.tracks, restored.index, restored.positionMs, restored.context).join()
        return true
    }
}
