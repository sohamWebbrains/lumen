package com.lumen.music.data.repository

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.network.OfflineException
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.Test

class InterleavedPagingSourceTest {
    private fun tracks(
        source: SourceId,
        count: Int,
    ) = (1..count).map { testTrack(source, "${source.keyPrefix}$it", title = "${source.name} $it") }

    private fun pagingSource(
        audius: FakeMusicSource,
        jamendo: FakeMusicSource,
        online: Boolean = true,
    ) = InterleavedPagingSource<Track>(
        sources = listOf(audius, jamendo),
        isOnline = { online },
        identity = { it.key.value },
        pageSize = PAGE,
        fetch = { page -> search("q", page) },
    )

    private fun pager(source: InterleavedPagingSource<Track>) = TestPager(PagingConfig(pageSize = PAGE, enablePlaceholders = false), source)

    @Test
    fun given_twoSources_when_loadingPages_then_interleavesUntilEachIsExhausted() =
        runTest {
            val audius = FakeMusicSource(SourceId.AUDIUS, tracks = tracks(SourceId.AUDIUS, 5), pageSize = PAGE)
            val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = tracks(SourceId.JAMENDO, 2), pageSize = PAGE)
            val pager = pager(pagingSource(audius, jamendo))

            val first = pager.refresh() as PagingSource.LoadResult.Page
            val second = pager.append() as PagingSource.LoadResult.Page

            assertThat(first.data.map { it.key.rawId }).containsExactly("audius1", "jamendo1", "audius2", "jamendo2", "audius3").inOrder()
            assertThat(first.nextKey).isEqualTo(InterleavedKey(1, setOf(SourceId.JAMENDO)))
            assertThat(second.data.map { it.key.rawId }).containsExactly("audius4", "audius5").inOrder()
            assertThat(second.nextKey).isNull()
            assertThat(jamendo.calls).containsExactly("search:0")
        }

    @Test
    fun given_oneSourceFails_when_loading_then_otherSourceStillPagesAndFailedOneIsDropped() =
        runTest {
            val audius = FakeMusicSource(SourceId.AUDIUS, tracks = tracks(SourceId.AUDIUS, 6), pageSize = PAGE)
            val jamendo = FakeMusicSource(SourceId.JAMENDO, failure = SourceDownException(), pageSize = PAGE)
            val pager = pager(pagingSource(audius, jamendo))

            val first = pager.refresh() as PagingSource.LoadResult.Page

            assertThat(first.data.map { it.key.rawId }).containsExactly("audius1", "audius2", "audius3").inOrder()
            assertThat(first.nextKey?.exhausted).containsExactly(SourceId.JAMENDO)
        }

    @Test
    fun given_allSourcesFail_when_loading_then_returnsError() =
        runTest {
            val audius = FakeMusicSource(SourceId.AUDIUS, failure = SourceDownException())
            val jamendo = FakeMusicSource(SourceId.JAMENDO, failure = SourceDownException())

            val result = pager(pagingSource(audius, jamendo)).refresh()

            assertThat(result).isInstanceOf(PagingSource.LoadResult.Error::class.java)
            assertThat((result as PagingSource.LoadResult.Error).throwable).isInstanceOf(SourceDownException::class.java)
        }

    @Test
    fun given_offline_when_loading_then_returnsOfflineErrorWithoutCallingSources() =
        runTest {
            val audius = FakeMusicSource(SourceId.AUDIUS, tracks = tracks(SourceId.AUDIUS, 2))
            val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = tracks(SourceId.JAMENDO, 2))

            val result = pager(pagingSource(audius, jamendo, online = false)).refresh()

            assertThat((result as PagingSource.LoadResult.Error).throwable).isInstanceOf(OfflineException::class.java)
            assertThat(audius.calls + jamendo.calls).isEmpty()
        }

    @Test
    fun given_uneven_lists_when_interleave_then_keepsRoundRobinOrder() {
        assertThat(InterleavedPagingSource.interleave(listOf(listOf(1, 3, 5, 6), listOf(2, 4)))).containsExactly(1, 2, 3, 4, 5, 6).inOrder()
        assertThat(InterleavedPagingSource.interleave(emptyList<List<Int>>())).isEmpty()
    }

    @Test
    fun given_sameItemInBothSources_when_loading_then_firstOccurrenceKeepsItsPlace() =
        runTest {
            val shared = testTrack(SourceId.AUDIUS, "shared", title = "Shared")
            val audius = FakeMusicSource(SourceId.AUDIUS, tracks = listOf(testTrack(SourceId.AUDIUS, "a1"), shared), pageSize = PAGE)
            val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = listOf(shared, testTrack(SourceId.JAMENDO, "j2")), pageSize = PAGE)

            val first = pager(pagingSource(audius, jamendo)).refresh() as PagingSource.LoadResult.Page

            assertThat(first.data.map { it.key.rawId }).containsExactly("a1", "shared", "j2").inOrder()
        }

    @Test
    fun given_fullPagesThenEmpty_when_appendingToTheEnd_then_paginationStops() =
        runTest {
            val audius = FakeMusicSource(SourceId.AUDIUS, tracks = tracks(SourceId.AUDIUS, 6), pageSize = PAGE)
            val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = tracks(SourceId.JAMENDO, 3), pageSize = PAGE)
            val pager = pager(pagingSource(audius, jamendo))

            val first = pager.refresh() as PagingSource.LoadResult.Page
            val second = pager.append() as PagingSource.LoadResult.Page
            val third = pager.append() as PagingSource.LoadResult.Page
            val after = pager.append()

            assertThat(first.data.map { it.key.rawId })
                .containsExactly("audius1", "jamendo1", "audius2", "jamendo2", "audius3", "jamendo3")
                .inOrder()
            assertThat(second.data.map { it.key.rawId }).containsExactly("audius4", "audius5", "audius6").inOrder()
            assertThat(second.nextKey).isEqualTo(InterleavedKey(2, setOf(SourceId.JAMENDO)))
            assertThat(third.data).isEmpty()
            assertThat(third.nextKey).isNull()
            assertThat(after).isNull()
            assertThat(jamendo.calls).containsExactly("search:0", "search:1").inOrder()
        }

    private companion object {
        const val PAGE = 3
    }
}
