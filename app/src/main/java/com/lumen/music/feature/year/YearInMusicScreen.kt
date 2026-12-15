package com.lumen.music.feature.year

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.feature.player.LocalPlayerSheets

@Composable
fun YearInMusicScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: YearInMusicViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheets = LocalPlayerSheets.current
    val context = LocalContext.current
    YearInMusicContent(
        state = state,
        onClose = onClose,
        onShare = {
            sheets?.shareCard(R.string.year_share_title, yearShareContent(state, context::getString)) { card -> YearCard(state, card) }
        },
        modifier = modifier,
    )
}

@Composable
fun YearInMusicContent(
    state: YearUiState,
    onClose: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: YearPage = YearPage.Minutes,
) {
    Box(modifier.fillMaxSize().testTag(YearTags.SCREEN)) {
        when {
            !state.loaded -> Column(Modifier.statusBarsPadding().padding(horizontal = YEAR_SIDE)) { TopBar(onClose) }
            state.isEmpty -> EmptyYear(onClose)
            else -> YearStory(state, onClose, onShare, initialPage)
        }
    }
}

@Composable
private fun EmptyYear(onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = YEAR_SIDE)) { TopBar(onClose) }
        EmptyState(
            icon = LumenIcons.GraphicEq,
            title = stringResource(R.string.year_empty_title),
            body = stringResource(R.string.year_empty_body),
            modifier = Modifier.align(Alignment.Center).testTag(YearTags.EMPTY),
        )
    }
}

@Composable
internal fun TopBar(onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
        LumenWordmark()
        Spacer(Modifier.weight(1f))
        GlassIconButton(
            icon = LumenIcons.Close,
            contentDescription = stringResource(R.string.cd_year_close),
            onClick = onClose,
            size = CLOSE,
            modifier = Modifier.testTag(YearTags.CLOSE),
        )
    }
}

private val BAR_HEIGHT = 62.dp
private val CLOSE = 32.dp
