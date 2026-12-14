package com.lumen.music.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.glass.LiquidTabPills
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.data.repository.LiveSuggestions
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.navigation.ContentTarget

@Composable
fun SearchScreen(
    onOpen: (ContentTarget) -> Unit,
    onOpenGenre: (Genre) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheets = LocalPlayerSheets.current
    val pages = remember(viewModel) { SearchPages(viewModel.songs, viewModel.artists, viewModel.albums, viewModel.playlists) }
    val actions =
        remember(viewModel, sheets, onOpen, onOpenGenre) {
            SearchActions(
                onQueryChange = viewModel::onQueryChange,
                onActiveChange = viewModel::setActive,
                onExit = viewModel::exitResults,
                onTab = viewModel::selectTab,
                onRetry = viewModel::retry,
                onPickRecent = viewModel::pickRecent,
                onRemoveRecent = viewModel::removeRecent,
                onClearRecent = viewModel::clearRecent,
                onOpenGenre = onOpenGenre,
                onSuggestion = { suggestion ->
                    when (suggestion) {
                        is SearchSuggestion.Text -> viewModel.pickRecent(suggestion.value)
                        is SearchSuggestion.GenrePage -> onOpenGenre(suggestion.genre)
                        is SearchSuggestion.GenreName -> onOpenGenre(suggestion.genre)
                    }
                },
                onOpen = { target ->
                    viewModel.saveQuery()
                    onOpen(target)
                },
                onPlayTopResult = viewModel::playTopResult,
                onPlayTopSong = viewModel::playTopSong,
                onPlaySongs = viewModel::playSongs,
                onTrackMore = { track -> sheets?.trackOptions(track) },
                onSubmit = viewModel::saveQuery,
                onPickSuggestion = viewModel::pickSuggestion,
                onDismissSuggestions = viewModel::closeSuggestions,
            )
        }
    SearchContent(state = state, pages = pages, actions = actions, modifier = modifier)
}

