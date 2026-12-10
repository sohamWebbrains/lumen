package com.lumen.music.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import org.junit.Test
import java.time.LocalDate

class MixComposerTest {
    private val genres = GenreCatalog()
    private val day = LocalDate.of(2026, 12, 10)
    private val personal = List(20) { testTrack(SourceId.AUDIUS, "mine-$it", title = "Mine $it", artist = "Me $it") }
    private val pool = List(60) { testTrack(SourceId.JAMENDO, "pool-$it", title = "Pool $it", artist = "Them $it") }

    private fun ids(vararg values: String) = genres.byIds(values.toList()).sortedBy { values.indexOf(it.id) }

    @Test
    fun given_sameDayAndMix_when_composed_then_identicalOrder() {
        val first = MixComposer.composeDaily(personal, pool, MixComposer.seed(day, "daily-1"))
        val second = MixComposer.composeDaily(personal, pool, MixComposer.seed(day, "daily-1"))

        assertThat(first).isEqualTo(second)
        assertThat(first).hasSize(30)
    }

    @Test
    fun given_nextDayOrOtherMix_when_composed_then_orderChanges() {
        val today = MixComposer.composeDaily(personal, pool, MixComposer.seed(day, "daily-1"))
        val tomorrow = MixComposer.composeDaily(personal, pool, MixComposer.seed(day.plusDays(1), "daily-1"))
        val sibling = MixComposer.composeDaily(personal, pool, MixComposer.seed(day, "daily-2"))

        assertThat(tomorrow).isNotEqualTo(today)
        assertThat(sibling).isNotEqualTo(today)
    }

    @Test
    fun given_enoughOfBoth_when_composed_then_fortyPercentPersonal() {
        val mix = MixComposer.composeDaily(personal, pool, 7L)

        assertThat(mix.count { it.key.rawId.startsWith("mine") }).isEqualTo(12)
        assertThat(mix.count { it.key.rawId.startsWith("pool") }).isEqualTo(18)
    }

    @Test
    fun given_smallCatalogPool_when_composed_then_personalTracksTopUp() {
        val mix = MixComposer.composeDaily(personal, pool.take(5), 7L)

        assertThat(mix).hasSize(25)
        assertThat(mix.count { it.key.rawId.startsWith("pool") }).isEqualTo(5)
    }

    @Test
    fun given_hiddenAndDuplicateTracks_when_composed_then_filteredOut() {
        val duplicate = testTrack(SourceId.AUDIUS, "pool-dup", title = "Pool 1", artist = "Them 1")
        val hidden = setOf(pool[0].key.value, personal[0].key.value)

        val mix = MixComposer.composeDaily(personal, pool + duplicate, 3L, hidden, size = 80)

        assertThat(mix.map { it.key.value }).containsNoneIn(hidden + duplicate.key.value)
        assertThat(mix.map { it.key }).containsNoDuplicates()
    }

    @Test
    fun given_threeOnboardingGenres_when_paired_then_fourMixesLeadByThem() {
        val pairs = MixComposer.pairGenres(ids("lofi", "ambient", "jazz"), genres.all, genres::neighbours)

        assertThat(pairs.map { pair -> pair.map { it.id } })
            .containsExactly(listOf("lofi", "ambient"), listOf("jazz", "world"), listOf("chill", "house"), listOf("hiphop", "rnb"))
            .inOrder()
    }

    @Test
    fun given_noGenresAtAll_when_paired_then_catalogOrderFills() {
        val pairs = MixComposer.pairGenres(emptyList(), genres.all, genres::neighbours)

        assertThat(pairs).hasSize(4)
        assertThat(pairs.flatten().map { it.id }).containsNoDuplicates()
        assertThat(pairs.first().first().id).isEqualTo("lofi")
    }
}
