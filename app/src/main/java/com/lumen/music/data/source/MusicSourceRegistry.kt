package com.lumen.music.data.source

import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MusicSourceRegistry(
    private val remoteSources: List<MusicSource>,
    private val fixtureSource: MusicSource?,
    private val fixtureMode: StateFlow<Boolean>,
    private val config: StateFlow<SourceConfig> = MutableStateFlow(SourceConfig.Default),
) {
    val fixtureActive: Boolean get() = fixtureSource != null && fixtureMode.value

    val sourceConfig: StateFlow<SourceConfig> get() = config

    fun active(): List<MusicSource> {
        val fixture = fixtureSource
        if (fixture != null && fixtureMode.value) return listOf(fixture)
        return config.value.order(remoteSources) { it.id }
    }

    fun all(): List<MusicSource> = remoteSources

    fun isEnabled(id: SourceId): Boolean = fixtureActive || config.value.isEnabled(id)

    fun forSource(id: SourceId): MusicSource? {
        val fixture = fixtureSource
        if (fixture != null && (fixtureMode.value || id == SourceId.FIXTURE)) return fixture
        return remoteSources.firstOrNull { it.id == id }
    }

    fun forKey(key: String): MusicSource? = ContentKey.sourceOf(key)?.let(::forSource)

    fun importerFor(url: String): MusicSource? =
        active().firstOrNull { it.canImport(url) } ?: remoteSources.firstOrNull { it.canImport(url) }
}
