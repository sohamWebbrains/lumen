package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LocalMinimumTint
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.domain.model.SourceId

@Composable
fun SourceBadge(
    source: SourceId,
    modifier: Modifier = Modifier,
    size: Dp = BADGE_HEIGHT,
    labelSize: TextUnit = LABEL_SIZE,
) {
    val colors = LumenTheme.colors
    val pill = LumenTheme.shapes.pill
    Box(
        modifier =
            modifier
                .height(size.withText())
                .widthIn(min = size)
                .background(LumenTheme.glass.tintFor(GlassTone.Thin, colors, LocalMinimumTint.current), pill)
                .border(1.dp, colors.glassBorder, pill)
                .padding(horizontal = BADGE_PADDING)
                .semantics { contentDescription = source.displayName },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = source.shortLabel,
            style = LumenTheme.typography.captionSmall.copy(fontSize = labelSize, fontWeight = FontWeight.Bold),
            color = colors.textSecondary,
        )
    }
}

private val BADGE_HEIGHT = 18.dp
private val BADGE_PADDING = 5.dp
private val LABEL_SIZE = 10.sp
