package com.lumen.music.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.isLargeText
import kotlinx.coroutines.delay

@Composable
fun OnboardingHeader(
    step: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = HEADER_TOP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = LumenIcons.ChevronLeft,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            size = BACK_SIZE,
        )
        Spacer(Modifier.weight(1f))
        StepProgress(step = step, totalSteps = totalSteps)
    }
}

@Composable
fun StepProgress(
    step: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val label = stringResource(R.string.cd_onboarding_step, step, totalSteps)
    Row(
        modifier = modifier.semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(SEGMENT_GAP),
    ) {
        repeat(totalSteps) { index ->
            val active = index < step
            val color by animateColorAsState(if (active) colors.eyebrow else colors.trackInactive, label = "stepSegment")
            Box(
                Modifier
                    .width(SEGMENT_WIDTH)
                    .height(SEGMENT_HEIGHT)
                    .background(color, LumenTheme.shapes.pill),
            )
        }
    }
}

@Composable
fun OnboardingIntro(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = LumenTheme.colors
    Column(modifier.fillMaxWidth()) {
        EyebrowText(stringResource(R.string.onboarding_eyebrow))
        Spacer(Modifier.height(EYEBROW_GAP))
        Text(
            text = title,
            style = LumenTheme.typography.heroTitle,
            color = colors.textPrimary,
            modifier = Modifier.widthIn(max = TITLE_MAX_WIDTH).semantics { heading() },
        )
        if (subtitle != null) {
            Spacer(Modifier.height(SUBTITLE_GAP))
            Text(subtitle, style = LumenTheme.typography.lead, color = colors.textSecondary)
        }
    }
}

@Composable
fun OnboardingBottomBar(
    caption: String,
    buttonText: String,
    buttonIcon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    buttonTag: String,
    modifier: Modifier = Modifier,
    nudgeIcon: Boolean = false,
) {
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    val nudge = rememberIconNudge(nudgeIcon && enabled && !LumenTheme.reduceMotion)
    Column(
        modifier
            .fillMaxWidth()
            .background(barFade(isLargeText()))
            .navigationBarsPadding()
            .padding(horizontal = dimens.screenPadding)
            .padding(top = BAR_TOP, bottom = BAR_BOTTOM),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(caption, style = LumenTheme.typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(CAPTION_GAP))
        BubbleButton(
            text = buttonText,
            onClick = onClick,
            enabled = enabled,
            leadingIcon = buttonIcon,
            modifier = Modifier.fillMaxWidth().testTag(buttonTag),
            leadingIconModifier = Modifier.graphicsLayer { translationX = nudge.value },
        )
    }
}

@Composable
private fun barFade(strong: Boolean): Brush {
    val base = LumenTheme.colors.bgBase
    return if (strong) {
        Brush.verticalGradient(0f to Color.Transparent, STRONG_FADE_STOP to base, 1f to base)
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, base.copy(alpha = FADE_ALPHA)))
    }
}

@Composable
private fun rememberIconNudge(active: Boolean): Animatable<Float, *> {
    val distance = with(LocalDensity.current) { NUDGE_DISTANCE.toPx() }
    val motion = LumenTheme.motion
    val offset = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (!active) {
            offset.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            offset.animateTo(distance, motion.snappy())
            offset.animateTo(0f, motion.bubble())
            delay(NUDGE_PAUSE_MILLIS)
        }
    }
    return offset
}

val OnboardingBottomBarSpace: Dp = 168.dp
private val HEADER_TOP = 12.dp
private val BACK_SIZE = 38.dp
private val TITLE_MAX_WIDTH = 340.dp
private val SEGMENT_WIDTH = 24.dp
private val SEGMENT_HEIGHT = 4.dp
private val SEGMENT_GAP = 6.dp
private val EYEBROW_GAP = 18.dp
private val SUBTITLE_GAP = 20.dp
private val BAR_TOP = 28.dp
private val BAR_BOTTOM = 20.dp
private val CAPTION_GAP = 20.dp
private val NUDGE_DISTANCE = 5.dp
private const val NUDGE_PAUSE_MILLIS = 2_400L
private const val STRONG_FADE_STOP = 0.12f
private const val FADE_ALPHA = 0.85f

internal val IntroTopGap: Dp = 36.dp
internal val AvatarSize: Dp = 88.dp
