package com.lumen.music.testutil

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking

class InMemoryPreferencesStore(
    initial: Preferences = emptyPreferences(),
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initial)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val next = transform(state.value)
        state.value = next
        return next
    }
}

fun testPreferences(initial: UserPreferences? = null): UserPreferencesRepository {
    val repository = UserPreferencesRepository(InMemoryPreferencesStore())
    if (initial != null) runBlocking { repository.update { initial } }
    return repository
}
