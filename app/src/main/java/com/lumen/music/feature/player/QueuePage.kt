package com.lumen.music.feature.player

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.animateDragLift
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.dragLift
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.stretchScale
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.playback.QueueEntry
import com.lumen.music.playback.RepeatMode
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun QueuePage(
    state: PlayerUiState,
    extras: NowPlayingExtras,
    actions: PlayerActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val sheets = LocalPlayerSheets.current
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    val draft = remember(state.upcoming) { QueueDraft(QueueSections.of(state.upcoming)) }
    val canReorder = !state.shuffle
    val listState = rememberLazyListState()
    val reorder =
        rememberReorderableLazyListState(listState) { from, to ->
            if (draft.move(from.key, to.key)) haptics.perform(LumenHaptic.SegmentTick)
        }
    val contextTitle = state.context?.title?.takeIf { it.isNotBlank() }
    val queuedTitle = stringResource(R.string.queue_next_in_queue)
    val contextHeader = contextTitle?.let { stringResource(R.string.queue_next_from, it) } ?: stringResource(R.string.queue_next_up)
    val rowActions =
        QueueRowActions(
            canReorder = canReorder,
            onSkipTo = { actions.onSkipTo(it.index) },
            onRemove = { actions.onRemove(it.index) },
            onMove = { move -> move?.let { (from, to) -> actions.onMove(from, to) } },
            draft = draft,
        )
    Box(modifier.fillMaxSize().testTag(QueueTags.PAGE)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LIST_BOTTOM),
        ) {
            item(key = "header") {
                Column(Modifier.statusBarsPadding().padding(horizontal = LumenTheme.dimens.screenPadding)) {
                    QueueTopBar(onBack = onBack, onMore = { sheets?.trackOptions(track) })
                    Text(
                        stringResource(R.string.queue_title),
                        style = LumenTheme.typography.heroTitle.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
                    )
                    EyebrowText(stringResource(R.string.queue_now_playing), Modifier.padding(top = EYEBROW_TOP, bottom = EYEBROW_BOTTOM))
                    NowPlayingCard(track, state)
                }
            }
            if (draft.queued.isNotEmpty()) {
                sectionHeader(queuedTitle, QueueTags.QUEUED_HEADER)
                queueRows(draft.queued, draft.queuedKeys, reorder, rowActions)
            }
            if (draft.upcoming.isNotEmpty()) {
                sectionHeader(contextHeader, QueueTags.CONTEXT_HEADER)
                queueRows(draft.upcoming, draft.upcomingKeys, reorder, rowActions)
            }
            if (draft.queued.isEmpty() && draft.upcoming.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.queue_empty),
                        style = LumenTheme.typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding, vertical = EMPTY_PADDING),
                    )
                }
            }
        }
        QueueBar(state, extras, actions, onSleep = { sheets?.sleepTimer() }, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyListScope.sectionHeader(
    title: String,
    tag: String,
) {
    item(key = tag) {
        Text(
            title,
            style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .padding(
                        start = LumenTheme.dimens.screenPadding,
                        end = LumenTheme.dimens.screenPadding,
                        top = SECTION_TOP,
                        bottom = SECTION_BOTTOM,
                    ).semantics { heading() }
                    .testTag(tag),
        )
    }
}

private class QueueRowActions(
    val canReorder: Boolean,
    val onSkipTo: (QueueEntry) -> Unit,
    val onRemove: (QueueEntry) -> Unit,
    val onMove: (Pair<Int, Int>?) -> Unit,
    val draft: QueueDraft,
)

private fun LazyListScope.queueRows(
    entries: List<QueueEntry>,
    keys: List<String>,
    reorder: ReorderableLazyListState,
    rowActions: QueueRowActions,
) {
    val canReorder = rowActions.canReorder
    items(entries.size, key = { keys[it] }) { position ->
        val entry = entries[position]
        ReorderableItem(reorder, key = keys[position], enabled = canReorder) { dragging ->
            val lift by animateDragLift(dragging)
            val shadow = LumenTheme.colors.glassShadow
            QueueRow(
                entry = entry,
                canReorder = canReorder,
                modifier = Modifier.dragLift({ lift }, LumenTheme.shapes.md, shadow),
                onClick = { rowActions.onSkipTo(entry) },
                onRemove = { rowActions.onRemove(entry) },
                onMoveBy = { delta -> rowActions.onMove(rowActions.draft.shift(entry, delta)) },
                handle = {
                    Box(
                        Modifier
                            .size(HANDLE_TOUCH)
                            .draggableHandle(
                                enabled = canReorder,
                                onDragStopped = { rowActions.onMove(rowActions.draft.commit(entry)) },
                            ).testTag(QueueTags.handle(entry.index)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            LumenIcons.DragHandle,
                            contentDescription = stringResource(R.string.cd_reorder, entry.track.title),
                            tint = LumenTheme.colors.textSecondary,
                            modifier = Modifier.size(HANDLE_ICON),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun QueueRow(
    entry: QueueEntry,
    canReorder: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveBy: (Int) -> Unit,
    handle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    val track = entry.track
    val removeLabel = stringResource(R.string.cd_remove_from_queue, track.title)
    val upLabel = stringResource(R.string.cd_move_up)
    val downLabel = stringResource(R.string.cd_move_down)
    val drag =
        rememberDraggableState { delta ->
            offset = (offset + delta).coerceIn(-width, 0f)
        }
    Box(
        modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                customActions =
                    buildList {
                        add(
                            CustomAccessibilityAction(removeLabel) {
                                onRemove()
                                true
                            },
                        )
                        if (canReorder) {
                            add(
                                CustomAccessibilityAction(upLabel) {
                                    onMoveBy(-1)
                                    true
                                },
                            )
                            add(
                                CustomAccessibilityAction(downLabel) {
                                    onMoveBy(1)
                                    true
                                },
                            )
                        }
                    }
            }.testTag(QueueTags.row(entry.index)),
    ) {
        RemoveReveal(progress = { -offset / width }, modifier = Modifier.matchParentSize())
        Row(
            Modifier
                .matchParentSize()
                .graphicsLayer { translationX = offset }
                .draggable(
                    drag,
                    Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val remove = offset < -width * REMOVE_FRACTION || velocity < -REMOVE_VELOCITY
                        if (remove) {
                            haptics.perform(LumenHaptic.Confirm)
                            animate(offset, -width, animationSpec = motion.snappy()) { value, _ -> offset = value }
                            onRemove()
                            offset = 0f
                        } else {
                            animate(offset, 0f, velocity, motion.bubble()) { value, _ -> offset = value }
                        }
                    },
                ).bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle)
                .padding(start = LumenTheme.dimens.screenPadding, end = HANDLE_END),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(ROW_ART),
                shape = LumenTheme.shapes.xs,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ROW_ART_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.body,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canReorder) handle()
        }
    }
}

@Composable
private fun RemoveReveal(
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val value = progress().coerceIn(0f, 1f)
                    alpha = (value * REVEAL_FADE).coerceAtMost(1f)
                    scaleX = stretchScale(value * size.width, size.width, REVEAL_STRETCH)
                    transformOrigin = TransformOrigin(1f, CENTER)
                }.padding(horizontal = REVEAL_INSET, vertical = REVEAL_VERTICAL)
                .clip(LumenTheme.shapes.md)
                .background(colors.danger.copy(alpha = REVEAL_ALPHA)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Icon(
                LumenIcons.Delete,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.padding(end = REVEAL_ICON_END).size(REVEAL_ICON),
            )
        }
    }
}

@Composable
private fun QueueTopBar(
    onBack: () -> Unit,
    onMore: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(top = TOP_GAP), verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(LumenIcons.ChevronLeft, stringResource(R.string.cd_back), onBack)
        Spacer(Modifier.width(TOP_EYEBROW_GAP))
        EyebrowText(stringResource(R.string.queue_eyebrow), Modifier.weight(1f))
        GlassIconButton(LumenIcons.MoreHoriz, stringResource(R.string.cd_more_options), onMore)
    }
}

@Composable
private fun NowPlayingCard(
    track: Track,
    state: PlayerUiState,
) {
    val colors = LumenTheme.colors
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    GlassSurface(
        Modifier.fillMaxWidth().height(NOW_HEIGHT).testTag(QueueTags.NOW),
        shape = LumenTheme.shapes.xl,
        tone = GlassTone.Regular,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = NOW_PADDING), verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(NOW_ART),
                shape = LumenTheme.shapes.sm,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(NOW_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = LumenTheme.typography.sectionTitle.copy(fontSize = NOW_TITLE.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(track.artist.name, style = LumenTheme.typography.lead, color = colors.textSecondary, maxLines = 1)
                Spacer(Modifier.height(NOW_BAR_TOP))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(NOW_BAR)
                        .clip(RoundedCornerShape(NOW_BAR))
                        .background(colors.trackInactive),
                ) {
                    Box(Modifier.fillMaxWidth(progress).height(NOW_BAR).background(colors.progressGradient))
                }
            }
            Spacer(Modifier.width(NOW_GAP))
            Icon(LumenIcons.GraphicEq, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(NOW_EQ))
        }
    }
}

