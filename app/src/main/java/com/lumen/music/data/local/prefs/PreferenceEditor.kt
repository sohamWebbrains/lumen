package com.lumen.music.data.local.prefs

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class PreferenceEditor(
    private val repository: UserPreferencesRepository,
    private val scope: CoroutineScope,
) {
    private val edited = MutableStateFlow<UserPreferences?>(null)
    private var stored: UserPreferences? = null
    private var pending = 0

    val preferences: Flow<UserPreferences> =
        combine(repository.preferences, edited) { saved, local ->
            stored = saved
            if (local == saved) edited.compareAndSet(local, null)
            local ?: saved
        }.distinctUntilChanged()

    fun edit(change: (UserPreferences) -> UserPreferences) {
        val shown = edited.value ?: stored
        if (shown != null) edited.value = change(shown)
        pending++
        scope.launch {
            val saved = repository.update(change)
            pending--
            if (pending == 0 && saved != edited.value) edited.value = null
        }
    }
}
