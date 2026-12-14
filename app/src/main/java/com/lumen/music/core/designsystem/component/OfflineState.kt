package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons

val LocalOpenDownloads = staticCompositionLocalOf<() -> Unit> { {} }

object OfflineTags {
    const val STATE = "offline_state"
    const val GO_TO_DOWNLOADS = "offline_go_to_downloads"
    const val BANNER = "offline_banner"
}

@Composable
fun OfflineState(
    modifier: Modifier = Modifier,
    body: String = stringResource(R.string.offline_body),
) {
    EmptyState(
        icon = LumenIcons.CloudOff,
        title = stringResource(R.string.offline_title),
        body = body,
        actionLabel = stringResource(R.string.offline_go_to_downloads),
        actionIcon = LumenIcons.Download,
        onAction = LocalOpenDownloads.current,
        orb = { OfflineCloudOrb(Modifier.size(ORB)) },
        modifier = modifier.testTag(OfflineTags.STATE),
        actionModifier = Modifier.testTag(OfflineTags.GO_TO_DOWNLOADS),
    )
}

private val ORB = 212.dp
