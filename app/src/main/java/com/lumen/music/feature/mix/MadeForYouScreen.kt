package com.lumen.music.feature.mix

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.MixArtwork
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.StretchyPullRefresh
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.domain.model.Mix
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.home.mixSubtitleStyle
import com.lumen.music.feature.home.mixTitleStyle
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import kotlinx.coroutines.launch

@Composable
fun MadeForYouScreen(
    onOpenMix: (Mix) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MadeForYouViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MadeForYouContent(
        state = state,
        onOpenMix = onOpenMix,
        onPlayMix = viewModel::play,
        onRefresh = viewModel::refresh,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun MadeForYouContent(
    state: MadeForYouUiState,
    onOpenMix: (Mix) -> Unit,
    onPlayMix: (Mix) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bubbleIn = rememberBubbleInState()
    StretchyPullRefresh(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(LumenRootTags.MADE_FOR_YOU),
            contentPadding =
                PaddingValues(
                    start = dimens.screenPadding,
                    end = dimens.screenPadding,
                    top = top + HEADER_TOP,
                    bottom = LocalBottomChromePadding.current + dimens.sectionGap,
                ),
            verticalArrangement = Arrangement.spacedBy(CARD_GAP),
        ) {
            item(key = "header") { Header(onBack) }
            when (val mixes = state.mixes) {
                SectionState.Loading -> {
                    items(LOADING_CARDS) {
                        ShimmerGlass(Modifier.fillMaxWidth().height(CARD_HEIGHT.withText()), LumenTheme.shapes.xl)
                    }
                }

                is SectionState.Ready -> {
                    if (mixes.items.isEmpty()) {
                        item(key = "empty") { Empty() }
                    }
                    itemsIndexed(mixes.items, key = { _, mix -> mix.id }) { index, mix ->
                        WideMixCard(
                            mix = mix,
                            onOpen = { onOpenMix(mix) },
                            onPlay = { onPlayMix(mix) },
                            modifier = Modifier.staggeredBubbleIn(index, bubbleIn, mix.id),
                        )
                    }
                }

                SectionState.Failed -> {
                    item(key = "empty") { Empty() }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = TITLE_BOTTOM)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                size = BACK_SIZE,
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(stringResource(R.string.made_for_you_eyebrow))
        }
        Spacer(Modifier.height(TITLE_TOP))
        Text(
            text = stringResource(R.string.home_made_for_you),
            style = LumenTheme.typography.bigTitle,
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun Empty() {
    EmptyState(
        icon = LumenIcons.AutoAwesome,
        title = stringResource(R.string.home_empty_title),
        body = stringResource(R.string.made_for_you_empty_body),
        modifier = Modifier.fillMaxWidth().padding(top = EMPTY_TOP),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WideMixCard(
    mix: Mix,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val reduceMotion = LumenTheme.reduceMotion
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val squash = remember { Animatable(0f) }
    val interaction = remember { MutableInteractionSource() }
    val title = mix.title()
    val shape = LumenTheme.shapes.xl
    val handoff = rememberArtworkHandoff(null)
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(CARD_HEIGHT.withText())
                .graphicsLayer {
                    scaleX = 1f + squash.value * SQUASH_X
                    scaleY = 1f - squash.value * SQUASH_Y
                }.combinedClickable(
                    interactionSource = interaction,
                    indication = BubblyIndication(BubbleDepth.Regular),
                    role = Role.Button,
                    onClick = handoff.opening(onOpen),
                    onLongClickLabel = stringResource(R.string.cd_play_mix, title),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPlay()
                        if (!reduceMotion) {
                            scope.launch {
                                squash.snapTo(1f)
                                squash.animateTo(0f, motion.bubble())
                            }
                        }
                    },
                ).testTag(MadeForYouTags.CARD),
        shape = shape,
        tone = GlassTone.Thin,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(ART_WIDTH)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.horizontalGradient(0f to Color.Transparent, ART_FADE to Color.Black), blendMode = BlendMode.DstIn)
                },
        ) {
            MixArtwork(rememberMixArt(mix, orbCenterX = ART_ORB_X), handoff.modifier.fillMaxSize(), shape)
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = TEXT_START, end = ART_WIDTH / 2)) {
            Text(title, style = mixTitleStyle(WIDE_TITLE_SIZE), color = colors.textPrimary, maxLines = 1)
            Spacer(Modifier.height(SUBTITLE_GAP))
            Text(
                mix.subtitle(),
                style = mixSubtitleStyle(),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GlassIconButton(
            icon = LumenIcons.PlayArrowFilled,
            contentDescription = stringResource(R.string.cd_play_mix, title),
            onClick = onPlay,
            size = PLAY_SIZE,
            tone = GlassTone.Thick,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = PLAY_END).testTag(MadeForYouTags.PLAY),
        )
    }
}

private const val LOADING_CARDS = 6
private const val WIDE_TITLE_SIZE = 22
private const val SQUASH_X = 0.03f
private const val SQUASH_Y = 0.06f
private const val ART_FADE = 0.55f
private const val ART_ORB_X = 0.58f
private val HEADER_TOP = 10.dp
private val BACK_SIZE = 40.dp
private val EYEBROW_GAP = 12.dp
private val TITLE_TOP = 18.dp
private val TITLE_BOTTOM = 12.dp
private val CARD_GAP = 10.dp
private val CARD_HEIGHT = 66.dp
private val ART_WIDTH = 190.dp
private val TEXT_START = 18.dp
private val SUBTITLE_GAP = 2.dp
private val PLAY_SIZE = 34.dp
private val PLAY_END = 12.dp
private val EMPTY_TOP = 48.dp
