package com.lumen.music.feature.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.SourceBadge
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.search.TopResult
import com.lumen.music.feature.genre.GenrePresentation
import com.lumen.music.navigation.ContentTarget

@Composable
fun TopResultCard(
    result: TopResult,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val content = topContent(result)
    val handoff = rememberArtworkHandoff(content.imageUrl, enabled = result !is TopResult.Song)
    GlassCard(
        modifier = modifier.fillMaxWidth().height(TOP_HEIGHT.withText()).testTag(SearchTags.TOP_RESULT),
        onClick = handoff.opening(onClick),
        shape = LumenTheme.shapes.md,
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        Row(Modifier.fillMaxSize().padding(TOP_INSET), verticalAlignment = Alignment.CenterVertically) {
            val artModifier = handoff.modifier.size(TOP_ART)
            if (result is TopResult.ArtistResult) {
                CircleAvatar(
                    content.imageUrl,
                    contentDescription = null,
                    modifier = handoff.modifier,
                    size = TOP_ART,
                    placeholder = rememberArtworkPlaceholder(content.seed, null),
                )
            } else {
                ArtworkImage(
                    content.imageUrl,
                    contentDescription = null,
                    modifier = artModifier,
                    shape = LumenTheme.shapes.xs,
                    placeholder = rememberArtworkPlaceholder(content.seed, content.genre),
                )
            }
            Spacer(Modifier.width(TOP_GAP))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                EyebrowText(stringResource(content.kind))
                Spacer(Modifier.height(TOP_EYEBROW_GAP))
                Text(
                    content.title,
                    style =
                        LumenTheme.typography.sectionTitle.copy(
                            fontSize = TOP_TITLE.sp,
                            lineHeight = TOP_TITLE_LINE.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(TOP_SUBTITLE_GAP))
                Text(
                    content.subtitle,
                    style = LumenTheme.typography.lead,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (result is TopResult.Song) {
            PlayBubble(
                isPlaying = false,
                onClick = onPlay,
                size = TOP_PLAY,
                modifier = Modifier.align(Alignment.BottomEnd).padding(TOP_INSET).testTag(SearchTags.TOP_PLAY),
            )
        }
    }
}

private data class TopContent(
    val kind: Int,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val seed: String,
    val genre: String? = null,
)

@Composable
private fun topContent(result: TopResult): TopContent =
    when (result) {
        is TopResult.Song -> {
            TopContent(
                R.string.search_kind_song,
                result.track.title,
                result.track.artist.name,
                result.track.artwork.best,
                result.track.key.value,
                result.track.genre,
            )
        }

        is TopResult.ArtistResult -> {
            TopContent(
                R.string.search_kind_artist,
                result.artist.name,
                stringResource(R.string.search_kind_artist),
                result.artist.avatar.best,
                result.artist.key,
            )
        }

        is TopResult.AlbumResult -> {
            TopContent(
                R.string.search_kind_album,
                result.album.title,
                result.album.artist.name,
                result.album.artwork.best,
                result.album.key,
            )
        }

        is TopResult.PlaylistResult -> {
            TopContent(
                R.string.search_kind_playlist,
                result.playlist.title,
                result.playlist.owner.orEmpty(),
                result.playlist.artwork.best,
                result.playlist.key,
            )
        }
    }

fun TopResult.target(): ContentTarget? =
    when (this) {
        is TopResult.Song -> null
        is TopResult.ArtistResult -> ContentTarget.Artist(artist.key)
        is TopResult.AlbumResult -> ContentTarget.Album(album.key)
        is TopResult.PlaylistResult -> ContentTarget.Playlist(playlist.key)
    }

@Composable
fun ShimmerRows(
    count: Int,
    modifier: Modifier = Modifier,
    withTopCard: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(ROW_SPACING)) {
        if (withTopCard) {
            ShimmerGlass(Modifier.fillMaxWidth().height(TOP_HEIGHT.withText()).testTag(SearchTags.SHIMMER), LumenTheme.shapes.md)
            Spacer(Modifier.height(ROW_SPACING))
        }
        repeat(count) {
            ShimmerGlass(Modifier.fillMaxWidth().height(ROW_HEIGHT.withText()).testTag(SearchTags.SHIMMER), LumenTheme.shapes.md)
        }
    }
}

private val TOP_INSET = 11.dp
private val TOP_ART = 122.dp
private val TOP_GAP = 14.dp
private val TOP_PLAY = 40.dp
private val TOP_EYEBROW_GAP = 6.dp
private val TOP_SUBTITLE_GAP = 6.dp
private const val TOP_TITLE = 24
private const val TOP_TITLE_LINE = 28
