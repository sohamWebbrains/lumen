package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GenreCatalogMatchTest {
    private val catalog = GenreCatalog()

    @Test
    fun given_sourceGenreSpellings_when_matched_then_resolveToCatalogGenre() {
        assertThat(catalog.match("Lo-Fi")?.id).isEqualTo("lofi")
        assertThat(catalog.match("lofi")?.id).isEqualTo("lofi")
        assertThat(catalog.match("Hip-Hop/Rap")?.id).isEqualTo("hiphop")
        assertThat(catalog.match("Soundtrack")?.id).isEqualTo("cinematic")
        assertThat(catalog.match("chillout")?.id).isEqualTo("chill")
        assertThat(catalog.match(" JAZZ ")?.id).isEqualTo("jazz")
    }

    @Test
    fun given_unknownOrBlank_when_matched_then_null() {
        assertThat(catalog.match("Metal")).isNull()
        assertThat(catalog.match("")).isNull()
        assertThat(catalog.match(null)).isNull()
    }

    @Test
    fun given_everyGenre_when_neighboursAsked_then_knownDistinctOthers() {
        catalog.all.forEach { genre ->
            val neighbours = catalog.neighbours(genre)
            assertThat(neighbours).isNotEmpty()
            assertThat(neighbours).doesNotContain(genre)
            assertThat(neighbours).containsNoDuplicates()
        }
    }
}
