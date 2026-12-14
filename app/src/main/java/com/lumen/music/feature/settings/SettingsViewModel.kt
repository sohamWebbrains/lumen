package com.lumen.music.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.data.export.LibraryExporter
import com.lumen.music.data.local.prefs.PreferenceEditor
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.repository.catching
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class SettingsState(
    val loaded: Boolean = false,
    val name: String = "",
    val avatarUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.Dark,
    val glassIntensity: Float = 0f,
    val dynamicColor: Boolean = true,
    val reduceMotion: Boolean = false,
    val newReleases: Boolean = true,
)

enum class SettingsEvent {
    SearchCleared,
    PlaysCleared,
    ClearFailed,
    Exported,
    ExportFailed,
}

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        preferences: UserPreferencesRepository,
        private val history: HistoryRepository,
        private val search: SearchRepository,
        private val exporter: LibraryExporter,
        private val clock: Clock,
    ) : ViewModel() {
        private val editor = PreferenceEditor(preferences, viewModelScope)
        private val channel = Channel<SettingsEvent>(Channel.BUFFERED)
        val events: Flow<SettingsEvent> = channel.receiveAsFlow()

        val state: StateFlow<SettingsState> =
            editor.preferences
                .map(::toState)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), SettingsState())

        val today: String get() = LocalDate.now(clock).toString()

        fun setThemeMode(mode: ThemeMode) = editor.edit { it.copy(themeMode = mode) }

        fun setGlassIntensity(intensity: Float) = editor.edit { it.copy(glassIntensity = intensity) }

        fun setDynamicColor(enabled: Boolean) = editor.edit { it.copy(dynamicColor = enabled) }

        fun setReduceMotion(enabled: Boolean) = editor.edit { it.copy(reduceMotion = enabled) }

        fun setNewReleases(enabled: Boolean) = editor.edit { it.copy(notifyNewReleases = enabled) }

        fun clearSearchHistory() = report(SettingsEvent.SearchCleared, SettingsEvent.ClearFailed) { search.clearHistory() }

        fun clearPlayHistory() = report(SettingsEvent.PlaysCleared, SettingsEvent.ClearFailed) { history.clear() }

        fun export(target: Uri) = report(SettingsEvent.Exported, SettingsEvent.ExportFailed) { exporter.export(target) }

        private fun report(
            done: SettingsEvent,
            failed: SettingsEvent,
            action: suspend () -> Unit,
        ) {
            viewModelScope.launch { channel.send(if (catching(action).isSuccess) done else failed) }
        }

        private fun toState(prefs: UserPreferences) =
            SettingsState(
                loaded = true,
                name = prefs.profileName,
                avatarUri = prefs.profileAvatarUri,
                themeMode = prefs.themeMode,
                glassIntensity = prefs.glassIntensity,
                dynamicColor = prefs.dynamicColor,
                reduceMotion = prefs.reduceMotion,
                newReleases = prefs.notifyNewReleases,
            )

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
