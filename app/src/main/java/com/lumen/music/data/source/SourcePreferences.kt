package com.lumen.music.data.source

import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.source.ytmusic.InnerTubeLocale
import com.lumen.music.data.source.ytmusic.VisitorDataStore
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

class SourcePreferences(
    private val repository: UserPreferencesRepository,
    scope: CoroutineScope,
    initial: UserPreferences,
    private val deviceCountry: () -> String = { Locale.getDefault().country },
) : VisitorDataStore {
    val preferences: StateFlow<UserPreferences> = repository.preferences.stateIn(scope, SharingStarted.Eagerly, initial)

    val config: StateFlow<SourceConfig> =
        repository.preferences
            .map(::configOf)
            .distinctUntilChanged()
            .stateIn(scope, SharingStarted.Eagerly, configOf(initial))

    val saavnLanguages: Set<String> get() = preferences.value.saavnLanguages

    val includeMusicVideos: Boolean get() = preferences.value.includeMusicVideos

    val defaultSearchSource: SourceId? get() = preferences.value.defaultSearchSource?.takeIf { config.value.isEnabled(it) }

    fun ytCountry(): String =
        preferences.value.ytMusicCountry
            .ifBlank { deviceCountry() }
            .uppercase(Locale.ROOT)
            .takeIf { it.length == 2 } ?: DEFAULT_COUNTRY

    override suspend fun locale(): InnerTubeLocale = InnerTubeLocale(country = ytCountry(), visitorData = preferences.value.ytVisitorData)

    override suspend fun saveVisitorData(value: String) {
        repository.update { it.copy(ytVisitorData = value) }
    }

    suspend fun setEnabled(
        source: SourceId,
        enabled: Boolean,
    ): Boolean {
        var applied = false
        repository.update { current ->
            val next = if (enabled) current.enabledSources + source else current.enabledSources - source
            if (next.none { it in SourceId.Remote }) {
                current
            } else {
                applied = true
                current.copy(enabledSources = next)
            }
        }
        return applied
    }

    companion object {
        const val DEFAULT_COUNTRY = "US"

        fun configOf(preferences: UserPreferences): SourceConfig = SourceConfig(preferences.enabledSources, preferences.orderedSources)
    }
}
