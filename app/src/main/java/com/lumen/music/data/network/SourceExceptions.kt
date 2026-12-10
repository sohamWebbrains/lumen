package com.lumen.music.data.network

import com.lumen.music.domain.model.SourceId
import java.io.IOException

class SourceApiException(
    val source: SourceId,
    val code: Int,
    message: String,
) : IOException("${source.displayName} error $code: $message")

class OfflineException : IOException("No network connection")
