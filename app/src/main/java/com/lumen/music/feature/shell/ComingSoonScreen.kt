package com.lumen.music.feature.shell

import androidx.annotation.StringRes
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
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EmptyState

@Composable
fun ComingSoonScreen(
    icon: ImageVector,
    @StringRes title: Int,
    @StringRes body: Int,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = LocalBottomChromePadding.current)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = icon,
            title = stringResource(title),
            body = stringResource(R.string.interim_coming_title) + ". " + stringResource(body),
        )
    }
}
