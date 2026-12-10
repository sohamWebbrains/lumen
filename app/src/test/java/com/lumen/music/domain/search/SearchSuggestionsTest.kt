package com.lumen.music.domain.search

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.GenreCatalog
import org.junit.Test

class SearchSuggestionsTest {
    private val genres = GenreCatalog()

    @Test
    fun given_unknownQuery_when_build_then_personThenGenrePageThenGenreName() {
        val suggestions =
            SearchSuggestions.build(
                query = "xyz",
                vocabulary = emptyList(),
                people = listOf("Iona Veyl", "Maro Venn"),
                genres = genres.byIds(listOf("lofi", "ambient")).sortedBy { it.id != "lofi" },
            )

        assertThat(suggestions)
            .containsExactly(
                SearchSuggestion.Text("Iona Veyl"),
                SearchSuggestion.GenrePage(genres.byId("lofi")!!),
                SearchSuggestion.GenreName(genres.byId("ambient")!!),
            ).inOrder()
    }

    @Test
    fun given_typo_when_build_then_spellingFixComesFirst() {
        val suggestions =
            SearchSuggestions.build(
                query = "iona vyel",
                vocabulary = listOf("midnight"),
                people = listOf("Iona Veyl"),
                genres = genres.browseOrder,
            )

        assertThat(suggestions.first()).isEqualTo(SearchSuggestion.Text("Iona Veyl"))
        assertThat(suggestions).hasSize(SearchSuggestions.LIMIT)
    }

    @Test
    fun given_genreTypo_when_build_then_genreNameIsSuggested() {
        val suggestions = SearchSuggestions.build("ambiet", emptyList(), emptyList(), genres.browseOrder)

        assertThat(suggestions.first()).isEqualTo(SearchSuggestion.GenreName(genres.byId("ambient")!!))
    }

    @Test
    fun given_queryEqualToSuggestion_when_build_then_itIsSkipped() {
        val suggestions = SearchSuggestions.build("Iona Veyl", emptyList(), listOf("Iona Veyl"), genres.browseOrder)

        assertThat(suggestions).doesNotContain(SearchSuggestion.Text("Iona Veyl"))
    }

    @Test
    fun given_words_when_distance_then_levenshtein() {
        assertThat(SearchSuggestions.distance("kitten", "sitting")).isEqualTo(3)
        assertThat(SearchSuggestions.distance("", "abc")).isEqualTo(3)
        assertThat(SearchSuggestions.distance("same", "same")).isEqualTo(0)
    }

    @Test
    fun given_shortQuery_when_corrections_then_none() {
        assertThat(SearchSuggestions.corrections("ab", listOf("abc"))).isEmpty()
    }
}
