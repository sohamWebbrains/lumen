package com.lumen.music.data.repository

import com.lumen.music.domain.model.Genre
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GenreCatalog
    @Inject
    constructor() {
        val all: List<Genre> = Genres

        fun byId(id: String): Genre? = all.firstOrNull { it.id == id }

        fun byIds(ids: Collection<String>): List<Genre> = all.filter { it.id in ids }

        fun forAudiusGenre(name: String?): Genre? =
            name?.let { value -> all.firstOrNull { it.audiusGenre.equals(value, ignoreCase = true) } }

        companion object {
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
