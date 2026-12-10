package com.lumen.music.feature.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayHost

@Composable
fun LumenRoot(modifier: Modifier = Modifier) {
    LumenTheme {
        OverlayHost(modifier.testTag(LumenRootTags.ROOT)) {
            LumenBackdrop()
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Image(
                        painter = painterResource(R.drawable.lumen_orb),
                        contentDescription = null,
                        modifier = Modifier.size(ORB_SIZE),
                    )
                    Spacer(Modifier.height(WORDMARK_GAP))
                    Image(
                        painter = painterResource(R.drawable.lumen_wordmark_white),
                        contentDescription = stringResource(R.string.app_name),
                        modifier =
                            Modifier
                                .width(WORDMARK_WIDTH)
                                .testTag(LumenRootTags.TITLE),
                    )
                }
            }
        }
    }
}

private val ORB_SIZE = 176.dp
private val WORDMARK_GAP = 28.dp
private val WORDMARK_WIDTH = 132.dp

@Preview
@Composable
private fun LumenRootPreview() {
    LumenRoot()
}
