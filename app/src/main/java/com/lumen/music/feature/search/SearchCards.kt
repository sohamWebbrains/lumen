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
import androidx.compose.ui.graphics.Color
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
fun GenreTile(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = GenrePresentation.look(genre)
    val shape = LumenTheme.shapes.sm
    val dark = LumenTheme.colors.isDark
    val tintStart = if (dark) TINT_START else LIGHT_TINT_START
    val tintEnd = if (dark) TINT_END else LIGHT_TINT_END
    GlassCard(
        modifier = modifier.height(TILE_HEIGHT.withText()).testTag(SearchTags.GENRE_TILE + genre.id),
        onClick = onClick,
        shape = shape,
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .drawBehind {
                    drawRect(
                        Brush.linearGradient(
                            listOf(look.tint.copy(alpha = tintStart), look.tint.copy(alpha = tintEnd)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    )
                },
        ) {
            Image(
                painter = painterResource(look.art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = TILE_ART_TOP)
                        .size(TILE_ART)
                        .graphicsLayer { rotationZ = TILE_ART_ROTATION }
                        .clip(LumenTheme.shapes.xs),
            )
            Text(
                text = genre.title,
                style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(start = TILE_TEXT_START, top = TILE_TEXT_TOP),
            )
        }
    }
}

@Composable
fun SongRow(
    track: Track,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    ResultRowShell(onClick = onClick, modifier = modifier.testTag(SearchTags.SONG)) {
        ArtworkImage(
            track.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(ROW_ART),
            shape = LumenTheme.shapes.xs,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Spacer(Modifier.width(ROW_GAP))
        RowTexts(track.title, track.artist.name, Modifier.weight(1f))
        SourceBadge(track.source, size = BADGE_SIZE, labelSize = BADGE_TEXT.sp)
        Box(
            Modifier
                .size(MORE_TOUCH)
                .bubblyClickable(onClick = onMore, depth = BubbleDepth.Subtle)
                .testTag(SearchTags.SONG_MORE),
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

@Composable
fun EntityRow(
    title: String,
    subtitle: String,
    seed: String,
    imageUrl: String?,
    circle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val handoff = rememberArtworkHandoff(imageUrl)
    ResultRowShell(onClick = handoff.opening(onClick), modifier = modifier.testTag(SearchTags.ENTITY)) {
        if (circle) {
            CircleAvatar(
                model = imageUrl,
                contentDescription = null,
                modifier = handoff.modifier,
                size = ROW_ART,
                placeholder = rememberArtworkPlaceholder(seed, null),
            )
        } else {
            ArtworkImage(
                imageUrl,
                contentDescription = null,
                modifier = handoff.modifier.size(ROW_ART),
                shape = LumenTheme.shapes.xs,
                placeholder = rememberArtworkPlaceholder(seed, null),
            )
        }
        Spacer(Modifier.width(ROW_GAP))
        RowTexts(title, subtitle, Modifier.weight(1f))
        Icon(
            LumenIcons.ChevronRight,
            contentDescription = null,
            tint = LumenTheme.colors.textSecondary,
            modifier = Modifier.padding(end = CHEVRON_END).size(CHEVRON),
        )
    }
}

@Composable
fun PlaylistRow(
    playlist: Playlist,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    EntityRow(
        title = playlist.title,
        subtitle =
            playlist.owner?.let { stringResource(R.string.search_subtitle_playlist, it) } ?: stringResource(R.string.search_kind_playlist),
        seed = playlist.key,
        imageUrl = playlist.artwork.thumbnail,
        circle = false,
        onClick = { onOpen(ContentTarget.Playlist(playlist.key)) },
        modifier = modifier,
    )
}

@Composable
fun AlbumRow(
    album: Album,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    EntityRow(
        title = album.title,
        subtitle = stringResource(R.string.search_subtitle_album, album.artist.name),
        seed = album.key,
        imageUrl = album.artwork.thumbnail,
        circle = false,
        onClick = { onOpen(ContentTarget.Album(album.key)) },
        modifier = modifier,
    )
}

@Composable
fun ArtistRow(
    artist: Artist,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    EntityRow(
        title = artist.name,
        subtitle = stringResource(R.string.search_kind_artist),
        seed = artist.key,
        imageUrl = artist.avatar.thumbnail,
        circle = true,
        onClick = { onOpen(ContentTarget.Artist(artist.key)) },
        modifier = modifier,
    )
}

@Composable
private fun ResultRowShell(
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth().height(ROW_HEIGHT.withText()),
        onClick = onClick,
        shape = LumenTheme.shapes.md,
        tone = GlassTone.Thin,
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = ROW_INSET, end = ROW_END),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun RowTexts(
    title: String,
    subtitle: String,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(
            title,
            style = LumenTheme.typography.rowTitle,
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = LumenTheme.typography.body,
            color = LumenTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

val ROW_HEIGHT = 62.dp
val ROW_SPACING = 8.dp
val TILE_HEIGHT = 79.dp
val TOP_HEIGHT = 145.dp
private val ROW_ART = 42.dp
private val ROW_INSET = 11.dp
private val ROW_END = 4.dp
private val ROW_GAP = 12.dp
private val BADGE_SIZE = 22.dp
private const val BADGE_TEXT = 11
private val MORE_TOUCH = 40.dp
private val MORE_ICON = 24.dp
private val CHEVRON = 24.dp
private val CHEVRON_END = 10.dp
private val TILE_ART = 76.dp
private val TILE_ART_TOP = 28.dp
private const val TILE_ART_ROTATION = 18f
private val TILE_TEXT_START = 13.dp
private val TILE_TEXT_TOP = 12.dp
private const val TINT_START = 0.78f
private const val TINT_END = 0.5f
private const val LIGHT_TINT_START = 0.94f
private const val LIGHT_TINT_END = 0.82f
