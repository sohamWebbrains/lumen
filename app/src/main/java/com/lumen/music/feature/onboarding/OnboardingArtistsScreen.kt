package com.lumen.music.feature.onboarding

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.rememberChipPop
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.domain.model.Artist

@Composable
fun OnboardingArtistsScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: OnboardingArtistsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event -> if (event == OnboardingEvent.Finished) done() }
    }
    OnboardingArtistsContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onToggle = viewModel::toggle,
        onRetry = viewModel::retry,
        onDone = viewModel::onDone,
        onBack = onBack,
    )
}

@Composable
fun OnboardingArtistsContent(
    state: OnboardingArtistsUiState,
    onQueryChange: (String) -> Unit,
    onToggle: (Artist) -> Unit,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val keyboard = LocalSoftwareKeyboardController.current
    val bubbleIn = rememberBubbleInState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val caption =
        if (state.selectedCount == 0) {
            stringResource(R.string.onboarding_artists_optional)
        } else {
            pluralStringResource(R.plurals.onboarding_artists_selected, state.selectedCount, state.selectedCount)
        }
    Box(modifier.fillMaxSize().testTag(OnboardingTags.ARTISTS)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            modifier = Modifier.fillMaxSize().testTag(OnboardingTags.ARTIST_GRID),
            contentPadding =
                PaddingValues(
                    start = dimens.screenPadding,
                    end = dimens.screenPadding,
                    top = statusTop,
                    bottom = OnboardingBottomBarSpace,
                ),
            horizontalArrangement = Arrangement.spacedBy(GRID_GAP),
            verticalArrangement = Arrangement.spacedBy(ROW_GAP),
        ) {
            item(key = HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    OnboardingHeader(step = 2, totalSteps = 2, onBack = onBack)
                    Spacer(Modifier.height(IntroTopGap))
                    OnboardingIntro(title = stringResource(R.string.onboarding_artists_title))
                    Spacer(Modifier.height(SEARCH_TOP))
                    GlassTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = stringResource(R.string.onboarding_artists_search),
                        onImeAction = { keyboard?.hide() },
                        modifier = Modifier.testTag(OnboardingTags.ARTIST_SEARCH),
                    )
                    Spacer(Modifier.height(GRID_TOP - ROW_GAP))
                }
            }
            when {
                state.loading -> {
                    loadingItems()
                }

                state.error != null -> {
                    messageItem(state.error, onRetry)
                }

                state.isEmpty -> {
                    emptyItem()
                }

                else -> {
                    itemsIndexed(state.artists, key = { _, artist -> artist.key }) { index, artist ->
                        ArtistCell(
                            artist = artist,
                            selected = state.isSelected(artist),
                            onToggle = { onToggle(artist) },
                            modifier = Modifier.staggeredBubbleIn(index, bubbleIn, artist.key),
                        )
                    }
                }
            }
        }
        OnboardingBottomBar(
            caption = caption,
            buttonText = stringResource(if (state.selectedCount == 0) R.string.onboarding_skip else R.string.onboarding_done),
            buttonIcon = if (state.selectedCount == 0) LumenIcons.ArrowForward else LumenIcons.Check,
            enabled = !state.saving,
            onClick = onDone,
            buttonTag = OnboardingTags.DONE,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ArtistCell(
    artist: Artist,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pop = rememberChipPop(selected, interactionSource)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(
                    value = selected,
                    interactionSource = interactionSource,
                    indication = BubblyIndication.Regular,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircleAvatar(
            model = artist.avatar.medium ?: artist.avatar.best,
            contentDescription = null,
            size = AvatarSize,
            glowRing = selected,
            selected = selected,
            modifier =
                Modifier.graphicsLayer {
                    scaleX = pop.scale
                    scaleY = pop.scale
                },
        )
        Spacer(Modifier.height(NAME_GAP))
        Text(
            text = artist.name,
            style = LumenTheme.typography.bodyStrong,
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun LazyGridScope.loadingItems() {
    items(LOADING_COUNT, key = { "loading-$it" }) {
        Column(Modifier.fillMaxWidth().testTag(OnboardingTags.LOADING), horizontalAlignment = Alignment.CenterHorizontally) {
            ShimmerGlass(Modifier.size(AvatarSize), shape = LumenTheme.shapes.circle)
            Spacer(Modifier.height(NAME_GAP))
            ShimmerGlass(Modifier.width(SHIMMER_NAME_WIDTH).height(SHIMMER_NAME_HEIGHT), shape = LumenTheme.shapes.pill)
        }
    }
}

private fun LazyGridScope.messageItem(
    error: ArtistsError,
    onRetry: () -> Unit,
) {
    item(key = "message", span = { GridItemSpan(maxLineSpan) }) {
        Box(Modifier.fillMaxWidth().padding(top = MESSAGE_TOP), contentAlignment = Alignment.Center) {
            RetryPill(error = error, onRetry = onRetry)
        }
    }
}

private fun LazyGridScope.emptyItem() {
    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
        Text(
            text = stringResource(R.string.onboarding_artists_empty),
            style = LumenTheme.typography.lead,
            color = LumenTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = MESSAGE_TOP),
        )
    }
}

@Composable
private fun RetryPill(
    error: ArtistsError,
    onRetry: () -> Unit,
) {
    val colors = LumenTheme.colors
    val message =
        stringResource(
            if (error ==
                ArtistsError.Offline
            ) {
                R.string.onboarding_artists_offline
            } else {
                R.string.onboarding_artists_error
            },
        )
    GlassSurface(
        modifier =
            Modifier
                .bubblyClickable(onClick = onRetry)
                .testTag(OnboardingTags.RETRY),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Regular,
    ) {
        Row(
            Modifier.padding(horizontal = PILL_HORIZONTAL, vertical = PILL_VERTICAL),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (error == ArtistsError.Offline) LumenIcons.WifiOff else LumenIcons.Refresh,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(PILL_ICON),
            )
            Spacer(Modifier.width(PILL_ICON_GAP))
            Text(message, style = LumenTheme.typography.bodyStrong, color = colors.textPrimary)
            Spacer(Modifier.width(PILL_ICON_GAP))
            Text(stringResource(R.string.onboarding_retry), style = LumenTheme.typography.bodyStrong, color = colors.accent)
        }
    }
}

private const val COLUMNS = 3
private const val LOADING_COUNT = 9
private const val HEADER_KEY = "header"
private val SEARCH_TOP = 24.dp
private val GRID_TOP = 28.dp
private val GRID_GAP = 24.dp
private val ROW_GAP = 34.dp
private val NAME_GAP = 6.dp
private val SHIMMER_NAME_WIDTH = 64.dp
private val SHIMMER_NAME_HEIGHT = 14.dp
private val MESSAGE_TOP = 24.dp
private val PILL_HORIZONTAL = 18.dp
private val PILL_VERTICAL = 12.dp
private val PILL_ICON = 20.dp
private val PILL_ICON_GAP = 8.dp
