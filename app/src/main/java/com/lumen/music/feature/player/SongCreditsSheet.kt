package com.lumen.music.feature.player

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.detail.DetailHairline

fun OverlayController.showCredits(track: Track) {
    showSheet { SongCreditsContent(track) }
}

@Composable
fun SongCreditsContent(
    track: Track,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val rows = creditRows(track)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(CreditsTags.SHEET),
    ) {
        Text(
            stringResource(R.string.credits_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
        Spacer(Modifier.height(HEADER_GAP))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(ART),
                shape = LumenTheme.shapes.sm,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ART_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = LumenTheme.typography.sectionTitle.copy(fontSize = TRACK_TITLE.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.body.copy(fontSize = ARTIST_SIZE.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(ROWS_GAP))
        rows.forEachIndexed { index, row ->
            CreditRow(row)
            if (index < rows.lastIndex) DetailHairline(Modifier.padding(horizontal = ROW_INSET))
        }
    }
}

data class CreditLine(
    val label: Int,
    val value: String,
    val link: String?,
    val tag: String,
)

@Composable
private fun creditRows(track: Track): List<CreditLine> {
    val credits = track.credits
    val written = credits?.writtenBy.orEmpty().filter { it.isNotBlank() }
    val produced = credits?.producedBy.orEmpty().filter { it.isNotBlank() }
    return buildList {
        add(CreditLine(R.string.credits_performed_by, track.artist.name, null, CreditsTags.PERFORMED))
        if (written.isNotEmpty()) add(CreditLine(R.string.credits_written_by, written.joinToString(JOINER), null, CreditsTags.WRITTEN))
        if (produced.isNotEmpty()) add(CreditLine(R.string.credits_produced_by, produced.joinToString(JOINER), null, CreditsTags.PRODUCED))
        add(CreditLine(R.string.credits_source, track.source.displayName, track.shareUrl, CreditsTags.SOURCE))
        val license = track.license
        add(
            CreditLine(
                R.string.credits_license,
                license?.name ?: stringResource(R.string.credits_license_unspecified),
                license?.url,
                CreditsTags.LICENSE,
            ),
        )
    }
}

@Composable
private fun CreditRow(line: CreditLine) {
    val uriHandler = LocalUriHandler.current
    val colors = LumenTheme.colors
    val label = stringResource(line.label)
    val clickable =
        if (line.link != null) {
            Modifier.bubblyClickable(
                onClick = { runCatching { uriHandler.openUri(line.link) } },
                depth = BubbleDepth.Subtle,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_open_link, line.value),
            )
        } else {
            Modifier
        }
    Column(
        Modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(horizontal = ROW_INSET, vertical = ROW_VERTICAL)
            .testTag(line.tag),
    ) {
        EyebrowText(label)
        Spacer(Modifier.height(VALUE_GAP))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                line.value,
                style = LumenTheme.typography.sectionTitle.copy(fontSize = VALUE_SIZE.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (line.link != null) {
                Spacer(Modifier.width(LINK_GAP))
                Icon(LumenIcons.Link, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(LINK_ICON))
            }
        }
    }
}

object CreditsTags {
    const val SHEET = "credits_sheet"
    const val PERFORMED = "credits_performed"
    const val WRITTEN = "credits_written"
    const val PRODUCED = "credits_produced"
    const val SOURCE = "credits_source"
    const val LICENSE = "credits_license"
}

private const val JOINER = " · "
private const val TITLE_SIZE = 28
private const val TRACK_TITLE = 19
private const val VALUE_SIZE = 17
private const val ARTIST_SIZE = 14
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 40.dp
private val TITLE_TOP = 6.dp
private val HEADER_GAP = 30.dp
private val ART = 59.dp
private val ART_GAP = 14.dp
private val ROWS_GAP = 10.dp
private val ROW_INSET = 4.dp
private val ROW_VERTICAL = 17.dp
private val VALUE_GAP = 12.dp
private val LINK_GAP = 8.dp
private val LINK_ICON = 18.dp
