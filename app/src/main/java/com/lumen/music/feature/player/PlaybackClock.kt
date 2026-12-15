package com.lumen.music.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.lumen.music.core.designsystem.glass.SeekBar
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.playback.PlayerUiState

val LocalPlaybackClock = staticCompositionLocalOf<(() -> Long)?> { null }

@Composable
fun rememberPlaybackClock(state: PlayerUiState): () -> Long {
    val fixed = remember(state.positionMs) { { state.positionMs } }
    return LocalPlaybackClock.current ?: fixed
}

@Composable
fun PlaybackProgressBar(
    state: PlayerUiState,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val clock = rememberPlaybackClock(state)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .background(colors.trackInactive)
            .drawBehind {
                val played = size.copy(width = size.width * state.progressAt(clock()))
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - played.width else 0f
                if (played.width > 0f) drawRect(colors.progressGradient, Offset(start, 0f), played)
            },
    )
}

@Composable
fun PlaybackSeekBar(
    state: PlayerUiState,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock = rememberPlaybackClock(state)
    SeekBar(positionMs = clock(), durationMs = state.durationMs, onSeek = onSeek, modifier = modifier)
}
