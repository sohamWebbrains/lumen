package com.lumen.music.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.LikeButton
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.formatDuration
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.rubberBand
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.playback.OutputKind
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.playback.RepeatMode
import com.lumen.music.playback.SleepOption
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun NowPlayingContent(
    state: PlayerUiState,
    extras: NowPlayingExtras,
    actions: PlayerActions,
    onCollapse: () -> Unit,
    onOpenPage: (PlayerPage) -> Unit,
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
    artworkVisible: Boolean = true,
) {
    val track = state.current ?: return
    val sheets = LocalPlayerSheets.current
    Column(modifier.fillMaxSize().testTag(NowPlayingTags.SCREEN)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = LumenTheme.dimens.screenPadding),
        ) {
            PlayerTopBar(
                eyebrow = playingFromLabel(state),
                title = state.context?.title?.takeIf { it.isNotBlank() },
                leadingIcon = LumenIcons.ExpandMore,
                leadingLabel = stringResource(R.string.cd_collapse_player),
                onLeading = onCollapse,
                onMore = { sheets?.trackOptions(track, fromPlayer = true) },
                modifier = Modifier.padding(top = TOP_GAP),
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = ART_TOP, bottom = ART_BOTTOM),
                contentAlignment = Alignment.Center,
            ) {
                SwipeableArtwork(
                    track = track,
                    liked = extras.liked,
                    actions = actions,
                    visible = artworkVisible,
                    modifier = artworkModifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = false),
                )
            }
            TrackHeading(track, extras.liked, actions.onToggleLike, onArtist = { artistTarget(track)?.let { sheets?.open(it) } })
            Spacer(Modifier.height(SEEK_TOP))
            PlaybackSeekBar(state, actions.onSeek)
            Spacer(Modifier.height(CONTROLS_TOP))
            TransportControls(state, actions)
            Spacer(Modifier.height(BOTTOM_ROW_TOP))
            BottomRow(
                extras = extras,
                onOutputs = { sheets?.outputDevices() },
                onTimer = { sheets?.sleepTimer() },
                onShare = { sheets?.share(track) },
                onQueue = { onOpenPage(PlayerPage.Queue) },
            )
            Spacer(Modifier.height(if (extras.showLyrics) LYRICS_TOP else BOTTOM_GAP))
        }
        if (extras.showLyrics) {
            LyricsPeek(onClick = { onOpenPage(PlayerPage.Lyrics) })
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

private fun artistTarget(track: Track) =
    track.artist.key
        .takeIf { it.isNotBlank() }
        ?.let { ContentTarget.Artist(it) }

@Composable
private fun SwipeableArtwork(
    track: Track,
    liked: Boolean,
    actions: PlayerActions,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val current = rememberUpdatedState(actions)
    val isLiked = rememberUpdatedState(liked)
    val palette = LocalArtworkPalette.current
    val shape = RoundedCornerShape(ArtworkCorner)
    val label = stringResource(R.string.cd_artwork_actions)
    val nextLabel = stringResource(R.string.cd_next)
    val previousLabel = stringResource(R.string.cd_previous)
    val likeLabel = stringResource(R.string.cd_like)
    Box(
        modifier
            .graphicsLayer {
                alpha = if (visible) 1f else 0f
                val width = size.width.coerceAtLeast(1f)
                translationX = rubberBand(offset.value, width)
                val pull = (abs(offset.value) / width).coerceIn(0f, 1f)
                scaleX = 1f - pull * ART_SQUASH
                scaleY = 1f - pull * ART_SQUASH
                rotationZ = (offset.value / width) * ART_TILT
                transformOrigin = TransformOrigin.Center
            }.shadow(ART_GLOW, shape, ambientColor = palette.vibrant, spotColor = palette.vibrant)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isLiked.value) current.value.onToggleLike()
                        haptics.perform(LumenHaptic.Confirm)
                    },
                )
            }.pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragCancel = { scope.launch { offset.animateTo(0f, motion.bubble()) } },
                    onDragEnd = {
                        val width = size.width.toFloat()
                        val velocity = tracker.calculateVelocity().x
                        val skip = abs(offset.value) > width * SKIP_FRACTION || abs(velocity) > SKIP_VELOCITY
                        val forward = if (abs(offset.value) > 1f) offset.value < 0f else velocity < 0f
                        scope.launch {
                            if (skip) {
                                haptics.perform(LumenHaptic.Confirm)
                                offset.animateTo(if (forward) -width else width, motion.snappy(), initialVelocity = velocity)
                                if (forward) current.value.onNext() else current.value.onPrevious()
                                offset.snapTo(if (forward) width * SPRING_IN else -width * SPRING_IN)
                            }
                            offset.animateTo(0f, motion.bubble())
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    scope.launch { offset.snapTo(offset.value + amount) }
                }
            }.semantics {
                contentDescription = label
                customActions =
                    listOf(
                        CustomAccessibilityAction(nextLabel) {
                            current.value.onNext()
                            true
                        },
                        CustomAccessibilityAction(previousLabel) {
                            current.value.onPrevious()
                            true
                        },
                        CustomAccessibilityAction(likeLabel) {
                            current.value.onToggleLike()
                            true
                        },
                    )
            }.testTag(NowPlayingTags.ARTWORK),
    ) {
        ArtworkImage(
            model = track.artwork.best,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
    }
}