@Composable
private fun QueueBar(
    state: PlayerUiState,
    extras: NowPlayingExtras,
    actions: PlayerActions,
    onSleep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = LumenTheme.dimens.screenPadding)
            .padding(bottom = BAR_BOTTOM),
        horizontalArrangement = Arrangement.spacedBy(BAR_GAP),
    ) {
        QueuePill(
            LumenIcons.Shuffle,
            stringResource(R.string.queue_shuffle),
            state.shuffle,
            actions.onToggleShuffle,
            QueueTags.SHUFFLE,
            Modifier.weight(1f),
        )
        QueuePill(
            if (state.repeat == RepeatMode.One) LumenIcons.RepeatOne else LumenIcons.Repeat,
            stringResource(R.string.queue_repeat),
            state.repeat != RepeatMode.Off,
            actions.onCycleRepeat,
            QueueTags.REPEAT,
            Modifier.weight(1f),
        )
        QueuePill(
            LumenIcons.Timer,
            stringResource(R.string.queue_sleep_timer),
            extras.sleepTimer.active,
            onSleep,
            QueueTags.SLEEP,
            Modifier.weight(SLEEP_WEIGHT),
        )
    }
}

@Composable
private fun QueuePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val tint = if (active) colors.accentGlow else colors.textPrimary
    GlassSurface(
        modifier
            .height(BAR_HEIGHT)
            .semantics { selected = active }
            .bubblyClickable(onClick = onClick)
            .testTag(tag),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Regular,
    ) {
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(BAR_ICON))
            Spacer(Modifier.width(BAR_ICON_GAP))
            Text(label, style = LumenTheme.typography.body.copy(fontSize = BAR_TEXT.sp), color = tint, maxLines = 1)
        }
    }
}

