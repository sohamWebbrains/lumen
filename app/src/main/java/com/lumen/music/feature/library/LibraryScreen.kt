package com.lumen.music.feature.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.BubbleClusterOrb
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.LikedHeartTile
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.feature.importer.ImportViewModel
import com.lumen.music.feature.importer.showCreateChoice
import com.lumen.music.feature.importer.showImport
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.navigation.ContentTarget

@Composable
fun LibraryScreen(
    onOpen: (ContentTarget) -> Unit,
    onEditPlaylist: (String) -> Unit,
    onDownloads: () -> Unit,
    onProfile: () -> Unit,
    onFindMusic: () -> Unit,
    modifier: Modifier = Modifier,
    onSourceSettings: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
    importViewModel: ImportViewModel? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val actions =
        LibraryActions(
            onFilter = viewModel::selectFilter,
            onDownloaded = onDownloads,
            onSort = { overlays.showSortSheet(state.sort, viewModel::setSort) },
            onToggleGrid = viewModel::toggleGrid,
            onSearch = viewModel::setSearching,
            onQuery = viewModel::setQuery,
            onCreate = {
                val createNew = {
                    overlays.showCreatePlaylist { name ->
                        viewModel.createPlaylist(name) { key -> onOpen(ContentTarget.Playlist(key)) }
                    }
                }
                if (importViewModel == null) {
                    createNew()
                } else {
                    overlays.showCreateChoice(
                        onNew = { createNew() },
                        onImport = {
                            overlays.showImport(
                                viewModel = importViewModel,
                                onOpenPlaylist = { id -> onOpen(ContentTarget.Playlist(LibraryRepository.localKey(id))) },
                                onSettings = onSourceSettings,
                            )
                        },
                    )
                }
            },
            onProfile = onProfile,
            onOpenLiked = { onOpen(ContentTarget.Liked) },
            onOpen = { item -> onOpen(item.target()) },
            onOptions = { item ->
                overlays.showLibraryOptions(
                    item = item,
                    handlers =
                        LibraryOptionHandlers(
                            onPin = { viewModel.togglePin(item) },
                            onRemove = { viewModel.remove(item) },
                            onEdit = { onEditPlaylist(item.key) },
                        ),
                )
            },
            onFindMusic = onFindMusic,
        )
    LibraryContent(state, actions, modifier)
}

fun LibraryItem.target(): ContentTarget =
    when (kind) {
        LibraryItemKind.Playlist -> ContentTarget.Playlist(key)
        LibraryItemKind.Album -> ContentTarget.Album(key)
        LibraryItemKind.Artist -> ContentTarget.Artist(key)
    }

@Composable
fun LibraryContent(
    state: LibraryUiState,
    actions: LibraryActions,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val likedLabel = stringResource(R.string.home_liked_songs)
    val showLiked = state.showLiked(likedLabel)
    val bubbleIn = rememberBubbleInState(state.filter, state.grid, state.sort)
    Box(modifier.fillMaxSize().testTag(LumenRootTags.LIBRARY)) {
        LibraryGrid(state, actions, showLiked, bubbleIn, top)
    }
}

@Composable
private fun LibraryGrid(
    state: LibraryUiState,
    actions: LibraryActions,
    showLiked: Boolean,
    bubbleIn: BubbleInState,
    top: Dp,
) {
    val side = LumenTheme.dimens.screenPadding
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (state.grid) GRID_COLUMNS else 1),
        modifier = Modifier.fillMaxSize().testTag(if (state.grid) LibraryTags.GRID else LibraryTags.LIST),
        contentPadding =
            PaddingValues(
                start = side,
                end = side,
                top = top + HEADER_TOP,
                bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap,
            ),
        horizontalArrangement = Arrangement.spacedBy(if (state.grid) GRID_GAP else 0.dp),
        verticalArrangement = Arrangement.spacedBy(if (state.grid) GRID_ROW_GAP else ROW_GAP),
    ) {
        fullWidth("header") { LibraryHeader(state, actions) }
        if (state.isEmpty) {
            fullWidth("empty") {
                EmptyState(
                    icon = LumenIcons.LibraryMusic,
                    title = stringResource(R.string.library_empty_title),
                    body = stringResource(R.string.library_empty_body),
                    actionLabel = stringResource(R.string.library_find_music),
                    actionIcon = LumenIcons.Search,
                    onAction = actions.onFindMusic,
                    orb = { orbModifier -> BubbleClusterOrb(orbModifier) },
                    actionModifier = Modifier.testTag(LibraryTags.FIND_MUSIC),
                    modifier = Modifier.padding(top = EMPTY_TOP).testTag(LibraryTags.EMPTY),
                )
            }
            return@LazyVerticalGrid
        }
        fullWidth("controls") { ControlsRow(state, actions) }
        if (showLiked) {
            item(key = "liked") {
                Box(Modifier.staggeredBubbleIn(0, bubbleIn, "liked")) {
                    if (state.grid) {
                        LikedCard(state.likedCount, actions.onOpenLiked)
                    } else {
                        LikedRow(state.likedCount, actions.onOpenLiked)
                    }
                }
            }
        }
        itemsIndexed(state.items, key = { _, item -> item.kind.name + item.key }) { index, item ->
            Box(Modifier.staggeredBubbleIn(index + 1, bubbleIn, item.key)) {
                if (state.grid) {
                    LibraryCard(item, actions)
                } else {
                    LibraryRow(item, actions)
                }
            }
        }
        if (state.items.isEmpty() && !showLiked && state.loaded) {
            fullWidth("no_match") {
                Text(
                    if (state.query.isNotBlank()) {
                        stringResource(R.string.library_no_matches, state.query.trim())
                    } else {
                        stringResource(R.string.library_filter_empty)
                    },
                    style = LumenTheme.typography.body,
                    color = LumenTheme.colors.textSecondary,
                    modifier = Modifier.padding(vertical = NO_MATCH_VERTICAL).testTag(LibraryTags.NO_MATCH),
                )
            }
        }
    }
}

