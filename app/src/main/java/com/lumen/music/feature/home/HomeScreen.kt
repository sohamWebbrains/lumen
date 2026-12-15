package com.lumen.music.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.component.OfflineState
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.isLargeText
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.StretchyPullRefresh
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.navigation.ContentTarget

@Composable
fun HomeScreen(
    onOpen: (ContentTarget) -> Unit,
    onMadeForYou: () -> Unit,
    onRecentlyPlayed: () -> Unit,
    onProfile: () -> Unit,
    onWhatsNew: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onOpen, onMadeForYou, onRecentlyPlayed, onProfile, onWhatsNew) {
            HomeActions(
                onFilter = viewModel::setFilter,
                onRefresh = viewModel::refresh,
                onRetry = viewModel::retry,
                onOpen = onOpen,
                onMadeForYou = onMadeForYou,
                onRecentlyPlayed = onRecentlyPlayed,
                onProfile = onProfile,
                onWhatsNew = onWhatsNew,
                onPlayTrending = viewModel::playTrending,
                onPlayFresh = viewModel::playFresh,
                onPlayNewForYou = viewModel::playNewForYou,
                onPlayShelf = viewModel::playShelf,
            )
        }
    HomeContent(state = state, actions = actions, modifier = modifier)
}

@Composable
fun HomeContent(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bubbleIn = rememberBubbleInState(state.filter)
    StretchyPullRefresh(isRefreshing = state.refreshing, onRefresh = actions.onRefresh, modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cardWidth = (maxWidth - dimens.screenPadding * 2 - CARD_GAP) / 2
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag(LumenRootTags.HOME),
                contentPadding = PaddingValues(top = top + HEADER_TOP, bottom = LocalBottomChromePadding.current + dimens.sectionGap),
            ) {
                item(key = "header") { HomeHeader(state, actions) }
                item(key = "filters") { FilterRow(state.filter, actions.onFilter) }
                state.visibleSections.forEachIndexed { index, section ->
                    item(key = section.name, contentType = section) {
                        Box(Modifier.staggeredBubbleIn(index, bubbleIn, section.name)) {
                            HomeSectionBlock(section, state, actions, cardWidth)
                        }
                    }
                }
                state.visibleShelves.forEach { shelf ->
                    item(key = "shelf-${shelf.id}", contentType = "shelf") {
                        SourceShelfBlock(shelf, actions, cardWidth)
                    }
                }
                emptyHint(state)
            }
        }
    }
}

private fun LazyListScope.emptyHint(state: HomeUiState) {
    if (state.visibleSections.isNotEmpty()) return
    item(key = "empty") {
        if (state.offline) {
            OfflineState(Modifier.fillMaxWidth().padding(top = EMPTY_TOP))
            return@item
        }
        EmptyState(
            icon = LumenIcons.MusicNote,
            title = stringResource(R.string.home_empty_title),
            body = stringResource(R.string.home_empty_body),
            modifier = Modifier.fillMaxWidth().padding(top = EMPTY_TOP),
        )
    }
}

@Composable
private fun HomeHeader(
    state: HomeUiState,
    actions: HomeActions,
) {
    val dimens = LumenTheme.dimens
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = dimens.screenPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LumenWordmark()
            Spacer(Modifier.weight(1f))
            Box {
                GlassIconButton(
                    icon = LumenIcons.Notifications,
                    contentDescription =
                        stringResource(
                            if (state.hasUnread) R.string.cd_notifications_unread else R.string.cd_notifications,
                        ),
                    onClick = actions.onWhatsNew,
                    size = AVATAR_SIZE,
                    modifier = Modifier.testTag(HomeTags.BELL),
                )
                if (state.hasUnread) UnreadDot(Modifier.align(Alignment.TopEnd))
            }
            Spacer(Modifier.width(MARK_GAP))
            Box(
                Modifier
                    .bubblyClickable(onClick = actions.onProfile, depth = BubbleDepth.Subtle)
                    .testTag(HomeTags.AVATAR),
            ) {
                CircleAvatar(model = state.avatarUri, contentDescription = stringResource(R.string.cd_profile), size = AVATAR_SIZE)
            }
        }
        Spacer(Modifier.height(GREETING_TOP))
        Text(
            text = stringResource(state.greeting.label),
            style = LumenTheme.typography.bigTitle.copy(fontSize = GREETING_SIZE.sp, lineHeight = GREETING_LINE.sp),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(CHIPS_TOP))
    }
}

@Composable
private fun UnreadDot(modifier: Modifier) {
    val colors = LumenTheme.colors
    Box(
        modifier
            .size(DOT_SIZE)
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(colors.accent.copy(alpha = DOT_GLOW_ALPHA), Color.Transparent)), size.minDimension)
                drawCircle(colors.accent, size.minDimension / 2f)
            },
    )
}

