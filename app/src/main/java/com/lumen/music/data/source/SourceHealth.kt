package com.lumen.music.data.source

import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.network.RegionBlockedException
import com.lumen.music.data.network.SourceApiException
import com.lumen.music.data.network.SourceDisabledException
import com.lumen.music.data.network.SourceParseException
import com.lumen.music.domain.model.SourceFailure
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.time.Clock

enum class SourceState {
    Unknown,
    Working,
    RegionBlocked,
    Failing,
}

data class SourceStatus(
    val state: SourceState = SourceState.Unknown,
    val lastErrorAt: Long? = null,
    val lastFailure: SourceFailure? = null,
)

sealed interface SourceEvent {
    data class RegionBlocked(
        val source: SourceId,
    ) : SourceEvent
}

class SourceHealth(
    private val clock: Clock,
) {
    private val mutableStatus = MutableStateFlow<Map<SourceId, SourceStatus>>(emptyMap())
    val status: StateFlow<Map<SourceId, SourceStatus>> = mutableStatus.asStateFlow()

    private val mutableEvents = MutableSharedFlow<SourceEvent>(extraBufferCapacity = BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<SourceEvent> = mutableEvents.asSharedFlow()

    fun reportSuccess(source: SourceId) {
        mutableStatus.update { current ->
            val previous = current[source] ?: SourceStatus()
            if (previous.state == SourceState.Working) current else current + (source to previous.copy(state = SourceState.Working))
        }
    }

    fun reportFailure(
        source: SourceId,
        error: Throwable,
    ): SourceFailure? {
        val failure = classify(error) ?: return null
        val state = if (failure == SourceFailure.RegionBlocked) SourceState.RegionBlocked else SourceState.Failing
        val wasBlocked = mutableStatus.value[source]?.state == SourceState.RegionBlocked
        mutableStatus.update { it + (source to SourceStatus(state, clock.millis(), failure)) }
        if (failure == SourceFailure.RegionBlocked && !wasBlocked) mutableEvents.tryEmit(SourceEvent.RegionBlocked(source))
        return failure
    }

    fun reset(source: SourceId) {
        mutableStatus.update { it - source }
    }

    companion object {
        private const val BUFFER = 8

        fun classify(error: Throwable): SourceFailure? =
            when (error) {
                is OfflineException -> null
                is RegionBlockedException -> SourceFailure.RegionBlocked
                is SourceDisabledException -> SourceFailure.Disabled
                is SourceParseException, is SerializationException, is IllegalStateException, is ClassCastException -> SourceFailure.Parse
                is SourceApiException -> SourceFailure.Api
                is IOException -> SourceFailure.Network
                else -> SourceFailure.Parse
            }
    }
}
