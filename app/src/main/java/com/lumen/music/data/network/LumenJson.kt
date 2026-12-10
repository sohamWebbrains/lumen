package com.lumen.music.data.network

import kotlinx.serialization.json.Json

val LumenJson: Json =
    Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        isLenient = true
    }
