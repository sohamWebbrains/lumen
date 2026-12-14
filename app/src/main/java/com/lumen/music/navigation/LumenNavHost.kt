package com.lumen.music.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.lumen.music.domain.model.Mix
import com.lumen.music.feature.about.AboutScreen
import com.lumen.music.feature.detail.AlbumDetailScreen
import com.lumen.music.feature.detail.ArtistScreen
import com.lumen.music.feature.detail.PlaylistDetailScreen
import com.lumen.music.feature.downloads.DownloadsScreen
import com.lumen.music.feature.equalizer.EqualizerScreen
import com.lumen.music.feature.genre.GenreScreen
import com.lumen.music.feature.home.HomeScreen
import com.lumen.music.feature.importer.ImportViewModel
import com.lumen.music.feature.library.EditPlaylistScreen
import com.lumen.music.feature.library.LibraryScreen
import com.lumen.music.feature.library.LikedSongsScreen
import com.lumen.music.feature.library.RecentlyPlayedScreen
import com.lumen.music.feature.mix.MadeForYouScreen
import com.lumen.music.feature.onboarding.OnboardingArtistsScreen
import com.lumen.music.feature.onboarding.OnboardingGenresScreen
import com.lumen.music.feature.profile.ProfileScreen
import com.lumen.music.feature.search.SearchScreen
import com.lumen.music.feature.settings.AudioQualityStorageScreen
import com.lumen.music.feature.settings.PlaybackSettingsScreen
import com.lumen.music.feature.settings.SettingsLinks
import com.lumen.music.feature.settings.SettingsScreen
import com.lumen.music.feature.settings.SourcesSettingsScreen
import com.lumen.music.feature.shell.StartDestination
import com.lumen.music.feature.whatsnew.WhatsNewScreen
import com.lumen.music.feature.year.YearInMusicScreen

