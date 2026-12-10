package com.lumen.music.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.glass.GlassNavBar
import com.lumen.music.core.designsystem.glass.NavBarItem
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenDimens
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState

val LocalBottomChromePadding = compositionLocalOf { 0.dp }

fun bottomChromeHeight(
    mode: ChromeMode,
    hasTrack: Boolean,
    dimens: LumenDimens,
    navigationInset: Dp,
): Dp {
    val miniPlayer = if (hasTrack && mode != ChromeMode.None) dimens.miniPlayerHeight + dimens.miniPlayerGap else 0.dp
    return when (mode) {
        ChromeMode.None -> 0.dp
        ChromeMode.MiniPlayerOnly -> miniPlayer + dimens.navBarBottomMargin + navigationInset
        ChromeMode.Full -> miniPlayer + dimens.navBarHeight + dimens.navBarBottomMargin + navigationInset
    }
}

@Composable
fun rememberBottomChromePadding(
    mode: ChromeMode,
    hasTrack: Boolean,
): Dp {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return bottomChromeHeight(mode, hasTrack, LumenTheme.dimens, inset)
}

@Composable
fun BottomChrome(
    mode: ChromeMode,
    player: PlayerUiState,
    actions: PlayerActions,
    selectedTab: TopLevelDestination?,
    onTabSelected: (TopLevelDestination) -> Unit,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val motion = LumenTheme.motion
    val showMini = mode != ChromeMode.None && player.current != null
    val showNav = mode == ChromeMode.Full
    val items = navBarItems()
    Column(modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showMini,
            enter = slideInVertically(motion.bubble()) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            Column {
                MiniPlayer(state = player, actions = actions, onExpand = onExpandPlayer)
                Spacer(Modifier.height(dimens.miniPlayerGap))
            }
        }
        AnimatedVisibility(
            visible = showNav,
            enter = expandVertically(motion.settle()) + fadeIn(),
            exit = shrinkVertically(motion.settle()) + fadeOut(),
        ) {
            GlassNavBar(
                items = items,
                selectedIndex = selectedTab?.ordinal ?: 0,
                onSelect = { index -> onTabSelected(TopLevelDestination.entries[index]) },
                modifier = Modifier.testTag(LumenRootTags.NAV_BAR),
            )
        }
        AnimatedVisibility(
            visible = showMini && !showNav,
            enter = expandVertically(motion.settle()),
            exit = shrinkVertically(motion.settle()),
        ) {
            Spacer(Modifier.navigationBarsPadding().height(dimens.navBarBottomMargin))
        }
    }
}

@Composable
private fun navBarItems(): List<NavBarItem> =
    TopLevelDestination.entries.map { tab ->
        val label = stringResource(tab.label)
        when (tab) {
            TopLevelDestination.Home -> NavBarItem(label, LumenIcons.Home, LumenIcons.HomeFilled)
            TopLevelDestination.Search -> NavBarItem(label, LumenIcons.Search, LumenIcons.SearchFilled)
            TopLevelDestination.Library -> NavBarItem(label, LumenIcons.Library, LumenIcons.LibraryFilled)
            TopLevelDestination.Profile -> NavBarItem(label, LumenIcons.Person, LumenIcons.PersonFilled)
        }
    }
