package com.lumen.music.data.source

import com.lumen.music.domain.model.SourceId

data class SourceConfig(
    val enabled: Set<SourceId> = SourceId.Remote.toSet(),
    val priority: List<SourceId> = SourceId.Remote,
) {
    fun isEnabled(id: SourceId): Boolean = id !in SourceId.Remote || id in enabled

    fun rank(id: SourceId): Int {
        val index = priority.indexOf(id)
        return if (index < 0) priority.size + SourceId.Remote.indexOf(id).coerceAtLeast(0) else index
    }

    fun <T> order(
        items: List<T>,
        idOf: (T) -> SourceId,
    ): List<T> = items.filter { isEnabled(idOf(it)) }.sortedBy { rank(idOf(it)) }

    companion object {
        val Default = SourceConfig()
    }
}
