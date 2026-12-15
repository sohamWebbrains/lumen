package com.lumen.music.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.LocalArtworkPalette
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.launch

@Composable
fun ShareSheet(
    track: Track,
    targets: List<ShareTarget>,
    onShare: (ShareTarget, ImageBitmap?) -> Unit,
    modifier: Modifier = Modifier,
) = CardShareSheet(stringResource(R.string.share_title), targets, onShare, modifier) { cardModifier -> ShareCard(track, cardModifier) }

@Composable
fun CardShareSheet(
    title: String,
    targets: List<ShareTarget>,
    onShare: (ShareTarget, ImageBitmap?) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (Modifier) -> Unit,
) {
    val colors = LumenTheme.colors
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(ShareTags.SHEET),
    ) {
        Text(
            title,
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
        Spacer(Modifier.height(CARD_TOP))
        card(
            Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = CARD_MAX_WIDTH)
                .recordInto(layer)
                .testTag(ShareTags.CARD),
        )
        Spacer(Modifier.height(TARGETS_TOP))
        EyebrowText(stringResource(R.string.share_to), Modifier.padding(start = EYEBROW_INSET))
        Spacer(Modifier.height(TARGETS_GAP))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(TARGETS_GAP),
        ) {
            targets.forEach { target ->
                ShareTargetBubble(target) {
                    if (target == ShareTarget.CopyLink) {
                        onShare(target, null)
                    } else {
                        scope.launch { onShare(target, layer.toImageBitmap()) }
                    }
                }
            }
        }
    }
}

fun Modifier.recordInto(layer: GraphicsLayer): Modifier =
    drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }

@Composable
fun ShareCard(
    track: Track,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val palette = LocalArtworkPalette.current
    val shape = LumenTheme.shapes.xl
    val top = lerp(colors.bgDeep, palette.darkVibrant, TINT_TOP)
    val bottom = lerp(colors.bgBase, palette.muted, TINT_BOTTOM)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, colors.glassBorder, shape)
            .padding(CARD_PADDING),
    ) {
        LumenWordmark()
        Spacer(Modifier.height(WORDMARK_GAP))
        ArtworkImage(
            model = track.artwork.best,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = LumenTheme.shapes.lg,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Spacer(Modifier.height(ART_GAP))
        track.album?.title?.takeIf { it.isNotBlank() }?.let { album ->
            EyebrowText(album)
            Spacer(Modifier.height(EYEBROW_GAP))
        }
        Text(
            track.title,
            style = LumenTheme.typography.bigTitle.copy(fontSize = CARD_TITLE.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            track.artist.name,
            style = LumenTheme.typography.lead.copy(fontSize = CARD_ARTIST.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShareTargetBubble(
    target: ShareTarget,
    onClick: () -> Unit,
) {
    val label = shareLabel(target)
    Column(
        Modifier.widthIn(max = TARGET_WIDTH.withText()).testTag(ShareTags.target(target)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassIconButton(shareIcon(target), label, onClick, size = TARGET_BUBBLE)
        Spacer(Modifier.height(LABEL_GAP))
        Text(
            label,
            style = LumenTheme.typography.caption.copy(fontSize = LABEL_SIZE.sp),
            color = LumenTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun shareIcon(target: ShareTarget): ImageVector =
    when (target) {
        ShareTarget.CopyLink -> LumenIcons.Link
        ShareTarget.SaveImage -> LumenIcons.Image
        ShareTarget.Instagram -> LumenIcons.PhotoCamera
        ShareTarget.WhatsApp -> LumenIcons.Share
        ShareTarget.More -> LumenIcons.MoreHoriz
    }

@Composable
private fun shareLabel(target: ShareTarget): String =
    stringResource(
        when (target) {
            ShareTarget.CopyLink -> R.string.share_copy_link
            ShareTarget.SaveImage -> R.string.share_save_image
            ShareTarget.Instagram -> R.string.share_instagram
            ShareTarget.WhatsApp -> R.string.share_whatsapp
            ShareTarget.More -> R.string.share_more
        },
    )

private const val TITLE_SIZE = 28
private const val CARD_TITLE = 26
private const val CARD_ARTIST = 17
private const val LABEL_SIZE = 13
private const val TINT_TOP = 0.35f
private const val TINT_BOTTOM = 0.18f
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val TITLE_TOP = 6.dp
private val CARD_TOP = 22.dp
private val CARD_MAX_WIDTH = 300.dp
private val CARD_PADDING = 18.dp
private val WORDMARK_GAP = 14.dp
private val ART_GAP = 16.dp
private val EYEBROW_GAP = 6.dp
private val TARGETS_TOP = 26.dp
private val TARGETS_GAP = 14.dp
private val EYEBROW_INSET = 2.dp
private val TARGET_WIDTH = 76.dp
private val TARGET_BUBBLE = 52.dp
private val LABEL_GAP = 8.dp
