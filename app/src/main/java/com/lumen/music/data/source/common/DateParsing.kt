package com.lumen.music.data.source.common

import java.time.LocalDate
import java.time.format.DateTimeParseException

private const val ISO_DATE_LENGTH = 10

fun parseLeadingIsoDate(value: String?): LocalDate? {
    if (value.isNullOrBlank() || value.length < ISO_DATE_LENGTH) return null
    return try {
        LocalDate.parse(value.substring(0, ISO_DATE_LENGTH))
    } catch (error: DateTimeParseException) {
        null
    }
}
