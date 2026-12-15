package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

@Composable
fun Modifier.scrollWhenTooTall(): Modifier {
    val state = rememberScrollState()
    val overflows by remember(state) { derivedStateOf { state.maxValue in 1 until Int.MAX_VALUE } }
    return verticalScroll(state, enabled = overflows)
}
