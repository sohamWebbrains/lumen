package com.lumen.music.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn

@Composable
fun OnboardingGenresScreen(
    onContinue: () -> Unit,
    onBack: () -> Unit,
    viewModel: OnboardingGenresViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val next by rememberUpdatedState(onContinue)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event -> if (event == OnboardingEvent.Next) next() }
    }
    OnboardingGenresContent(
        state = state,
        onToggle = viewModel::toggle,
        onContinue = viewModel::onContinue,
        onBack = onBack,
    )
}

@Composable
fun OnboardingGenresContent(
    state: OnboardingGenresUiState,
    onToggle: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val bubbleIn = rememberBubbleInState()
    val caption =
        if (state.selectedCount == 0) {
            stringResource(R.string.onboarding_genres_hint)
        } else {
            pluralStringResource(R.plurals.onboarding_genres_selected, state.selectedCount, state.selectedCount)
        }
    Box(modifier.fillMaxSize().testTag(OnboardingTags.GENRES)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = dimens.screenPadding),
        ) {
            OnboardingHeader(step = 1, totalSteps = 2, onBack = onBack)
            Spacer(Modifier.height(IntroTopGap))
            OnboardingIntro(
                title = stringResource(R.string.onboarding_genres_title),
                subtitle = stringResource(R.string.onboarding_genres_subtitle),
            )
            Spacer(Modifier.height(CHIPS_TOP))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(CHIP_ROW_GAP),
            ) {
                state.genres.forEachIndexed { index, genre ->
                    GlassChip(
                        label = genre.title,
                        selected = genre.id in state.selected,
                        onSelectedChange = { onToggle(genre.id) },
                        chipSize = GlassChipSize.Large,
                        modifier = Modifier.staggeredBubbleIn(index, bubbleIn, genre.id),
                    )
                }
            }
            Spacer(Modifier.height(OnboardingBottomBarSpace))
        }
        OnboardingBottomBar(
            caption = caption,
            buttonText = stringResource(R.string.onboarding_continue),
            buttonIcon = LumenIcons.ArrowForward,
            enabled = state.canContinue,
            onClick = onContinue,
            nudgeIcon = true,
            buttonTag = OnboardingTags.CONTINUE,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private val CHIPS_TOP = 56.dp
private val CHIP_GAP = 10.dp
private val CHIP_ROW_GAP = 18.dp
