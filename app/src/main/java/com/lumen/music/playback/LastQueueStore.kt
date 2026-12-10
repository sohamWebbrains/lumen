package com.lumen.music.playback

import android.content.Context
import androidx.core.content.edit
import com.lumen.music.data.network.LumenJson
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
