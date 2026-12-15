package com.lumen.music.domain.model

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class TrackKey(
    val value: String,
) {
    val source: SourceId? get() = ContentKey.sourceOf(value)

    val rawId: String get() = ContentKey.rawIdOf(value)

    override fun toString(): String = value

    companion object {
        fun of(
            source: SourceId,
            rawId: String,
        ): TrackKey = TrackKey(ContentKey.of(source, rawId))
    }
}

object ContentKey {
    private const val SEPARATOR = ':'

    fun of(
        source: SourceId,
        rawId: String,
    ): String = "${source.keyPrefix}$SEPARATOR$rawId"

    fun sourceOf(key: String): SourceId? {
        val index = key.indexOf(SEPARATOR)
        return if (index <= 0) null else SourceId.fromKeyPrefix(key.substring(0, index))
    }

    fun rawIdOf(key: String): String {
        val index = key.indexOf(SEPARATOR)
        return if (index < 0) key else key.substring(index + 1)
    }
}
