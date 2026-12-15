package com.lumen.music.feature.equalizer

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.glass.ToneKnob
import com.lumen.music.core.designsystem.glass.VerticalJellySlider
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.audio.EqPreset
import com.lumen.music.feature.settings.SettingsPage
import com.lumen.music.feature.settings.SettingsSection

object EqualizerTags {
    const val SCREEN = "equalizer"
    const val ENABLED = "equalizer_enabled"
    const val BASS = "equalizer_bass"
    const val TREBLE = "equalizer_treble"

    fun band(index: Int) = "equalizer_band_$index"

    fun preset(preset: EqPreset) = "equalizer_preset_${preset.name}"
}

data class EqualizerActions(
    val onBack: () -> Unit = {},
    val onEnabled: (Boolean) -> Unit = {},
    val onPreset: (EqPreset) -> Unit = {},
    val onBand: (Int, Float) -> Unit = { _, _ -> },
    val onBass: (Float) -> Unit = {},
    val onTreble: (Float) -> Unit = {},
)

@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EqualizerContent(
        state = state,
        actions =
            EqualizerActions(
                onBack = onBack,
                onEnabled = viewModel::setEnabled,
                onPreset = viewModel::selectPreset,
                onBand = viewModel::setBand,
                onBass = viewModel::setBass,
                onTreble = viewModel::setTreble,
            ),
        modifier = modifier,
    )
}

@Composable
fun EqualizerContent(
    state: EqualizerState,
    actions: EqualizerActions,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.equalizer_title)
    val strength by animateFloatAsState(if (state.enabled) 1f else OFF_ALPHA, LumenTheme.motion.settle(), label = "equalizerStrength")
    SettingsPage(
        eyebrow = stringResource(R.string.equalizer_eyebrow),
        title = title,
        onBack = actions.onBack,
        modifier = modifier.testTag(EqualizerTags.SCREEN),
        trailing = {
            GlassSwitch(
                state.enabled,
                actions.onEnabled,
                Modifier.testTag(EqualizerTags.ENABLED).semantics { contentDescription = title },
            )
        },
    ) {
        ResponseCard(state, actions.onBand, strength)
        SettingsSection(stringResource(R.string.equalizer_presets))
        Column(verticalArrangement = Arrangement.spacedBy(CHIP_ROW_GAP)) {
            PresetRows.forEach { row ->
                PresetRow(row.filter { it != EqPreset.Custom || it == state.preset }, state.preset, actions.onPreset)
            }
        }
        SettingsSection(stringResource(R.string.equalizer_tone))
        Row(horizontalArrangement = Arrangement.spacedBy(TONE_GAP)) {
            ToneCard(
                stringResource(R.string.equalizer_bass),
                state.bassDb,
                actions.onBass,
                strength,
                EqualizerTags.BASS,
                Modifier.weight(1f),
            )
            ToneCard(
                stringResource(R.string.equalizer_treble),
                state.trebleDb,
                actions.onTreble,
                strength,
                EqualizerTags.TREBLE,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PresetRow(
    presets: List<EqPreset>,
    selected: EqPreset,
    onPreset: (EqPreset) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CHIP_GAP), verticalArrangement = Arrangement.spacedBy(CHIP_ROW_GAP)) {
        presets.forEach { preset ->
            GlassChip(
                label = stringResource(preset.label),
                selected = preset == selected,
                onSelectedChange = { onPreset(preset) },
                showCheck = false,
                chipSize = GlassChipSize.Compact,
                modifier = Modifier.testTag(EqualizerTags.preset(preset)),
            )
        }
    }
}

@Composable
private fun ResponseCard(
    state: EqualizerState,
    onBand: (Int, Float) -> Unit,
    strength: Float,
) {
    val colors = LumenTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EyebrowText(stringResource(R.string.equalizer_response), Modifier.weight(1f))
                Text(stringResource(R.string.equalizer_db), style = LumenTheme.typography.caption, color = colors.textSecondary)
            }
            ResponsePlot(state.bands, Modifier.padding(top = CURVE_TOP).alpha(strength))
            Row(Modifier.padding(top = BANDS_TOP, start = ResponsePlotGutter.withText()).alpha(strength)) {
                EqMath.BandFrequencies.forEachIndexed { index, hertz ->
                    val gain = state.bands[index]
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        VerticalJellySlider(
                            value = gain,
                            onValueChange = { onBand(index, it) },
                            label = stringResource(R.string.equalizer_band, hertz.toString()),
                            valueText = stringResource(R.string.equalizer_gain, formatGain(gain)),
                            valueRange = BandRange,
                            steps = BAND_STEPS,
                            modifier = Modifier.fillMaxWidth().height(BANDS_HEIGHT).testTag(EqualizerTags.band(index)),
                        )
                        Text(
                            formatHertz(hertz),
                            style = LumenTheme.typography.captionSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = BAND_LABEL_TOP).clearAndSetSemantics {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToneCard(
    label: String,
    gain: Float,
    onGain: (Float) -> Unit,
    strength: Float,
    tag: String,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    val valueText = stringResource(R.string.equalizer_gain, formatGain(gain))
    GlassSurface(modifier, shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.fillMaxWidth().padding(TONE_PADDING), horizontalAlignment = Alignment.CenterHorizontally) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(valueText, style = LumenTheme.typography.caption, color = colors.eyebrow)
            }
            Spacer(Modifier.height(KNOB_TOP))
            ToneKnob(
                value = gain,
                onValueChange = onGain,
                label = label,
                valueText = valueText,
                valueRange = ToneRange,
                steps = TONE_STEPS,
                modifier = Modifier.alpha(strength).testTag(tag),
            )
            Spacer(Modifier.height(KNOB_BOTTOM))
        }
    }
}

@get:StringRes
private val EqPreset.label: Int
    get() =
        when (this) {
            EqPreset.Flat -> R.string.equalizer_preset_flat
            EqPreset.BassBoost -> R.string.equalizer_preset_bass_boost
            EqPreset.Vocal -> R.string.equalizer_preset_vocal
            EqPreset.Acoustic -> R.string.equalizer_preset_acoustic
            EqPreset.Electronic -> R.string.equalizer_preset_electronic
            EqPreset.Night -> R.string.equalizer_preset_night
            EqPreset.Custom -> R.string.equalizer_preset_custom
        }

private val BandRange = -EqMath.BAND_LIMIT_DB..EqMath.BAND_LIMIT_DB
private val ToneRange = -EqMath.TONE_LIMIT_DB..EqMath.TONE_LIMIT_DB
private const val BAND_STEPS = (EqMath.BAND_LIMIT_DB * 2 / EqMath.BAND_STEP_DB).toInt() - 1
private const val TONE_STEPS = (EqMath.TONE_LIMIT_DB * 2).toInt() - 1
private val PresetRows = EqPreset.entries.chunked(3).let { (first, second, last) -> listOf(first, second + last) }
private const val OFF_ALPHA = 0.5f
private val CARD_PADDING = 17.dp
private val CURVE_TOP = 14.dp
private val BANDS_TOP = 6.dp
private val BANDS_HEIGHT = 84.dp
private val BAND_LABEL_TOP = 6.dp
private val CHIP_GAP = 8.dp
private val CHIP_ROW_GAP = 12.dp
private val TONE_GAP = 10.dp
private val TONE_PADDING = 14.dp
private val KNOB_TOP = 12.dp
private val KNOB_BOTTOM = 10.dp
