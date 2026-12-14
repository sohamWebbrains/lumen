package com.lumen.music.playback

import com.lumen.music.data.local.db.TrackAliasDao
import com.lumen.music.data.local.db.TrackAliasEntity
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.domain.usecase.TrackMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

class SmartReplaceResolver(
    private val aliases: TrackAliasDao,
    private val catalog: CatalogRepository,
    private val matcher: TrackMatcher,
    private val enabled: suspend () -> Boolean,
    private val events: PlaybackEvents,
    private val clock: Clock,
) {
    private val lock = Mutex()

    suspend fun aliasFor(key: TrackKey): TrackKey? {
        val alias = aliases.get(key.value) ?: return null
        val replacement = TrackKey(alias.replacementKey)
        val source = replacement.source ?: return null
        return replacement.takeIf { catalog.isEnabled(source) }
    }

    fun observeAlias(key: TrackKey): Flow<TrackKey?> =
        aliases.observe(key.value).map { it?.let { alias -> TrackKey(alias.replacementKey) } }

    suspend fun replace(
        key: TrackKey,
        announce: Boolean = true,
    ): Track? =
        lock.withLock {
            if (!enabled()) return@withLock null
            aliasFor(key)?.let { existing -> return@withLock catalog.track(existing) }
            val original = catching { catalog.track(key) }.getOrNull()?.takeIf { it.title.isNotBlank() } ?: return@withLock null
            val match = matcher.match(MatchTarget.of(original), exclude = setOfNotNull(original.source)) ?: return@withLock null
            aliases.upsert(TrackAliasEntity(key.value, match.track.key.value, match.score, clock.millis()))
            catalog.remember(listOf(match.track))
            if (announce) events.emit(PlaybackEvent.PlayedInstead(original.title, match.track.source.displayName))
            match.track
        }

    suspend fun reset(key: TrackKey) {
        aliases.delete(key.value)
    }
}
