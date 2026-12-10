package com.lumen.music.data.repository

import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.text.TextNormalizer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GenreCatalog
    @Inject
    constructor() {
        val all: List<Genre> = Genres

        fun byId(id: String): Genre? = all.firstOrNull { it.id == id }

        val browseOrder: List<Genre> = BrowseOrder.mapNotNull(::byId)

        fun byIds(ids: Collection<String>): List<Genre> = all.filter { it.id in ids }

        fun forAudiusGenre(name: String?): Genre? =
            name?.let { value -> all.firstOrNull { it.audiusGenre.equals(value, ignoreCase = true) } }

        fun match(trackGenre: String?): Genre? = matchGenre(trackGenre)

        fun neighbours(genre: Genre): List<Genre> = Affinity[genre.id].orEmpty().mapNotNull(::byId)

        companion object {
            fun matchGenre(trackGenre: String?): Genre? {
                val needle = trackGenre?.let(TextNormalizer::normalize)?.replace(" ", "")?.takeIf { it.isNotEmpty() } ?: return null
                return Genres.firstOrNull { genre ->
                    (listOf(genre.id, genre.title) + listOfNotNull(genre.audiusGenre) + genre.jamendoTags)
                        .any { TextNormalizer.normalize(it).replace(" ", "") == needle }
                }
            }

            private val BrowseOrder: List<String> =
                listOf(
                    "lofi",
                    "electronic",
                    "ambient",
                    "indie",
                    "jazz",
                    "acoustic",
                    "chill",
                    "cinematic",
                    "hiphop",
                    "house",
                    "rnb",
                    "world",
                )

            private val Affinity: Map<String, List<String>> =
                mapOf(
                    "lofi" to listOf("ambient", "chill", "jazz", "hiphop"),
                    "ambient" to listOf("lofi", "cinematic", "chill"),
                    "electronic" to listOf("house", "ambient", "cinematic"),
                    "house" to listOf("electronic", "rnb", "chill"),
                    "indie" to listOf("acoustic", "world", "electronic"),
                    "acoustic" to listOf("indie", "jazz", "world"),
                    "jazz" to listOf("world", "rnb", "lofi"),
                    "world" to listOf("jazz", "acoustic", "house"),
                    "hiphop" to listOf("rnb", "lofi", "electronic"),
                    "rnb" to listOf("hiphop", "jazz", "house"),
                    "cinematic" to listOf("ambient", "electronic", "indie"),
                    "chill" to listOf("lofi", "house", "ambient"),
                )

            val Genres: List<Genre> =
                listOf(
                    Genre("lofi", "Lo-fi", "Lo-Fi", listOf("lofi")),
                    Genre("electronic", "Electronic", "Electronic", listOf("electronic")),
                    Genre("hiphop", "Hip-Hop", "Hip-Hop/Rap", listOf("hiphop")),
                    Genre("ambient", "Ambient", "Ambient", listOf("ambient")),
                    Genre("indie", "Indie", "Indie", listOf("indie")),
                    Genre("jazz", "Jazz", "Jazz", listOf("jazz")),
                    Genre("acoustic", "Acoustic", "Acoustic", listOf("acoustic")),
                    Genre("house", "House", "House", listOf("house")),
                    Genre("rnb", "R&B", "R&B/Soul", listOf("rnb")),
                    Genre("cinematic", "Cinematic", "Soundtrack", listOf("soundtrack", "cinematic")),
                    Genre("world", "World", "World", listOf("world")),
                    Genre("chill", "Chill", "Chill", listOf("chillout", "lounge")),
                )
        }
    }
