package com.lumen.music.domain.search

import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.text.TextNormalizer

sealed interface SearchSuggestion {
    data class Text(
        val value: String,
    ) : SearchSuggestion

    data class GenrePage(
        val genre: Genre,
    ) : SearchSuggestion

    data class GenreName(
        val genre: Genre,
    ) : SearchSuggestion
}

object SearchSuggestions {
    const val LIMIT = 3

    fun build(
        query: String,
        vocabulary: List<String>,
        people: List<String>,
        genres: List<Genre>,
        limit: Int = LIMIT,
    ): List<SearchSuggestion> {
        val needle = TextNormalizer.normalize(query)
        val corrections = corrections(needle, vocabulary + people + genres.map { it.title })
        val out = LinkedHashMap<String, SearchSuggestion>()

        fun add(
            key: String,
            suggestion: SearchSuggestion,
        ) {
            val normalized = TextNormalizer.normalize(key)
            if (normalized.isEmpty() || normalized == needle || normalized in out) return
            out[normalized] = suggestion
        }
        corrections.forEach { word ->
            val genre = genres.firstOrNull { TextNormalizer.normalize(it.title) == TextNormalizer.normalize(word) }
            add(word, if (genre != null) SearchSuggestion.GenreName(genre) else SearchSuggestion.Text(word))
        }
        people.firstOrNull()?.let { add(it, SearchSuggestion.Text(it)) }
        genres.firstOrNull()?.let { add("page:" + it.id, SearchSuggestion.GenrePage(it)) }
        genres.drop(1).forEach { add(it.title, SearchSuggestion.GenreName(it)) }
        people.drop(1).forEach { add(it, SearchSuggestion.Text(it)) }
        return out.values.take(limit)
    }

    fun corrections(
        normalizedQuery: String,
        vocabulary: List<String>,
    ): List<String> {
        if (normalizedQuery.length < MIN_CORRECTION_LENGTH) return emptyList()
        val budget = maxOf(1, normalizedQuery.length / CORRECTION_RATIO)
        return vocabulary
            .distinctBy { TextNormalizer.normalize(it) }
            .map { it to distance(normalizedQuery, TextNormalizer.normalize(it)) }
            .filter { (_, distance) -> distance in 1..budget }
            .sortedBy { it.second }
            .map { it.first }
    }

    fun distance(
        a: String,
        b: String,
    ): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    private const val MIN_CORRECTION_LENGTH = 3
    private const val CORRECTION_RATIO = 4
}
