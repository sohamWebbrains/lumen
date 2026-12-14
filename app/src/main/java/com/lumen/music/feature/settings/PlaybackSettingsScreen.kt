package com.lumen.music.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.data.local.prefs.UserPreferences
import kotlin.math.roundToInt

object PlaybackSettingsTags {
    const val SCREEN = "playback_settings"
    const val CROSSFADE = "playback_settings_crossfade"
    const val CROSSFADE_SECONDS = "playback_settings_crossfade_seconds"
    const val GAPLESS = "playback_settings_gapless"
    const val NORMALIZE = "playback_settings_normalize"
    const val AUTOPLAY = "playback_settings_autoplay"
    const val LYRICS = "playback_settings_lyrics"
    const val MONO = "playback_settings_mono"
}

data class PlaybackSettingsActions(
    val onBack: () -> Unit = {},
    val onCrossfade: (Boolean) -> Unit = {},
    val onCrossfadeSeconds: (Int) -> Unit = {},
    val onGapless: (Boolean) -> Unit = {},
    val onNormalize: (Boolean) -> Unit = {},
    val onAutoplay: (Boolean) -> Unit = {},
    val onLyrics: (Boolean) -> Unit = {},
    val onMono: (Boolean) -> Unit = {},
)

@Composable
fun PlaybackSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaybackSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlaybackSettingsContent(
        state = state,
        actions =
            PlaybackSettingsActions(
                onBack = onBack,
                onCrossfade = viewModel::setCrossfade,
                onCrossfadeSeconds = viewModel::setCrossfadeSeconds,
                onGapless = viewModel::setGapless,
                onNormalize = viewModel::setNormalize,
                onAutoplay = viewModel::setAutoplay,
                onLyrics = viewModel::setLyrics,
                onMono = viewModel::setMono,
            ),
        modifier = modifier,
    )
}

@Composable
fun PlaybackSettingsContent(
    state: PlaybackSettingsState,
    actions: PlaybackSettingsActions,
    modifier: Modifier = Modifier,
) {
    SettingsPage(
        eyebrow = stringResource(R.string.playback_eyebrow),
        title = stringResource(R.string.playback_title),
        onBack = actions.onBack,
        modifier = modifier.testTag(PlaybackSettingsTags.SCREEN),
    ) {
        CrossfadeCard(state, actions)
        Spacer(Modifier.height(FIRST_GAP))
        PlaybackToggle(
            stringResource(R.string.playback_gapless),
            stringResource(R.string.playback_gapless_body),
            state.gapless,
            actions.onGapless,
            PlaybackSettingsTags.GAPLESS,
        )
        if (state.normalizeSupported) {
            PlaybackToggle(
                stringResource(R.string.playback_normalize),
                stringResource(R.string.playback_normalize_body),
                state.normalize,
                actions.onNormalize,
                PlaybackSettingsTags.NORMALIZE,
            )
        }
        PlaybackToggle(
            stringResource(R.string.playback_autoplay),
            stringResource(R.string.playback_autoplay_body),
            state.autoplay,
            actions.onAutoplay,
            PlaybackSettingsTags.AUTOPLAY,
        )
        PlaybackToggle(
            stringResource(R.string.playback_lyrics),
            stringResource(R.string.playback_lyrics_body),
            state.lyrics,
            actions.onLyrics,
            PlaybackSettingsTags.LYRICS,
        )
        PlaybackToggle(
            stringResource(R.string.playback_mono),
            stringResource(R.string.playback_mono_body),
            state.mono,
            actions.onMono,
            PlaybackSettingsTags.MONO,
        )
    }
}

@Composable
private fun CrossfadeCard(
    state: PlaybackSettingsState,
    actions: PlaybackSettingsActions,
) {
    val colors = LumenTheme.colors
    val label = stringResource(R.string.playback_crossfade)
    val selected = stringResource(R.string.playback_seconds, state.crossfadeSeconds)
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(LumenIcons.Shuffle, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(ICON))
                Spacer(Modifier.width(ICON_GAP))
                ToggleTitle(label, Modifier.weight(1f))
                GlassSwitch(
                    state.crossfade,
                    actions.onCrossfade,
                    Modifier.testTag(PlaybackSettingsTags.CROSSFADE).semantics { contentDescription = label },
                )
            }
            ToggleBody(stringResource(R.string.playback_crossfade_body))
            JellySlider(
                value = state.crossfadeSeconds.toFloat(),
                onValueChange = { actions.onCrossfadeSeconds(it.roundToInt()) },
                valueRange = CrossfadeRange,
                steps = CROSSFADE_STEPS,
                enabled = state.crossfade,
                modifier =
                    Modifier
                        .padding(top = SLIDER_TOP)
                        .testTag(PlaybackSettingsTags.CROSSFADE_SECONDS)
                        .semantics {
                            contentDescription = label
                            stateDescription = selected
                        },
            )
            Box(Modifier.fillMaxWidth()) {
                SecondsLabel(
                    stringResource(R.string.playback_seconds, UserPreferences.MIN_CROSSFADE_SECONDS),
                    Modifier.align(Alignment.CenterStart),
                )
                Text(
                    selected,
                    style = LumenTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = if (state.crossfade) colors.eyebrow else colors.textSecondary,
                    modifier = Modifier.align(Alignment.Center),
                )
                SecondsLabel(
                    stringResource(R.string.playback_seconds, UserPreferences.MAX_CROSSFADE_SECONDS),
                    Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
private fun SecondsLabel(
    text: String,
    modifier: Modifier,
) {
    Text(text, style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary, modifier = modifier)
}

@Composable
private fun PlaybackToggle(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    GlassSurface(
        Modifier.padding(bottom = CARD_GAP).fillMaxWidth(),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
    ) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToggleTitle(title, Modifier.weight(1f))
                GlassSwitch(checked, onCheckedChange, Modifier.testTag(tag).semantics { contentDescription = title })
            }
            ToggleBody(body)
        }
    }
}

@Composable
private fun ToggleTitle(
    text: String,
    modifier: Modifier,
) {
    Text(
        text,
        style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
        color = LumenTheme.colors.textPrimary,
        modifier = modifier,
    )
}

@Composable
private fun ToggleBody(text: String) {
    Text(
        text,
        style = LumenTheme.typography.caption,
        color = LumenTheme.colors.textSecondary,
        modifier = Modifier.padding(top = BODY_TOP),
    )
}

private val CrossfadeRange = UserPreferences.MIN_CROSSFADE_SECONDS.toFloat()..UserPreferences.MAX_CROSSFADE_SECONDS.toFloat()
private const val CROSSFADE_STEPS = UserPreferences.MAX_CROSSFADE_SECONDS - UserPreferences.MIN_CROSSFADE_SECONDS - 1
private val CARD_PADDING = 17.dp
private val FIRST_GAP = 28.dp
private val CARD_GAP = 14.dp
private val ICON = 20.dp
private val ICON_GAP = 12.dp
private val BODY_TOP = 6.dp
private val SLIDER_TOP = 8.dp
