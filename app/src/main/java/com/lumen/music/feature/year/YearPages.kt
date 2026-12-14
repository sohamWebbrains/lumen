package com.lumen.music.feature.year

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.domain.model.ListeningSummary

@Composable
internal fun YearPageContent(
    page: YearPage,
    state: YearUiState,
    active: Boolean,
) {
    when (page) {
        YearPage.Minutes -> {
            MinutesPage(state, active)
        }

        YearPage.Genre -> {
            GenrePage(state)
        }

        YearPage.Artists -> {
            RankedPage(state.year, stringResource(R.string.year_top_artists)) {
                val bubbles = rememberBubbleInState()
                state.artists.forEachIndexed { index, artist ->
                    ArtistRow(index + 1, artist, Modifier.staggeredBubbleIn(index, bubbles))
                }
            }
        }

        YearPage.Songs -> {
            RankedPage(state.year, stringResource(R.string.year_top_songs)) {
                val bubbles = rememberBubbleInState()
                state.tracks.forEachIndexed { index, track ->
                    TrackRow(index + 1, track, Modifier.staggeredBubbleIn(index, bubbles))
                }
            }
        }

        YearPage.Summary -> {
            ScrollingPage {
                Text(
                    stringResource(R.string.year_summary_title),
                    style = headline(),
                    color = LumenTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(CARD_TOP))
                YearCard(state, Modifier.align(Alignment.CenterHorizontally).widthIn(max = CARD_WIDTH))
            }
        }
    }
}

@Composable
private fun MinutesPage(
    state: YearUiState,
    active: Boolean,
) {
    val colors = LumenTheme.colors
    val reduceMotion = LumenTheme.reduceMotion
    val minutes = state.summary.minutes
    val counted = remember(minutes) { Animatable(if (reduceMotion) 1f else 0f) }
    val quantity = minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val unit = pluralStringResource(R.plurals.year_minutes, quantity)
    val listenedFor = stringResource(R.string.year_listened_for)
    val total = formatCount(minutes)
    LaunchedEffect(active, minutes, reduceMotion) {
        if (reduceMotion) {
            counted.snapTo(1f)
        } else if (active) {
            counted.snapTo(0f)
            counted.animateTo(1f, tween(COUNT_MILLIS, easing = FastOutSlowInEasing))
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = YEAR_SIDE)) {
        Spacer(Modifier.height(YEAR_EYEBROW_TOP))
        EyebrowText(stringResource(R.string.year_eyebrow, state.year))
        Spacer(Modifier.weight(MINUTES_LEAD))
        Column(
            Modifier.fillMaxWidth().clearAndSetSemantics {
                contentDescription = "$listenedFor $total $unit"
                heading()
            },
        ) {
            Text(listenedFor, style = headline(), color = colors.textPrimary)
            FittedText(
                text = formatCount((minutes * counted.value.toDouble()).toLong()),
                widest = total,
                style = LumenTheme.typography.display.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                maxSize = NUMBER_SIZE,
            )
            Text(
                unit,
                style = LumenTheme.typography.heroTitle.copy(fontSize = UNIT_SIZE.sp, lineHeight = UNIT_LINE.sp),
                color = colors.eyebrow,
            )
        }
        Spacer(Modifier.weight(MINUTES_TAIL))
    }
}

@Composable
private fun GenrePage(state: YearUiState) {
    val colors = LumenTheme.colors
    val genre = state.summary.topGenre ?: return
    val minutes = genre.listenedMs / ListeningSummary.MS_PER_MINUTE
    val quantity = minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    Column(Modifier.fillMaxSize().padding(horizontal = YEAR_SIDE)) {
        Spacer(Modifier.height(YEAR_EYEBROW_TOP))
        EyebrowText(stringResource(R.string.year_eyebrow, state.year))
        Spacer(Modifier.weight(MINUTES_LEAD))
        Text(stringResource(R.string.year_top_genre), style = headline(), color = colors.textPrimary)
        FittedText(
            text = genre.name,
            widest = genre.name,
            style = LumenTheme.typography.display.copy(fontWeight = FontWeight.Bold),
            maxSize = GENRE_SIZE,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            pluralStringResource(R.plurals.year_minutes_count, quantity, formatCount(minutes)),
            style = LumenTheme.typography.sectionTitle,
            color = colors.eyebrow,
        )
        Spacer(Modifier.weight(MINUTES_TAIL))
    }
}

@Composable
private fun FittedText(
    text: String,
    widest: String,
    style: TextStyle,
    maxSize: Int,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val available = constraints.maxWidth.toFloat()
        val size =
            remember(widest, style, available, density, measurer) {
                val full = measurer.measure(widest, style.copy(fontSize = maxSize.sp), softWrap = false, maxLines = 1).size.width
                maxSize * (available * FIT_MARGIN / full.coerceAtLeast(1)).coerceAtMost(1f)
            }
        Text(
            text,
            style = style.copy(fontSize = size.sp, lineHeight = (size * NUMBER_LINE).sp),
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

@Composable
internal fun headline(): TextStyle = LumenTheme.typography.bigTitle.copy(fontSize = HEADLINE_SIZE.sp, lineHeight = HEADLINE_LINE.sp)

private const val COUNT_MILLIS = 1_600
private const val NUMBER_SIZE = 92
private const val GENRE_SIZE = 72
private const val NUMBER_LINE = 1.15f
private const val FIT_MARGIN = 0.98f
private const val UNIT_SIZE = 40
private const val UNIT_LINE = 52
private const val HEADLINE_SIZE = 28
private const val HEADLINE_LINE = 38
private const val MINUTES_LEAD = 0.21f
private const val MINUTES_TAIL = 0.79f
private val CARD_TOP = 18.dp
private val CARD_WIDTH = 340.dp

internal val YEAR_SIDE = 21.dp
internal val YEAR_EYEBROW_TOP = 24.dp