@Composable
fun LumenNavHost(
    navController: NavHostController,
    startDestination: StartDestination,
    modifier: Modifier = Modifier,
) {
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    NavHost(
        navController = navController,
        startDestination = if (startDestination == StartDestination.Home) HomeRoute else OnboardingGenresRoute,
        modifier = modifier,
        enterTransition = { fadeIn(tween(ENTER_MILLIS)) + scaleIn(tween(ENTER_MILLIS), initialScale = ENTER_SCALE) },
        exitTransition = { fadeOut(tween(EXIT_MILLIS)) },
        popEnterTransition = { fadeIn(tween(ENTER_MILLIS)) },
        popExitTransition = { fadeOut(tween(EXIT_MILLIS)) + scaleOut(tween(EXIT_MILLIS), targetScale = ENTER_SCALE) },
    ) {
        composable<OnboardingGenresRoute> {
            OnboardingGenresScreen(
                onContinue = { navController.navigate(OnboardingArtistsRoute) { launchSingleTop = true } },
                onBack = { backDispatcher?.onBackPressed() },
            )
        }
        composable<OnboardingArtistsRoute> {
            OnboardingArtistsScreen(
                onDone = navController::finishOnboarding,
                onBack = { navController.popBackStack() },
            )
        }
        composable<HomeRoute> {
            HomeScreen(
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onMadeForYou = { navController.navigate(MadeForYouRoute) { launchSingleTop = true } },
                onRecentlyPlayed = { navController.navigate(RecentlyPlayedRoute) { launchSingleTop = true } },
                onProfile = { navController.navigateToTab(TopLevelDestination.Profile) },
                onWhatsNew = { navController.navigate(WhatsNewRoute) { launchSingleTop = true } },
            )
        }
        composable<MadeForYouRoute> {
            MadeForYouScreen(
                onOpenMix = { mix -> navController.navigate(PlaylistRoute(mix.playlistKey)) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        }
        composable<PlaylistRoute> {
            PlaylistDetailScreen(
                onBack = { navController.popBackStack() },
                onOpen = { target -> navController.navigate(target.route) },
                onEdit = { key -> navController.navigate(EditPlaylistRoute(key)) { launchSingleTop = true } },
            )
        }
        composable<AlbumRoute> {
            AlbumDetailScreen(onBack = { navController.popBackStack() }, onOpen = { target -> navController.navigate(target.route) })
        }
        composable<ArtistRoute> {
            ArtistScreen(onBack = { navController.popBackStack() }, onOpen = { target -> navController.navigate(target.route) })
        }
        composable<LikedRoute> {
            LikedSongsScreen(onBack = { navController.popBackStack() })
        }
        composable<RecentlyPlayedRoute> {
            RecentlyPlayedScreen(onBack = { navController.popBackStack() })
        }
        composable<EditPlaylistRoute> {
            EditPlaylistScreen(onDone = { navController.popBackStack() })
        }
        composable<DownloadsRoute> {
            DownloadsScreen(
                onBack = { navController.popBackStack() },
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onStorageSettings = { navController.navigate(AudioQualityStorageRoute()) { launchSingleTop = true } },
            )
        }
        composable<AudioQualityStorageRoute> { entry ->
            AudioQualityStorageScreen(
                onBack = { navController.popBackStack() },
                showStorage = entry.toRoute<AudioQualityStorageRoute>().storage,
            )
        }
        composable<WhatsNewRoute> {
            WhatsNewScreen(
                onBack = { navController.popBackStack() },
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
            )
        }
        composable<SearchRoute> {
            SearchScreen(
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onOpenGenre = { genre -> navController.navigate(GenreRoute(genre.id)) { launchSingleTop = true } },
            )
        }
        composable<GenreRoute> {
            GenreScreen(
                onBack = { navController.popBackStack() },
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onSeeAll = {
                    if (!navController.popBackStack(SearchRoute, inclusive = false)) navController.navigateToTab(TopLevelDestination.Search)
                },
            )
        }
        composable<LibraryRoute> {
            LibraryScreen(
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onEditPlaylist = { key -> navController.navigate(EditPlaylistRoute(key)) { launchSingleTop = true } },
                onDownloads = { navController.navigate(DownloadsRoute) { launchSingleTop = true } },
                onProfile = { navController.navigateToTab(TopLevelDestination.Profile) },
                onFindMusic = { navController.navigateToTab(TopLevelDestination.Search) },
                onSourceSettings = { navController.navigate(SourcesSettingsRoute) { launchSingleTop = true } },
                importViewModel = hiltViewModel<ImportViewModel>(),
            )
        }
        composable<SourcesSettingsRoute> {
            SourcesSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable<ProfileRoute> {
            ProfileScreen(
                onSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                onYearInMusic = { year -> navController.navigate(YearInMusicRoute(year)) { launchSingleTop = true } },
                onOpen = { target -> navController.navigate(target.route) { launchSingleTop = true } },
                onLibrary = { navController.navigateToTab(TopLevelDestination.Library) },
                onRecentlyPlayed = { navController.navigate(RecentlyPlayedRoute) { launchSingleTop = true } },
            )
        }
        composable<YearInMusicRoute> {
            YearInMusicScreen(onClose = { navController.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(rememberSettingsLinks(navController))
        }
        composable<SettingsSourcesRoute> {
            SourcesSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable<PlaybackSettingsRoute> {
            PlaybackSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable<EqualizerRoute> {
            EqualizerScreen(onBack = { navController.popBackStack() })
        }
        composable<AboutRoute> {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun rememberSettingsLinks(navController: NavHostController): SettingsLinks =
    remember(navController) {
        fun open(route: Any): () -> Unit = { navController.navigate(route) { launchSingleTop = true } }
        SettingsLinks(
            onBack = { navController.popBackStack() },
            onPlayback = open(PlaybackSettingsRoute),
            onEqualizer = open(EqualizerRoute),
            onAudioQuality = open(AudioQualityStorageRoute()),
            onStorage = open(AudioQualityStorageRoute(storage = true)),
            onSources = open(SettingsSourcesRoute),
            onAbout = open(AboutRoute),
        )
    }

fun NavController.navigateToTab(tab: TopLevelDestination) {
    val current = currentDestination
    if (current.topLevelDestination() == tab && !current.isTabRoot()) {
        if (popBackStack(tab.route, inclusive = false)) return
    }
    navigate(tab.route) {
        popUpTo(HomeRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

fun NavController.finishOnboarding() {
    navigate(HomeRoute) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

private const val ENTER_MILLIS = 260
private const val EXIT_MILLIS = 180
private const val ENTER_SCALE = 0.97f
