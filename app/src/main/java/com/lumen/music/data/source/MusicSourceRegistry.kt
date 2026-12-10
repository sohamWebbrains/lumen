package com.lumen.music.data.source

import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.flow.StateFlow

class MusicSourceRegistry(
    private val remoteSources: List<MusicSource>,
    private val fixtureSource: MusicSource?,
    private val fixtureMode: StateFlow<Boolean>,
) {
    val fixtureActive: Boolean get() = fixtureSource != null && fixtureMode.value

    fun active(): List<MusicSource> {
        val fixture = fixtureSource
        return if (fixture != null && fixtureMode.value) listOf(fixture) else remoteSources
    }

    fun forSource(id: SourceId): MusicSource? {
        val fixture = fixtureSource
        if (fixture != null && (fixtureMode.value || id == SourceId.FIXTURE)) return fixture
        return remoteSources.firstOrNull { it.id == id }
    }

    fun forKey(key: String): MusicSource? = ContentKey.sourceOf(key)?.let(::forSource)
}
