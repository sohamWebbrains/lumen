package com.lumen.music.feature.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.LyricsTimeline
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.delay

@Composable
fun LyricsPage(
    state: PlayerUiState,
    lyrics: LyricsUiState,
    actions: PlayerActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val sheets = LocalPlayerSheets.current
    Column(modifier.fillMaxSize().testTag(LyricsTags.PAGE)) {
        Column(Modifier.statusBarsPadding().padding(horizontal = LumenTheme.dimens.screenPadding)) {
            PlayerTopBar(
                eyebrow = stringResource(R.string.lyrics_eyebrow),
                title = track.title,
                leadingIcon = LumenIcons.ExpandMore,
                leadingLabel = stringResource(R.string.cd_collapse_player),
                onLeading = onClose,
                onMore = {
                    val synced = (lyrics as? LyricsUiState.Ready)?.lyrics?.synced == true
                    sheets?.lyricsOptions(track, synced)
                },
                modifier = Modifier.padding(top = TOP_GAP),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (lyrics) {
                is LyricsUiState.Ready -> {
                    LyricsBody(
                        track,
                        lyrics.lyrics,
                        lyrics.offsetMs,
                        rememberPlaybackClock(state),
                    ) { time -> actions.onSeek((time - lyrics.offsetMs).coerceAtLeast(0L)) }
                }

                LyricsUiState.Unavailable -> {
                    LyricsMessage(
                        stringResource(R.string.lyrics_unavailable_title),
                        stringResource(R.string.lyrics_unavailable_body),
                        offline = false,
                    )
                }

                LyricsUiState.Offline -> {
                    LyricsMessage(
                        stringResource(R.string.lyrics_offline_title),
                        stringResource(R.string.lyrics_offline_body),
                        offline = true,
                    )
                }

                LyricsUiState.Idle, LyricsUiState.Loading -> {
                    Text(
                        stringResource(R.string.lyrics_loading),
                        style = LumenTheme.typography.lead,
                        color = LumenTheme.colors.textSecondary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
        LyricsControls(track, state, actions)
    }
}

@Composable
private fun LyricsMessage(
    title: String,
    body: String,
    offline: Boolean,
) {
    Box(Modifier.fillMaxSize().testTag(LyricsTags.EMPTY), contentAlignment = Alignment.Center) {
        EmptyState(icon = if (offline) LumenIcons.WifiOff else LumenIcons.Lyrics, title = title, body = body)
    }
}

@Composable
private fun LyricsBody(
    track: Track,
    lyrics: Lyrics,
    offsetMs: Long,
    clock: () -> Long,
    onSeek: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    val current by remember(lyrics, offsetMs, clock) {
        derivedStateOf { if (lyrics.synced) LyricsTimeline.currentIndex(lyrics.lines, clock() + offsetMs) else -1 }
    }
    AutoScroll(listState, current, enabled = lyrics.synced)
    val colors = LumenTheme.colors
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag(LyricsTags.LIST),
        contentPadding = PaddingValues(horizontal = LINE_PADDING, vertical = LIST_PADDING),
    ) {
        item(key = "artist") {
            Text(
                track.artist.name,
                style = LumenTheme.typography.body.copy(fontSize = ARTIST_SIZE.sp),
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = ARTIST_GAP),
            )
        }
        itemsIndexed(lyrics.lines, key = { index, _ -> index }) { index, line ->
            LyricRow(
                line = line,
                index = index,
                status =
                    when {
                        !lyrics.synced -> LineStatus.Plain
                        index == current -> LineStatus.Current
                        index < current -> LineStatus.Past
                        else -> LineStatus.Upcoming
                    },
                onSeek = line.timeMs?.let { time -> { onSeek(time) } },
            )
        }
    }
}

private enum class LineStatus {
    Past,
    Current,
    Upcoming,
    Plain,
}

@Composable
private fun LyricRow(
    line: LyricLine,
    index: Int,
    status: LineStatus,
    onSeek: (() -> Unit)?,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val alpha by animateFloatAsState(
        when (status) {
            LineStatus.Current -> 1f
            LineStatus.Past -> if (colors.isDark) PAST_ALPHA else LIGHT_PAST_ALPHA
            LineStatus.Upcoming -> UPCOMING_ALPHA
            LineStatus.Plain -> PLAIN_ALPHA
        },
        motion.settle(),
        label = "lyricAlpha",
    )
    val scale by animateFloatAsState(if (status == LineStatus.Current) CURRENT_SCALE else 1f, motion.stretch(), label = "lyricScale")
    val clickable =
        if (onSeek != null) {
            Modifier.bubblyClickable(
                onClick = onSeek,
                depth = BubbleDepth.Subtle,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_lyric_line),
            )
        } else {
            Modifier
        }
    Text(
        text = line.text.ifBlank { "♪" },
        style =
            LumenTheme.typography.sectionTitle.copy(
                fontSize = LINE_SIZE.sp,
                lineHeight = LINE_HEIGHT.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        color = colors.textPrimary,
        modifier =
            Modifier
                .fillMaxWidth()
                .then(clickable)
                .padding(vertical = LINE_GAP)
                .padding(end = LINE_END)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, CENTER)
                }.testTag(LyricsTags.line(index)),
    )
}

@Composable
private fun AutoScroll(
    listState: LazyListState,
    current: Int,
    enabled: Boolean,
) {
    var dragEnds by remember { mutableIntStateOf(0) }
    var userDragging by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    userDragging = true
                }

                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    userDragging = false
                    dragEnds++
                }
            }
        }
    }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(dragEnds) {
        if (dragEnds == 0) return@LaunchedEffect
        paused = true
        delay(MANUAL_PAUSE_MS)
        paused = false
    }
    val spec = LumenTheme.motion.stretch<Float>()
    val target = rememberUpdatedState(current)
    LaunchedEffect(current, paused, userDragging, enabled) {
        val blocked = !enabled || paused || userDragging
        if (blocked || target.value < 0) return@LaunchedEffect
        val itemIndex = target.value + HEADER_ITEMS
        val layout = listState.layoutInfo
        val viewport = layout.viewportEndOffset - layout.viewportStartOffset
        val anchor = (viewport * ANCHOR_FRACTION).toInt()
        val visible = layout.visibleItemsInfo.firstOrNull { it.index == itemIndex }
        if (visible != null) {
            listState.animateScrollBy((visible.offset - anchor).toFloat(), spec)
        } else {
            listState.scrollToItem(itemIndex, -anchor)
        }
    }
}

