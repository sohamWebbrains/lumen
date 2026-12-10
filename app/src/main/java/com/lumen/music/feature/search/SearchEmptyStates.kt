package com.lumen.music.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassOrb
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.domain.search.TopResult
import com.lumen.music.domain.search.TopSearchResults
import com.lumen.music.feature.genre.pageTitle
import com.lumen.music.feature.home.SectionRetry
import com.lumen.music.feature.shell.LocalBottomChromePadding

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoResults(
    empty: TopState.Empty,
    onSuggestion: (SearchSuggestion) -> Unit,
) {
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(resultsPadding())
            .padding(horizontal = dimens.screenPadding)
            .testTag(SearchTags.EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(ORB_TOP))
        GlassOrb(icon = LumenIcons.Search, modifier = Modifier.size(NO_RESULTS_ORB))
        Spacer(Modifier.height(ORB_GAP))
        GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.md, tone = GlassTone.Thin, shadow = false) {
            Column(
                Modifier.fillMaxWidth().padding(start = CARD_PADDING, end = CARD_PADDING, top = CARD_TOP, bottom = CARD_BOTTOM),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.search_no_results_title, empty.query),
                    style = LumenTheme.typography.sectionTitle.copy(fontSize = EMPTY_TITLE.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(CARD_GAP))
                Text(
                    stringResource(R.string.search_no_results_body),
                    style = LumenTheme.typography.body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (empty.suggestions.isNotEmpty()) {
            Spacer(Modifier.height(SUGGEST_TOP))
            EyebrowText(stringResource(R.string.search_try_searching), Modifier.fillMaxWidth())
            Spacer(Modifier.height(SUGGEST_GAP))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PILL_GAP),
                verticalArrangement = Arrangement.spacedBy(PILL_GAP),
            ) {
                empty.suggestions.forEach { suggestion ->
                    GlassPill(
                        label = suggestion.label(),
                        onClick = { onSuggestion(suggestion) },
                        modifier = Modifier.testTag(SearchTags.SUGGESTION),
                    )
                }
            }
        }
    }
}

@Composable
fun SearchSuggestion.label(): String =
    when (this) {
        is SearchSuggestion.Text -> value
        is SearchSuggestion.GenrePage -> genre.pageTitle()
        is SearchSuggestion.GenreName -> genre.title
    }

@Composable
internal fun OfflineResults() {
    EmptyState(
        icon = LumenIcons.WifiOff,
        title = stringResource(R.string.search_offline_title),
        body = stringResource(R.string.search_offline_body),
        modifier = Modifier.fillMaxWidth().padding(top = STATE_TOP).testTag(SearchTags.OFFLINE),
    )
}

@Composable
internal fun FailedResults(onRetry: () -> Unit) {
    EmptyState(
        icon = LumenIcons.CloudOff,
        title = stringResource(R.string.search_error_title),
        body = stringResource(R.string.search_error_body),
        actionLabel = stringResource(R.string.onboarding_retry),
        actionIcon = LumenIcons.Refresh,
        onAction = onRetry,
        modifier = Modifier.fillMaxWidth().padding(top = STATE_TOP).testTag(SearchTags.ERROR),
    )
}

private const val EMPTY_TITLE = 24
private val ORB_TOP = 8.dp
private val NO_RESULTS_ORB = 220.dp
private val ORB_GAP = 22.dp
private val CARD_PADDING = 24.dp
private val CARD_GAP = 22.dp
private val CARD_TOP = 28.dp
private val CARD_BOTTOM = 36.dp
private val SUGGEST_TOP = 32.dp
private val SUGGEST_GAP = 14.dp
private val PILL_GAP = 8.dp
private val STATE_TOP = 48.dp
