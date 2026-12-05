package com.gastosnap.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

fun formatMoney(value: Double): String = String.format(Locale.US, "Q%,.2f", value)

fun formatFecha(raw: String): String = try {
    LocalDate.parse(raw.take(10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
} catch (e: DateTimeParseException) {
    raw
}

fun resolveMediaUrl(raw: String, baseUrl: String): String {
    val base = baseUrl.trimEnd('/')
    return when {
        raw.startsWith("http://localhost") || raw.startsWith("http://127.0.0.1") ->
            base + "/" + raw.substringAfter("://").substringAfter("/", "")
        raw.startsWith("http", ignoreCase = true) -> raw
        else -> base + "/" + raw.trimStart('/')
    }
}
