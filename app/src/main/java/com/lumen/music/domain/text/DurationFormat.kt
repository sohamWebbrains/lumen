package com.lumen.music.domain.text

data class DurationParts(
    val hours: Long,
    val minutes: Long,
)

object DurationFormat {
    private const val MS_PER_SECOND = 1000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val MINUTES_PER_HOUR = 60L
    private const val HALF_MINUTE_SECONDS = 30L

    fun total(durationMs: Long): DurationParts {
        val totalSeconds = durationMs.coerceAtLeast(0) / MS_PER_SECOND
        val totalMinutes = (totalSeconds + HALF_MINUTE_SECONDS) / SECONDS_PER_MINUTE
        return DurationParts(totalMinutes / MINUTES_PER_HOUR, totalMinutes % MINUTES_PER_HOUR)
    }
}

object CompactCount {
    private const val THOUSAND = 1_000L
    private const val MILLION = 1_000_000L
    private const val BILLION = 1_000_000_000L
    private const val DECIMAL = 10L
    private const val WHOLE_ONLY = 100L

    fun format(value: Long): String =
        when {
            value >= BILLION -> scaled(value, BILLION, "B")
            value >= MILLION -> scaled(value, MILLION, "M")
            value >= THOUSAND -> scaled(value, THOUSAND, "K")
            else -> value.coerceAtLeast(0).toString()
        }

    private fun scaled(
        value: Long,
        unit: Long,
        suffix: String,
    ): String {
        val tenths = value * DECIMAL / unit
        val whole = tenths / DECIMAL
        val fraction = tenths % DECIMAL
        return if (fraction == 0L || whole >= WHOLE_ONLY) "$whole$suffix" else "$whole.$fraction$suffix"
    }
}
