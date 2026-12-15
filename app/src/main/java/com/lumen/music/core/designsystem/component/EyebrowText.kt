package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.bubblyClickable

@Composable
fun EyebrowText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LumenTheme.colors.eyebrow,
) {
    Text(
        text = text.uppercase(),
        style = LumenTheme.typography.eyebrow,
        color = color,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    titleStyle: TextStyle = LumenTheme.typography.sectionTitle,
    height: Dp = HEADER_HEIGHT,
) {
    val colors = LumenTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height.withText()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = titleStyle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics { heading() },
        )
        if (onMore != null) {
            Box(
                Modifier.size(MORE_TOUCH, height.withText()).bubblyClickable(onClick = onMore, role = Role.Button),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = LumenIcons.ChevronRight,
                    contentDescription = stringResource(R.string.cd_see_all),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(MORE_SIZE),
                )
            }
        }
    }
}

private val HEADER_HEIGHT = 44.dp
private val MORE_SIZE = 28.dp
private val MORE_TOUCH = 48.dp
