package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.playback.PlayerUiState

@Composable
fun playingFromLabel(state: PlayerUiState): String {
    val context = state.context
    return when {
        state.currentQueued -> stringResource(R.string.player_playing_from_queue)
        context != null -> stringResource(R.string.player_playing_from, context.type)
        else -> stringResource(R.string.player_now_playing)
    }
}

@Composable
fun PlayerTopBar(
    eyebrow: String,
    title: String?,
    leadingIcon: ImageVector,
    leadingLabel: String,
    onLeading: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    centered: Boolean = true,
) {
    val colors = LumenTheme.colors
    Box(modifier.fillMaxWidth().height(TOP_BAR_HEIGHT.withText())) {
        GlassIconButton(
            leadingIcon,
            leadingLabel,
            onLeading,
            modifier = Modifier.align(Alignment.CenterStart).testTag(NowPlayingTags.COLLAPSE),
        )
        Column(
            Modifier
                .align(if (centered) Alignment.Center else Alignment.CenterStart)
                .padding(horizontal = TOP_TEXT_INSET),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            EyebrowText(eyebrow)
            if (title != null) {
                Spacer(Modifier.height(TOP_TITLE_GAP))
                Text(
                    title,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = TOP_TITLE_SIZE.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        GlassIconButton(
            LumenIcons.MoreHoriz,
            stringResource(R.string.cd_more_options),
            onMore,
            modifier = Modifier.align(Alignment.CenterEnd).testTag(NowPlayingTags.MORE),
        )
    }
}

private const val TOP_TITLE_SIZE = 17
private val TOP_BAR_HEIGHT = 56.dp
private val TOP_TEXT_INSET = 56.dp
private val TOP_TITLE_GAP = 4.dp