@Composable
fun SearchContent(
    state: SearchUiState,
    pages: SearchPages,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val hideKeyboardOnScroll =
        remember(keyboard) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput && available.y != 0f) keyboard?.hide()
                    return Offset.Zero
                }
            }
        }
    BackHandler(enabled = state.active) {
        focusManager.clearFocus()
        actions.onExit()
    }
    Column(modifier.fillMaxSize().nestedScroll(hideKeyboardOnScroll).testTag(LumenRootTags.SEARCH)) {
        Spacer(Modifier.height(top + HEADER_TOP))
        SearchHeader(visible = !state.active)
        SearchBar(state, actions, onExit = {
            focusManager.clearFocus()
            actions.onExit()
        })
        AnimatedVisibility(
            visible = state.showSuggestions,
            enter = expandVertically(LumenTheme.motion.morph()) + fadeIn(),
            exit = shrinkVertically(LumenTheme.motion.morph()) + fadeOut(),
        ) {
            SuggestionList(state.suggestions, actions.onPickSuggestion)
        }
        AnimatedVisibility(
            visible = state.showTabs,
            enter = expandVertically(LumenTheme.motion.morph()) + fadeIn(),
            exit = shrinkVertically(LumenTheme.motion.morph()) + fadeOut(),
        ) {
            val tabs = SearchTab.entries
            LiquidTabPills(
                options = tabs.map { stringResource(it.label) },
                selectedIndex = tabs.indexOf(state.tab),
                onSelect = { actions.onTab(tabs[it]) },
                contentPadding = PaddingValues(horizontal = dimens.screenPadding),
                modifier = Modifier.fillMaxWidth().padding(top = TABS_TOP),
                tagPrefix = SearchTags.TAB,
            )
        }
        AnimatedContent(
            targetState = state.showResults,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "searchMode",
        ) { results ->
            if (results) {
                SearchResults(state, pages, actions, Modifier.fillMaxSize())
            } else {
                BrowseContent(state, actions, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun SuggestionList(
    suggestions: LiveSuggestions,
    onPick: (String) -> Unit,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = LumenTheme.dimens.screenPadding)
            .padding(top = SUGGESTIONS_TOP)
            .testTag(SearchTags.SUGGESTIONS),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
    ) {
        Column(Modifier.padding(vertical = SUGGESTION_LIST_PAD)) {
            val rows = suggestions.history.map { it to true } + suggestions.remote.map { it to false }
            rows.forEachIndexed { index, (text, past) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .bubblyClickable(onClick = { onPick(text) }, depth = BubbleDepth.Subtle, role = Role.Button)
                        .padding(horizontal = SUGGESTION_INSET, vertical = SUGGESTION_V)
                        .testTag(SearchTags.LIVE_SUGGESTION + index),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (past) LumenIcons.History else LumenIcons.Search,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(SUGGESTION_ICON),
                    )
                    Spacer(Modifier.width(SUGGESTION_GAP))
                    Text(
                        text,
                        style = LumenTheme.typography.body,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchHeader(visible: Boolean) {
    val motion = LumenTheme.motion
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(motion.morph()) + fadeIn(),
        exit = shrinkVertically(motion.morph()) + fadeOut(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = LumenTheme.dimens.screenPadding).testTag(SearchTags.HEADER)) {
            LumenWordmark()
            Spacer(Modifier.height(TITLE_TOP))
            Text(
                stringResource(R.string.nav_search),
                style = LumenTheme.typography.bigTitle,
                color = LumenTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(FIELD_TOP))
        }
    }
}

@Composable
private fun SearchBar(
    state: SearchUiState,
    actions: SearchActions,
    onExit: () -> Unit,
) {
    val motion = LumenTheme.motion
    val keyboard = LocalSoftwareKeyboardController.current
    val fieldHeight by animateDpAsState(if (state.active) ACTIVE_FIELD else BROWSE_FIELD, motion.morph(), label = "fieldHeight")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LumenTheme.dimens.screenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = state.active,
            enter = expandHorizontally(motion.morph()) + scaleIn(motion.bubble()),
            exit = shrinkHorizontally(motion.morph()) + scaleOut(),
        ) {
            Row {
                GlassIconButton(
                    icon = LumenIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.cd_search_back),
                    onClick = onExit,
                    size = ACTIVE_FIELD,
                    modifier = Modifier.testTag(SearchTags.BACK),
                )
                Spacer(Modifier.width(BACK_GAP))
            }
        }
        GlassTextField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.search_placeholder),
            height = fieldHeight,
            onImeAction = {
                actions.onSubmit()
                keyboard?.hide()
            },
            modifier =
                Modifier
                    .weight(1f)
                    .onFocusChanged { if (it.hasFocus) actions.onActiveChange(true) }
                    .testTag(SearchTags.FIELD),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowseContent(
    state: SearchUiState,
    actions: SearchActions,
    modifier: Modifier,
) {
    val dimens = LumenTheme.dimens
    val pad = Modifier.padding(horizontal = dimens.screenPadding)
    val bubbleIn = rememberBubbleInState()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = BROWSE_TOP, bottom = LocalBottomChromePadding.current + dimens.sectionGap),
    ) {
        if (state.recent.isNotEmpty()) {
            item(key = "recent-header") {
                SectionHeader(stringResource(R.string.search_recent), pad) {
                    Text(
                        stringResource(R.string.search_clear_recent),
                        style = LumenTheme.typography.bodyStrong,
                        color = LumenTheme.colors.accent,
                        modifier = Modifier.bubblyClickable(onClick = actions.onClearRecent).padding(CLEAR_PADDING),
                    )
                }
            }
            item(key = "recent") {
                val removeLabel = stringResource(R.string.cd_remove_recent)
                FlowRow(
                    modifier = pad.fillMaxWidth().padding(top = PILLS_TOP, bottom = SECTION_GAP),
                    horizontalArrangement = Arrangement.spacedBy(PILL_GAP),
                    verticalArrangement = Arrangement.spacedBy(PILL_GAP),
                ) {
                    state.recent.forEach { query ->
                        GlassPill(
                            label = query,
                            onClick = { actions.onPickRecent(query) },
                            onLongClick = { actions.onRemoveRecent(query) },
                            longClickLabel = removeLabel,
                            modifier = Modifier.testTag(SearchTags.RECENT + query),
                        )
                    }
                }
            }
        }
        item(key = "browse-header") { SectionHeader(stringResource(R.string.search_browse_all), pad) }
        val rows = state.genres.chunked(2)
        rows.forEachIndexed { index, pair ->
            item(key = "genres-$index") {
                Row(
                    pad
                        .fillMaxWidth()
                        .padding(
                            top =
                                if (index ==
                                    0
                                ) {
                                    GRID_TOP
                                } else {
                                    GRID_GAP
                                },
                        ).staggeredBubbleIn(index, bubbleIn, "genres-$index"),
                    horizontalArrangement = Arrangement.spacedBy(GRID_COLUMN_GAP),
                ) {
                    pair.forEach { genre -> GenreTile(genre, onClick = { actions.onOpenGenre(genre) }, modifier = Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(modifier.fillMaxWidth()) {
        GlassSectionHeader(title, titleStyle = sectionTitleStyle(), height = SECTION_HEADER, onMore = onMore)
        if (trailing != null) Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

@Composable
fun sectionTitleStyle() = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_TITLE.sp)

private val HEADER_TOP = 10.dp
private val SUGGESTIONS_TOP = 10.dp
private val SUGGESTION_LIST_PAD = 6.dp
private val SUGGESTION_INSET = 16.dp
private val SUGGESTION_V = 11.dp
private val SUGGESTION_ICON = 18.dp
private val SUGGESTION_GAP = 14.dp
private val TITLE_TOP = 16.dp
private val FIELD_TOP = 20.dp
private val BROWSE_FIELD = 48.dp
private val ACTIVE_FIELD = 40.dp
private val BACK_GAP = 10.dp
private val TABS_TOP = 18.dp
private val BROWSE_TOP = 22.dp
private val PILLS_TOP = 6.dp
private val PILL_GAP = 8.dp
private val SECTION_GAP = 22.dp
private val GRID_TOP = 8.dp
private val GRID_GAP = 12.dp
private val GRID_COLUMN_GAP = 9.dp
private val CLEAR_PADDING = 6.dp
val SECTION_HEADER = 38.dp
private const val SECTION_TITLE = 21
