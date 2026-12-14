package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun LumenWordmark(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.lumen_orb), contentDescription = null, modifier = Modifier.size(MARK_SIZE))
        Spacer(Modifier.width(MARK_GAP))
        LumenLogotype(Modifier.width(WORDMARK_WIDTH))
    }
}

@Composable
fun LumenLogotype(modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.lumen_wordmark_white),
        contentDescription = stringResource(R.string.app_name),
        colorFilter = ColorFilter.tint(LumenTheme.colors.textPrimary),
        modifier = modifier.aspectRatio(WORDMARK_ASPECT),
    )
}

private const val WORDMARK_ASPECT = 302f / 87f
private val MARK_SIZE = 20.dp
private val MARK_GAP = 8.dp
private val WORDMARK_WIDTH = 52.dp
