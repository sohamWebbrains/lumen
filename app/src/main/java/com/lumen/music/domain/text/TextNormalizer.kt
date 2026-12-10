package com.lumen.music.domain.text

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {
    private val diacritics = Regex("""\p{Mn}+""")
    private val bracketed = Regex("""[(\[][^)\]]*[)\]]""")
    private val featuring = Regex("""\s(feat\.?|ft\.?|featuring)\s.*$""")
    private val whitespace = Regex("""\s+""")
    private val punctuation = Regex("""[^\p{L}\p{N}]+""")

    fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed
            .replace(diacritics, "")
            .replace(bracketed, " ")
            .replace(featuring, "")
            .replace(punctuation, " ")
            .trim()
            .replace(whitespace, " ")
    }

    fun dedupKey(
        title: String,
        artist: String,
    ): String = "${normalize(title)}|${normalize(artist)}"
}
