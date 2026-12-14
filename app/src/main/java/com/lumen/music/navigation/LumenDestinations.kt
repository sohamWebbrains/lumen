package com.lumen.music.navigation

import androidx.annotation.StringRes
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.lumen.music.R
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object OnboardingGenresRoute

@Serializable
data object OnboardingArtistsRoute

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

@Serializable
data object LibraryRoute

@Serializable
data object ProfileRoute

@Serializable
data object MadeForYouRoute

@Serializable
data class PlaylistRoute(
    val key: String,
    val downloaded: Boolean = false,
)

@Serializable
data class AlbumRoute(
    val key: String,
)

@Serializable
data class ArtistRoute(
    val key: String,
)

@Serializable
data object LikedRoute

@Serializable
data class GenreRoute(
    val id: String,
)

@Serializable
data object RecentlyPlayedRoute

@Serializable
data object WhatsNewRoute

@Serializable
data class YearInMusicRoute(
    val year: Int,
)

@Serializable
data object SettingsRoute

@Serializable
data class EditPlaylistRoute(
    val key: String,
)

@Serializable
data object DownloadsRoute

@Serializable
data object SourcesSettingsRoute

@Serializable
data class AudioQualityStorageRoute(
    val storage: Boolean = false,
)

@Serializable
data object SettingsSourcesRoute

@Serializable
data object PlaybackSettingsRoute

@Serializable
data object EqualizerRoute

@Serializable
data object AboutRoute

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
) {
    Home(HomeRoute, HomeRoute::class, R.string.nav_home),
    Search(SearchRoute, SearchRoute::class, R.string.nav_search),
    Library(LibraryRoute, LibraryRoute::class, R.string.nav_library),
    Profile(ProfileRoute, ProfileRoute::class, R.string.nav_profile),
}

enum class ChromeMode {
    None,
    MiniPlayerOnly,
    Full,
}

private val OnboardingRoutes: List<KClass<*>> = listOf(OnboardingGenresRoute::class, OnboardingArtistsRoute::class)

private val NoChromeRoutes: List<KClass<*>> =
    listOf(EditPlaylistRoute::class, YearInMusicRoute::class, PlaybackSettingsRoute::class, EqualizerRoute::class, AboutRoute::class)

private val TabOwnedRoutes: Map<KClass<*>, TopLevelDestination> =
    mapOf(
        GenreRoute::class to TopLevelDestination.Search,
        LikedRoute::class to TopLevelDestination.Library,
        DownloadsRoute::class to TopLevelDestination.Library,
        SourcesSettingsRoute::class to TopLevelDestination.Library,
        WhatsNewRoute::class to TopLevelDestination.Home,
        SettingsRoute::class to TopLevelDestination.Profile,
        SettingsSourcesRoute::class to TopLevelDestination.Profile,
    )

fun NavDestination?.topLevelDestination(): TopLevelDestination? {
    val destination = this ?: return null
    return TopLevelDestination.entries.firstOrNull { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
        ?: TabOwnedRoutes.entries.firstOrNull { (route, _) -> destination.hierarchy.any { it.hasRoute(route) } }?.value
}

fun NavDestination?.isTabRoot(): Boolean {
    val destination = this ?: return false
    return TopLevelDestination.entries.any { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
}

fun NavDestination.isOnboarding(): Boolean = OnboardingRoutes.any { route -> hierarchy.any { it.hasRoute(route) } }

fun NavDestination?.chromeMode(): ChromeMode {
    val destination = this ?: return ChromeMode.None
    return when {
        destination.isOnboarding() -> ChromeMode.None
        NoChromeRoutes.any { route -> destination.hierarchy.any { it.hasRoute(route) } } -> ChromeMode.None
        destination.topLevelDestination() != null -> ChromeMode.Full
        else -> ChromeMode.MiniPlayerOnly
    }
}
