package com.lumen.music.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun PendingScreen(
    icon: ImageVector,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = LocalBottomChromePadding.current)
            .testTag(LumenRootTags.PENDING),
    ) {
        GlassIconButton(
            icon = LumenIcons.ChevronLeft,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            modifier = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding, vertical = BACK_TOP),
        )
        EmptyState(
            icon = icon,
            title = title,
            body = stringResource(R.string.pending_body),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

private val BACK_TOP = 12.dp
