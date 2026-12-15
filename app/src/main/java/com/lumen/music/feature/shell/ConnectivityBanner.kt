package com.lumen.music.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.OfflineTags
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText

@Composable
fun ConnectivityBanner(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LumenTheme.motion
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.statusBarsPadding(),
        enter = slideInVertically(motion.bubble()) { -it * 2 } + fadeIn(),
        exit = slideOutVertically(motion.settle()) { -it * 2 } + fadeOut(),
    ) {
        val colors = LumenTheme.colors
        GlassSurface(
            modifier =
                Modifier
                    .padding(top = BANNER_TOP)
                    .height(BANNER_HEIGHT.withText())
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag(OfflineTags.BANNER),
            shape = LumenTheme.shapes.pill,
            tone = GlassTone.Regular,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.padding(horizontal = BANNER_PADDING),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BANNER_GAP),
            ) {
                Icon(LumenIcons.WifiOff, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(BANNER_ICON))
                Text(stringResource(R.string.offline_banner), style = LumenTheme.typography.caption, color = colors.textPrimary)
            }
        }
    }
}

@Composable
fun connectivityBannerInset(visible: Boolean): State<Dp> =
    animateDpAsState(if (visible) BANNER_TOP + BANNER_HEIGHT else 0.dp, LumenTheme.motion.settle(), label = "bannerInset")

private val BANNER_TOP = 4.dp
private val BANNER_HEIGHT = 26.dp
private val BANNER_PADDING = 14.dp
private val BANNER_GAP = 7.dp
private val BANNER_ICON = 14.dp
