package com.lumen.music.domain.text

import com.lumen.music.domain.model.LyricLine

object LyricsTimeline {
    fun currentIndex(
        lines: List<LyricLine>,
        positionMs: Long,
    ): Int {
        var low = 0
        var high = lines.lastIndex
        var found = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val time = lines[mid].timeMs ?: return -1
            if (time <= positionMs) {
                found = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return found
    }
}
