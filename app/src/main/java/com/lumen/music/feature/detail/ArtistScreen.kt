package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.SegmentedPills
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberHeroHandoff
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.navigation.ContentTarget

@Composable
fun ArtistScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtistViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheets = LocalPlayerSheets.current
    val actions =
        ArtistActions(
            onBack = onBack,
            onPlay = viewModel::play,
            onPlayPopular = viewModel::playPopular,
            onPlaySingle = viewModel::playSingle,
            onTrackOptions = { track -> sheets?.trackOptions(track, showArtist = false) },
            onToggleFollow = viewModel::toggleFollow,
            onSelectDiscography = viewModel::selectDiscography,
            onOpen = onOpen,
            onRetry = viewModel::retry,
        )
    ArtistContent(state, actions, rememberArtworkPlaceholder(viewModel.key, null), modifier)
}

@Composable
fun ArtistContent(
    state: ArtistUiState,
    actions: ArtistActions,
    placeholder: MixArtSpec,
    modifier: Modifier = Modifier,
) {
    val detail = state.load.content
    val hero = rememberHeroHandoff(loaded = detail != null)
    Box(modifier.fillMaxSize().testTag(DetailTags.ARTIST)) {
        if (detail == null || hero.holding) {
            val arriving = hero.arriving.takeIf { detail != null || state.load is DetailLoad.Loading }
            if (arriving != null) ArtistHeroPreview(arriving.preview, placeholder, hero.modifier)
            DetailStatus(if (detail == null) state.load else DetailLoad.Loading, actions.onBack, actions.onRetry) {
                DetailShimmer(coverSize = 0.dp, rows = SHIMMER_ROWS, topGap = if (arriving != null) HERO_HEIGHT else 0.dp)
            }
            return@Box
        }
        val artist = detail.artist
        val listState = rememberLazyListState()
        val overscroll = rememberOverscrollEffect()
        val titleState = rememberCollapsingTitle()
        DetailScaffold(
            eyebrow = null,
            collapsedTitle = artist.name,
            onBack = actions.onBack,
            listState = listState,
            titleState = titleState,
            palette = rememberDetailPalette(artist.cover?.best ?: artist.avatar.best, placeholder.palette),
            overscroll = overscroll,
            heroUnderBar = true,
        ) {
            item(key = "hero") {
                ArtistHero(
                    artist = artist,
                    placeholder = placeholder,
                    following = state.following,
                    canPlay = detail.popular.isNotEmpty(),
                    titleState = titleState,
                    listState = listState,
                    overscroll = overscroll as? ElasticOverscrollEffect,
                    onToggleFollow = actions.onToggleFollow,
                    onPlay = actions.onPlay,
                    artModifier = hero.modifier,
                )
            }
            if (detail.popular.isNotEmpty()) {
                item(key = "popular_header") {
                    GlassSectionHeader(
                        stringResource(R.string.detail_popular),
                        Modifier.padding(horizontal = SIDE).padding(top = POPULAR_TOP, bottom = HEADER_BOTTOM),
                        titleStyle = DetailText.section,
                    )
                }
                itemsIndexed(detail.popular, key = { index, track -> "${track.key.value}#$index" }) { index, track ->
                    DetailTrackRow(index + 1, track, PopularRowStyle, { actions.onPlayPopular(index) }, { actions.onTrackOptions(track) })
                }
            }
            if (detail.albums.isNotEmpty() || detail.singles.isNotEmpty()) {
                item(key = "discography") { Discography(detail, state.discography, actions) }
            }
            if (detail.related.isNotEmpty()) {
                item(key = "related") { FansAlsoLike(detail.related) { actions.onOpen(ContentTarget.Artist(it.key)) } }
            }
            artist.bio?.takeIf { it.isNotBlank() }?.let { bio -> item(key = "about") { AboutCard(bio) } }
        }
    }
}

