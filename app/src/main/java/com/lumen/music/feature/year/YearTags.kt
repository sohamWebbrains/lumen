package com.lumen.music.feature.year

import androidx.compose.ui.unit.dp

object YearTags {
    const val SCREEN = "year_screen"
    const val PROGRESS = "year_progress"
    const val CLOSE = "year_close"
    const val SHARE = "year_share"
    const val CARD = "year_card"
    const val EMPTY = "year_empty"

    fun page(page: YearPage): String = "year_page_${page.name}"
}

private val CLOSE = 32.dp
