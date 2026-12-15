package com.lumen.music.feature.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.lumen.music.core.designsystem.backdrop.LocalSharedBackdrop
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.backdrop.rememberSharedBackdrop
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.rubberBand
import com.lumen.music.core.motion.stretchScale
import com.lumen.music.feature.player.ArtworkCorner
import com.lumen.music.feature.player.LyricsPage
import com.lumen.music.feature.player.NowPlayingContent
import com.lumen.music.feature.player.NowPlayingExtras
import com.lumen.music.feature.player.PlayerPage
import com.lumen.music.feature.player.QueuePage
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class PlayerSheetValue {
    Collapsed,
    Expanded,
}

@Composable
fun ExpandablePlayer(
    visible: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    chromeHeight: Dp,
    state: PlayerUiState,
    actions: PlayerActions,
    extras: NowPlayingExtras,
    modifier: Modifier = Modifier,
    initialPage: PlayerPage = PlayerPage.NowPlaying,
    onCoveringChange: (Boolean) -> Unit = {},
) {
    val motion = LumenTheme.motion
    AnimatedVisibility(
        visible = visible && state.current != null,
        modifier = modifier,
        enter = slideInVertically(motion.bubble()) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        PlayerLayer(expanded, onExpandedChange, chromeHeight, state, actions, extras, initialPage, onCoveringChange)
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
private fun PlayerLayer(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    chromeHeight: Dp,
    state: PlayerUiState,
    actions: PlayerActions,
    extras: NowPlayingExtras,
    initialPage: PlayerPage,
    onCoveringChange: (Boolean) -> Unit,
) {
    val motion = LumenTheme.motion
    val dimens = LumenTheme.dimens
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
    val currentActions by rememberUpdatedState(actions)
    var page by rememberSaveable { mutableStateOf(initialPage) }
    val sheet = remember { AnchoredDraggableState(if (expanded) PlayerSheetValue.Expanded else PlayerSheetValue.Collapsed) }
    val swipeX = remember { Animatable(0f) }
    val artBounds = remember { ArtBounds() }
    val animatedChrome by animateFloatAsState(with(density) { chromeHeight.toPx() }, motion.settle(), label = "chromeHeight")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullWidth = constraints.maxWidth.toFloat()
        val fullHeight = constraints.maxHeight.toFloat()
        val miniHeight = with(density) { dimens.miniPlayerHeight.toPx() }
        val margin = with(density) { MiniPlayerSideMargin.toPx() }
        val miniCorner = with(density) { MINI_CORNER.toPx() }
        val range = (fullHeight - with(density) { chromeHeight.toPx() }).coerceAtLeast(1f)
        SideEffect {
            if (sheet.anchors.positionOf(PlayerSheetValue.Collapsed) != range) {
                sheet.updateAnchors(
                    DraggableAnchors {
                        PlayerSheetValue.Collapsed at range
                        PlayerSheetValue.Expanded at 0f
                    },
                    sheet.targetValue,
                )
            }
        }
        val progress =
            remember(range) {
                {
                    val offset = sheet.offset
                    if (offset.isNaN()) {
                        if (sheet.currentValue == PlayerSheetValue.Expanded) 1f else 0f
                    } else {
                        (1f - offset / range).coerceIn(0f, 1f)
                    }
                }
            }
        val showFull by remember { derivedStateOf { progress() > EDGE || sheet.targetValue == PlayerSheetValue.Expanded } }
        val showMini by remember { derivedStateOf { progress() < MINI_FADE_END } }
        val covering by remember(progress) { derivedStateOf { progress() >= 1f } }
        val currentOnCovering by rememberUpdatedState(onCoveringChange)
        LaunchedEffect(covering) { currentOnCovering(covering) }
        DisposableEffect(Unit) { onDispose { currentOnCovering(false) } }
        val morphing by remember { derivedStateOf { progress() in EDGE..(1f - EDGE) } }

        LaunchedEffect(expanded) {
            val target = if (expanded) PlayerSheetValue.Expanded else PlayerSheetValue.Collapsed
            if (!expanded) page = PlayerPage.NowPlaying
            if (sheet.targetValue != target || sheet.currentValue != target) sheet.animateTo(target, motion.morph())
        }
        LaunchedEffect(sheet) {
            snapshotFlow { sheet.settledValue }.collect { value -> currentOnExpandedChange(value == PlayerSheetValue.Expanded) }
        }
        BackHandler(enabled = expanded || sheet.targetValue == PlayerSheetValue.Expanded) {
            if (page != PlayerPage.NowPlaying) page = PlayerPage.NowPlaying else currentOnExpandedChange(false)
        }

        val fling =
            AnchoredDraggableDefaults.flingBehavior(
                sheet,
                positionalThreshold = { distance -> distance * POSITIONAL_THRESHOLD },
                animationSpec = motion.morph(),
            )
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val p = progress()
                    val side = lerp(margin, 0f, p)
                    val width = (fullWidth - side * 2f).roundToInt().coerceAtLeast(0)
                    val height = lerp(miniHeight, fullHeight, p).roundToInt().coerceAtLeast(0)
                    val top = (1f - p) * (fullHeight - animatedChrome)
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(side.roundToInt(), top.roundToInt()) }
                }.graphicsLayer {
                    val p = progress()
                    val corner = lerp(miniCorner, 0f, p)
                    shape = RoundedCornerShape(corner)
                    clip = true
                    val squash = if (motion.reduceMotion) 0f else SQUASH * SQUASH_CURVE * p * (1f - p)
                    val stretchX = if (motion.reduceMotion) 1f else stretchScale(swipeX.value, size.width, HORIZONTAL_STRETCH)
                    translationX = rubberBand(swipeX.value, size.width)
                    scaleX = (1f - squash) * stretchX
                    scaleY = 1f - (stretchX - 1f) / 2f
                    transformOrigin = TransformOrigin(if (swipeX.value < 0f) 1f else 0f, 0f)
                }.anchoredDraggable(
                    state = sheet,
                    orientation = Orientation.Vertical,
                    enabled = page == PlayerPage.NowPlaying,
                    flingBehavior = fling,
                ).pointerInput(Unit) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onDragCancel = { scope.launch { swipeX.animateTo(0f, motion.bubble()) } },
                        onDragEnd = {
                            val swipe =
                                MiniPlayerSwipeRules.resolve(
                                    dx = swipeX.value,
                                    dy = 0f,
                                    velocityX = tracker.calculateVelocity().x,
                                    velocityY = 0f,
                                    widthPx = size.width.toFloat(),
                                    heightPx = size.height.toFloat(),
                                    flingVelocityPx = MiniPlayerSwipeRules.FLING_VELOCITY_DP * density.density,
                                )
                            when (swipe) {
                                MiniPlayerSwipe.Next -> currentActions.onNext()
                                MiniPlayerSwipe.Previous -> currentActions.onPrevious()
                                else -> Unit
                            }
                            if (swipe != MiniPlayerSwipe.None) haptics.perform(LumenHaptic.Confirm)
                            scope.launch { swipeX.animateTo(0f, motion.bubble()) }
                        },
                    ) { change, amount ->
                        if (sheet.settledValue != PlayerSheetValue.Collapsed || progress() > EDGE) return@detectHorizontalDragGestures
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch { swipeX.snapTo(swipeX.value + amount) }
                    }
                },
        ) {
            GlassSurface(
                Modifier.matchParentSize().graphicsLayer { alpha = 1f - progress() },
                shape = LumenTheme.shapes.lg,
                tone = GlassTone.Regular,
                shadow = false,
            )
            if (showFull) {
                val playerBackdrop = rememberSharedBackdrop()
                CompositionLocalProvider(LocalHazeState provides null, LocalSharedBackdrop provides playerBackdrop) {
                    LumenBackdrop(Modifier.matchParentSize().graphicsLayer { alpha = progress() }, shared = playerBackdrop)
                    Box(
                        Modifier
                            .fullSize(fullWidth, fullHeight)
                            .graphicsLayer { alpha = ((progress() - FULL_FADE_START) / (1f - FULL_FADE_START)).coerceIn(0f, 1f) }
                            .onPlaced { artBounds.content = it }
                            .testTag(LumenRootTags.EXPANDED_PLAYER),
                    ) {
                        PlayerPages(
                            page = page,
                            onPageChange = { page = it },
                            state = state,
                            extras = extras,
                            actions = actions,
                            onCollapse = { currentOnExpandedChange(false) },
                            artworkModifier = Modifier.onPlaced { artBounds.artwork = it },
                            artworkVisible = !morphing,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            if (showMini) {
                MiniPlayerRow(
                    state = state,
                    actions = actions,
                    onExpand = { currentOnExpandedChange(true) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(dimens.miniPlayerHeight)
                            .graphicsLayer { alpha = (1f - progress() / MINI_FADE_END).coerceIn(0f, 1f) },
                    artworkVisible = !morphing,
                )
            }
            if (morphing && page == PlayerPage.NowPlaying) {
                SharedArtwork(state, artBounds, progress, fullWidth)
            }
        }
    }
}

@Composable
private fun PlayerPages(
    page: PlayerPage,
    onPageChange: (PlayerPage) -> Unit,
    state: PlayerUiState,
    extras: NowPlayingExtras,
    actions: PlayerActions,
    onCollapse: () -> Unit,
    artworkModifier: Modifier,
    artworkVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LumenTheme.motion
    AnimatedContent(
        targetState = page,
        modifier = modifier,
        transitionSpec = {
            val spec = motion.settle<IntOffset>()
            when {
                targetState == PlayerPage.Lyrics -> slideInVertically(spec) { it } + fadeIn() togetherWith fadeOut()
                initialState == PlayerPage.Lyrics -> fadeIn() togetherWith slideOutVertically(spec) { it } + fadeOut()
                targetState == PlayerPage.Queue -> slideInHorizontally(spec) { it } + fadeIn() togetherWith fadeOut()
                initialState == PlayerPage.Queue -> fadeIn() togetherWith slideOutHorizontally(spec) { it } + fadeOut()
                else -> ContentTransform(fadeIn(), fadeOut())
            }
        },
        label = "playerPage",
    ) { target ->
        when (target) {
            PlayerPage.NowPlaying -> {
                NowPlayingContent(
                    state = state,
                    extras = extras,
                    actions = actions,
                    onCollapse = onCollapse,
                    onOpenPage = onPageChange,
                    artworkModifier = artworkModifier,
                    artworkVisible = artworkVisible,
                )
            }

            PlayerPage.Lyrics -> {
                LyricsPage(
                    state = state,
                    lyrics = extras.lyrics,
                    actions = actions,
                    onClose = { onPageChange(PlayerPage.NowPlaying) },
                )
            }

            PlayerPage.Queue -> {
                QueuePage(
                    state = state,
                    extras = extras,
                    actions = actions,
                    onBack = { onPageChange(PlayerPage.NowPlaying) },
                )
            }
        }
    }
}

private class ArtBounds {
    var content: LayoutCoordinates? = null
    var artwork: LayoutCoordinates? = null

    fun rect(): Rect? {
        val root = content?.takeIf { it.isAttached }
        val art = artwork?.takeIf { it.isAttached }
        return if (root != null && art != null) root.localBoundingBoxOf(art, clipBounds = false) else null
    }
}

@Composable
private fun SharedArtwork(
    state: PlayerUiState,
    bounds: ArtBounds,
    progress: () -> Float,
    fullWidth: Float,
) {
    val track = state.current ?: return
    val density = LocalDensity.current
    val miniInset = with(density) { MiniArtInset.toPx() }
    val miniSize = with(density) { MiniArtSize.toPx() }
    val miniTop = with(density) { (LumenTheme.dimens.miniPlayerHeight - MiniArtSize).toPx() / 2f }
    val startCorner = with(density) { SMALL_ART_CORNER.toPx() }
    val endCorner = with(density) { ArtworkCorner.toPx() }
    Box(
        Modifier
            .layout { measurable, constraints ->
                val p = progress()
                val target = bounds.rect()
                val layerWidth = constraints.maxWidth.toFloat()
                val endLeft = (target?.left ?: miniInset) + (layerWidth - fullWidth) / 2f
                val endTop = target?.top ?: miniTop
                val endSize = target?.width ?: miniSize
                val size = lerp(miniSize, endSize, p).roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(size, size))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(lerp(miniInset, endLeft, p).roundToInt(), lerp(miniTop, endTop, p).roundToInt())
                }
            }.graphicsLayer {
                shape = RoundedCornerShape(lerp(startCorner, endCorner, progress()))
                clip = true
            },
    ) {
        ArtworkImage(
            model = track.artwork.best,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
    }
}

private fun Modifier.fullSize(
    width: Float,
    height: Float,
): Modifier =
    layout { measurable, constraints ->
        val w = width.roundToInt()
        val h = height.roundToInt()
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place((constraints.maxWidth - w) / 2, 0) }
    }

private const val EDGE = 0.002f
private const val MINI_FADE_END = 0.28f
private const val FULL_FADE_START = 0.3f
private const val POSITIONAL_THRESHOLD = 0.3f
private const val SQUASH = 0.03f
private const val SQUASH_CURVE = 4f
private const val HORIZONTAL_STRETCH = 0.05f
private val MINI_CORNER = 24.dp
private val SMALL_ART_CORNER = 12.dp
