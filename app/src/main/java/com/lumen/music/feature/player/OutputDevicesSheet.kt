package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.playback.OutputDevice
import com.lumen.music.playback.OutputKind
import com.lumen.music.playback.OutputState
import kotlin.math.roundToInt

@Composable
fun OutputDevicesSheet(
    state: OutputState,
    onSelect: (OutputDevice) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMoreDevices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    var dragVolume by remember { mutableStateOf<Float?>(null) }
    val volume = dragVolume ?: state.volume
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(OutputTags.SHEET),
    ) {
        Text(
            stringResource(R.string.output_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
        Spacer(Modifier.height(LIST_TOP))
        Column(verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
            state.devices.forEach { device -> DeviceRow(device, onClick = { onSelect(device) }) }
        }
        Text(
            stringResource(R.string.output_more),
            style = LumenTheme.typography.bodyStrong,
            color = colors.eyebrow,
            modifier =
                Modifier
                    .padding(top = MORE_TOP)
                    .bubblyClickable(onClick = onMoreDevices, depth = BubbleDepth.Subtle)
                    .padding(vertical = MORE_PADDING, horizontal = MORE_INSET)
                    .testTag(OutputTags.MORE),
        )
        Row(Modifier.fillMaxWidth().padding(top = VOLUME_TOP, start = LABEL_INSET, end = LABEL_INSET)) {
            EyebrowText(stringResource(R.string.output_volume), Modifier.weight(1f))
            Text(
                stringResource(R.string.output_volume_value, (volume * PERCENT).roundToInt()),
                style = LumenTheme.typography.body.copy(fontSize = PERCENT_SIZE.sp),
                color = colors.textPrimary,
            )
        }
        Spacer(Modifier.height(SLIDER_TOP))
        GlassSurface(Modifier.fillMaxWidth().height(SLIDER_HEIGHT), shape = LumenTheme.shapes.pill, tone = GlassTone.Thin) {
            val volumeLabel = stringResource(R.string.cd_volume)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = SLIDER_PADDING).align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LumenIcons.VolumeUp, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(VOLUME_ICON))
                Spacer(Modifier.width(SLIDER_GAP))
                JellySlider(
                    value = volume,
                    onValueChange = {
                        dragVolume = it
                        onVolumeChange(it)
                    },
                    onValueChangeFinished = { dragVolume = null },
                    modifier = Modifier.weight(1f).semantics { contentDescription = volumeLabel }.testTag(OutputTags.VOLUME),
                )
            }
        }
    }
}

@Composable
private fun DeviceRow(
    device: OutputDevice,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    val active = device.active
    val textColor = if (active) colors.onAccent else colors.textPrimary
    GlassSurface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT.withText())
                .semantics { selected = active }
                .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, role = Role.RadioButton)
                .testTag(OutputTags.device(device.id)),
        shape = LumenTheme.shapes.lg,
        tone = if (active) GlassTone.Accent else GlassTone.Thin,
        shadow = active,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ROW_PADDING).align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassSurface(Modifier.size(ICON_BUBBLE), shape = LumenTheme.shapes.circle, tone = GlassTone.Thin, shadow = false) {
                Icon(
                    deviceIcon(device.kind),
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(ICON).align(Alignment.Center),
                )
            }
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    device.name,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = NAME_SIZE.sp, fontWeight = FontWeight.SemiBold),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(SUBTITLE_GAP))
                Text(
                    deviceSubtitle(device),
                    style = LumenTheme.typography.body.copy(fontSize = SUBTITLE_SIZE.sp),
                    color = if (active) colors.onAccent.copy(alpha = SUBTITLE_ALPHA) else colors.textSecondary,
                    maxLines = 1,
                )
            }
            if (active) {
                Box(Modifier.size(CHECK_BOX), contentAlignment = Alignment.Center) {
                    Icon(LumenIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(CHECK))
                }
            }
        }
    }
}

@Composable
fun deviceIcon(kind: OutputKind): ImageVector =
    when (kind) {
        OutputKind.Phone -> LumenIcons.Smartphone
        OutputKind.Bluetooth -> LumenIcons.Headphones
        OutputKind.Wired -> LumenIcons.Headphones
        OutputKind.Usb -> LumenIcons.Speaker
    }

@Composable
private fun deviceSubtitle(device: OutputDevice): String =
    when {
        device.active -> stringResource(R.string.output_active)
        device.kind == OutputKind.Bluetooth -> stringResource(R.string.output_bluetooth)
        device.kind == OutputKind.Wired -> stringResource(R.string.output_wired)
        device.kind == OutputKind.Usb -> stringResource(R.string.output_usb)
        else -> stringResource(R.string.output_this_phone)
    }

private const val TITLE_SIZE = 28
private const val NAME_SIZE = 18
private const val SUBTITLE_SIZE = 14
private const val PERCENT_SIZE = 15
private const val SUBTITLE_ALPHA = 0.78f
private const val PERCENT = 100
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val TITLE_TOP = 6.dp
private val LIST_TOP = 26.dp
private val ROW_GAP = 16.dp
private val ROW_HEIGHT = 70.dp
private val ROW_PADDING = 14.dp
private val ICON_BUBBLE = 42.dp
private val ICON = 22.dp
private val ICON_GAP = 14.dp
private val SUBTITLE_GAP = 2.dp
private val CHECK_BOX = 36.dp
private val CHECK = 22.dp
private val MORE_TOP = 10.dp
private val MORE_PADDING = 10.dp
private val MORE_INSET = 4.dp
private val VOLUME_TOP = 18.dp
private val LABEL_INSET = 2.dp
private val SLIDER_TOP = 18.dp
private val SLIDER_HEIGHT = 56.dp
private val SLIDER_PADDING = 18.dp
private val SLIDER_GAP = 14.dp
private val VOLUME_ICON = 22.dp
