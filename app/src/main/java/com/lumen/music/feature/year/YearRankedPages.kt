package com.lumen.music.feature.year

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.TrackPlayStat

@Composable
internal fun RankedPage(
    year: Int,
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) {
    ScrollingPage {
        EyebrowText(stringResource(R.string.year_eyebrow, year))
        Spacer(Modifier.height(TITLE_TOP))
        Text(title, style = headline(), color = LumenTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(ROWS_TOP))
        Column(verticalArrangement = Arrangement.spacedBy(ROW_GAP), content = rows)
    }
}

@Composable
internal fun ScrollingPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = YEAR_SIDE)
            .padding(top = YEAR_EYEBROW_TOP),
        content = content,
    )
}

@Composable
internal fun ArtistRow(
    rank: Int,
    artist: YearArtist,
    modifier: Modifier,
) {
    val minutes = artist.stat.listenedMs / ListeningSummary.MS_PER_MINUTE
    val quantity = minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    RankRow(
        rank = rank,
        title = artist.stat.artistName,
        subtitle = pluralStringResource(R.plurals.year_minutes_count, quantity, formatCount(minutes)),
        modifier = modifier,
    ) { size ->
        CircleAvatar(
            artist.avatarUrl,
            contentDescription = null,
            size = size,
            placeholder = rememberArtworkPlaceholder(artist.stat.artistKey, null),
        )
    }
}

@Composable
internal fun TrackRow(
    rank: Int,
    stat: TrackPlayStat,
    modifier: Modifier,
) {
    RankRow(rank = rank, title = stat.track.title, subtitle = stat.track.artist.name, modifier = modifier) { size ->
        ArtworkImage(
            stat.track.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(size),
            shape = LumenTheme.shapes.sm,
            placeholder = rememberArtworkPlaceholder(stat.track.key.value, stat.track.genre),
        )
    }
}

@Composable
private fun RankRow(
    rank: Int,
    title: String,
    subtitle: String,
    modifier: Modifier,
    art: @Composable (Dp) -> Unit,
) {
    val colors = LumenTheme.colors
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(
            rank.toString(),
            style = LumenTheme.typography.heroTitle.copy(fontSize = RANK_SIZE.sp, lineHeight = RANK_LINE.sp),
            color = colors.eyebrow,
            maxLines = 1,
            modifier = Modifier.widthIn(min = RANK_WIDTH),
        )
        art(ROW_ART)
        Spacer(Modifier.width(ART_GAP))
        Column(Modifier.weight(1f)) {
            Text(title, style = LumenTheme.typography.rowTitle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = LumenTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val RANK_SIZE = 26
private const val RANK_LINE = 32
private val TITLE_TOP = 14.dp
private val ROWS_TOP = 26.dp
private val ROW_GAP = 18.dp
private val ROW_ART = 58.dp
private val ART_GAP = 14.dp
private val RANK_WIDTH = 36.dp
