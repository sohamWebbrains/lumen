package com.lumen.music.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.lumen.music.core.designsystem.theme.LumenTheme

object DetailText {
    val title: TextStyle
        @Composable get() = LumenTheme.typography.bigTitle.copy(fontSize = TITLE.sp, lineHeight = TITLE_LINE.sp)

    val meta: TextStyle
        @Composable get() = LumenTheme.typography.body.copy(fontSize = META.sp, lineHeight = META_LINE.sp)

    val section: TextStyle
        @Composable get() = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION.sp, lineHeight = SECTION_LINE.sp)

    val rowTitle: TextStyle
        @Composable get() = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp, lineHeight = ROW_TITLE_LINE.sp)

    val rowSecondary: TextStyle
        @Composable get() = LumenTheme.typography.body.copy(fontSize = ROW_SECONDARY.sp, lineHeight = ROW_SECONDARY_LINE.sp)
}

private const val TITLE = 29
private const val TITLE_LINE = 34
private const val META = 14
private const val META_LINE = 18
private const val SECTION = 19
private const val SECTION_LINE = 24
private const val ROW_TITLE = 15
private const val ROW_TITLE_LINE = 19
private const val ROW_SECONDARY = 12
private const val ROW_SECONDARY_LINE = 15