@Composable
private fun TrackHeading(
    track: Track,
    liked: Boolean,
    onToggleLike: () -> Unit,
    onArtist: () -> Unit,
) {
    val colors = LumenTheme.colors
    val announcement = stringResource(R.string.cd_now_playing_track, track.title, track.artist.name)
    Column(Modifier.fillMaxWidth()) {
        track.album
            ?.title
            ?.takeIf { it.isNotBlank() }
            ?.let { album -> EyebrowText(album, Modifier.padding(bottom = EYEBROW_GAP)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style =
                        LumenTheme.typography.bigTitle.copy(
                            fontSize = TITLE_SIZE.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = TITLE_LINE.sp,
                        ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .semantics {
                                heading()
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = announcement
                            }.testTag(NowPlayingTags.TITLE),
                )
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.lead.copy(fontSize = ARTIST_SIZE.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .bubblyClickable(onClick = onArtist, depth = BubbleDepth.Subtle, role = Role.Button)
                            .padding(vertical = ARTIST_TOUCH)
                            .testTag(NowPlayingTags.ARTIST),
                )
            }
            Spacer(Modifier.width(HEART_GAP))
            GlassSurface(Modifier.size(HEART_BUBBLE), shape = LumenTheme.shapes.circle, tone = GlassTone.Thin, shadow = false) {
                LikeButton(
                    liked = liked,
                    onLikedChange = { onToggleLike() },
                    modifier = Modifier.align(Alignment.Center).testTag(NowPlayingTags.LIKE),
                    size = HEART_BUBBLE,
                )
            }
        }
    }
}

@Composable
private fun TransportControls(
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val shuffleLabel = stringResource(if (state.shuffle) R.string.cd_shuffle_on else R.string.cd_shuffle_off)
    val repeatLabel =
        stringResource(
            when (state.repeat) {
                RepeatMode.Off -> R.string.cd_repeat_off
                RepeatMode.All -> R.string.cd_repeat_all
                RepeatMode.One -> R.string.cd_repeat_one
            },
        )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleIcon(LumenIcons.Shuffle, shuffleLabel, state.shuffle, actions.onToggleShuffle, NowPlayingTags.SHUFFLE)
        PlainIcon(LumenIcons.SkipPrevious, stringResource(R.string.cd_previous), actions.onPrevious)
        PlayBubble(isPlaying = state.isPlaying, onClick = actions.onTogglePlay, size = PLAY_SIZE)
        PlainIcon(LumenIcons.SkipNext, stringResource(R.string.cd_next), actions.onNext)
        ToggleIcon(
            if (state.repeat == RepeatMode.One) LumenIcons.RepeatOne else LumenIcons.Repeat,
            repeatLabel,
            state.repeat != RepeatMode.Off,
            actions.onCycleRepeat,
            NowPlayingTags.REPEAT,
        )
    }
}

@Composable
private fun PlainIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(CONTROL_TOUCH)
            .bubblyClickable(onClick = onClick, onClickLabel = label),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = LumenTheme.colors.textPrimary, modifier = Modifier.size(TRANSPORT_ICON))
    }
}

@Composable
private fun ToggleIcon(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = LumenTheme.colors
    Box(
        Modifier
            .size(CONTROL_TOUCH)
            .bubblyClickable(onClick = onClick, onClickLabel = label)
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) colors.active else colors.textPrimary,
            modifier = Modifier.size(TOGGLE_ICON),
        )
        if (active) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -DOT_LIFT)
                    .size(DOT)
                    .background(colors.active, LumenTheme.shapes.circle),
            )
        }
    }
}

