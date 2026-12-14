package com.lumen.music.feature.downloads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ProgressRing
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.feature.library.showConfirm

class DownloadPrompts(
    val started: (waiting: Boolean) -> Unit,
    val removed: () -> Unit,
    val confirmRemove: (title: String, onConfirm: () -> Unit) -> Unit,
)

@Composable
fun rememberDownloadPrompts(): DownloadPrompts {
    val overlays = LocalOverlayController.current
    val resources = LocalResources.current
    val download = LumenIcons.Download
    val delete = LumenIcons.Delete
    val removed = { overlays.showToast(resources.getString(R.string.downloads_removed), delete) }
    return DownloadPrompts(
        started = { waiting ->
            overlays.showToast(
                resources.getString(if (waiting) R.string.downloads_started_waiting else R.string.downloads_started),
                download,
            )
        },
        removed = removed,
        confirmRemove = { title, onConfirm ->
            overlays.showConfirm(
                resources.getString(R.string.downloads_remove_title, title),
                resources.getString(R.string.downloads_remove_body),
                resources.getString(R.string.downloads_remove),
                resources.getString(R.string.action_cancel),
            ) {
                onConfirm()
                removed()
            }
        },
    )
}

class DownloadTap(
    val start: () -> Unit,
    val pause: () -> Unit,
    val resume: () -> Unit,
    val remove: () -> Unit,
) {
    fun on(summary: DownloadSummary) =
        when (summary.phase) {
            DownloadPhase.None -> start()
            DownloadPhase.Waiting, DownloadPhase.Downloading -> pause()
            DownloadPhase.Paused, DownloadPhase.Failed -> resume()
            DownloadPhase.Complete -> remove()
        }
}

@Composable
fun DownloadRing(
    summary: DownloadSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = RING,
    touch: Dp = RING_TOUCH,
) {
    val colors = LumenTheme.colors
    val label = downloadLabel(summary)
    val failed = summary.phase == DownloadPhase.Failed
    Box(
        modifier
            .size(touch)
            .bubblyClickable(onClick = onClick, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        ProgressRing(
            progress = if (summary.phase == DownloadPhase.Complete) 1f else summary.progress,
            stroke = RING_STROKE,
            color = if (failed) colors.danger else colors.accentGlow,
            modifier = Modifier.size(size),
        ) {
            Icon(
                ringIcon(summary.phase),
                contentDescription = null,
                tint = if (failed) colors.danger else colors.accentGlow,
                modifier = Modifier.size(size * ICON_SCALE),
            )
        }
    }
}

@Composable
fun DownloadButton(
    summary: DownloadSummary,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LumenTheme.colors
    val label = downloadLabel(summary)
    if (!summary.exists) {
        GlassIconButton(LumenIcons.Download, label, onClick, modifier, size = size, enabled = enabled)
        return
    }
    val busy = summary.phase != DownloadPhase.Complete
    val tint =
        when (summary.phase) {
            DownloadPhase.Failed -> colors.danger
            else -> colors.accentGlow
        }
    GlassSurface(
        modifier =
            modifier
                .size(size)
                .bubblyClickable(onClick = onClick, enabled = enabled, onClickLabel = label)
                .semantics { contentDescription = label },
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        contentAlignment = Alignment.Center,
    ) {
        val icon = ringIcon(summary.phase)
        if (busy) {
            ProgressRing(summary.progress, BUTTON_STROKE, Modifier.size(size), color = tint) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * BUTTON_ICON_SCALE))
            }
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * BUTTON_ICON_SCALE))
        }
    }
}

@Composable
private fun ringIcon(phase: DownloadPhase): ImageVector =
    when (phase) {
        DownloadPhase.Complete -> LumenIcons.Check
        DownloadPhase.Paused -> LumenIcons.PauseFilled
        DownloadPhase.Failed -> LumenIcons.Refresh
        DownloadPhase.None, DownloadPhase.Waiting, DownloadPhase.Downloading -> LumenIcons.ExpandMore
    }

@Composable
fun downloadLabel(summary: DownloadSummary): String =
    when (summary.phase) {
        DownloadPhase.None -> stringResource(R.string.cd_download)
        DownloadPhase.Waiting, DownloadPhase.Downloading -> stringResource(R.string.cd_download_pause, summary.percent)
        DownloadPhase.Paused -> stringResource(R.string.cd_download_resume, summary.percent)
        DownloadPhase.Failed -> stringResource(R.string.cd_download_retry)
        DownloadPhase.Complete -> stringResource(R.string.cd_download_done)
    }

@Composable
fun downloadStatusText(
    summary: DownloadSummary,
    wifiOnly: Boolean,
): String =
    when (summary.phase) {
        DownloadPhase.None, DownloadPhase.Complete -> {
            stringResource(R.string.downloads_available)
        }

        DownloadPhase.Downloading -> {
            stringResource(R.string.downloads_downloading, summary.percent)
        }

        DownloadPhase.Paused -> {
            stringResource(R.string.downloads_paused, summary.percent)
        }

        DownloadPhase.Waiting -> {
            stringResource(if (wifiOnly) R.string.downloads_waiting_wifi else R.string.downloads_waiting_network)
        }

        DownloadPhase.Failed -> {
            if (summary.total > 1) {
                pluralStringResource(R.plurals.downloads_failed_some, summary.failed, summary.failed)
            } else {
                stringResource(R.string.downloads_failed_retry)
            }
        }
    }

private const val ICON_SCALE = 0.62f
private const val BUTTON_ICON_SCALE = 0.56f
private val RING = 24.dp
private val RING_TOUCH = 44.dp
private val RING_STROKE = 2.2.dp
private val BUTTON_STROKE = 2.dp
