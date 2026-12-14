package com.lumen.music.domain.text

import java.util.Locale

object ByteFormat {
    private const val STEP = 1000.0
    private const val WHOLE_FROM = 10.0
    private const val ROUND_UP = 999.5
    private const val MB_PER_GB = 1024
    private val units = listOf("KB", "MB", "GB", "TB")

    fun short(
        bytes: Long,
        locale: Locale = Locale.getDefault(),
    ): String {
        var value = bytes.coerceAtLeast(0) / STEP
        var unit = 0
        while (value >= ROUND_UP && unit < units.lastIndex) {
            value /= STEP
            unit++
        }
        val whole = unit < 2 || value >= WHOLE_FROM || value % 1.0 == 0.0
        return String.format(locale, if (whole) "%.0f %s" else "%.1f %s", value, units[unit])
    }

    fun limit(megabytes: Int): String = if (megabytes < MB_PER_GB) "$megabytes MB" else "${megabytes / MB_PER_GB} GB"
}