@Composable
private fun BottomRow(
    extras: NowPlayingExtras,
    onOutputs: () -> Unit,
    onTimer: () -> Unit,
    onShare: () -> Unit,
    onQueue: () -> Unit,
) {
    val colors = LumenTheme.colors
    val device = extras.output.activeDevice
    val deviceName = device?.name ?: stringResource(R.string.output_this_phone)
    val outputLabel = stringResource(R.string.cd_output_devices, deviceName)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .bubblyClickable(onClick = onOutputs, depth = BubbleDepth.Subtle, onClickLabel = outputLabel)
                .testTag(NowPlayingTags.OUTPUT),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassSurface(Modifier.size(SMALL_BUBBLE), shape = LumenTheme.shapes.circle, tone = GlassTone.Thin, shadow = false) {
                Icon(
                    deviceIcon(device?.kind ?: OutputKind.Phone),
                    contentDescription = null,
                    tint = if (device != null && device.kind != OutputKind.Phone) colors.active else colors.textPrimary,
                    modifier = Modifier.size(SMALL_ICON).align(Alignment.Center),
                )
            }
            Spacer(Modifier.width(DEVICE_GAP))
            Text(
                deviceName,
                style = LumenTheme.typography.body.copy(fontSize = DEVICE_TEXT.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (extras.sleepTimer.active) {
            TimerChip(extras, onTimer)
            Spacer(Modifier.width(BUTTON_GAP))
        }
        GlassIconButton(
            LumenIcons.Share,
            stringResource(R.string.cd_share),
            onShare,
            modifier = Modifier.testTag(NowPlayingTags.SHARE),
            size = SMALL_BUBBLE,
        )
        Spacer(Modifier.width(BUTTON_GAP))
        GlassIconButton(
            LumenIcons.QueueMusic,
            stringResource(R.string.cd_open_queue),
            onQueue,
            modifier = Modifier.testTag(NowPlayingTags.QUEUE),
            size = SMALL_BUBBLE,
        )
    }
}

@Composable
private fun TimerChip(
    extras: NowPlayingExtras,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    val timer = extras.sleepTimer
    val text =
        if (timer.option == SleepOption.EndOfTrack) {
            stringResource(R.string.sleep_end_of_track_value)
        } else {
            formatDuration(timer.remainingMs + ROUND_UP_MS)
        }
    val label = stringResource(R.string.cd_sleep_timer_active, text)
    GlassSurface(
        Modifier
            .height(SMALL_BUBBLE.withText())
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, onClickLabel = label)
            .semantics { contentDescription = label }
            .testTag(NowPlayingTags.TIMER),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
    ) {
        Row(Modifier.align(Alignment.Center).padding(horizontal = CHIP_PADDING), verticalAlignment = Alignment.CenterVertically) {
            Icon(LumenIcons.Timer, contentDescription = null, tint = colors.active, modifier = Modifier.size(CHIP_ICON))
            Spacer(Modifier.width(CHIP_GAP))
            Text(text, style = LumenTheme.typography.bodyStrong, color = colors.textPrimary)
        }
    }
}

@Composable
private fun LyricsPeek(onClick: () -> Unit) {
    val colors = LumenTheme.colors
    val label = stringResource(R.string.cd_open_lyrics)
    GlassSurface(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PEEK_MARGIN)
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, onClickLabel = label)
            .testTag(NowPlayingTags.LYRICS),
        shape = RoundedCornerShape(topStart = PEEK_RADIUS, topEnd = PEEK_RADIUS),
        tone = GlassTone.Regular,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = PEEK_PADDING, end = PEEK_PADDING, top = PEEK_TOP, bottom = PEEK_BOTTOM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LumenIcons.Lyrics, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(PEEK_ICON))
            Spacer(Modifier.width(PEEK_GAP))
            Text(
                stringResource(R.string.player_lyrics),
                style = LumenTheme.typography.sectionTitle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(PEEK_ICON))
        }
    }
}

val ArtworkCorner: Dp = 28.dp
private const val ART_SQUASH = 0.06f
private const val ART_TILT = 4f
private const val SKIP_FRACTION = 0.25f
private const val SKIP_VELOCITY = 1800f
private const val SPRING_IN = 0.55f
private const val TITLE_SIZE = 30
private const val TITLE_LINE = 38
private const val ARTIST_SIZE = 20
private const val DEVICE_TEXT = 15
private const val ROUND_UP_MS = 999L
private val TOP_GAP = 8.dp
private val ART_TOP = 24.dp
private val ART_BOTTOM = 24.dp
private val ART_GLOW = 28.dp
private val EYEBROW_GAP = 10.dp
private val HEART_GAP = 12.dp
private val HEART_BUBBLE = 44.dp
private val SEEK_TOP = 20.dp
private val ARTIST_TOUCH = 5.dp
private val CONTROLS_TOP = 14.dp
private val PLAY_SIZE = 76.dp
private val CONTROL_TOUCH = 52.dp
private val TRANSPORT_ICON = 30.dp
private val TOGGLE_ICON = 24.dp
private val DOT = 4.dp
private val DOT_LIFT = 4.dp
private val BOTTOM_ROW_TOP = 22.dp
private val SMALL_BUBBLE = 40.dp
private val SMALL_ICON = 20.dp
private val DEVICE_GAP = 10.dp
private val BUTTON_GAP = 12.dp
private val CHIP_PADDING = 12.dp
private val CHIP_ICON = 18.dp
private val CHIP_GAP = 6.dp
private val LYRICS_TOP = 18.dp
private val BOTTOM_GAP = 24.dp
private val PEEK_MARGIN = 6.dp
private val PEEK_RADIUS = 32.dp
private val PEEK_PADDING = 22.dp
private val PEEK_TOP = 16.dp
private val PEEK_BOTTOM = 18.dp
private val PEEK_ICON = 22.dp
private val PEEK_GAP = 14.dp
