package com.lumen.music.data.source

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.testPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SourceConfigTest {
    private val audius = FakeMusicSource(SourceId.AUDIUS)
    private val jamendo = FakeMusicSource(SourceId.JAMENDO)
    private val saavn = FakeMusicSource(SourceId.SAAVN)
    private val ytmusic = FakeMusicSource(SourceId.YTMUSIC)
    private val fixture = FakeMusicSource(SourceId.FIXTURE)

    @Test
    fun given_priorityAndDisabledSource_when_active_then_filtersAndOrders() {
        val config =
            MutableStateFlow(
                SourceConfig(
                    enabled = setOf(SourceId.AUDIUS, SourceId.SAAVN, SourceId.YTMUSIC),
                    priority = listOf(SourceId.YTMUSIC, SourceId.SAAVN),
                ),
            )
        val registry = MusicSourceRegistry(listOf(audius, jamendo, saavn, ytmusic), fixture, MutableStateFlow(false), config)

        assertThat(registry.active().map { it.id }).containsExactly(SourceId.YTMUSIC, SourceId.SAAVN, SourceId.AUDIUS).inOrder()
        assertThat(registry.isEnabled(SourceId.JAMENDO)).isFalse()
        assertThat(registry.all()).hasSize(4)
        assertThat(registry.forSource(SourceId.JAMENDO)).isSameInstanceAs(jamendo)

        config.value = config.value.copy(enabled = config.value.enabled + SourceId.JAMENDO)

        assertThat(registry.active().map { it.id }).contains(SourceId.JAMENDO)
    }

    @Test
    fun given_fixtureMode_when_active_then_onlyFixtureAndEverythingEnabled() {
        val registry =
            MusicSourceRegistry(listOf(audius), fixture, MutableStateFlow(true), MutableStateFlow(SourceConfig(enabled = emptySet())))

        assertThat(registry.active()).containsExactly(fixture)
        assertThat(registry.isEnabled(SourceId.AUDIUS)).isTrue()
    }

    @Test
    fun given_unlistedSource_when_ranked_then_fallsBehindListedOnes() {
        val config = SourceConfig(priority = listOf(SourceId.SAAVN))

        assertThat(config.rank(SourceId.SAAVN)).isEqualTo(0)
        assertThat(config.rank(SourceId.AUDIUS)).isGreaterThan(0)
        assertThat(config.isEnabled(SourceId.FIXTURE)).isTrue()
    }

    @Test
    fun given_partialPriority_when_ordered_then_appendsMissingRemoteSources() {
        val preferences = UserPreferences(sourcePriority = listOf(SourceId.YTMUSIC))

        assertThat(preferences.orderedSources.first()).isEqualTo(SourceId.YTMUSIC)
        assertThat(preferences.orderedSources).containsExactlyElementsIn(SourceId.Remote)
    }

    @Test
    fun given_lastEnabledSource_when_disabling_then_refuses() =
        runTest {
            val repository = testPreferences(UserPreferences(enabledSources = setOf(SourceId.SAAVN, SourceId.YTMUSIC)))
            val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
            val prefs = SourcePreferences(repository, scope.backgroundScope, repository.preferences.first())

            assertThat(prefs.setEnabled(SourceId.SAAVN, false)).isTrue()
            assertThat(prefs.setEnabled(SourceId.YTMUSIC, false)).isFalse()
            assertThat(repository.preferences.first().enabledSources).containsExactly(SourceId.YTMUSIC)
            assertThat(prefs.config.value.isEnabled(SourceId.SAAVN)).isFalse()
        }

    @Test
    fun given_countryPreference_when_ytCountry_then_fallsBackToDeviceThenUs() =
        runTest {
            val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
            val blank = testPreferences()
            assertThat(SourcePreferences(blank, scope.backgroundScope, blank.preferences.first()) { "in" }.ytCountry()).isEqualTo("IN")
            assertThat(SourcePreferences(blank, scope.backgroundScope, blank.preferences.first()) { "" }.ytCountry()).isEqualTo("US")
            val set = testPreferences(UserPreferences(ytMusicCountry = "gb"))
            assertThat(SourcePreferences(set, scope.backgroundScope, set.preferences.first()) { "in" }.ytCountry()).isEqualTo("GB")
        }

    @Test
    fun given_disabledDefaultSearch_when_read_then_isIgnored() =
        runTest {
            val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
            val repository = testPreferences(UserPreferences(defaultSearchSource = SourceId.SAAVN, enabledSources = setOf(SourceId.AUDIUS)))
            val prefs = SourcePreferences(repository, scope.backgroundScope, repository.preferences.first())

            assertThat(prefs.defaultSearchSource).isNull()
        }

    @Test
    fun given_importUrl_when_finding_then_picksTheSourceThatCanImport() {
        val registry = MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false))

        assertThat(registry.importerFor("https://example.com/x")).isNull()
    }
}