private fun LazyGridScope.fullWidth(
    key: String,
    content: @Composable () -> Unit,
) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun LibraryHeader(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.bubblyClickable(onClick = actions.onProfile, depth = BubbleDepth.Subtle).testTag(LibraryTags.AVATAR)) {
                CircleAvatar(model = state.avatarUri, contentDescription = stringResource(R.string.cd_profile), size = BUBBLE)
            }
            Spacer(Modifier.weight(1f))
            if (!state.isEmpty) {
                GlassIconButton(
                    icon = if (state.searching) LumenIcons.Close else LumenIcons.Search,
                    contentDescription = stringResource(if (state.searching) R.string.cd_clear else R.string.cd_library_search),
                    onClick = { actions.onSearch(!state.searching) },
                    size = BUBBLE,
                    modifier = Modifier.testTag(LibraryTags.SEARCH),
                )
                Spacer(Modifier.width(BUBBLE_GAP))
            }
            GlassIconButton(
                icon = LumenIcons.Add,
                contentDescription = stringResource(R.string.cd_create_playlist),
                onClick = actions.onCreate,
                size = BUBBLE,
                tone = GlassTone.Accent,
                tint = colors.onAccent,
                modifier = Modifier.testTag(LibraryTags.CREATE),
            )
        }
        Text(
            stringResource(R.string.library_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp, lineHeight = TITLE_LINE.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
        if (state.searching && !state.isEmpty) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            GlassTextField(
                value = state.query,
                onValueChange = actions.onQuery,
                placeholder = stringResource(R.string.library_search_hint),
                focusRequester = focus,
                modifier = Modifier.padding(top = SEARCH_TOP).testTag(LibraryTags.SEARCH_FIELD),
            )
        }
    }
}

@Composable
private fun ControlsRow(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = CHIPS_TOP),
            horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
        ) {
            LibraryFilter.entries.forEach { filter ->
                GlassChip(
                    label = stringResource(filter.label),
                    selected = state.filter == filter,
                    onSelectedChange = { actions.onFilter(filter) },
                    showCheck = false,
                    chipSize = GlassChipSize.Compact,
                    modifier = Modifier.testTag(LibraryTags.filter(filter.name)),
                )
            }
            GlassChip(
                label = stringResource(R.string.library_filter_downloaded),
                selected = false,
                onSelectedChange = { actions.onDownloaded() },
                showCheck = false,
                chipSize = GlassChipSize.Compact,
                modifier = Modifier.testTag(LibraryTags.DOWNLOADED),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = SORT_TOP, bottom = SORT_BOTTOM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val sortLabel = stringResource(state.sort.label)
            Row(
                Modifier
                    .bubblyClickable(
                        onClick = actions.onSort,
                        depth = BubbleDepth.Subtle,
                        onClickLabel = stringResource(R.string.library_sort_title),
                    ).padding(vertical = SORT_TOUCH)
                    .testTag(LibraryTags.SORT),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    LumenIcons.Sort,
                    contentDescription = stringResource(R.string.cd_sort_library, sortLabel),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(SORT_ICON),
                )
                Spacer(Modifier.width(SORT_ICON_GAP))
                Text(sortLabel, style = LumenTheme.typography.bodyStrong.copy(fontSize = SORT_TEXT.sp), color = colors.textPrimary)
            }
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                icon = if (state.grid) LumenIcons.ViewList else LumenIcons.GridView,
                contentDescription = stringResource(if (state.grid) R.string.cd_list_view else R.string.cd_grid_view),
                onClick = actions.onToggleGrid,
                size = TOGGLE,
                modifier = Modifier.testTag(LibraryTags.VIEW_TOGGLE),
            )
        }
    }
}

val LibraryFilter.label: Int
    get() =
        when (this) {
            LibraryFilter.Playlists -> R.string.library_filter_playlists
            LibraryFilter.Artists -> R.string.library_filter_artists
            LibraryFilter.Albums -> R.string.library_filter_albums
        }

val LibrarySort.label: Int
    get() =
        when (this) {
            LibrarySort.Recents -> R.string.library_sort_recents
            LibrarySort.RecentlyAdded -> R.string.library_sort_added
            LibrarySort.Alphabetical -> R.string.library_sort_alpha
            LibrarySort.Creator -> R.string.library_sort_creator
        }

private const val GRID_COLUMNS = 2
private const val TITLE_SIZE = 40
private const val TITLE_LINE = 46
private const val SORT_TEXT = 17
private val HEADER_TOP = 12.dp
private val BUBBLE = 44.dp
private val BUBBLE_GAP = 10.dp
private val TITLE_TOP = 16.dp
private val SEARCH_TOP = 14.dp
private val CHIPS_TOP = 18.dp
private val CHIP_GAP = 8.dp
private val SORT_TOP = 14.dp
private val SORT_BOTTOM = 10.dp
private val SORT_TOUCH = 6.dp
private val SORT_ICON = 22.dp
private val SORT_ICON_GAP = 12.dp
private val TOGGLE = 38.dp
private val ROW_GAP = 9.dp
private val GRID_GAP = 14.dp
private val GRID_ROW_GAP = 16.dp
private val EMPTY_TOP = 72.dp
private val NO_MATCH_VERTICAL = 18.dp
