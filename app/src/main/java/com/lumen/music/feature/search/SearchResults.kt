package com.lumen.music.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassOrb
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.domain.search.TopResult
import com.lumen.music.domain.search.TopSearchResults
import com.lumen.music.feature.genre.pageTitle
import com.lumen.music.feature.home.SectionRetry
import com.lumen.music.feature.shell.LocalBottomChromePadding

@Composable
fun SearchResults(
    state: SearchUiState,
    pages: SearchPages,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.testTag(SearchTags.RESULTS)) {
        when (val top = state.top) {
            TopState.Idle, TopState.Loading -> {
                LoadingResults()
            }

            TopState.Offline -> {
                OfflineResults()
            }

            TopState.Failed -> {
                FailedResults(actions.onRetry)
            }

            is TopState.Empty -> {
                NoResults(top, actions.onSuggestion)
            }

            is TopState.Ready -> {
                when (state.tab) {
                    SearchTab.Top -> {
                        TopResults(top.results, actions)
                    }

                    SearchTab.Songs -> {
                        SongsPage(pages, state.submittedQuery, actions)
                    }

                    SearchTab.Artists -> {
                        EntityPage(
                            pages.artists.collectAsLazyPagingItems(),
                            state,
                            { it.key },
                        ) { artist -> ArtistRow(artist, actions.onOpen) }
                    }

                    SearchTab.Albums -> {
                        EntityPage(pages.albums.collectAsLazyPagingItems(), state, { it.key }) { album -> AlbumRow(album, actions.onOpen) }
                    }

                    SearchTab.Playlists -> {
                        EntityPage(
                            pages.playlists.collectAsLazyPagingItems(),
                            state,
                            { it.key },
                        ) { playlist -> PlaylistRow(playlist, actions.onOpen) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun resultsPadding(): PaddingValues =
    PaddingValues(
        top = RESULTS_TOP,
        bottom =
            LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap,
    )

@Composable
private fun LoadingResults() {
    Column(Modifier.fillMaxWidth().padding(resultsPadding()).padding(horizontal = LumenTheme.dimens.screenPadding)) {
        Spacer(Modifier.height(SECTION_HEADER))
        ShimmerRows(count = LOADING_ROWS, withTopCard = true)
    }
}

@Composable
private fun TopResults(
    results: TopSearchResults,
    actions: SearchActions,
) {
    val pad = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)
    val bubbleIn = rememberBubbleInState(results.query)
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = resultsPadding()) {
        val top = results.top
        if (top != null) {
            item(key = "top-header") { SectionHeader(stringResource(R.string.search_top_result), pad) }
            item(key = "top-card") {
                TopResultCard(
                    result = top,
                    onClick = { top.target()?.let(actions.onOpen) ?: actions.onPlayTopResult() },
                    onPlay = actions.onPlayTopResult,
                    modifier = pad.padding(top = HEADER_GAP, bottom = SECTION_BOTTOM).staggeredBubbleIn(0, bubbleIn, "top"),
                )
            }
        }
        section(R.string.search_tab_songs, "songs", results.songs.take(TOP_SONGS), { it.key.value }, bubbleIn) { index, track ->
            SongRow(track, onClick = { actions.onPlayTopSong(index) }, onMore = { actions.onTrackMore(track) })
        }
        section(R.string.search_tab_playlists, "playlists", results.playlists.take(TOP_ENTITIES), { it.key }, bubbleIn) { _, playlist ->
            PlaylistRow(playlist, actions.onOpen)
        }
        section(R.string.search_tab_artists, "artists", results.artists.take(TOP_ENTITIES), { it.key }, bubbleIn) { _, artist ->
            ArtistRow(artist, actions.onOpen)
        }
        section(R.string.search_tab_albums, "albums", results.albums.take(TOP_ENTITIES), { it.key }, bubbleIn) { _, album ->
            AlbumRow(album, actions.onOpen)
        }
    }
}

private fun <T> LazyListScope.section(
    title: Int,
    name: String,
    items: List<T>,
    key: (T) -> Any,
    bubbleIn: BubbleInState,
    row: @Composable (Int, T) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "$name-header") {
        SectionHeader(stringResource(title), Modifier.padding(horizontal = LumenTheme.dimens.screenPadding))
    }
    itemsIndexed(items, key = { _, value -> "$name-${key(value)}" }) { index, value ->
        Box(
            Modifier
                .padding(horizontal = LumenTheme.dimens.screenPadding)
                .padding(top = if (index == 0) HEADER_GAP else ROW_SPACING, bottom = if (index == items.lastIndex) SECTION_BOTTOM else 0.dp)
                .staggeredBubbleIn(index + 1, bubbleIn, "$name-$index"),
        ) { row(index, value) }
    }
}

@Composable
private fun SongsPage(
    pages: SearchPages,
    query: String,
    actions: SearchActions,
) {
    val items = pages.songs.collectAsLazyPagingItems()
    PagedList(items, query, SearchTab.Songs, { it.key.value }) { index, track ->
        SongRow(track, onClick = { actions.onPlaySongs(items.itemSnapshotList.items, index) }, onMore = { actions.onTrackMore(track) })
    }
}

@Composable
private fun <T : Any> EntityPage(
    items: LazyPagingItems<T>,
    state: SearchUiState,
    key: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    PagedList(items, state.submittedQuery, state.tab, key) { _, value -> row(value) }
}

@Composable
private fun <T : Any> PagedList(
    paged: LazyPagingItems<T>,
    query: String,
    tab: SearchTab,
    key: (T) -> String,
    row: @Composable (Int, T) -> Unit,
) {
    val pad = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)
    val refresh = paged.loadState.refresh
    when {
        refresh is LoadState.Loading && paged.itemCount == 0 -> {
            ShimmerRows(LOADING_ROWS, pad.padding(resultsPadding()))
        }

        refresh is LoadState.Error && paged.itemCount == 0 -> {
            if (refresh.error is OfflineException) OfflineResults() else FailedResults(paged::retry)
        }

        refresh is LoadState.NotLoading && paged.itemCount == 0 -> {
            Text(
                stringResource(R.string.search_tab_empty, stringResource(tab.label).lowercase(), query),
                style = LumenTheme.typography.body,
                color = LumenTheme.colors.textSecondary,
                modifier = pad.padding(resultsPadding()).testTag(SearchTags.EMPTY),
            )
        }

        else -> {
            val bubbleIn = rememberBubbleInState(query, tab)
            LazyColumn(
                Modifier.fillMaxWidth(),
                contentPadding = resultsPadding(),
                verticalArrangement = Arrangement.spacedBy(ROW_SPACING),
            ) {
                items(paged.itemCount, key = paged.itemKey(key)) { index ->
                    val value = paged[index] ?: return@items
                    Box(pad.staggeredBubbleIn(index, bubbleIn, key(value))) { row(index, value) }
                }
                pageFooter(paged.loadState.append, paged::retry)
            }
        }
    }
}

private fun LazyListScope.pageFooter(
    append: LoadState,
    retry: () -> Unit,
) {
    when (append) {
        is LoadState.Loading -> {
            item(
                key = "append-loading",
            ) { ShimmerRows(1, Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)) }
        }

        is LoadState.Error -> {
            item(
                key = "append-error",
            ) { SectionRetry(retry, Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)) }
        }

        is LoadState.NotLoading -> {}
    }
}

private const val TOP_SONGS = 4
private const val TOP_ENTITIES = 3
private const val LOADING_ROWS = 4
private val RESULTS_TOP = 18.dp
private val HEADER_GAP = 5.dp
private val SECTION_BOTTOM = 18.dp
