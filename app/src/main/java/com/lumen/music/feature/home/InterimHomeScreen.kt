package com.lumen.music.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags

@Composable
fun InterimHomeScreen(viewModel: InterimHomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InterimHomeContent(state = state, onPlay = viewModel::play, onRetry = viewModel::refresh)
}

@Composable
fun InterimHomeContent(
    state: InterimHomeUiState,
    onPlay: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val bubbleIn = rememberBubbleInState()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(LumenRootTags.HOME),
        contentPadding =
            PaddingValues(
                start = dimens.screenPadding,
                end = dimens.screenPadding,
                top = top + HEADER_TOP,
                bottom = LocalBottomChromePadding.current + dimens.sectionGap,
            ),
        verticalArrangement = Arrangement.spacedBy(dimens.rowGap),
    ) {
        item(key = "header") { HomeHeader(state) }
        item(key = "trendingTitle") { GlassSectionHeader(stringResource(R.string.interim_trending)) }
        when {
            state.loading -> {
                items(LOADING_ROWS, key = { "loading-$it" }) {
                    ShimmerGlass(Modifier.fillMaxWidth().height(dimens.rowHeight))
                }
            }

            state.failed -> {
                item(key = "error") {
                    EmptyState(
                        icon = LumenIcons.CloudOff,
                        title = stringResource(R.string.onboarding_artists_error),
                        body = stringResource(R.string.interim_home_error),
                        actionLabel = stringResource(R.string.onboarding_retry),
                        actionIcon = LumenIcons.Refresh,
                        onAction = onRetry,
                        modifier = Modifier.padding(top = dimens.sectionGap),
                    )
                }
            }

            else -> {
                itemsIndexed(state.trending, key = { _, track -> track.key.value }) { index, track ->
                    GlassRow(
                        title = track.title,
                        subtitle = track.artist.name,
                        onClick = { onPlay(index) },
                        artwork = {
                            ArtworkImage(model = track.artwork.thumbnail, contentDescription = null, modifier = Modifier.fillMaxSize())
                        },
                        modifier = Modifier.staggeredBubbleIn(index, bubbleIn, track.key.value),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(state: InterimHomeUiState) {
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.lumen_orb), contentDescription = null, modifier = Modifier.size(MARK_SIZE))
            Spacer(Modifier.width(MARK_GAP))
            Image(
                painterResource(R.drawable.lumen_wordmark_white),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.width(WORDMARK_WIDTH),
            )
        }
        Spacer(Modifier.height(GREETING_TOP))
        Text(stringResource(state.greeting.label()), style = LumenTheme.typography.heroTitle, color = colors.textPrimary)
        if (state.genres.isNotEmpty()) {
            Spacer(Modifier.height(LumenTheme.dimens.rowGap))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
                verticalArrangement = Arrangement.spacedBy(CHIP_GAP),
            ) {
                state.genres.forEach { genre ->
                    GlassChip(label = genre.title, selected = false, onSelectedChange = {}, enabled = false, showCheck = false)
                }
            }
        }
        Spacer(Modifier.height(LumenTheme.dimens.rowGap))
    }
}

private fun Greeting.label(): Int =
    when (this) {
        Greeting.Morning -> R.string.greeting_morning
        Greeting.Afternoon -> R.string.greeting_afternoon
        Greeting.Evening -> R.string.greeting_evening
        Greeting.Night -> R.string.greeting_night
    }

private const val LOADING_ROWS = 6
private val HEADER_TOP = 16.dp
private val MARK_SIZE = 30.dp
private val MARK_GAP = 10.dp
private val WORDMARK_WIDTH = 86.dp
private val GREETING_TOP = 18.dp
private val CHIP_GAP = 8.dp
