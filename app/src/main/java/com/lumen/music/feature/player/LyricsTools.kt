package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.glass.formatDuration
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.isLargeText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.data.source.lrclib.LyricsCandidate
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.Locale

data class LyricsTools(
    val search: suspend (String) -> List<LyricsCandidate>,
    val choose: (Track, Long) -> Unit,
    val adjustOffset: (Track, Long) -> Unit,
    val offset: (Track) -> Flow<Long>,
) {
    companion object {
        const val STEP_MS = 500L

        val Inert = LyricsTools(search = { emptyList() }, choose = { _, _ -> }, adjustOffset = { _, _ -> }, offset = { flowOf(0L) })

        fun formatOffset(offsetMs: Long): String = String.format(Locale.ROOT, "%+.1f s", offsetMs / MS_PER_SECOND)

        private const val MS_PER_SECOND = 1000.0
    }
}

object LyricsToolsTags {
    const val OPTIONS = "lyrics_options"
    const val SEARCH = "lyrics_options_search"
    const val EARLIER = "lyrics_offset_earlier"
    const val LATER = "lyrics_offset_later"
    const val OFFSET = "lyrics_offset_value"
    const val MORE = "lyrics_options_more"
    const val SEARCH_SHEET = "lyrics_search_sheet"
    const val SEARCH_FIELD = "lyrics_search_field"
    const val SEARCH_EMPTY = "lyrics_search_empty"

    fun result(id: Long): String = "lyrics_search_result_$id"
}

@Composable
fun LyricsOptionsSheet(
    track: Track,
    tools: LyricsTools,
    synced: Boolean,
    onSearch: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offsetFlow = remember(track.key) { tools.offset(track) }
    val offset by offsetFlow.collectAsState(initial = 0L)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(LyricsToolsTags.OPTIONS),
    ) {
        Text(
            stringResource(R.string.lyrics_options_title),
            style = LumenTheme.typography.sectionTitle,
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(top = HEADER_TOP, bottom = HEADER_BOTTOM),
        )
        OptionRow(LumenIcons.Search, stringResource(R.string.lyrics_options_search), LyricsToolsTags.SEARCH, onSearch)
        if (synced) {
            FlowRow(
                Modifier.fillMaxWidth().padding(vertical = OFFSET_GAP),
                itemVerticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(OFFSET_GAP),
                verticalArrangement = Arrangement.spacedBy(OFFSET_GAP),
            ) {
                Text(
                    stringResource(R.string.lyrics_options_timing),
                    style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium),
                    color = LumenTheme.colors.textPrimary,
                    modifier = (if (isLargeText()) Modifier.fillMaxWidth() else Modifier.weight(1f)).padding(start = ROW_INSET),
                )
                OffsetChip(
                    stringResource(R.string.lyrics_offset_earlier),
                    LyricsToolsTags.EARLIER,
                ) { tools.adjustOffset(track, -LyricsTools.STEP_MS) }
                Text(
                    LyricsTools.formatOffset(offset),
                    style = LumenTheme.typography.body,
                    color = LumenTheme.colors.textSecondary,
                    modifier = Modifier.testTag(LyricsToolsTags.OFFSET),
                )
                OffsetChip(
                    stringResource(R.string.lyrics_offset_later),
                    LyricsToolsTags.LATER,
                ) { tools.adjustOffset(track, LyricsTools.STEP_MS) }
            }
        }
        OptionRow(LumenIcons.MoreHoriz, stringResource(R.string.lyrics_options_more), LyricsToolsTags.MORE, onMore)
    }
}

@Composable
private fun OffsetChip(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    GlassSurface(
        Modifier
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, role = Role.Button)
            .testTag(tag),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Regular,
    ) {
        Text(
            label,
            style = LumenTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = CHIP_H, vertical = CHIP_V),
        )
    }
}

@Composable
fun LyricsSearchSheet(
    track: Track,
    tools: LyricsTools,
    onChosen: (LyricsCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember(track.key) { mutableStateOf("${track.title} ${track.artist.name}".trim()) }
    var results by remember { mutableStateOf<List<LyricsCandidate>?>(null) }
    LaunchedEffect(query) {
        results = null
        delay(DEBOUNCE_MS)
        results = runCatching { tools.search(query) }.getOrDefault(emptyList())
    }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(LyricsToolsTags.SEARCH_SHEET),
    ) {
        Text(
            stringResource(R.string.lyrics_search_title),
            style = LumenTheme.typography.sectionTitle,
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(top = HEADER_TOP, bottom = HEADER_BOTTOM),
        )
        GlassTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.lyrics_search_placeholder),
            modifier = Modifier.fillMaxWidth().testTag(LyricsToolsTags.SEARCH_FIELD),
        )
        Spacer(Modifier.height(LIST_TOP))
        val current = results
        when {
            current == null -> {
                Text(
                    stringResource(R.string.lyrics_search_loading),
                    style = LumenTheme.typography.body,
                    color = LumenTheme.colors.textSecondary,
                )
            }

            current.isEmpty() -> {
                Text(
                    stringResource(R.string.lyrics_search_empty),
                    style = LumenTheme.typography.body,
                    color = LumenTheme.colors.textSecondary,
                    modifier = Modifier.testTag(LyricsToolsTags.SEARCH_EMPTY),
                )
            }

            else -> {
                LazyColumn(Modifier.heightIn(max = LIST_MAX)) {
                    items(current, key = { it.id }) { candidate -> CandidateRow(candidate) { onChosen(candidate) } }
                }
            }
        }
    }
}

@Composable
private fun CandidateRow(
    candidate: LyricsCandidate,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, role = Role.Button)
            .padding(horizontal = ROW_INSET, vertical = ROW_V)
            .testTag(LyricsToolsTags.result(candidate.id)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                candidate.title,
                style = LumenTheme.typography.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(candidate.artist, candidate.album?.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(ROW_GAP))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                stringResource(if (candidate.synced) R.string.lyrics_search_synced else R.string.lyrics_search_plain),
                style = LumenTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = if (candidate.synced) colors.eyebrow else colors.textSecondary,
            )
            if (candidate.durationMs > 0) {
                Text(formatDuration(candidate.durationMs), style = LumenTheme.typography.body, color = colors.textSecondary)
            }
        }
    }
}

private const val DEBOUNCE_MS = 350L
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val HEADER_TOP = 6.dp
private val HEADER_BOTTOM = 12.dp
private val OFFSET_GAP = 10.dp
private val ROW_INSET = 6.dp
private val ROW_V = 10.dp
private val ROW_GAP = 12.dp
private val CHIP_H = 14.dp
private val CHIP_V = 8.dp
private val LIST_TOP = 14.dp
private val LIST_MAX = 420.dp
