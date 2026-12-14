package com.lumen.music.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.StorageReader
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.domain.model.AudioQuality
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AudioQualityStorageState(
    val streaming: AudioQuality = AudioQuality.High,
    val download: AudioQuality = AudioQuality.High,
    val wifiOnly: Boolean = true,
    val cacheBytes: Long = 0L,
    val cacheLimitMb: Int = UserPreferences.DEFAULT_CACHE_LIMIT_MB,
    val activeLimitMb: Int = UserPreferences.DEFAULT_CACHE_LIMIT_MB,
    val clearing: Boolean = false,
) {
    val limitPending: Boolean get() = cacheLimitMb != activeLimitMb
}

@HiltViewModel
class AudioQualityStorageViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesRepository,
        private val storage: StorageReader,
    ) : ViewModel() {
        private data class CacheState(
            val bytes: Long = 0L,
            val activeLimitMb: Int? = null,
            val clearing: Boolean = false,
        )

        private val cache = MutableStateFlow(CacheState())
        private val cleared = Channel<Unit>(Channel.CONFLATED)

        val clearedEvents: Flow<Unit> = cleared.receiveAsFlow()

        val state: StateFlow<AudioQualityStorageState> =
            combine(preferences.preferences, cache) { prefs, cache ->
                AudioQualityStorageState(
                    streaming = prefs.streamQuality,
                    download = prefs.downloadQuality,
                    wifiOnly = prefs.downloadWifiOnly,
                    cacheBytes = cache.bytes,
                    cacheLimitMb = prefs.cacheLimitMb,
                    activeLimitMb = cache.activeLimitMb ?: prefs.cacheLimitMb,
                    clearing = cache.clearing,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), AudioQualityStorageState())

        init {
            viewModelScope.launch { measure() }
        }

        fun setStreaming(quality: AudioQuality) = edit { it.copy(streamQuality = quality) }

        fun setDownload(quality: AudioQuality) = edit { it.copy(downloadQuality = quality) }

        fun setWifiOnly(enabled: Boolean) = edit { it.copy(downloadWifiOnly = enabled) }

        fun setCacheLimit(megabytes: Int) = edit { it.copy(cacheLimitMb = megabytes) }

        fun clearCache() {
            if (cache.value.clearing) return
            cache.value = cache.value.copy(clearing = true)
            viewModelScope.launch {
                storage.clearCache()
                measure()
                cleared.send(Unit)
            }
        }

        private suspend fun measure() {
            cache.value = CacheState(storage.cacheBytes(), storage.activeCacheLimitMb())
        }

        private fun edit(change: (UserPreferences) -> UserPreferences) {
            viewModelScope.launch { preferences.update(change) }
        }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
