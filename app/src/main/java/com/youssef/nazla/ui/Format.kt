package com.youssef.nazla.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Wraps a Latin number so it keeps its own order inside an Arabic sentence. */
fun ltr(text: String): String = "\u200E" + text + "\u200E"

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ar"))

fun formatDate(epochMs: Long, english: Boolean): String {
    val format = if (english) {
        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    } else {
        dateFormat
    }
    return runCatching {
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(format)
    }.getOrDefault("")
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000
    val minutes = total / 60
    val seconds = total % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
