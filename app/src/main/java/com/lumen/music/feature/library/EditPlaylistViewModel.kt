package com.lumen.music.feature.library

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.local.CoverFiles
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.EditPlaylistRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlaylistDraft(
    val name: String,
    val description: String,
    val coverUri: String?,
    val tracks: List<Track>,
) {
    val trackKeys: List<String> get() = tracks.map { it.key.value }

    fun move(
        fromKey: String,
        toKey: String,
    ): PlaylistDraft {
        val from = tracks.indexOfFirst { it.key.value == fromKey }
        val to = tracks.indexOfFirst { it.key.value == toKey }
        if (from < 0 || to < 0 || from == to) return this
        return copy(tracks = tracks.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun moveBy(
        key: String,
        delta: Int,
    ): PlaylistDraft {
        val from = tracks.indexOfFirst { it.key.value == key }
        val to = from + delta
        if (from < 0 || to !in tracks.indices) return this
        return copy(tracks = tracks.toMutableList().apply { add(to, removeAt(from)) })
    }

    fun remove(key: String): PlaylistDraft = copy(tracks = tracks.filterNot { it.key.value == key })
}

sealed interface EditPlaylistLoad {
    data object Loading : EditPlaylistLoad

    data object NotFound : EditPlaylistLoad

    data class Ready(
        val original: PlaylistDraft,
        val draft: PlaylistDraft,
        val saving: Boolean = false,
    ) : EditPlaylistLoad {
        val dirty: Boolean get() = original != draft

        val canSave: Boolean get() = draft.name.isNotBlank() && !saving
    }
}

enum class EditPlaylistEvent {
    Saved,
    Discarded,
    CoverFailed,
}

@HiltViewModel
class EditPlaylistViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val library: LibraryRepository,
        private val covers: CoverFiles,
    ) : ViewModel() {
        val id: String = ContentKey.rawIdOf(savedStateHandle.toRoute<EditPlaylistRoute>().key)
        private val mutableState = MutableStateFlow<EditPlaylistLoad>(EditPlaylistLoad.Loading)
        val state: StateFlow<EditPlaylistLoad> = mutableState.asStateFlow()
        private val eventChannel = Channel<EditPlaylistEvent>(Channel.BUFFERED)
        val events: Flow<EditPlaylistEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                val summary = library.playlists.first().firstOrNull { it.id == id }
                val playlist = library.playlist(id).first()
                mutableState.value =
                    if (summary == null || playlist == null) {
                        EditPlaylistLoad.NotFound
                    } else {
                        val draft = PlaylistDraft(summary.title, summary.description.orEmpty(), summary.coverUri, playlist.tracks)
                        EditPlaylistLoad.Ready(draft, draft)
                    }
            }
        }

        val dirty: Boolean get() = (mutableState.value as? EditPlaylistLoad.Ready)?.dirty == true

        fun setName(value: String) = edit { it.copy(name = value.take(NAME_LIMIT)) }

        fun setDescription(value: String) = edit { it.copy(description = value.take(DESCRIPTION_LIMIT)) }

        fun move(
            fromKey: String,
            toKey: String,
        ): Boolean {
            val before = (mutableState.value as? EditPlaylistLoad.Ready)?.draft ?: return false
            val after = before.move(fromKey, toKey)
            edit { after }
            return after != before
        }

        fun moveBy(
            key: String,
            delta: Int,
        ) = edit { it.moveBy(key, delta) }

        fun remove(key: String) = edit { it.remove(key) }

        fun setCover(source: Uri) {
            viewModelScope.launch {
                val imported = covers.import(source)
                if (imported == null) {
                    eventChannel.send(EditPlaylistEvent.CoverFailed)
                    return@launch
                }
                val ready = mutableState.value as? EditPlaylistLoad.Ready
                if (ready == null) {
                    covers.delete(imported)
                    return@launch
                }
                ready.draft.coverUri
                    ?.takeIf { it != ready.original.coverUri }
                    ?.let { covers.delete(it) }
                edit { it.copy(coverUri = imported) }
            }
        }

        fun save() {
            val ready = mutableState.value as? EditPlaylistLoad.Ready ?: return
            if (!ready.canSave) return
            mutableState.value = ready.copy(saving = true)
            viewModelScope.launch {
                val draft = ready.draft
                library.savePlaylistEdits(id, draft.name, draft.description, draft.coverUri, draft.trackKeys)
                ready.original.coverUri
                    ?.takeIf { it != draft.coverUri }
                    ?.let { covers.delete(it) }
                mutableState.value = EditPlaylistLoad.Ready(draft, draft)
                eventChannel.send(EditPlaylistEvent.Saved)
            }
        }

        fun discard() {
            val ready = mutableState.value as? EditPlaylistLoad.Ready
            viewModelScope.launch {
                if (ready != null) {
                    ready.draft.coverUri
                        ?.takeIf { it != ready.original.coverUri }
                        ?.let { covers.delete(it) }
                    mutableState.value = EditPlaylistLoad.Ready(ready.original, ready.original)
                }
                eventChannel.send(EditPlaylistEvent.Discarded)
            }
        }

        private fun edit(transform: (PlaylistDraft) -> PlaylistDraft) {
            mutableState.update { load -> if (load is EditPlaylistLoad.Ready) load.copy(draft = transform(load.draft)) else load }
        }

        private companion object {
            const val NAME_LIMIT = 100
            const val DESCRIPTION_LIMIT = 300
        }
    }
