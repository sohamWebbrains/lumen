package com.lumen.music.data.source.common

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun JsonElement?.path(vararg keys: Any): JsonElement? {
    var current: JsonElement? = this
    for (key in keys) {
        current =
            when (key) {
                is Int -> (current as? JsonArray)?.getOrNull(key)
                is String -> (current as? JsonObject)?.get(key)
                else -> null
            }
        if (current == null || current is JsonNull) return null
    }
    return current
}

fun JsonElement?.obj(vararg keys: Any): JsonObject? = path(*keys) as? JsonObject

fun JsonElement?.arr(vararg keys: Any): JsonArray? = path(*keys) as? JsonArray

fun JsonElement?.objects(vararg keys: Any): List<JsonObject> = arr(*keys)?.filterIsInstance<JsonObject>().orEmpty()

fun JsonElement?.str(vararg keys: Any): String? {
    val value = path(*keys) as? JsonPrimitive ?: return null
    val content = value.content
    return content.takeIf { it.isNotEmpty() && !(content == "null" && !value.isString) }
}

fun JsonElement?.long(vararg keys: Any): Long? {
    val raw = str(*keys) ?: return null
    return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.toLong()
}

fun JsonElement?.int(vararg keys: Any): Int? = long(*keys)?.toInt()

fun JsonElement?.bool(vararg keys: Any): Boolean? =
    when (str(*keys)?.lowercase()) {
        "true", "1" -> true
        "false", "0" -> false
        else -> null
    }

fun JsonElement?.firstKey(): String? = (this as? JsonObject)?.keys?.firstOrNull()

fun JsonElement?.findAll(key: String): List<JsonElement> {
    val out = ArrayList<JsonElement>()

    fun walk(node: JsonElement?) {
        when (node) {
            is JsonObject -> {
                node[key]?.let(out::add)
                node.values.forEach(::walk)
            }

            is JsonArray -> {
                node.forEach(::walk)
            }

            else -> {
                Unit
            }
        }
    }
    walk(this)
    return out
}
