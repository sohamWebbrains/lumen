package com.lumen.music.playback

object QueueOrder {
    fun queuedInsertIndex(
        currentIndex: Int,
        queued: List<Boolean>,
    ): Int {
        var index = currentIndex + 1
        while (index < queued.size && queued[index]) index++
        return index.coerceIn(0, queued.size)
    }

    fun moveIndices(
        section: List<QueueEntry>,
        from: Int,
        to: Int,
    ): Pair<Int, Int>? {
        if (from == to || from !in section.indices || to !in section.indices) return null
        return section[from].index to section[to].index
    }
}
