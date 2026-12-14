package com.lumen.music.domain.usecase

import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.TextNormalizer
import java.util.Locale
import kotlin.math.abs

data class MatchTarget(
    val title: String,
    val artists: List<String>,
    val durationMs: Long = 0,
    val album: String? = null,
) {
    val primaryArtist: String get() = artists.firstOrNull().orEmpty()

    companion object {
        fun of(track: Track): MatchTarget =
            MatchTarget(track.title, TrackMatchScorer.splitArtists(track.artist.name), track.durationMs, track.album?.title)
    }
}

data class TrackMatch(
    val track: Track,
    val score: Double,
)

object TrackMatchScorer {
    const val THRESHOLD = 0.72
    const val STRONG_DURATION_MS = 3_000L
    const val WEAK_DURATION_MS = 8_000L
    private const val TITLE_WEIGHT = 0.55
    private const val ARTIST_WEIGHT = 0.30
    private const val DURATION_WEIGHT = 0.15
    private const val WEAK_DURATION_SCORE = 0.6
    private const val UNKNOWN_DURATION_SCORE = 0.5
    private const val DURATION_MISS_FACTOR = 0.7
    private const val VERSION_PENALTY = 0.25

    private val bracketed = Regex("""[(\[][^)\]]*[)\]]""")
    private val featuring = Regex("""\s(feat\.?|ft\.?|featuring|with)\s.*$""", RegexOption.IGNORE_CASE)
    private val dashTail = Regex("""\s+-\s+.*(remaster|live|version|edit|mono|stereo|mix|demo|acoustic).*$""", RegexOption.IGNORE_CASE)
    private val remastered = Regex("""\b(\d{4}\s+)?remaster(ed)?(\s+\d{4})?\b""", RegexOption.IGNORE_CASE)
    private val artistSplit = Regex("""\s*(?:,|&|\bx\b|\band\b|\bfeat\.?|\bft\.?|\bfeaturing\b|/|;)\s*""", RegexOption.IGNORE_CASE)
    private val versionWords = listOf("live", "remix", "cover", "karaoke", "instrumental", "acoustic", "slowed", "reverb", "sped up", "8d")

    fun cleanTitle(title: String): String {
        val withoutTail = title.replace(dashTail, "")
        val withoutFeat = withoutTail.replace(featuring, "")
        return TextNormalizer.normalize(withoutFeat.replace(bracketed, " ").replace(remastered, " "))
    }

    fun splitArtists(artist: String): List<String> = artist.split(artistSplit).map(String::trim).filter(String::isNotEmpty)

    fun score(
        target: MatchTarget,
        candidate: Track,
    ): Double {
        val title = titleSimilarity(comparableTitle(target.title), comparableTitle(candidate.title))
        val artist = artistOverlap(target.artists, splitArtists(candidate.artist.name))
        val duration = durationScore(target.durationMs, candidate.durationMs)
        var total = TITLE_WEIGHT * title + ARTIST_WEIGHT * artist + DURATION_WEIGHT * duration
        if (bothKnown(target.durationMs, candidate.durationMs) && abs(target.durationMs - candidate.durationMs) > WEAK_DURATION_MS) {
            total *= DURATION_MISS_FACTOR
        }
        if (versionMismatch(target.title, candidate.title)) total -= VERSION_PENALTY
        return total.coerceIn(0.0, 1.0)
    }

    fun best(
        target: MatchTarget,
        candidates: List<Track>,
    ): TrackMatch? =
        candidates
            .map { TrackMatch(it, score(target, it)) }
            .maxByOrNull { it.score }
            ?.takeIf { it.score >= THRESHOLD }

    fun titleSimilarity(
        a: String,
        b: String,
    ): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val left = a.split(' ').toSet()
        val right = b.split(' ').toSet()
        val dice = 2.0 * left.intersect(right).size / (left.size + right.size)
        val contained = if (a.contains(b) || b.contains(a)) CONTAINED_SCORE else 0.0
        return maxOf(dice, contained)
    }

    fun artistOverlap(
        target: List<String>,
        candidate: List<String>,
    ): Double {
        val wanted = target.map(TextNormalizer::normalize).filter(String::isNotEmpty)
        val found = candidate.map(TextNormalizer::normalize).filter(String::isNotEmpty)
        if (wanted.isEmpty() || found.isEmpty()) return 0.0
        val hits = wanted.count { name -> found.any { it == name || it.contains(name) || name.contains(it) } }
        val primaryHit = found.any { it == wanted.first() || it.contains(wanted.first()) || wanted.first().contains(it) }
        val ratio = hits.toDouble() / wanted.size
        return if (primaryHit) maxOf(ratio, PRIMARY_SCORE) else ratio * NON_PRIMARY_FACTOR
    }

    fun durationScore(
        target: Long,
        candidate: Long,
    ): Double {
        if (!bothKnown(target, candidate)) return UNKNOWN_DURATION_SCORE
        val difference = abs(target - candidate)
        return when {
            difference <= STRONG_DURATION_MS -> 1.0
            difference <= WEAK_DURATION_MS -> WEAK_DURATION_SCORE
            else -> 0.0
        }
    }

    private fun comparableTitle(title: String): String {
        val lower = title.lowercase(Locale.ROOT)
        val tags = versionWords.filter { lower.contains(it) }.map(TextNormalizer::normalize)
        return (listOf(cleanTitle(title)) + tags).filter(String::isNotEmpty).joinToString(" ")
    }

    private fun versionMismatch(
        target: String,
        candidate: String,
    ): Boolean {
        val wanted = target.lowercase(Locale.ROOT)
        val found = candidate.lowercase(Locale.ROOT)
        return versionWords.any { word -> found.contains(word) != wanted.contains(word) }
    }

    private fun bothKnown(
        a: Long,
        b: Long,
    ): Boolean = a > 0 && b > 0

    private const val CONTAINED_SCORE = 0.85
    private const val PRIMARY_SCORE = 0.8
    private const val NON_PRIMARY_FACTOR = 0.5
}

class TrackMatcher(
    private val search: suspend (query: String, sources: List<SourceId>) -> List<Track>,
    private val sources: () -> List<SourceId>,
) {
    suspend fun match(
        target: MatchTarget,
        exclude: Set<SourceId> = emptySet(),
    ): TrackMatch? {
        if (target.title.isBlank()) return null
        val query = listOf(cleanQueryTitle(target.title), target.primaryArtist).filter(String::isNotBlank).joinToString(" ")
        for (source in sources().filterNot { it in exclude }) {
            val found = TrackMatchScorer.best(target, search(query, listOf(source)))
            if (found != null) return found
        }
        return null
    }

    private fun cleanQueryTitle(title: String): String = title.replace(Regex("""\s*[(\[].*?[)\]]"""), "").substringBefore(" - ").trim()
}
