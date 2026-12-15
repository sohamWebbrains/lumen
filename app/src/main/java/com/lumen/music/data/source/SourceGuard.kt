package com.lumen.music.data.source

import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class SourceNotice(
    val source: SourceId,
    val turnedOff: Boolean,
)

class SourceGuard(
    private val health: SourceHealth,
    private val preferences: SourcePreferences,
    private val scope: CoroutineScope,
) {
    private val started = AtomicBoolean(false)
    private val mutableNotices =
        MutableSharedFlow<SourceNotice>(replay = 1, extraBufferCapacity = BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val notices: SharedFlow<SourceNotice> = mutableNotices.asSharedFlow()

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            health.events.collect { event ->
                when (event) {
                    is SourceEvent.RegionBlocked -> {
                        val turnedOff = preferences.setEnabled(event.source, false)
                        mutableNotices.emit(SourceNotice(event.source, turnedOff))
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun consumed() {
        mutableNotices.resetReplayCache()
    }

    private companion object {
        const val BUFFER = 4
    }
}
