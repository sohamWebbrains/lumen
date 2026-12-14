package com.lumen.music.datainspector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.SourceBadge
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.formatDuration
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.playback.PlayerUiState

@Composable
fun DataInspectorScreen(
    state: DataInspectorState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    player: PlayerUiState = PlayerUiState(),
    onPlayBackToBack: () -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onSkip: () -> Unit = {},
    onProbe: () -> Unit = {},
    onSourceSettings: () -> Unit = {},
) {
    val colors = LumenTheme.colors
    val type = LumenTheme.typography
    Box(modifier.fillMaxSize()) {
        LumenBackdrop(Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("dataInspector"),
            contentPadding =
                PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 16.dp,
                    bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                EyebrowText("Debug · Phase 3")
                Text("Data layer", style = type.bigTitle, color = colors.textPrimary)
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusLine("Network", if (state.online) "Online" else "Offline")
                        StatusLine("Fixture mode", if (state.fixtureMode) "On" else "Off")
                        StatusLine("Audius host", state.audiusHost ?: "-")
                        StatusLine("Liked · Playlists", "${state.likedCount} · ${state.playlistCount}")
                        StatusLine("Recently played · Following", "${state.recentCount} · ${state.followCount}")
                    }
                }
            }
            item {
                BubbleButton(
                    text = if (state.loading) "Loading…" else "Refresh",
                    onClick = onRefresh,
                    enabled = !state.loading,
                    tone = GlassTone.Accent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "probes") {
                GlassSectionHeader("Source health")
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (state.probes.isEmpty()) {
                            Text("Not probed yet", style = type.body, color = colors.textSecondary)
                        }
                        state.probes.forEach { probe ->
                            StatusLine(
                                probe.source.displayName + if (probe.enabled) "" else " (off)",
                                if (probe.ok) "OK · ${probe.results} results · ${probe.millis} ms" else "Failed · ${probe.message}",
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                BubbleButton(
                    text = if (state.probing) "Probing…" else "Probe sources",
                    onClick = onProbe,
                    enabled = !state.probing,
                    tone = GlassTone.Regular,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                BubbleButton(
                    text = "Source settings",
                    onClick = onSourceSettings,
                    tone = GlassTone.Regular,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                PlayerCard(
                    player = player,
                    canPlay = state.backToBackTracks.size == 2,
                    lastEvent = state.lastPlaybackEvent,
                    onPlayBackToBack = onPlayBackToBack,
                    onTogglePlay = onTogglePlay,
                    onSkip = onSkip,
                )
            }
            state.sections.forEach { section ->
                item(key = "header-${section.source}") {
                    GlassSectionHeader("${section.source.displayName} trending")
                }
                if (section.error != null) {
                    item(key = "error-${section.source}") {
                        Text("Failed: ${section.error}", style = type.body, color = colors.danger)
                    }
                }
                items(section.tracks, key = { "${section.source}-${it.key}" }) { track ->
                    GlassRow(
                        title = track.title,
                        subtitle = listOfNotNull(track.artist.name, track.genre).joinToString(" · "),
                        trailing = {
                            Text(formatDuration(track.durationMs), style = type.caption, color = colors.textSecondary)
                            Spacer(Modifier.width(8.dp))
                            SourceBadge(track.source)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerCard(
    player: PlayerUiState,
    canPlay: Boolean,
    lastEvent: String?,
    onPlayBackToBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LumenTheme.colors
    val current = player.current
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EyebrowText("Playback · Phase 4")
            Text(
                text = current?.let { "${it.title} · ${it.artist.name}" } ?: "Nothing playing",
                style = LumenTheme.typography.rowTitle,
                color = colors.textPrimary,
            )
            val status =
                when {
                    player.isBuffering -> "Buffering"
                    player.isPlaying -> "Playing"
                    current != null -> "Paused"
                    else -> "Idle"
                }
            StatusLine(
                status,
                "${formatDuration(player.positionMs)} / ${formatDuration(player.durationMs)} · " +
                    "${player.currentIndex + 1}/${player.queue.size}",
            )
            current?.let { StatusLine("Source", it.source.displayName) }
            player.contextLabel?.let { StatusLine("Context", it) }
            lastEvent?.let { Text(it, style = LumenTheme.typography.caption, color = colors.danger) }
            BubbleButton(
                text = "Play Audius → Jamendo",
                onClick = onPlayBackToBack,
                enabled = canPlay,
                tone = GlassTone.Accent,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BubbleButton(
                    text = if (player.isPlaying) "Pause" else "Play",
                    onClick = onTogglePlay,
                    enabled = current != null,
                    tone = GlassTone.Regular,
                    modifier = Modifier.weight(1f),
                )
                BubbleButton(
                    text = "Next",
                    onClick = onSkip,
                    enabled = player.hasNext,
                    tone = GlassTone.Regular,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatusLine(
    label: String,
    value: String,
) {
    val colors = LumenTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = LumenTheme.typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = LumenTheme.typography.body, color = colors.textPrimary)
    }
}
