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
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.home.SectionRetry
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.search.SectionHeader
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.navigation.ContentTarget

@Composable
internal fun ArtistsRow(
    state: GenreUiState,
    columnWidth: Dp,
    actions: GenreActions,
) {
    val dimens = LumenTheme.dimens
    when (val artists = state.artists) {
        SectionState.Failed -> {
            SectionRetry({ actions.onRetry(GenreSection.Artists) }, Modifier.padding(horizontal = dimens.screenPadding))
        }

        SectionState.Loading -> {
            Row(Modifier.padding(horizontal = dimens.screenPadding).padding(top = HEADER_GAP)) {
                repeat(ARTIST_COLUMNS) {
                    Box(Modifier.width(columnWidth), contentAlignment = Alignment.Center) {
                        ShimmerGlass(Modifier.size(ARTIST_AVATAR).testTag(GenreTags.SHIMMER), LumenTheme.shapes.circle)
                    }
                }
            }
        }

        is SectionState.Ready -> {
            LazyRow(contentPadding = PaddingValues(start = dimens.screenPadding, end = dimens.screenPadding, top = HEADER_GAP)) {
                itemsIndexed(artists.items, key = { _, artist -> artist.key }) { _, artist ->
                    ArtistColumn(
                        artist = artist,
                        following = artist.key in state.following,
                        width = columnWidth,
                        onOpen = { actions.onOpen(ContentTarget.Artist(artist.key)) },
                        onToggleFollow = { actions.onToggleFollow(artist) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistColumn(
    artist: GenreArtist,
    following: Boolean,
    width: Dp,
    onOpen: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val colors = LumenTheme.colors
    val handoff = rememberArtworkHandoff(artist.avatarUrl)
    Column(
        Modifier
            .width(width)
            .bubblyClickable(onClick = handoff.opening(onOpen), depth = BubbleDepth.Subtle, role = Role.Button)
            .testTag(GenreTags.ARTIST),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            CircleAvatar(
                model = artist.avatarUrl,
                contentDescription = null,
                modifier = handoff.modifier,
                size = ARTIST_AVATAR,
                placeholder = rememberArtworkPlaceholder(artist.key, null),
            )
            FollowBadge(
                following = following,
                name = artist.name,
                onClick = onToggleFollow,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = BADGE_SHIFT, y = BADGE_SHIFT),
            )
        }
        Spacer(Modifier.height(ARTIST_NAME_GAP))
        Text(
            artist.name,
            style = LumenTheme.typography.body,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = ARTIST_NAME_PADDING),
        )
    }
}

@Composable
private fun FollowBadge(
    following: Boolean,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    val label = stringResource(if (following) R.string.cd_unfollow else R.string.cd_follow, name)
    val fill = if (following) colors.accentFill else null
    Box(
        modifier
            .size(BADGE_TOUCH)
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Deep)
            .semantics { contentDescription = label }
            .testTag(GenreTags.FOLLOW),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(BADGE_SIZE)
                .clip(LumenTheme.shapes.circle)
                .then(if (fill != null) Modifier.background(fill) else Modifier.background(colors.bgDeep.copy(alpha = BADGE_GLASS)))
                .border(1.dp, colors.glassBorder, LumenTheme.shapes.circle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (following) LumenIcons.Check else LumenIcons.Add,
                contentDescription = null,
                tint = if (following) colors.onAccent else colors.textPrimary,
                modifier = Modifier.size(BADGE_ICON),
            )
        }
    }
}

private const val BADGE_GLASS = 0.85f
private val ARTIST_AVATAR = 46.dp
private val ARTIST_NAME_GAP = 6.dp
private val ARTIST_NAME_PADDING = 4.dp
private val BADGE_TOUCH = 28.dp
private val BADGE_SIZE = 20.dp
private val BADGE_ICON = 14.dp
private val BADGE_SHIFT = 8.dp
