package com.lumen.music.feature.genre

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.OfflineState
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.DarkLumenColors
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.home.SectionRetry
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.feature.search.SectionHeader
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.navigation.ContentTarget

data class GenreActions(
    val onBack: () -> Unit = {},
    val onOpen: (ContentTarget) -> Unit = {},
    val onPlayTrack: (Int) -> Unit = {},
    val onTrackMore: (Track) -> Unit = {},
    val onToggleFollow: (GenreArtist) -> Unit = {},
    val onSeeAll: (SearchTab) -> Unit = {},
    val onRetry: (GenreSection) -> Unit = {},
)

@Composable
fun GenreScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GenreViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheets = LocalPlayerSheets.current
    GenreContent(
        state = state,
        actions =
            GenreActions(
                onBack = onBack,
                onOpen = onOpen,
                onPlayTrack = viewModel::playTrack,
                onTrackMore = { track -> sheets?.trackOptions(track) },
                onToggleFollow = viewModel::toggleFollow,
                onSeeAll = { tab ->
                    viewModel.seeAll(tab)
                    onSeeAll()
                },
                onRetry = viewModel::retry,
            ),
        modifier = modifier,
    )
}

@Composable
fun GenreContent(
    state: GenreUiState,
    actions: GenreActions,
    modifier: Modifier = Modifier,
) {
    val genre = state.genre
    val dimens = LumenTheme.dimens
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (genre == null) {
        Box(modifier.fillMaxSize().padding(top = top).testTag(GenreTags.SCREEN)) {
            BackButton(actions.onBack, Modifier.padding(dimens.screenPadding))
            EmptyState(
                icon = LumenIcons.MusicNote,
                title = stringResource(R.string.genre_empty_title),
                body = stringResource(R.string.genre_unknown),
                modifier = Modifier.align(Alignment.Center),
            )
        }
        return
    }
    val listState = rememberLazyListState()
    val overscroll = rememberOverscrollEffect()
    val bubbleIn = rememberBubbleInState(genre.id)
    val pad = Modifier.padding(horizontal = dimens.screenPadding)
    BoxWithConstraints(modifier.fillMaxSize().testTag(GenreTags.SCREEN)) {
        val playlistWidth = (maxWidth - dimens.screenPadding * 2 - CARD_GAP) / 2
        val artistWidth = (maxWidth - dimens.screenPadding * 2) / ARTIST_COLUMNS
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = top + HERO_TOP, bottom = LocalBottomChromePadding.current + dimens.sectionGap),
        ) {
            item(key = "hero") {
                GenreHero(
                    genre,
                    listState,
                    overscroll as? ElasticOverscrollEffect,
                    actions.onBack,
                    Modifier.padding(horizontal = HERO_SIDE),
                )
            }
            if (state.isEmpty) {
                item(key = "empty") {
                    if (state.offline) {
                        OfflineState(Modifier.padding(top = SECTION_TOP))
                        return@item
                    }
                    EmptyState(
                        icon = LumenIcons.MusicNote,
                        title = stringResource(R.string.genre_empty_title),
                        body = stringResource(R.string.genre_empty_body),
                        modifier = Modifier.padding(top = SECTION_TOP),
                    )
                }
                return@LazyColumn
            }
            if (state.playlists.visible(state.offline)) {
                item(key = "playlists") {
                    Column(Modifier.staggeredBubbleIn(0, bubbleIn, "playlists")) {
                        SectionHeader(
                            stringResource(R.string.genre_popular_playlists),
                            pad.padding(top = SECTION_TOP),
                            onMore = { actions.onSeeAll(SearchTab.Playlists) }.takeIf { state.playlists.items.isNotEmpty() },
                        )
                        PlaylistRow(state.playlists, playlistWidth, actions)
                    }
                }
            }
            if (state.tracks.visible(state.offline)) {
                item(key = "tracks-header") {
                    SectionHeader(
                        stringResource(R.string.genre_top_tracks),
                        pad.padding(top = SECTION_TOP).staggeredBubbleIn(1, bubbleIn, "tracks"),
                    )
                }
                topTracks(state.tracks, actions, bubbleIn)
            }
            if (state.artists.visible(state.offline)) {
                item(key = "artists") {
                    Column(
                        Modifier.staggeredBubbleIn(
                            2 +
                                state.tracks.items.size
                                    .coerceAtMost(STAGGER_TRACKS),
                            bubbleIn,
                            "artists",
                        ),
                    ) {
                        SectionHeader(
                            stringResource(R.string.genre_artists_to_follow),
                            pad.padding(top = ARTISTS_TOP),
                            onMore = { actions.onSeeAll(SearchTab.Artists) }.takeIf { state.artists.items.isNotEmpty() },
                        )
                        ArtistsRow(state, artistWidth, actions)
                    }
                }
            }
        }
    }
}

private fun SectionState<*>.visible(offline: Boolean): Boolean =
    when (this) {
        SectionState.Loading -> true
        SectionState.Failed -> !offline
        is SectionState.Ready -> items.isNotEmpty()
    }

