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

    private companion object {
        const val PAGE = 3
    }
}
