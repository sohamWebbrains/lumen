package com.lumen.music.domain.text

import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics

object LrcParser {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTag = Regex("""^\s*\[offset:\s*([+-]?\d+)\s*]\s*$""", RegexOption.IGNORE_CASE)
    private const val MS_PER_SECOND = 1000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val CENTI_DIGITS = 2
    private const val CENTI_TO_MS = 10L

    fun parseSynced(
        text: String,
        provider: String? = null,
    ): Lyrics? {
        val source = text.lineSequence().toList()
        val offset =
            source.firstNotNullOfOrNull { line ->
                offsetTag
                    .find(line)
                    ?.groupValues
                    ?.get(1)
                    ?.toLongOrNull()
            } ?: 0L
        val lines =
            source
                .asSequence()
                .flatMap { parseLine(it) }
                .map { line -> line.copy(timeMs = line.timeMs?.minus(offset)?.coerceAtLeast(0L)) }
                .sortedBy { it.timeMs }
                .toList()
        return if (lines.isEmpty()) null else Lyrics(lines, synced = true, provider = provider)
    }

    fun parsePlain(
        text: String,
        provider: String? = null,
    ): Lyrics? {
        val lines =
            text
                .replace("\r\n", "\n")
                .lines()
                .map { it.trim() }
                .dropWhile { it.isEmpty() }
                .dropLastWhile { it.isEmpty() }
                .map { LyricLine(timeMs = null, text = it) }
        return if (lines.isEmpty()) null else Lyrics(lines, synced = false, provider = provider)
    }

    private fun parseLine(line: String): Sequence<LyricLine> {
        val trimmed = line.trim()
        val tags = mutableListOf<MatchResult>()
        var cursor = 0
        while (true) {
            val match = timeTag.matchAt(trimmed, cursor) ?: break
            tags += match
            cursor = match.range.last + 1
        }
        if (tags.isEmpty()) return emptySequence()
        val lyric = trimmed.substring(cursor).trim()
        return tags.asSequence().mapNotNull { match -> toMillis(match)?.let { LyricLine(timeMs = it, text = lyric) } }
    }

    private fun toMillis(match: MatchResult): Long? {
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        if (seconds >= SECONDS_PER_MINUTE) return null
        val fraction = match.groupValues[3]
        val fractionMs =
            when {
                fraction.isEmpty() -> 0L
                fraction.length == CENTI_DIGITS -> fraction.toLong() * CENTI_TO_MS
                fraction.length == 1 -> fraction.toLong() * CENTI_TO_MS * CENTI_TO_MS
                else -> fraction.toLong()
            }
        return (minutes * SECONDS_PER_MINUTE + seconds) * MS_PER_SECOND + fractionMs
    }
}