@Composable
private fun GenreHero(
    genre: Genre,
    listState: LazyListState,
    overscroll: ElasticOverscrollEffect?,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val look = GenrePresentation.look(genre)
    val colors = LumenTheme.colors
    val shape = LumenTheme.shapes.lg
    val heroPx = with(LocalDensity.current) { HERO_HEIGHT.toPx() }
    Box(
        modifier
            .fillMaxWidth()
            .height(HERO_HEIGHT.withText())
            .graphicsLayer {
                val pull = overscroll?.visualOffset?.y?.coerceAtLeast(0f) ?: 0f
                val stretch = 1f + (pull / heroPx).coerceIn(0f, 1f) * HERO_STRETCH
                scaleX = stretch
                scaleY = stretch
                transformOrigin = TransformOrigin(HERO_ORIGIN_X, 1f)
            }.clip(shape)
            .border(1.dp, colors.glassBorder, shape)
            .testTag(GenreTags.HERO),
    ) {
        Image(
            painter = painterResource(look.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scrolled =
                            if (listState.firstVisibleItemIndex ==
                                0
                            ) {
                                listState.firstVisibleItemScrollOffset.toFloat()
                            } else {
                                heroPx
                            }
                        translationY = scrolled * PARALLAX
                        val pull = overscroll?.visualOffset?.y?.coerceAtLeast(0f) ?: 0f
                        val zoom = 1f + (pull / heroPx).coerceIn(0f, 1f) * HERO_ZOOM
                        scaleX = zoom
                        scaleY = zoom
                    },
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            SCRIM_START to Color.Transparent,
                            1f to DarkLumenColors.bgBase.copy(alpha = SCRIM_END),
                        ),
                    )
                },
        )
        BackButton(onBack, Modifier.padding(BACK_INSET))
        Column(Modifier.align(Alignment.BottomStart).padding(start = TEXT_INSET, end = TEXT_INSET, bottom = TEXT_BOTTOM)) {
            EyebrowText(stringResource(R.string.genre_eyebrow), color = DarkLumenColors.eyebrow)
            Text(
                genre.pageTitle(),
                style =
                    LumenTheme.typography.bigTitle.copy(
                        fontSize = HERO_TITLE.sp,
                        lineHeight = HERO_TITLE_LINE.sp,
                        fontWeight = FontWeight.Black,
                    ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = TITLE_GAP).semantics { heading() },
            )
            genre.tagline()?.let { tagline ->
                Text(tagline, style = LumenTheme.typography.lead, color = Color.White.copy(alpha = TAGLINE_ALPHA), maxLines = 1)
            }
        }
    }
}

@Composable
private fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier,
) {
    GlassIconButton(
        icon = LumenIcons.ChevronLeft,
        contentDescription = stringResource(R.string.cd_back),
        onClick = onBack,
        size = BACK_SIZE,
        modifier = modifier.testTag(GenreTags.BACK),
    )
}

@Composable
private fun PlaylistRow(
    playlists: SectionState<Playlist>,
    cardWidth: Dp,
    actions: GenreActions,
) {
    val dimens = LumenTheme.dimens
    when (playlists) {
        SectionState.Failed -> {
            SectionRetry({ actions.onRetry(GenreSection.Playlists) }, Modifier.padding(horizontal = dimens.screenPadding))
        }

        SectionState.Loading -> {
            Row(
                Modifier.padding(horizontal = dimens.screenPadding).padding(top = HEADER_GAP),
                horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
            ) {
                repeat(
                    2,
                ) {
                    ShimmerGlass(
                        Modifier.width(cardWidth).height(PLAYLIST_HEIGHT.withText()).testTag(GenreTags.SHIMMER),
                        LumenTheme.shapes.sm,
                    )
                }
            }
        }

        is SectionState.Ready -> {
            LazyRow(
                contentPadding = PaddingValues(start = dimens.screenPadding, end = dimens.screenPadding, top = HEADER_GAP),
                horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
            ) {
                itemsIndexed(playlists.items, key = { _, playlist -> playlist.key }) { _, playlist ->
                    GenrePlaylistCard(playlist, cardWidth, onClick = { actions.onOpen(ContentTarget.Playlist(playlist.key)) })
                }
            }
        }
    }
}

