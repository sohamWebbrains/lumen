package com.lumen.music.feature.shell

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.LocalSharedBackdrop
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.backdrop.rememberArtworkPalette
import com.lumen.music.core.designsystem.backdrop.rememberSharedBackdrop
import com.lumen.music.core.designsystem.component.LocalOpenDownloads
import com.lumen.music.core.designsystem.glass.GlassLayer
import com.lumen.music.core.designsystem.glass.GlassLayers
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.ArtworkHandoffLayout
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.data.account.AccountEvent
import com.lumen.music.feature.player.LocalPlaybackClock
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.feature.player.NowPlayingExtras
import com.lumen.music.feature.player.NowPlayingViewModel
import com.lumen.music.feature.player.PlayerPage
import com.lumen.music.feature.player.PlayerSheets
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.navigation.DownloadsRoute
import com.lumen.music.navigation.EqualizerRoute
import com.lumen.music.navigation.LaunchRequest
import com.lumen.music.navigation.LumenNavHost
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.navigation.WhatsNewRoute
import com.lumen.music.navigation.chromeMode
import com.lumen.music.navigation.isOnboarding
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
    nowPlayingViewModel: NowPlayingViewModel = hiltViewModel(),
) {
    val startup by startupViewModel.state.collectAsStateWithLifecycle()
    val preferences by startupViewModel.preferences.collectAsStateWithLifecycle()
    val player by playerViewModel.state.collectAsStateWithLifecycle()
    val position = playerViewModel.position.collectAsStateWithLifecycle()
    val clock = remember(position) { { position.value } }
    val extras by nowPlayingViewModel.extras.collectAsStateWithLifecycle()
    val offline by playerViewModel.offline.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var bloomDone by rememberSaveable { mutableStateOf(false) }
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val ready = startup as? StartupState.Ready
    val palette = rememberArtworkPalette(player.current?.artwork?.thumbnail)
    val overlayController = remember { OverlayController() }
    val openContent by rememberUpdatedState { target: ContentTarget ->
        playerExpanded = false
        navController.navigate(target.route) { launchSingleTop = true }
    }
    val openEqualizer by rememberUpdatedState {
        playerExpanded = false
        navController.navigate(EqualizerRoute) { launchSingleTop = true }
    }
    val sheetScope = rememberCoroutineScope()
    val sheets =
        remember(overlayController, nowPlayingViewModel) {
            PlayerSheets(
                overlays = overlayController,
                actions = nowPlayingViewModel.trackActions,
                sharing = nowPlayingViewModel.sharer,
                sleep = nowPlayingViewModel.sleepControls,
                outputs = nowPlayingViewModel.outputControls { nowPlayingViewModel.showSystemOutputs(context) },
                text = context::getString,
                onOpen = { target -> openContent(target) },
                playlists = nowPlayingViewModel.playlistActions,
                scope = sheetScope,
                lyrics = nowPlayingViewModel.lyricsTools,
                onEqualizer = { openEqualizer() },
            )
        }
    val actions =
        remember(playerViewModel, nowPlayingViewModel) { playerViewModel.actions.copy(onToggleLike = nowPlayingViewModel::toggleLike) }
    LaunchedEffect(playerExpanded) { nowPlayingViewModel.setPlayerVisible(playerExpanded) }
    LumenTheme(
        themeMode = preferences.themeMode,
        glassIntensity = preferences.glassIntensity,
        dynamicColor = preferences.dynamicColor,
        reduceMotion = preferences.reduceMotion,
        artworkPalette = palette,
    ) {
        SystemBarIcons(lightBars = !LumenTheme.colors.isDark && ready != null && bloomDone)
        PlaybackEventToasts(playerViewModel.events, overlayController)
        SourceNoticeToasts(playerViewModel, overlayController)
        AccountEventToasts(playerViewModel, overlayController)
        LaunchRequestEffect(startupViewModel, enabled = ready != null && destination?.isOnboarding() == false) {
            playerExpanded = false
            navController.navigate(WhatsNewRoute) { launchSingleTop = true }
        }
        CompositionLocalProvider(LocalPlaybackClock provides clock) {
            LumenShell(
                modifier = Modifier.semantics { testTagsAsResourceId = true },
                chromeMode = if (ready != null) destination.chromeMode() else ChromeMode.None,
                player = player,
                actions = actions,
                selectedTab = destination.topLevelDestination(),
                onTabSelected = navController::navigateToTab,
                playerExpanded = playerExpanded,
                onPlayerExpandedChange = { playerExpanded = it },
                showSplash = ready == null || !bloomDone,
                onSplashBloomFinished = { bloomDone = true },
                overlayController = overlayController,
                extras = extras,
                sheets = sheets,
                offline = offline,
                onOpenDownloads = {
                    playerExpanded = false
                    navController.navigate(DownloadsRoute) { launchSingleTop = true }
                },
            ) {
                if (ready != null) ArtworkHandoffLayout { LumenNavHost(navController, ready.destination) }
            }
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
    extras: NowPlayingExtras = NowPlayingExtras(),
    sheets: PlayerSheets? = null,
    initialPlayerPage: PlayerPage = PlayerPage.NowPlaying,
    offline: Boolean = false,
    onOpenDownloads: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val bottomPadding = rememberBottomChromePadding(chromeMode, player.current != null)
    val bannerVisible = offline && chromeMode != ChromeMode.None
    val bannerInset by connectivityBannerInset(bannerVisible)
    val playerSheets = sheets ?: remember(overlayController) { PlayerSheets(overlayController) }
    OverlayHost(modifier.testTag(LumenRootTags.ROOT), controller = overlayController) {
        CompositionLocalProvider(LocalPlayerSheets provides playerSheets, LocalOpenDownloads provides onOpenDownloads) {
            Box(Modifier.fillMaxSize()) {
                var covered by remember { mutableStateOf(false) }
                val sharedBackdrop = rememberSharedBackdrop()
                LumenBackdrop(animated = !covered && !overlayController.hasOverlay, shared = sharedBackdrop)
                val hazeState = LocalHazeState.current
                val source = if (hazeState != null) Modifier.hazeSource(hazeState, zIndex = CONTENT_Z) else Modifier
                CompositionLocalProvider(LocalBottomChromePadding provides bottomPadding, LocalSharedBackdrop provides sharedBackdrop) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(source)
                            .padding(top = bannerInset.coerceAtLeast(0.dp))
                            .drawWithContent { if (!covered) drawContent() }
                            .testTag(LumenRootTags.CONTENT),
                    ) { content() }
                }
                GlassLayer(GlassLayers.CHROME) {
                    ConnectivityBanner(bannerVisible, Modifier.align(Alignment.TopCenter))
                    BottomChrome(
                        mode = chromeMode,
                        player = player,
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
                ExpandablePlayer(
                    visible = chromeMode != ChromeMode.None,
                    expanded = playerExpanded && chromeMode != ChromeMode.None,
                    onExpandedChange = onPlayerExpandedChange,
                    chromeHeight = bottomPadding,
                    state = player,
                    actions = actions,
                    extras = extras,
                    initialPage = initialPlayerPage,
                    onCoveringChange = { covered = it },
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
}

@Composable
private fun SystemBarIcons(lightBars: Boolean) {
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(window, lightBars) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
}

@Composable
private fun LaunchRequestEffect(
    viewModel: AppStartupViewModel,
    enabled: Boolean,
    onWhatsNew: () -> Unit,
) {
    val request by viewModel.launchRequest.collectAsStateWithLifecycle()
    val openWhatsNew by rememberUpdatedState(onWhatsNew)
    LaunchedEffect(request, enabled) {
        if (!enabled) return@LaunchedEffect
        when (request) {
            LaunchRequest.WhatsNew -> openWhatsNew()
            null -> return@LaunchedEffect
        }
        viewModel.launchRequestHandled()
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
                is PlaybackEvent.PlayedInstead -> controller.showToast(event.message)
            }
        }
    }
}

@Composable
private fun SourceNoticeToasts(
    viewModel: MiniPlayerViewModel,
    controller: OverlayController,
) {
    val resources = LocalResources.current
    val icon = LumenIcons.Error
    LaunchedEffect(viewModel, controller) {
        viewModel.sourceNotices.collect { notice ->
            val name = notice.source.displayName
            val text =
                if (notice.turnedOff) {
                    resources.getString(R.string.source_region_blocked_off, name)
                } else {
                    resources.getString(R.string.source_region_blocked, name)
                }
            controller.showToast(text, icon)
            viewModel.noticeShown()
        }
    }
}

@Composable
private fun AccountEventToasts(
    viewModel: MiniPlayerViewModel,
    controller: OverlayController,
) {
    val resources = LocalResources.current
    val ok = LumenIcons.CheckCircle
    val error = LumenIcons.Error
    LaunchedEffect(viewModel, controller) {
        viewModel.accountEvents.collect { event ->
            val (text, icon) =
                when (event) {
                    AccountEvent.SpotifyConnected -> R.string.account_spotify_connected to ok
                    AccountEvent.SpotifyFailed -> R.string.account_spotify_failed to error
                    AccountEvent.LastFmConnected -> R.string.account_lastfm_connected to ok
                    AccountEvent.LastFmFailed -> R.string.account_lastfm_failed to error
                }
            controller.showToast(resources.getString(text), icon)
            viewModel.accountEventShown()
        }
    }
}

private const val CONTENT_Z = 1f
private const val SPLASH_EXIT_MILLIS = 220
private const val SPLASH_EXIT_SCALE = 1.04f
