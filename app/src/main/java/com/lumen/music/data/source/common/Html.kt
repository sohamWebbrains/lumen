package com.lumen.music.data.source.common

object Html {
    private val numeric = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val named =
        mapOf(
            "&quot;" to "\"",
            "&apos;" to "'",
            "&lt;" to "<",
            "&gt;" to ">",
            "&nbsp;" to " ",
            "&amp;" to "&",
        )

    fun unescape(value: String): String {
        var current = value
        repeat(MAX_PASSES) {
            val next = once(current)
            if (next == current) return next
            current = next
        }
        return current
    }

    private fun once(value: String): String {
        if ('&' !in value) return value
        var out =
            numeric.replace(value) { match ->
                val raw = match.groupValues[1]
                val code = if (raw.startsWith("x") || raw.startsWith("X")) raw.drop(1).toIntOrNull(HEX) else raw.toIntOrNull()
                code?.let { String(Character.toChars(it)) } ?: match.value
            }
        named.forEach { (entity, text) -> out = out.replace(entity, text) }
        return out
    }

    private const val HEX = 16
    private const val MAX_PASSES = 3
}
