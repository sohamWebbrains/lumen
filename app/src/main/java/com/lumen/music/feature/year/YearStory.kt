package com.lumen.music.feature.year

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.LocalOverlayController

@Composable
internal fun YearStory(
    state: YearUiState,
    onClose: () -> Unit,
    onShare: () -> Unit,
    initialPage: YearPage,
) {
    val pages = state.pages
    val reduceMotion = LumenTheme.reduceMotion
    val morph = LumenTheme.motion.settle<Float>()
    var held by remember { mutableStateOf(false) }
    val covered = LocalOverlayController.current.hasOverlay
    val exploring = rememberTouchExploration()
    val first = pages.indexOf(initialPage).coerceAtLeast(0)
    val story = rememberStoryState(pages.size, running = !held && !covered && !exploring, initialPage = first)
    val pager = rememberPagerState(initialPage = story.page) { pages.size }
    val tilt = rememberTilt(enabled = !reduceMotion)
    val mirrored by rememberUpdatedState(LocalLayoutDirection.current == LayoutDirection.Rtl)
    val nextLabel = stringResource(R.string.cd_year_next)
    val previousLabel = stringResource(R.string.cd_year_previous)
    LaunchedEffect(story, story.page) {
        if (reduceMotion) pager.scrollToPage(story.page) else pager.animateScrollToPage(story.page, animationSpec = morph)
    }
    YearBubbles(pages, { pager.currentPage + pager.currentPageOffsetFraction }, tilt)
    HorizontalPager(
        state = pager,
        userScrollEnabled = false,
        modifier =
            Modifier
                .fillMaxSize()
                .pointerInput(story) {
                    detectTapGestures(
                        onPress = {
                            held = true
                            tryAwaitRelease()
                            held = false
                        },
                        onLongPress = {},
                        onTap = { at ->
                            val leading = if (mirrored) size.width - at.x else at.x
                            if (leading < size.width * BACK_ZONE) story.previous() else story.next()
                        },
                    )
                }.semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(nextLabel) {
                                story.next()
                                true
                            },
                            CustomAccessibilityAction(previousLabel) {
                                story.previous()
                                true
                            },
                        )
                },
    ) { index ->
        val page = pages[index]
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = PAGE_TOP, bottom = PAGE_BOTTOM)
                .testTag(YearTags.page(page)),
        ) {
            YearPageContent(page, state, active = pager.settledPage == index || story.page == index)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = YEAR_SIDE),
    ) {
        Spacer(Modifier.height(PROGRESS_TOP))
        StoryProgress(story)
        TopBar(onClose)
        Spacer(Modifier.weight(1f))
        BubbleButton(
            text = stringResource(R.string.year_share),
            onClick = onShare,
            leadingIcon = LumenIcons.Share,
            height = SHARE_HEIGHT,
            modifier = Modifier.fillMaxWidth().testTag(YearTags.SHARE),
        )
        Spacer(Modifier.height(SHARE_BOTTOM))
    }
}

@Composable
private fun StoryProgress(story: StoryState) {
    val colors = LumenTheme.colors
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val label = stringResource(R.string.cd_year_page, story.page + 1, story.pageCount)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(SEGMENT_HEIGHT)
            .semantics { contentDescription = label }
            .testTag(YearTags.PROGRESS),
    ) {
        val gap = SEGMENT_GAP.toPx()
        val width = (size.width - gap * (story.pageCount - 1)) / story.pageCount
        val corner = CornerRadius(size.height / 2)
        repeat(story.pageCount) { index ->
            val slot = if (mirrored) story.pageCount - 1 - index else index
            val left = slot * (width + gap)
            drawRoundRect(colors.trackInactive, Offset(left, 0f), Size(width, size.height), corner)
            val filled = width * story.fill(index)
            if (filled > 0f) {
                val start = if (mirrored) left + width - filled else left
                drawRoundRect(colors.textPrimary, Offset(start, 0f), Size(filled, size.height), corner)
            }
        }
    }
}

private const val BACK_ZONE = 0.33f
private val PROGRESS_TOP = 6.dp
private val SEGMENT_HEIGHT = 3.dp
private val SEGMENT_GAP = 7.dp
private val PAGE_TOP = 72.dp
private val PAGE_BOTTOM = 76.dp
private val SHARE_HEIGHT = 48.dp
private val SHARE_BOTTOM = 14.dp
