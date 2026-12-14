package com.lumen.music.feature.year

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.feature.library.currentLocale
import com.lumen.music.feature.player.ShareContent
import java.text.NumberFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun YearCard(
    state: YearUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val palette = LocalArtworkPalette.current
    val shape = LumenTheme.shapes.xl
    val top = lerp(colors.bgDeep, palette.darkVibrant, TINT_TOP)
    val bottom = lerp(colors.bgBase, palette.muted, TINT_BOTTOM)
    val summary = state.summary
    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, colors.glassBorder, shape)
            .testTag(YearTags.CARD),
    ) {
        Image(
            painterResource(R.drawable.lumen_orb),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = ORB_TOP, end = ORB_END).size(ORB),
        )
        Column(Modifier.padding(CARD_PADDING)) {
            LumenWordmark()
            Spacer(Modifier.height(EYEBROW_TOP))
            EyebrowText(stringResource(R.string.year_eyebrow, state.year))
            Spacer(Modifier.height(NUMBER_TOP))
            BasicText(
                formatCount(summary.minutes),
                style = LumenTheme.typography.display.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = NUMBER_MIN.sp, maxFontSize = NUMBER_MAX.sp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.year_card_minutes),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(ROWS_TOP))
            Column(verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
                summary.topGenre?.let { CardRow(stringResource(R.string.year_card_genre), it.name) }
                summary.topArtists.firstOrNull()?.let { CardRow(stringResource(R.string.year_card_artist), it.artistName) }
                state.tracks.firstOrNull()?.let { CardRow(stringResource(R.string.year_card_song), it.track.title) }
                if (summary.longestStreakDays > 0) {
                    val days = summary.longestStreakDays
                    CardRow(stringResource(R.string.year_card_streak), pluralStringResource(R.plurals.year_days, days, days))
                }
                summary.busiestHour?.let { CardRow(stringResource(R.string.year_card_hour), hourText(it)) }
            }
        }
    }
}

@Composable
private fun CardRow(
    label: String,
    value: String,
) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(LABEL_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary, maxLines = 1)
        Text(
            value,
            style = LumenTheme.typography.bodyStrong,
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun hourText(hour: Int): String {
    val context = LocalContext.current
    val locale = currentLocale()
    return remember(context, locale, hour) {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "Hm" else "ha")
        DateTimeFormatter.ofPattern(pattern, locale).format(LocalTime.of(hour, 0))
    }
}

fun formatCount(value: Long): String = NumberFormat.getIntegerInstance().format(value)

fun yearShareContent(
    state: YearUiState,
    text: (Int) -> String,
): ShareContent {
    val minutes = formatCount(state.summary.minutes)
    val artist =
        state.summary.topArtists
            .firstOrNull()
            ?.artistName
    val message =
        if (artist == null) {
            text(R.string.year_share_message).format(state.year, minutes)
        } else {
            text(R.string.year_share_message_artist).format(state.year, minutes, artist)
        }
    return ShareContent(
        id = "year-${state.year}",
        title = text(R.string.year_share_name).format(state.year),
        message = message,
        offersLink = false,
    )
}

private const val TINT_TOP = 0.35f
private const val TINT_BOTTOM = 0.18f
private const val NUMBER_MAX = 56
private const val NUMBER_MIN = 28
private val CARD_PADDING = 20.dp
private val ORB = 84.dp
private val ORB_TOP = 16.dp
private val ORB_END = 16.dp
private val EYEBROW_TOP = 26.dp
private val NUMBER_TOP = 6.dp
private val ROWS_TOP = 18.dp
private val ROW_GAP = 10.dp
private val LABEL_GAP = 14.dp
