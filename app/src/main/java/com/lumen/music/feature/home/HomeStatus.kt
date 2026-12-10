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
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.mix.rememberMixArt
import com.lumen.music.feature.mix.subtitle
import com.lumen.music.feature.mix.title

@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    val colors = LumenTheme.colors
    GlassSurface(
        modifier = modifier.testTag(HomeTags.OFFLINE_BANNER),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
    ) {
        Row(
            Modifier.padding(horizontal = BANNER_PADDING, vertical = BANNER_VERTICAL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BANNER_GAP),
        ) {
            Icon(LumenIcons.WifiOff, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(BANNER_ICON))
            Text(stringResource(R.string.home_offline_banner), style = LumenTheme.typography.caption, color = colors.textSecondary)
        }
    }
}

@Composable
fun SectionRetry(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .bubblyClickable(onClick = onRetry, depth = BubbleDepth.Subtle)
                .testTag(HomeTags.SECTION_RETRY),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
    ) {
        Row(
            Modifier.padding(horizontal = BANNER_PADDING, vertical = RETRY_VERTICAL),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BANNER_GAP),
        ) {
            Icon(LumenIcons.Refresh, contentDescription = null, tint = colors.accent, modifier = Modifier.size(BANNER_ICON))
            Text(
                stringResource(R.string.home_section_error),
                style = LumenTheme.typography.body,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(stringResource(R.string.onboarding_retry), style = LumenTheme.typography.bodyStrong, color = colors.accent)
        }
    }
}

@Composable
fun OrbImage(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Image(painterResource(R.drawable.lumen_orb), contentDescription = null, modifier = modifier.size(size))
}

private val BANNER_PADDING = 14.dp
private val BANNER_VERTICAL = 8.dp
private val RETRY_VERTICAL = 12.dp
private val BANNER_GAP = 8.dp
private val BANNER_ICON = 16.dp