@Composable
private fun FilterRow(
    selected: HomeFilter,
    onFilter: (HomeFilter) -> Unit,
) {
    val dimens = LumenTheme.dimens
    LazyRow(
        contentPadding = PaddingValues(horizontal = dimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
        modifier = Modifier.fillMaxWidth().padding(bottom = FILTERS_BOTTOM),
    ) {
        items(HomeFilter.entries, key = { it.name }) { filter ->
            GlassChip(
                label = stringResource(filter.label),
                selected = filter == selected,
                onSelectedChange = { onFilter(filter) },
                showCheck = false,
                chipSize = GlassChipSize.Compact,
                modifier = Modifier.testTag(HomeTags.FILTER + filter.name),
            )
        }
    }
}

@Composable
private fun HomeSectionBlock(
    section: HomeSection,
    state: HomeUiState,
    actions: HomeActions,
    cardWidth: Dp,
) {
    val dimens = LumenTheme.dimens
    val pad = Modifier.padding(horizontal = dimens.screenPadding)
    Column(Modifier.fillMaxWidth().padding(bottom = SECTION_GAP)) {
        when (section) {
            HomeSection.Shortcuts -> {
                ShortcutGrid(state.shortcuts, actions.onOpen, pad)
            }

            HomeSection.MadeForYou -> {
                GlassSectionHeader(
                    stringResource(R.string.home_made_for_you),
                    pad,
                    titleStyle = sectionTitleStyle(),
                    height = SECTION_HEADER_HEIGHT,
                    onMore = actions.onMadeForYou,
                )
                SectionRow(state.mixes, { actions.onRetry(section) }, MIX_CARD_WIDTH, MIX_CARD_HEIGHT, key = { it.id }) { _, mix ->
                    MixCard(mix, onClick = { actions.onOpen(ContentTarget.Playlist(mix.playlistKey)) })
                }
            }

            HomeSection.Trending -> {
                GlassSectionHeader(
                    stringResource(R.string.home_trending),
                    pad,
                    titleStyle = sectionTitleStyle(),
                    height = SECTION_HEADER_HEIGHT,
                )
                SectionRow(
                    state.trending,
                    { actions.onRetry(section) },
                    cardWidth,
                    TRACK_CARD_HEIGHT,
                    key = { it.key.value },
                ) { index, track ->
                    TrackCard(track, onClick = { actions.onPlayTrending(index) }, width = cardWidth)
                }
            }

            HomeSection.TopCharts -> {
                GlassSectionHeader(
                    stringResource(R.string.home_top_charts),
                    pad,
                    titleStyle = sectionTitleStyle(),
                    height = SECTION_HEADER_HEIGHT,
                )
                SectionRow(state.charts, { actions.onRetry(section) }, COLLECTION_WIDTH, COLLECTION_HEIGHT, key = { it.key }) { _, chart ->
                    CollectionCard(
                        title = chart.title,
                        subtitle = chart.source.displayName,
                        artwork = chart.artwork,
                        seed = chart.key,
                        onClick = { actions.onOpen(ContentTarget.Playlist(chart.key)) },
                        modifier = Modifier.testTag(HomeTags.CHART_CARD),
                    )
                }
            }

            HomeSection.FreshReleases -> {
                GlassSectionHeader(
                    stringResource(R.string.home_fresh_releases),
                    pad,
                    titleStyle = sectionTitleStyle(),
                    height = SECTION_HEADER_HEIGHT,
                )
                SectionRow(state.fresh, { actions.onRetry(section) }, FRESH_WIDTH, FRESH_HEIGHT, key = { it.key.value }) { index, track ->
                    FreshTile(track, onClick = { actions.onPlayFresh(index) })
                }
            }

            HomeSection.NewForYou -> {
                GlassSectionHeader(
                    stringResource(R.string.home_new_for_you),
                    pad,
                    onMore = state.newForYouMix?.let { mix -> { actions.onOpen(ContentTarget.Playlist(mix.playlistKey)) } },
                )
                SectionRow(
                    state.newForYou,
                    { actions.onRetry(section) },
                    cardWidth,
                    TRACK_CARD_HEIGHT,
                    key = { it.key.value },
                ) { index, track ->
                    TrackCard(
                        track,
                        onClick = { actions.onPlayNewForYou(index) },
                        width = cardWidth,
                        modifier = Modifier.testTag(HomeTags.NEW_FOR_YOU),
                    )
                }
            }

            HomeSection.RecentlyPlayed -> {
                GlassSectionHeader(
                    stringResource(R.string.home_recently_played),
                    pad,
                    titleStyle = sectionTitleStyle(),
                    height = SECTION_HEADER_HEIGHT,
                    onMore = actions.onRecentlyPlayed,
                )
                SectionRow(state.recentArtists, {}, ARTIST_WIDTH, ARTIST_AVATAR, key = { it.key }, gap = 0.dp) { _, artist ->
                    ArtistBubble(artist, onClick = { actions.onOpen(ContentTarget.Artist(artist.key)) })
                }
            }
        }
    }
}

@Composable
private fun ShortcutGrid(
    shortcuts: SectionState<Shortcut>,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier,
) {
    val columns = if (isLargeText()) 1 else 2
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SHORTCUT_ROW_GAP)) {
        when (shortcuts) {
            is SectionState.Ready -> {
                shortcuts.items.chunked(columns).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                        pair.forEach { shortcut ->
                            ShortcutCard(shortcut, onClick = { onOpen(shortcut.target) }, modifier = Modifier.weight(1f))
                        }
                        if (pair.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }

            else -> {
                repeat(HomeViewModel.SHORTCUT_COUNT / columns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                        repeat(columns) {
                            ShimmerGlass(
                                Modifier.weight(1f).height(SHORTCUT_HEIGHT.withText()).testTag(HomeTags.SHIMMER),
                                LumenTheme.shapes.pill,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SectionRow(
    state: SectionState<T>,
    onRetry: () -> Unit,
    itemWidth: Dp,
    itemHeight: Dp,
    key: (T) -> Any,
    gap: Dp = CARD_GAP,
    item: @Composable (Int, T) -> Unit,
) {
    val dimens = LumenTheme.dimens
    when (state) {
        SectionState.Failed -> {
            SectionRetry(onRetry, Modifier.padding(horizontal = dimens.screenPadding))
        }

        SectionState.Loading -> {
            LazyRow(
                contentPadding = PaddingValues(horizontal = dimens.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(gap),
                userScrollEnabled = false,
            ) {
                items(SHIMMER_COUNT) {
                    ShimmerGlass(Modifier.size(itemWidth, itemHeight.withText()).testTag(HomeTags.SHIMMER))
                }
            }
        }

        is SectionState.Ready -> {
            LazyRow(
                contentPadding = PaddingValues(horizontal = dimens.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                itemsIndexed(state.items, key = { _, value -> key(value) }) { index, value -> item(index, value) }
            }
        }
    }
}

@Composable
private fun SourceShelfBlock(
    shelf: HomeShelf,
    actions: HomeActions,
    cardWidth: Dp,
) {
    val pad = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)
    val allTracks = shelf.items.all { it is ShelfItem.TrackItem }
    Column(Modifier.fillMaxWidth().padding(bottom = SECTION_GAP).testTag(HomeTags.SOURCE_SHELF)) {
        GlassSectionHeader(shelf.title, pad, titleStyle = sectionTitleStyle(), height = SECTION_HEADER_HEIGHT)
        SectionRow(
            SectionState.Ready(shelf.items),
            {},
            if (allTracks) cardWidth else COLLECTION_WIDTH,
            if (allTracks) TRACK_CARD_HEIGHT else COLLECTION_HEIGHT,
            key = { it.key },
        ) { index, item ->
            when (item) {
                is ShelfItem.TrackItem -> {
                    if (allTracks) {
                        TrackCard(item.track, onClick = { actions.onPlayShelf(shelf, index) }, width = cardWidth)
                    } else {
                        CollectionCard(
                            title = item.track.title,
                            subtitle = item.track.artist.name,
                            artwork = item.track.artwork,
                            seed = item.key,
                            onClick = { actions.onPlayShelf(shelf, index) },
                            opensPage = false,
                        )
                    }
                }

                is ShelfItem.AlbumItem -> {
                    CollectionCard(
                        item.album.title,
                        item.album.artist.name,
                        item.album.artwork,
                        item.key,
                        { actions.onOpen(ContentTarget.Album(item.album.key)) },
                    )
                }

                is ShelfItem.PlaylistItem -> {
                    CollectionCard(
                        item.playlist.title,
                        item.playlist.owner.orEmpty(),
                        item.playlist.artwork,
                        item.key,
                        { actions.onOpen(ContentTarget.Playlist(item.playlist.key)) },
                    )
                }

                is ShelfItem.ArtistItem -> {
                    CollectionCard(
                        item.artist.name,
                        stringResource(R.string.home_shelf_artist),
                        item.artist.avatar,
                        item.key,
                        { actions.onOpen(ContentTarget.Artist(item.artist.key)) },
                        circle = true,
                    )
                }
            }
        }
    }
}

private const val SHIMMER_COUNT = 4
private val HEADER_TOP = 10.dp
private val MARK_GAP = 8.dp
private val AVATAR_SIZE = 36.dp
private val GREETING_TOP = 8.dp
private val CHIPS_TOP = 10.dp
private val CHIP_GAP = 8.dp
private val CARD_GAP = 10.dp
private val SHORTCUT_ROW_GAP = 7.dp
private val FILTERS_BOTTOM = 10.dp
private val SECTION_GAP = 4.dp
private val SECTION_HEADER_HEIGHT = 42.dp
private const val GREETING_SIZE = 32
private const val GREETING_LINE = 38
private const val SECTION_TITLE_SIZE = 20
private val DOT_SIZE = 10.dp
private const val DOT_GLOW_ALPHA = 0.6f
private val EMPTY_TOP = 48.dp

@Composable
private fun sectionTitleStyle() = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_TITLE_SIZE.sp)
