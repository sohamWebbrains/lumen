package com.lumen.music.feature.home

import androidx.annotation.StringRes
import com.lumen.music.R
import com.lumen.music.domain.model.CatalogResult
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.MixKind
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.ContentTarget

enum class HomeFilter(
    @param:StringRes val label: Int,
) {
    All(R.string.home_filter_all),
    Music(R.string.home_filter_music),
    Mixes(R.string.home_filter_mixes),
    New(R.string.home_filter_new),
    ;

    val sections: List<HomeSection>
        get() =
            when (this) {
                All -> {
                    listOf(
                        HomeSection.Shortcuts,
                        HomeSection.MadeForYou,
                        HomeSection.Trending,
                        HomeSection.TopCharts,
                        HomeSection.FreshReleases,
                        HomeSection.RecentlyPlayed,
                    )
                }

                Music -> {
                    listOf(HomeSection.Trending, HomeSection.TopCharts, HomeSection.FreshReleases)
                }

                Mixes -> {
                    listOf(HomeSection.MadeForYou)
                }

                New -> {
                    listOf(HomeSection.FreshReleases, HomeSection.NewForYou)
                }
            }
}

enum class HomeSection {
    Shortcuts,
    MadeForYou,
    Trending,
    TopCharts,
    FreshReleases,
    NewForYou,
    RecentlyPlayed,
}

sealed interface SectionState<out T> {
    val items: List<T>

    data object Loading : SectionState<Nothing> {
        override val items: List<Nothing> = emptyList()
    }

    data class Ready<T>(
        override val items: List<T>,
    ) : SectionState<T>

    data object Failed : SectionState<Nothing> {
        override val items: List<Nothing> = emptyList()
    }
}

fun <T> CatalogResult<T>.toSection(
    previous: SectionState<T>,
    limit: Int,
): SectionState<T> =
    when {
        items.isNotEmpty() -> SectionState.Ready(items.take(limit))
        previous.items.isNotEmpty() -> previous
        offline -> SectionState.Ready(emptyList())
        failedSources.isNotEmpty() -> SectionState.Failed
        else -> SectionState.Ready(emptyList())
    }

enum class ShortcutKind {
    Artwork,
    Mix,
    Liked,
}

data class Shortcut(
    val id: String,
    val title: String,
    val kind: ShortcutKind,
    val target: ContentTarget,
    val imageUrl: String? = null,
    val mix: Mix? = null,
)

data class RecentArtist(
    val key: String,
    val name: String,
    val avatarUrl: String?,
)

data class HomeUiState(
    val greeting: Greeting = Greeting.Morning,
    val profileName: String = "",
    val avatarUri: String? = null,
    val hasUnread: Boolean = false,
    val filter: HomeFilter = HomeFilter.All,
    val shortcuts: SectionState<Shortcut> = SectionState.Loading,
    val mixes: SectionState<Mix> = SectionState.Loading,
    val trending: SectionState<Track> = SectionState.Loading,
    val fresh: SectionState<Track> = SectionState.Loading,
    val recentArtists: SectionState<RecentArtist> = SectionState.Loading,
    val charts: SectionState<Playlist> = SectionState.Loading,
    val sourceShelves: List<HomeShelf> = emptyList(),
    val offline: Boolean = false,
    val refreshing: Boolean = false,
) {
    val newForYouMix: Mix? get() = mixes.items.firstOrNull { it.kind == MixKind.NewForYou }

    val newForYou: SectionState<Track>
        get() =
            when (mixes) {
                SectionState.Loading -> SectionState.Loading
                SectionState.Failed -> SectionState.Failed
                is SectionState.Ready -> SectionState.Ready(newForYouMix?.tracks.orEmpty().take(NEW_FOR_YOU_LIMIT))
            }

    fun state(section: HomeSection): SectionState<*> =
        when (section) {
            HomeSection.Shortcuts -> shortcuts
            HomeSection.MadeForYou -> mixes
            HomeSection.Trending -> trending
            HomeSection.TopCharts -> charts
            HomeSection.FreshReleases -> fresh
            HomeSection.NewForYou -> newForYou
            HomeSection.RecentlyPlayed -> recentArtists
        }

    fun isVisible(section: HomeSection): Boolean =
        section in filter.sections &&
            !(offline && section == HomeSection.TopCharts) &&
            when (val current = state(section)) {
                SectionState.Loading -> true
                is SectionState.Ready -> current.items.isNotEmpty()
                SectionState.Failed -> !offline
            }

    val visibleSections: List<HomeSection> get() = filter.sections.filter(::isVisible)

    val visibleShelves: List<HomeShelf>
        get() = if (!offline && (filter == HomeFilter.All || filter == HomeFilter.Music)) sourceShelves else emptyList()

    companion object {
        const val NEW_FOR_YOU_LIMIT = 12
    }
}