@Composable
private fun Discography(
    detail: ArtistDetail,
    tab: DiscographyTab,
    actions: ArtistActions,
) {
    val tabs = DiscographyTab.entries
    Row(
        Modifier.fillMaxWidth().padding(horizontal = SIDE).padding(top = SECTION_TOP, bottom = HEADER_BOTTOM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { GlassSectionHeader(stringResource(R.string.detail_discography), titleStyle = DetailText.section) }
        SegmentedPills(
            options = listOf(stringResource(R.string.detail_albums), stringResource(R.string.detail_singles)),
            selectedIndex = tabs.indexOf(tab),
            onSelect = { actions.onSelectDiscography(tabs[it]) },
            modifier = Modifier.width(PILLS_WIDTH).testTag(DetailTags.DISCOGRAPHY_TAB + tab.name),
            height = PILLS_HEIGHT,
        )
    }
    val cards =
        when (tab) {
            DiscographyTab.Albums -> {
                detail.albums.map { album ->
                    DiscographyCard(album.key, album.title, album.artwork.best) { actions.onOpen(ContentTarget.Album(album.key)) }
                }
            }

            DiscographyTab.Singles -> {
                detail.singles.map { track ->
                    DiscographyCard(track.key.value, track.title, track.artwork.best) { actions.onPlaySingle(track) }
                }
            }
        }
    if (cards.isEmpty()) {
        EmptyTracks()
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth - SIDE * 2 - CARD_GAP * (CARD_COLUMNS - 1)) / CARD_COLUMNS
        LazyRow(contentPadding = PaddingValues(horizontal = SIDE), horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            items(cards, key = { it.key }) { card ->
                CollectionCard(
                    title = card.title,
                    artwork = card.artwork,
                    seed = card.key,
                    width = cardWidth,
                    height = CARD_HEIGHT,
                    onClick = card.onClick,
                    titleSize = CARD_TITLE,
                    opensPage = tab == DiscographyTab.Albums,
                )
            }
        }
    }
}

private data class DiscographyCard(
    val key: String,
    val title: String,
    val artwork: String?,
    val onClick: () -> Unit,
)

@Composable
private fun FansAlsoLike(
    related: List<Artist>,
    onOpen: (Artist) -> Unit,
) {
    GlassSectionHeader(
        stringResource(R.string.detail_fans_also_like),
        Modifier.padding(horizontal = SIDE).padding(top = SECTION_TOP, bottom = RELATED_HEADER_BOTTOM),
        titleStyle = DetailText.section,
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columnWidth = (maxWidth - SIDE * 2) / RELATED_COLUMNS
        LazyRow(contentPadding = PaddingValues(horizontal = SIDE)) {
            items(related, key = { it.key }) { artist ->
                val handoff = rememberArtworkHandoff(artist.avatar.thumbnail)
                Column(
                    Modifier
                        .width(columnWidth)
                        .bubblyClickable(onClick = handoff.opening { onOpen(artist) }, depth = BubbleDepth.Regular)
                        .testTag(DetailTags.RELATED),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircleAvatar(
                        model = artist.avatar.thumbnail,
                        contentDescription = null,
                        modifier = handoff.modifier,
                        size = RELATED_AVATAR,
                        placeholder = rememberArtworkPlaceholder(artist.key, null),
                    )
                    Spacer(Modifier.height(RELATED_NAME_GAP))
                    Text(
                        artist.name,
                        style = LumenTheme.typography.body.copy(fontSize = RELATED_NAME.sp),
                        color = LumenTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutCard(bio: String) {
    GlassCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SIDE)
                .padding(top = ABOUT_TOP)
                .testTag(DetailTags.ABOUT),
        shape = RoundedCornerShape(ABOUT_RADIUS),
        tone = GlassTone.Thin,
    ) {
        Column(Modifier.padding(horizontal = ABOUT_INSET, vertical = ABOUT_VERTICAL)) {
            EyebrowText(stringResource(R.string.detail_about))
            Spacer(Modifier.height(ABOUT_GAP))
            Text(
                bio,
                style = LumenTheme.typography.body.copy(fontSize = ABOUT_TEXT.sp, lineHeight = ABOUT_LINE.sp),
                color = LumenTheme.colors.textSecondary,
            )
        }
    }
}

private const val SHIMMER_ROWS = 5
private const val CARD_COLUMNS = 3
private const val CARD_TITLE = 14
private const val RELATED_COLUMNS = 4
private const val RELATED_NAME = 12
private const val ABOUT_TEXT = 13
private const val ABOUT_LINE = 17
private val SIDE = 21.dp
private val POPULAR_TOP = 12.dp
private val SECTION_TOP = 16.dp
private val HEADER_BOTTOM = 4.dp
private val RELATED_HEADER_BOTTOM = 8.dp
private val PILLS_WIDTH = 144.dp
private val PILLS_HEIGHT = 34.dp
private val CARD_GAP = 7.dp
private val CARD_HEIGHT = 64.dp
private val RELATED_AVATAR = 41.dp
private val RELATED_NAME_GAP = 8.dp
private val ABOUT_TOP = 18.dp
private val ABOUT_RADIUS = 26.dp
private val ABOUT_INSET = 13.dp
private val ABOUT_VERTICAL = 12.dp
private val ABOUT_GAP = 6.dp
