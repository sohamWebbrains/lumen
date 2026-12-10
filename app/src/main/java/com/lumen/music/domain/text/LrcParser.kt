package com.lumen.music.domain.text

import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics

object LrcParser {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private const val MS_PER_SECOND = 1000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val CENTI_DIGITS = 2
    private const val CENTI_TO_MS = 10L

    fun parseSynced(
        text: String,
        provider: String? = null,
    ): Lyrics? {
        val lines =
            text
                .lineSequence()
                .flatMap { parseLine(it) }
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
        val tags = timeTag.findAll(line).toList()
        if (tags.isEmpty()) return emptySequence()
        val lyric = line.substring(tags.last().range.last + 1).trim()
        return tags.asSequence().map { match -> LyricLine(timeMs = toMillis(match), text = lyric) }
    }

    private fun toMillis(match: MatchResult): Long {
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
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
