package com.lumen.music.feature.whatsnew

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.releases.ReleasesHarness
import com.lumen.music.data.releases.UpdateNotifier
import com.lumen.music.testutil.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WhatsNewViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val harness = ReleasesHarness()

    @After
    fun tearDown() = harness.close()

    private fun viewModel() =
        WhatsNewViewModel(harness.updates, harness.checker, UpdateNotifier(ApplicationProvider.getApplicationContext()), harness.clock)

    private suspend fun WhatsNewViewModel.await(predicate: (WhatsNewUiState) -> Boolean): WhatsNewUiState =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    private suspend fun WhatsNewViewModel.event(): WhatsNewEvent =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { events.first() } }

    @Test
    fun given_newRelease_when_refreshedAndOpened_then_listedUnreadThenRead() =
        runBlocking {
            harness.jamendo.albums = listOf(harness.album("new", "2026-12-12"))
            harness.follow(ReleasesHarness.IONA)
            val viewModel = viewModel()
            assertThat(viewModel.await { it.loaded }.sections.isEmpty).isTrue()

            viewModel.refresh()
            val listed = viewModel.await { !it.refreshing && !it.sections.isEmpty }
            assertThat(listed.sections.hasUnread).isTrue()

            viewModel.markRead(
                listed.sections.today
                    .single()
                    .update,
            )
            assertThat(viewModel.await { !it.sections.hasUnread }.sections.today).hasSize(1)
        }

    @Test
    fun given_severalUnread_when_markAllRead_then_noneUnread() =
        runBlocking {
            harness.jamendo.albums = listOf(harness.album("a", "2026-12-12"), harness.album("b", "2026-12-12", "Maro Venn"))
            harness.follow(ReleasesHarness.IONA)
            harness.follow("Maro Venn")
            harness.checker.check()
            val viewModel = viewModel()
            assertThat(viewModel.await { it.loaded }.sections.today).hasSize(2)

            viewModel.markAllRead()

            assertThat(viewModel.await { !it.sections.hasUnread }.sections.today).hasSize(2)
        }

    @Test
    fun given_nothingToReport_when_refreshed_then_saysWhy() =
        runBlocking {
            harness.follow(ReleasesHarness.IONA)
            val viewModel = viewModel()

            viewModel.refresh()
            assertThat(viewModel.event()).isEqualTo(WhatsNewEvent.NothingNew)

            harness.jamendo.failingCalls = setOf("artist")
            viewModel.refresh()
            assertThat(viewModel.event()).isEqualTo(WhatsNewEvent.Failed)

            harness.connectivity.isOnline.value = false
            viewModel.refresh()
            assertThat(viewModel.event()).isEqualTo(WhatsNewEvent.Offline)
        }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