private const val CENTER = 0.5f
private const val SECTION_SIZE = 24
private const val ROW_TITLE = 18
private const val NOW_TITLE = 22
private const val BAR_TEXT = 15
private const val SLEEP_WEIGHT = 1.25f
private const val REMOVE_FRACTION = 0.35f
private const val REMOVE_VELOCITY = 1500f
private const val REVEAL_FADE = 3f
private const val REVEAL_STRETCH = 0.06f
private const val REVEAL_ALPHA = 0.55f
private val TOP_GAP = 8.dp
private val TOP_EYEBROW_GAP = 14.dp
private val TITLE_TOP = 18.dp
private val EYEBROW_TOP = 18.dp
private val EYEBROW_BOTTOM = 14.dp
private val NOW_HEIGHT = 92.dp
private val NOW_PADDING = 12.dp
private val NOW_ART = 70.dp
private val NOW_GAP = 14.dp
private val NOW_BAR_TOP = 10.dp
private val NOW_BAR = 3.dp
private val NOW_EQ = 26.dp
private val SECTION_TOP = 30.dp
private val SECTION_BOTTOM = 8.dp
private val ROW_HEIGHT = 58.dp
private val ROW_ART = 42.dp
private val ROW_ART_GAP = 14.dp
private val HANDLE_END = 4.dp
private val HANDLE_TOUCH = 48.dp
private val HANDLE_ICON = 22.dp
private val REVEAL_INSET = 12.dp
private val REVEAL_VERTICAL = 4.dp
private val REVEAL_ICON = 22.dp
private val REVEAL_ICON_END = 18.dp
private val EMPTY_PADDING = 24.dp
private val LIST_BOTTOM = 120.dp
private val BAR_BOTTOM = 14.dp
private val BAR_GAP = 10.dp
private val BAR_HEIGHT = 48.dp
private val BAR_ICON = 18.dp
private val BAR_ICON_GAP = 8.dp
