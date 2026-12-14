package com.lumen.music.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.data.account.ConnectedServices
import com.lumen.music.data.local.db.ScrobbleDao
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.source.SourceHealth
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.data.source.SourceState
import com.lumen.music.data.source.SourceStatus
import com.lumen.music.domain.model.SourceId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SourceRow(
    val id: SourceId,
    val enabled: Boolean,
    val status: SourceStatus,
)

enum class SourceStatusLine {
    Off,
    Unknown,
    Working,
    RegionBlocked,
    Failing,
}

fun SourceRow.statusLine(): SourceStatusLine =
    when {
        !enabled -> SourceStatusLine.Off
        status.state == SourceState.Working -> SourceStatusLine.Working
        status.state == SourceState.RegionBlocked -> SourceStatusLine.RegionBlocked
        status.state == SourceState.Failing -> SourceStatusLine.Failing
        else -> SourceStatusLine.Unknown
    }

data class SourcesSettingsState(
    val sources: List<SourceRow> = SourceId.Remote.map { SourceRow(it, true, SourceStatus()) },
    val defaultSearchSource: SourceId? = null,
    val saavnLanguages: Set<String> = UserPreferences.DefaultSaavnLanguages,
    val ytCountry: String = "",
    val includeMusicVideos: Boolean = false,
    val smartReplace: Boolean = true,
    val scrobbling: Boolean = true,
    val services: ConnectedServices = ConnectedServices(),
    val queuedScrobbles: Int = 0,
    val spotifyConfigured: Boolean = false,
    val lastFmConfigured: Boolean = false,
) {
    val enabledCount: Int get() = sources.count { it.enabled }
}

enum class SettingsMessage {
    KeepOneSource,
}

@HiltViewModel
@Suppress("TooManyFunctions")
class SourcesSettingsViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesRepository,
        private val sourcePreferences: SourcePreferences,
        private val health: SourceHealth,
        private val accounts: AccountLinker,
        scrobbles: ScrobbleDao,
    ) : ViewModel() {
        private val mutableMessages =
            MutableSharedFlow<SettingsMessage>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        val messages: SharedFlow<SettingsMessage> = mutableMessages.asSharedFlow()

        val state: StateFlow<SourcesSettingsState> =
            combine(
                preferences.preferences,
                health.status,
                accounts.status,
                scrobbles.observeCount(),
            ) { prefs, status, services, queued ->
                SourcesSettingsState(
                    sources = prefs.orderedSources.map { id -> SourceRow(id, id in prefs.enabledSources, status[id] ?: SourceStatus()) },
                    defaultSearchSource = prefs.defaultSearchSource,
                    saavnLanguages = prefs.saavnLanguages,
                    ytCountry = prefs.ytMusicCountry,
                    includeMusicVideos = prefs.includeMusicVideos,
                    smartReplace = prefs.smartReplaceEnabled,
                    scrobbling = prefs.scrobblingEnabled,
                    services = services,
                    queuedScrobbles = queued,
                    spotifyConfigured = accounts.spotifyConfigured,
                    lastFmConfigured = accounts.lastFmConfigured,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), SourcesSettingsState())

        fun setEnabled(
            source: SourceId,
            enabled: Boolean,
        ) {
            viewModelScope.launch {
                val applied = sourcePreferences.setEnabled(source, enabled)
                if (!applied) {
                    mutableMessages.tryEmit(SettingsMessage.KeepOneSource)
                } else if (enabled) {
                    health.reset(source)
                }
            }
        }

        fun move(
            from: SourceId,
            to: SourceId,
        ): Boolean {
            val current = state.value.sources.map { it.id }
            val fromIndex = current.indexOf(from)
            val toIndex = current.indexOf(to)
            if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) return false
            val next = current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            viewModelScope.launch { preferences.update { it.copy(sourcePriority = next) } }
            return true
        }

        fun setDefaultSearch(source: SourceId?) {
            viewModelScope.launch { preferences.update { it.copy(defaultSearchSource = source) } }
        }

        fun toggleLanguage(language: String) {
            viewModelScope.launch {
                preferences.update { prefs ->
                    val next = if (language in prefs.saavnLanguages) prefs.saavnLanguages - language else prefs.saavnLanguages + language
                    prefs.copy(saavnLanguages = next.ifEmpty { prefs.saavnLanguages })
                }
            }
        }

        fun setCountry(code: String) {
            viewModelScope.launch { preferences.update { it.copy(ytMusicCountry = code, ytVisitorData = null) } }
        }

        fun setIncludeMusicVideos(value: Boolean) {
            viewModelScope.launch { preferences.update { it.copy(includeMusicVideos = value) } }
        }

        fun setSmartReplace(value: Boolean) {
            viewModelScope.launch { preferences.update { it.copy(smartReplaceEnabled = value) } }
        }

        fun setScrobbling(value: Boolean) {
            viewModelScope.launch { preferences.update { it.copy(scrobblingEnabled = value) } }
        }

        fun spotifyAuthUrl(): String? = runCatching { accounts.spotifyAuthUrl() }.getOrNull()

        fun lastFmAuthUrl(): String? = accounts.lastFmAuthUrl()

        fun disconnectSpotify() = accounts.disconnectSpotify()

        fun disconnectLastFm() = accounts.disconnectLastFm()

        companion object {
            val Countries = listOf("", "US", "GB", "IN", "CA", "AU", "DE", "FR", "ES", "IT", "BR", "MX", "JP", "KR", "ID", "NG", "ZA")
            private const val STOP_MS = 5_000L
        }
    }
