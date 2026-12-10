package com.lumen.music.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.backdrop.rememberArtworkPalette
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.LumenNavHost
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.navigation.chromeMode
import com.lumen.music.navigation.navigateToTab
import com.lumen.music.navigation.topLevelDestination
import com.lumen.music.playback.PlaybackEvent
import com.lumen.music.playback.PlayerUiState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow

@Composable
fun LumenApp(
    startupViewModel: AppStartupViewModel = hiltViewModel(),
    playerViewModel: MiniPlayerViewModel = hiltViewModel(),
) {
    val startup by startupViewModel.state.collectAsStateWithLifecycle()
    val preferences by startupViewModel.preferences.collectAsStateWithLifecycle()
    val player by playerViewModel.state.collectAsStateWithLifecycle()
    var bloomDone by rememberSaveable { mutableStateOf(false) }
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val ready = startup as? StartupState.Ready
    val palette = rememberArtworkPalette(player.current?.artwork?.thumbnail)
    val overlayController = remember { OverlayController() }
    LumenTheme(
        themeMode = preferences.themeMode,
        glassIntensity = preferences.glassIntensity,
        dynamicColor = preferences.dynamicColor,
        reduceMotion = preferences.reduceMotion,
        artworkPalette = palette,
    ) {
        PlaybackEventToasts(playerViewModel.events, overlayController)
        LumenShell(
            chromeMode = if (ready != null) destination.chromeMode() else ChromeMode.None,
            player = player,
            actions = playerViewModel.actions,
            selectedTab = destination.topLevelDestination(),
            onTabSelected = navController::navigateToTab,
            playerExpanded = playerExpanded,
            onPlayerExpandedChange = { playerExpanded = it },
            showSplash = ready == null || !bloomDone,
            onSplashBloomFinished = { bloomDone = true },
            overlayController = overlayController,
        ) {
            if (ready != null) LumenNavHost(navController, ready.destination)
        }
    }
}

@Composable
fun LumenShell(
    chromeMode: ChromeMode,
    player: PlayerUiState,
    actions: PlayerActions,
    selectedTab: TopLevelDestination?,
    onTabSelected: (TopLevelDestination) -> Unit,
    playerExpanded: Boolean,
    onPlayerExpandedChange: (Boolean) -> Unit,
    showSplash: Boolean,
    onSplashBloomFinished: () -> Unit,
    modifier: Modifier = Modifier,
    overlayController: OverlayController = remember { OverlayController() },
    content: @Composable () -> Unit,
) {
    val bottomPadding = rememberBottomChromePadding(chromeMode, player.current != null)
    OverlayHost(modifier.testTag(LumenRootTags.ROOT), controller = overlayController) {
        Box(Modifier.fillMaxSize()) {
            LumenBackdrop()
            val hazeState = LocalHazeState.current
            val source = if (hazeState != null) Modifier.hazeSource(hazeState, zIndex = CONTENT_Z) else Modifier
            CompositionLocalProvider(LocalBottomChromePadding provides bottomPadding) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(source)
                        .testTag(LumenRootTags.CONTENT),
                ) { content() }
            }
            BottomChrome(
                mode = chromeMode,
                player = player,
                actions = actions,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                onExpandPlayer = { onPlayerExpandedChange(true) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            ExpandablePlayer(
                expanded = playerExpanded && chromeMode != ChromeMode.None,
                state = player,
                actions = actions,
                onCollapse = { onPlayerExpandedChange(false) },
            )
            AnimatedVisibility(
                visible = showSplash,
                enter = EnterTransition.None,
                exit = fadeOut(tween(SPLASH_EXIT_MILLIS)) + scaleOut(tween(SPLASH_EXIT_MILLIS), targetScale = SPLASH_EXIT_SCALE),
            ) {
                SplashOverlay(onBloomFinished = onSplashBloomFinished)
            }
        }
    }
}

@Composable
private fun PlaybackEventToasts(
    events: Flow<PlaybackEvent>,
    controller: OverlayController,
) {
    val errorIcon = LumenIcons.Error
    LaunchedEffect(events, controller) {
        events.collect { event ->
            when (event) {
                is PlaybackEvent.TrackFailed -> controller.showToast(event.message, errorIcon)
            }
        }
    }
}

private const val CONTENT_Z = 1f
private const val SPLASH_EXIT_MILLIS = 380
private const val SPLASH_EXIT_SCALE = 1.04f
