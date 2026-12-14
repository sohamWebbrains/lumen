package com.lumen.music.data.network

import com.lumen.music.domain.model.SourceId
import java.io.IOException

class SourceApiException(
    val source: SourceId,
    val code: Int,
    message: String,
) : IOException("${source.displayName} error $code: $message")

class OfflineException : IOException("No network connection")

class SourceParseException(
    val source: SourceId,
    message: String,
) : IOException("${source.displayName} response could not be read: $message")

class RegionBlockedException(
    val source: SourceId,
) : IOException("${source.displayName} is unavailable in your region")

class SourceDisabledException(
    val source: SourceId,
) : IOException("${source.displayName} is turned off")

class RateLimitedException(
    val source: SourceId,
) : IOException("${source.displayName} is rate limiting requests")
