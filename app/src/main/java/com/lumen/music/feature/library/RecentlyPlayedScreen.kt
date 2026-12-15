package com.lumen.music.feature.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.history.HistoryGrouping
import com.lumen.music.domain.history.HistoryPeriod
import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.feature.shell.LocalBottomChromePadding
import java.util.Locale

@Composable
fun RecentlyPlayedScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecentlyPlayedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val sheets = LocalPlayerSheets.current
    val title = stringResource(R.string.history_clear_title)
    val body = stringResource(R.string.history_clear_body)
    val confirm = stringResource(R.string.history_clear_confirm)
    val cancel = stringResource(R.string.action_cancel)
    val cleared = stringResource(R.string.history_cleared)
    val clearIcon = LumenIcons.History
    RecentlyPlayedContent(
        state = state,
        actions =
            HistoryActions(
                onBack = onBack,
                onClear = {
                    overlays.showConfirm(title, body, confirm, cancel) {
                        viewModel.clear()
                        overlays.showToast(cleared, clearIcon)
                    }
                },
                onPlay = viewModel::play,
                onOptions = { track -> sheets?.trackOptions(track) },
            ),
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentlyPlayedContent(
    state: HistoryUiState,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
    locale: Locale = currentLocale(),
) {
    val colors = LumenTheme.colors
    val listState = rememberLazyListState()
    val stuckKey by remember(listState) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo
                .firstOrNull()
                ?.takeIf { it.index > 0 && it.offset <= 0 }
                ?.key
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(LibraryTags.HISTORY),
        state = listState,
        contentPadding = PaddingValues(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
    ) {
        item(key = "top") {
            Column(Modifier.statusBarsPadding().padding(horizontal = SIDE)) {
                Row(Modifier.height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = LumenIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = actions.onBack,
                        size = BACK,
                        modifier = Modifier.testTag(LibraryTags.HISTORY_BACK),
                    )
                    Spacer(Modifier.width(EYEBROW_GAP))
                    EyebrowText(stringResource(R.string.history_eyebrow), Modifier.weight(1f))
                    if (state.sections.isNotEmpty()) {
                        GlassPill(
                            label = stringResource(R.string.history_clear),
                            onClick = actions.onClear,
                            height = CLEAR_HEIGHT,
                            modifier = Modifier.testTag(LibraryTags.HISTORY_CLEAR),
                        )
                    }
                }
                Text(
                    stringResource(R.string.history_title),
                    style =
                        LumenTheme.typography.bigTitle.copy(
                            fontSize = TITLE_SIZE.sp,
                            lineHeight = TITLE_LINE.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM).semantics { heading() },
                )
            }
        }
        if (state.isEmpty) {
            item(key = "empty") {
                EmptyState(
                    icon = LumenIcons.History,
                    title = stringResource(R.string.history_empty_title),
                    body = stringResource(R.string.history_empty_body),
                    modifier = Modifier.padding(top = EMPTY_TOP).testTag(LibraryTags.HISTORY_EMPTY),
                )
            }
        }
        state.sections.forEach { section ->
            val headerKey = HEADER_KEY + section.period.name
            stickyHeader(key = headerKey) { SectionHeader(section.period, stuck = stuckKey == headerKey) }
            items(section.entries, key = { section.period.name + it.track.key.value + it.contextKey + it.playedAt }) { entry ->
                HistoryRow(
                    entry = entry,
                    time = HistoryGrouping.timeLabel(entry.playedAt, section.period, state.zone, locale),
                    onClick = { actions.onPlay(entry) },
                    onOptions = { actions.onOptions(entry.track) },
                )
            }
        }
    }
}

@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
private fun SectionHeader(
    period: HistoryPeriod,
    stuck: Boolean,
) {
    val glass by animateFloatAsState(if (stuck) 1f else 0f, LumenTheme.motion.settle(), label = "headerGlass")
    Box(Modifier.fillMaxWidth().testTag(LibraryTags.HISTORY_HEADER + period.name)) {
        GlassSurface(
            modifier = Modifier.matchParentSize().graphicsLayer { alpha = glass },
            shape = RectangleShape,
            tone = GlassTone.Thin,
            shadow = false,
            border = false,
            sheen = false,
        )
        Text(
            stringResource(period.label),
            style = LumenTheme.typography.sectionTitle.copy(fontSize = HEADER_SIZE.sp, fontWeight = FontWeight.Bold),
            color = LumenTheme.colors.textPrimary,
            modifier =
                Modifier
                    .padding(horizontal = SIDE)
                    .padding(top = HEADER_TOP, bottom = HEADER_BOTTOM)
                    .semantics { heading() },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    time: String,
    onClick: () -> Unit,
    onOptions: () -> Unit,
) {
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    val track = entry.track
    val optionsLabel = stringResource(R.string.cd_track_options, track.title)
    GlassSurface(
        modifier =
            Modifier
                .padding(horizontal = SIDE, vertical = ROW_GAP / 2)
                .fillMaxWidth()
                .height(ROW_HEIGHT.withText())
                .combinedClickable(
                    interactionSource = null,
                    indication = BubblyIndication.Subtle,
                    onClick = onClick,
                    onLongClickLabel = optionsLabel,
                    onLongClick = {
                        haptics.perform(LumenHaptic.Confirm)
                        onOptions()
                    },
                ).semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(optionsLabel) {
                                onOptions()
                                true
                            },
                        )
                }.testTag(LibraryTags.HISTORY_ROW),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(start = ROW_START, end = ROW_END), verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(ROW_ART),
                shape = LumenTheme.shapes.xs,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ROW_ART_GAP))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    track.title,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.body.copy(fontSize = ROW_ARTIST.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(ROW_ART_GAP))
            Text(time, style = LumenTheme.typography.body.copy(fontSize = TIME_SIZE.sp), color = colors.textSecondary, maxLines = 1)
        }
    }
}

val HistoryPeriod.label: Int
    get() =
        when (this) {
            HistoryPeriod.Today -> R.string.history_today
            HistoryPeriod.Yesterday -> R.string.history_yesterday
            HistoryPeriod.ThisWeek -> R.string.history_this_week
            HistoryPeriod.Earlier -> R.string.history_earlier
        }

private const val HEADER_KEY = "header_"
private const val TITLE_SIZE = 40
private const val TITLE_LINE = 46
private const val HEADER_SIZE = 22
private const val ROW_TITLE = 17
private const val ROW_ARTIST = 14
private const val TIME_SIZE = 15
private val SIDE = 21.dp
private val BAR_HEIGHT = 64.dp
private val BACK = 36.dp
private val EYEBROW_GAP = 12.dp
private val CLEAR_HEIGHT = 34.dp
private val TITLE_TOP = 10.dp
private val TITLE_BOTTOM = 4.dp
private val HEADER_TOP = 12.dp
private val HEADER_BOTTOM = 8.dp
private val ROW_HEIGHT = 50.dp
private val ROW_GAP = 7.dp
private val ROW_START = 10.dp
private val ROW_END = 14.dp
private val ROW_ART = 42.dp
private val ROW_ART_GAP = 12.dp
private val EMPTY_TOP = 64.dp
