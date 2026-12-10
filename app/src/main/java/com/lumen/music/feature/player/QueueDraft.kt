package com.lumen.music.feature.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lumen.music.playback.QueueEntry
import com.lumen.music.playback.QueueOrder

data class QueueSections(
    val queued: List<QueueEntry>,
    val context: List<QueueEntry>,
) {
    companion object {
        fun of(upcoming: List<QueueEntry>): QueueSections {
            val queued = upcoming.takeWhile { it.queued }
            return QueueSections(queued, upcoming.drop(queued.size))
        }
    }
}

@Stable
class QueueDraft(
    private val sections: QueueSections,
) {
    var queued by mutableStateOf(sections.queued)
        private set
    var upcoming by mutableStateOf(sections.context)
        private set

    val queuedKeys: List<String> get() = keysOf(queued, QUEUED_PREFIX)
    val upcomingKeys: List<String> get() = keysOf(upcoming, CONTEXT_PREFIX)

    fun move(
        fromKey: Any?,
        toKey: Any?,
    ): Boolean {
        val from = fromKey as? String
        val to = toKey as? String
        if (from == null || to == null || from.startsWith(QUEUED_PREFIX) != to.startsWith(QUEUED_PREFIX)) return false
        if (from.startsWith(QUEUED_PREFIX)) {
            queued = queued.moved(queuedKeys, from, to)
        } else {
            upcoming = upcoming.moved(upcomingKeys, from, to)
        }
        return true
    }

    fun commit(entry: QueueEntry): Pair<Int, Int>? {
        val inQueued = entry in sections.queued
        val original = if (inQueued) sections.queued else sections.context
        val current = if (inQueued) queued else upcoming
        return QueueOrder.moveIndices(original, original.indexOf(entry), current.indexOf(entry))
    }

    fun shift(
        entry: QueueEntry,
        delta: Int,
    ): Pair<Int, Int>? {
        val section = if (entry in sections.queued) sections.queued else sections.context
        val from = section.indexOf(entry)
        return QueueOrder.moveIndices(section, from, (from + delta).coerceIn(0, section.lastIndex))
    }

    companion object {
        const val QUEUED_PREFIX = "q:"
        const val CONTEXT_PREFIX = "c:"

        fun keysOf(
            entries: List<QueueEntry>,
            prefix: String,
        ): List<String> {
            val seen = mutableMapOf<String, Int>()
            return entries.map { entry ->
                val id = entry.track.key.value
                val count = seen.getOrDefault(id, 0)
                seen[id] = count + 1
                "$prefix$id#$count"
            }
        }

        private fun List<QueueEntry>.moved(
            keys: List<String>,
            fromKey: String,
            toKey: String,
        ): List<QueueEntry> {
            val from = keys.indexOf(fromKey)
            val to = keys.indexOf(toKey)
            if (from < 0 || to < 0) return this
            return toMutableList().apply { add(to, removeAt(from)) }
        }
    }
}
