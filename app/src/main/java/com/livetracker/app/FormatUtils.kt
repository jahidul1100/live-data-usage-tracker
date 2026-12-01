package com.livetracker.app

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale("bn", "BD"))
    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm a", Locale("bn", "BD"))

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec < 1024) return "$bytesPerSec B/s"
        val kb = bytesPerSec / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB/s", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB/s", mb)
    }

    fun formatDhaka(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(dhaka).format(dateTimeFmt)

    fun formatDhakaTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(dhaka).format(timeFmt)

    fun mb(bytes: Long): Double = bytes / (1024.0 * 1024.0)
}
