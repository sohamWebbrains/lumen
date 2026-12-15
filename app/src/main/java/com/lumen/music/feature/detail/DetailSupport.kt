package com.lumen.music.feature.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.HeroHandoff
import com.lumen.music.core.ui.overlay.OverlayController

fun Context.shareLink(
    title: String,
    url: String,
    chooserTitle: String,
) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n$url")
        }
    try {
        startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        return
    }
}

data class CollectionOption(
    val icon: ImageVector,
    val label: String,
    val tag: String,
    val onClick: () -> Unit,
)

data class CollectionHeader(
    val title: String,
    val subtitle: String?,
    val artwork: String?,
    val placeholder: MixArtSpec,
)

fun OverlayController.showCollectionOptions(
    header: CollectionHeader,
    options: List<CollectionOption>,
) {
    showSheet { scope ->
        CollectionOptionsContent(
            header = header,
            options =
                options.map { option ->
                    option.copy(
                        onClick = {
                            scope.dismiss()
                            option.onClick()
                        },
                    )
                },
        )
    }
}

@Composable
fun CollectionOptionsContent(
    header: CollectionHeader,
    options: List<CollectionOption>,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = LumenTheme.dimens.screenPadding)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(DetailTags.COLLECTION_OPTIONS),
        verticalArrangement = Arrangement.spacedBy(OPTION_GAP),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                header.artwork,
                contentDescription = null,
                modifier = Modifier.size(HEADER_ART),
                shape = LumenTheme.shapes.xs,
                placeholder = header.placeholder,
            )
            Spacer(Modifier.width(HEADER_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    header.title,
                    style = LumenTheme.typography.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                header.subtitle?.let {
                    Text(
                        it,
                        style = LumenTheme.typography.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(OPTION_GAP))
        options.forEach { option ->
            GlassRow(
                title = option.label,
                onClick = option.onClick,
                modifier = Modifier.testTag(option.tag),
                artwork = {
                    Icon(option.icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.align(Alignment.Center))
                },
            )
        }
    }
}

@Composable
fun BoxScope.DetailShimmer(
    coverSize: Dp,
    rows: Int,
    topGap: Dp = 0.dp,
    arriving: HeroHandoff? = null,
    placeholder: MixArtSpec? = null,
) {
    val pad = LumenTheme.dimens.screenPadding
    Column(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(top = DetailBarHeight.withText() + topGap)
            .testTag(DetailTags.SHIMMER),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (coverSize > 0.dp) {
            if (arriving != null) {
                ArtworkImage(
                    arriving.arriving?.preview,
                    contentDescription = null,
                    modifier = arriving.modifier.size(coverSize).testTag(DetailTags.ARRIVING),
                    shape = LumenTheme.shapes.xl,
                    placeholder = placeholder,
                )
            } else {
                ShimmerGlass(Modifier.size(coverSize), shape = LumenTheme.shapes.xl)
            }
            Spacer(Modifier.height(SHIMMER_GAP))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = pad), verticalArrangement = Arrangement.spacedBy(SHIMMER_ROW_GAP)) {
            ShimmerGlass(Modifier.width(TITLE_WIDTH).height(TITLE_HEIGHT), shape = LumenTheme.shapes.xs)
            ShimmerGlass(Modifier.width(META_WIDTH).height(META_HEIGHT), shape = LumenTheme.shapes.xs)
            Spacer(Modifier.height(SHIMMER_ROW_GAP))
            repeat(rows) {
                Box(Modifier.fillMaxWidth().height(ROW_HEIGHT)) {
                    ShimmerGlass(Modifier.fillMaxWidth().height(ROW_HEIGHT), shape = LumenTheme.shapes.sm)
                }
            }
        }
    }
}

private val SHEET_BOTTOM = 16.dp
private val OPTION_GAP = 8.dp
private val HEADER_ART = 52.dp
private val HEADER_GAP = 12.dp
private val SHIMMER_GAP = 28.dp
private val SHIMMER_ROW_GAP = 12.dp
private val TITLE_WIDTH = 220.dp
private val TITLE_HEIGHT = 34.dp
private val META_WIDTH = 170.dp
private val META_HEIGHT = 18.dp
private val ROW_HEIGHT = 44.dp