@Composable
private fun GenrePlaylistCard(
    playlist: Playlist,
    width: Dp,
    onClick: () -> Unit,
) {
    val shape = LumenTheme.shapes.sm
    val handoff = rememberArtworkHandoff(playlist.artwork.best)
    GlassCard(
        modifier = Modifier.width(width).height(PLAYLIST_HEIGHT.withText()).testTag(GenreTags.PLAYLIST),
        onClick = handoff.opening(onClick),
        shape = shape,
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        ArtworkImage(
            playlist.artwork.best,
            contentDescription = null,
            modifier = handoff.modifier.fillMaxSize(),
            shape = shape,
            placeholder = rememberArtworkPlaceholder(playlist.key, null),
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            PLAYLIST_SCRIM_START to Color.Transparent,
                            1f to Color.Black.copy(alpha = PLAYLIST_SCRIM),
                        ),
                    )
                },
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = PLAYLIST_INSET, vertical = PLAYLIST_BOTTOM)) {
            Text(
                playlist.title,
                style =
                    LumenTheme.typography.sectionTitle.copy(
                        fontSize = PLAYLIST_TITLE.sp,
                        lineHeight = PLAYLIST_TITLE_LINE.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                if (playlist.trackCount > 0) {
                    pluralStringResource(R.plurals.genre_track_count, playlist.trackCount, playlist.trackCount)
                } else {
                    playlist.owner?.let { stringResource(R.string.genre_playlist_by, it) }.orEmpty()
                }
            Text(subtitle, style = LumenTheme.typography.caption, color = Color.White.copy(alpha = TAGLINE_ALPHA), maxLines = 1)
        }
    }
}

private fun LazyListScope.topTracks(
    tracks: SectionState<Track>,
    actions: GenreActions,
    bubbleIn: BubbleInState,
) {
    when (tracks) {
        SectionState.Failed -> {
            item(key = "tracks-retry") {
                SectionRetry({ actions.onRetry(GenreSection.Tracks) }, Modifier.padding(horizontal = LumenTheme.dimens.screenPadding))
            }
        }

        SectionState.Loading -> {
            items(LOADING_TRACKS) {
                ShimmerGlass(
                    Modifier
                        .padding(horizontal = LumenTheme.dimens.screenPadding, vertical = TRACK_SHIMMER_GAP)
                        .fillMaxWidth()
                        .height(TRACK_ART)
                        .testTag(GenreTags.SHIMMER),
                    LumenTheme.shapes.xs,
                )
            }
        }

        is SectionState.Ready -> {
            itemsIndexed(tracks.items, key = { _, track -> "track-" + track.key.value }) { index, track ->
                TrackRow(
                    track,
                    onClick = { actions.onPlayTrack(index) },
                    onMore = { actions.onTrackMore(track) },
                    modifier = Modifier.staggeredBubbleIn(index + 2, bubbleIn, "track-$index"),
                )
            }
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(TRACK_ROW.withText())
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle)
            .padding(start = LumenTheme.dimens.screenPadding, end = TRACK_END)
            .testTag(GenreTags.TRACK),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            track.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(TRACK_ART),
            shape = LumenTheme.shapes.xs,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Spacer(Modifier.width(TRACK_GAP))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = LumenTheme.typography.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.artist.name,
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .size(MORE_TOUCH)
                .bubblyClickable(onClick = onMore, depth = BubbleDepth.Subtle)
                .testTag(GenreTags.TRACK_MORE),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                LumenIcons.MoreHoriz,
                contentDescription = stringResource(R.string.cd_track_options, track.title),
                tint = colors.textSecondary,
                modifier = Modifier.size(MORE_ICON),
            )
        }
    }
}

object GenreTags {
    const val SCREEN = "genre_screen"
    const val HERO = "genre_hero"
    const val BACK = "genre_back"
    const val PLAYLIST = "genre_playlist"
    const val TRACK = "genre_track"
    const val TRACK_MORE = "genre_track_more"
    const val ARTIST = "genre_artist"
    const val FOLLOW = "genre_follow"
    const val SHIMMER = "genre_shimmer"
}

internal const val ARTIST_COLUMNS = 4
private const val LOADING_TRACKS = 3
private const val STAGGER_TRACKS = 8
private const val PARALLAX = 0.5f
private const val HERO_ORIGIN_X = 0.5f
private const val HERO_STRETCH = 0.08f
private const val HERO_ZOOM = 0.25f
private const val SCRIM_START = 0.25f
private const val SCRIM_END = 0.85f
private const val TAGLINE_ALPHA = 0.9f
private const val HERO_TITLE = 33
private const val HERO_TITLE_LINE = 40
private const val PLAYLIST_TITLE = 19
private const val PLAYLIST_TITLE_LINE = 23
private const val PLAYLIST_SCRIM = 0.6f
private const val PLAYLIST_SCRIM_START = 0.3f
private val HERO_TOP = 8.dp
private val HERO_SIDE = 16.dp
private val HERO_HEIGHT = 210.dp
private val BACK_INSET = 10.dp
private val BACK_SIZE = 36.dp
private val TEXT_INSET = 20.dp
private val TEXT_BOTTOM = 22.dp
private val TITLE_GAP = 4.dp
private val SECTION_TOP = 16.dp
private val ARTISTS_TOP = 8.dp
internal val HEADER_GAP = 4.dp
private val CARD_GAP = 9.dp
private val PLAYLIST_HEIGHT = 96.dp
private val PLAYLIST_INSET = 13.dp
private val PLAYLIST_BOTTOM = 10.dp
private val TRACK_ROW = 51.dp
private val TRACK_ART = 40.dp
private val TRACK_GAP = 12.dp
private val TRACK_END = 8.dp
private val TRACK_SHIMMER_GAP = 5.dp
private val MORE_TOUCH = 40.dp
private val MORE_ICON = 24.dp
