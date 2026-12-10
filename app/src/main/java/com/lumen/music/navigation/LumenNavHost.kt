package com.lumen.music.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.feature.home.InterimHomeScreen
import com.lumen.music.feature.onboarding.OnboardingArtistsScreen
import com.lumen.music.feature.onboarding.OnboardingGenresScreen
import com.lumen.music.feature.shell.ComingSoonScreen
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.feature.shell.StartDestination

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
        composable<HomeRoute> { InterimHomeScreen() }
        composable<SearchRoute> {
            ComingSoonScreen(LumenIcons.Search, R.string.nav_search, R.string.interim_coming_search, LumenRootTags.SEARCH)
        }
        composable<LibraryRoute> {
            ComingSoonScreen(LumenIcons.LibraryMusic, R.string.nav_library, R.string.interim_coming_library, LumenRootTags.LIBRARY)
        }
        composable<ProfileRoute> {
            ComingSoonScreen(LumenIcons.Person, R.string.nav_profile, R.string.interim_coming_profile, LumenRootTags.PROFILE)
        }
    }
}

fun NavController.navigateToTab(tab: TopLevelDestination) {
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
