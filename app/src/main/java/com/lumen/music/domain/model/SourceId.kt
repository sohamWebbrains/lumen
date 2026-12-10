package com.lumen.music.domain.model

enum class SourceId(
    val shortLabel: String,
    val displayName: String,
) {
    AUDIUS("A", "Audius"),
    JAMENDO("J", "Jamendo"),
    LOCAL("L", "Lumen"),
    FIXTURE("F", "Fixture"),
    ;

    val keyPrefix: String get() = name.lowercase()

    companion object {
        val Remote: List<SourceId> = listOf(AUDIUS, JAMENDO)

        fun fromKeyPrefix(prefix: String): SourceId? = entries.firstOrNull { it.keyPrefix == prefix }
    }
}