@Composable
private fun LyricsControls(
    track: Track,
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = CONTROLS_MARGIN)
            .padding(bottom = CONTROLS_BOTTOM)
            .testTag(LyricsTags.CONTROLS),
        shape = LumenTheme.shapes.xl,
        tone = GlassTone.Regular,
    ) {
        Column(
            Modifier.padding(start = CONTROLS_PADDING, end = CONTROLS_PADDING, top = CONTROLS_PADDING, bottom = CONTROLS_BOTTOM_PADDING),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(
                    track.artwork.thumbnail,
                    contentDescription = null,
                    modifier = Modifier.size(CONTROLS_ART),
                    shape = LumenTheme.shapes.sm,
                    placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
                )
                Spacer(Modifier.width(CONTROLS_GAP))
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = LumenTheme.typography.rowTitle,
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
                PlayBubble(isPlaying = state.isPlaying, onClick = actions.onTogglePlay, size = CONTROLS_PLAY)
            }
            Spacer(Modifier.height(CONTROLS_SEEK_TOP))
            PlaybackSeekBar(state, actions.onSeek)
        }
    }
}

private const val HEADER_ITEMS = 1
private const val ANCHOR_FRACTION = 0.35f
private const val MANUAL_PAUSE_MS = 3_000L
private const val PAST_ALPHA = 0.45f
private const val LIGHT_PAST_ALPHA = 0.55f
private const val CENTER = 0.5f
private const val UPCOMING_ALPHA = 0.7f
private const val PLAIN_ALPHA = 0.88f
private const val CURRENT_SCALE = 1.06f
private const val LINE_SIZE = 26
private const val LINE_HEIGHT = 34
private const val ARTIST_SIZE = 15
private val TOP_GAP = 8.dp
private val LINE_PADDING = 24.dp
private val LIST_PADDING = 24.dp
private val ARTIST_GAP = 28.dp
private val LINE_GAP = 14.dp
private val LINE_END = 24.dp
private val CONTROLS_MARGIN = 16.dp
private val CONTROLS_BOTTOM = 12.dp
private val CONTROLS_PADDING = 14.dp
private val CONTROLS_BOTTOM_PADDING = 8.dp
private val CONTROLS_ART = 52.dp
private val CONTROLS_GAP = 14.dp
private val CONTROLS_PLAY = 50.dp
private val CONTROLS_SEEK_TOP = 10.dp
