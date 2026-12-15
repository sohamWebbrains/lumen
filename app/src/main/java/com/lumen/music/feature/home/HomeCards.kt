package com.lumen.music.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.MixArtwork
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.mix.rememberMixArt
import com.lumen.music.feature.mix.subtitle
import com.lumen.music.feature.mix.title

@Composable
fun ShortcutCard(
    shortcut: Shortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        if (shortcut.kind ==
            ShortcutKind.Liked
        ) {
            stringResource(R.string.home_liked_songs)
        } else {
            shortcut.mix?.title() ?: shortcut.title
        }
    val handoff = rememberArtworkHandoff(shortcut.imageUrl, enabled = shortcut.kind != ShortcutKind.Liked)
    GlassCard(
        modifier = modifier.height(SHORTCUT_HEIGHT.withText()).testTag(HomeTags.SHORTCUT),
        onClick = handoff.opening(onClick),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
    ) {
        Row(Modifier.fillMaxSize().padding(start = SHORTCUT_INSET, end = SHORTCUT_END), verticalAlignment = Alignment.CenterVertically) {
            ShortcutArt(shortcut, handoff.modifier.size(SHORTCUT_ART))
            Spacer(Modifier.width(SHORTCUT_GAP))
            Text(
                text = title,
                style = LumenTheme.typography.bodyStrong.copy(fontSize = SHORTCUT_TEXT.sp),
                color = LumenTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShortcutArt(
    shortcut: Shortcut,
    modifier: Modifier,
) {
    val shape = LumenTheme.shapes.circle
    when {
        shortcut.mix != null -> {
            MixArtwork(rememberMixArt(shortcut.mix), modifier, shape)
        }

        shortcut.kind == ShortcutKind.Liked -> {
            val colors = LumenTheme.colors
            Box(
                modifier.background(Brush.linearGradient(listOf(colors.accent, colors.accentGradientEnd)), shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LumenIcons.FavoriteFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(LIKED_ICON))
            }
        }

        else -> {
            ArtworkImage(
                shortcut.imageUrl,
                contentDescription = null,
                modifier = modifier,
                shape = shape,
                placeholder = rememberArtworkPlaceholder(shortcut.id, null),
            )
        }
    }
}

@Composable
fun MixCard(
    mix: Mix,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val handoff = rememberArtworkHandoff(null)
    GlassCard(
        modifier = modifier.size(MIX_CARD_WIDTH.withText(), MIX_CARD_HEIGHT.withText()).testTag(HomeTags.MIX_CARD),
        onClick = handoff.opening(onClick),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        MixArtwork(rememberMixArt(mix), handoff.modifier.fillMaxSize(), LumenTheme.shapes.lg)
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(SCRIM_START to Color.Transparent, 1f to Color.Black.copy(alpha = SCRIM_ALPHA)),
                    )
                },
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = MIX_TEXT_INSET, vertical = MIX_TEXT_BOTTOM)) {
            Text(mix.title(), style = mixTitleStyle(), color = Color.White, maxLines = 1)
            Text(
                mix.subtitle(),
                style = mixSubtitleStyle(),
                color = Color.White.copy(alpha = SUBTITLE_ALPHA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun mixTitleStyle(size: Int = MIX_TITLE_SIZE) =
    LumenTheme.typography.sectionTitle.copy(
        fontSize = size.sp,
        lineHeight =
            (
                size +
                    MIX_LINE_EXTRA
            ).sp,
        fontWeight = FontWeight.Bold,
    )

@Composable
fun mixSubtitleStyle() = LumenTheme.typography.body.copy(fontSize = MIX_SUBTITLE_SIZE.sp, lineHeight = MIX_SUBTITLE_LINE.sp)

@Composable
fun TrackCard(
    track: Track,
    onClick: () -> Unit,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.size(width, TRACK_CARD_HEIGHT.withText()).testTag(HomeTags.TRENDING_CARD),
        onClick = onClick,
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = TRACK_CARD_INSET, end = TRACK_CARD_END),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(TRACK_CARD_ART),
                shape = LumenTheme.shapes.sm,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(SHORTCUT_GAP))
            Column {
                Text(
                    track.title,
                    style = LumenTheme.typography.bodyStrong,
                    color = LumenTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.caption,
                    color = LumenTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CollectionCard(
    title: String,
    subtitle: String,
    artwork: Artwork,
    seed: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circle: Boolean = false,
    opensPage: Boolean = true,
) {
    val handoff = rememberArtworkHandoff(artwork.best, enabled = opensPage)
    Column(
        modifier
            .width(COLLECTION_WIDTH)
            .bubblyClickable(onClick = handoff.opening(onClick), depth = BubbleDepth.Subtle, role = Role.Button),
    ) {
        ArtworkImage(
            artwork.best,
            contentDescription = null,
            modifier = handoff.modifier.size(COLLECTION_WIDTH),
            shape = if (circle) CircleShape else LumenTheme.shapes.md,
            placeholder = rememberArtworkPlaceholder(seed, null),
        )
        Spacer(Modifier.height(COLLECTION_TEXT_GAP))
        Text(
            title,
            style = LumenTheme.typography.bodyStrong,
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                style = LumenTheme.typography.caption,
                color = LumenTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FreshTile(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier =
            modifier
                .size(FRESH_WIDTH, FRESH_HEIGHT)
                .testTag(HomeTags.FRESH_TILE)
                .semantics { contentDescription = "${track.title}, ${track.artist.name}" },
        onClick = onClick,
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Thin,
    ) {
        ArtworkImage(
            track.artwork.best,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            shape = LumenTheme.shapes.lg,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = FRESH_SCRIM), Color.Transparent))) },
        )
        BasicText(
            text = track.title,
            style = freshTitleStyle().copy(color = Color.White),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = FRESH_MIN_SIZE.sp, maxFontSize = FRESH_TITLE_SIZE.sp),
            modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = FRESH_INSET),
        )
    }
}

@Composable
private fun freshTitleStyle() =
    LumenTheme.typography.rowTitle.copy(fontSize = FRESH_TITLE_SIZE.sp, lineHeight = FRESH_TITLE_LINE.sp, fontWeight = FontWeight.Bold)

@Composable
fun ArtistBubble(
    artist: RecentArtist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val handoff = rememberArtworkHandoff(artist.avatarUrl)
    Column(
        modifier =
            modifier
                .width(ARTIST_WIDTH)
                .bubblyClickable(onClick = handoff.opening(onClick), depth = BubbleDepth.Subtle, role = Role.Button)
                .testTag(HomeTags.ARTIST),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircleAvatar(
            model = artist.avatarUrl,
            contentDescription = null,
            modifier = handoff.modifier,
            size = ARTIST_AVATAR,
            placeholder = rememberArtworkPlaceholder(artist.key, null),
        )
        Spacer(Modifier.height(ARTIST_NAME_GAP))
        Text(
            artist.name,
            style = LumenTheme.typography.caption,
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

val SHORTCUT_HEIGHT = 39.dp
val MIX_CARD_WIDTH = 226.dp
val MIX_CARD_HEIGHT = 110.dp
val TRACK_CARD_HEIGHT = 48.dp
val FRESH_WIDTH = 118.dp
val COLLECTION_WIDTH = 140.dp
val COLLECTION_HEIGHT = 190.dp
val FRESH_HEIGHT = 56.dp
val ARTIST_WIDTH = 74.dp
val ARTIST_AVATAR = 46.dp
private val SHORTCUT_ART = 32.dp
private val SHORTCUT_INSET = 4.dp
private val SHORTCUT_END = 14.dp
private val SHORTCUT_GAP = 9.dp
private val LIKED_ICON = 18.dp
private val MIX_TEXT_INSET = 14.dp
private val MIX_TEXT_BOTTOM = 10.dp
private val TRACK_CARD_ART = 36.dp
private val COLLECTION_TEXT_GAP = 8.dp
private val TRACK_CARD_INSET = 6.dp
private val TRACK_CARD_END = 14.dp
private val FRESH_INSET = 12.dp
private val ARTIST_NAME_GAP = 6.dp
private const val SCRIM_ALPHA = 0.55f
private const val SCRIM_START = 0.35f
private const val SUBTITLE_ALPHA = 0.85f
private const val FRESH_SCRIM = 0.45f
private const val MIX_TITLE_SIZE = 20
private const val MIX_LINE_EXTRA = 4
private const val MIX_SUBTITLE_SIZE = 14
private const val MIX_SUBTITLE_LINE = 18
private const val FRESH_TITLE_SIZE = 19
private const val FRESH_MIN_SIZE = 13
private const val SHORTCUT_TEXT = 15
private const val FRESH_TITLE_LINE = 22
