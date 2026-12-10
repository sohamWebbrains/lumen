package com.lumen.music.feature.library

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.text.TextNormalizer

enum class PickResult {
    Selected,
    Deselected,
    AlreadyIn,
}

enum class PickState {
    None,
    Selected,
    AlreadyIn,
}

@Stable
class PlaylistPicker {
    var query by mutableStateOf("")
    var selected by mutableStateOf(emptySet<String>())
        private set

    fun toggle(
        id: String,
        containing: Set<String>,
    ): PickResult =
        when {
            id in containing -> {
                selected = selected - id
                PickResult.AlreadyIn
            }

            id in selected -> {
                selected = selected - id
                PickResult.Deselected
            }

            else -> {
                selected = selected + id
                PickResult.Selected
            }
        }

    fun stateOf(
        id: String,
        containing: Set<String>,
    ): PickState =
        when {
            id in containing -> PickState.AlreadyIn
            id in selected -> PickState.Selected
            else -> PickState.None
        }

    fun pending(containing: Set<String>): Set<String> = selected - containing

    fun visible(playlists: List<LocalPlaylistSummary>): List<LocalPlaylistSummary> {
        val needle = TextNormalizer.normalize(query)
        if (needle.isEmpty()) return playlists
        return playlists.filter { TextNormalizer.normalize(it.title).contains(needle) }
    }
}
