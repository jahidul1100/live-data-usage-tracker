package com.livetracker.app

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale("bn", "BD"))
    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm a", Locale("bn", "BD"))

    /**
     * Session usage is always shown in MB, exactly as the user asked:
     * 1 MB, 1.50 MB, 500.0 MB, 1111 MB, 2321 MB — the number keeps
     * counting up in MB instead of jumping to GB at 1024 MB.
     */
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val mb = bytes / (1024.0 * 1024.0)
        if (mb < 0.1) {
            val kb = bytes / 1024.0
            return String.format(Locale.US, "%.1f KB", kb)
        }
        if (mb < 10) return String.format(Locale.US, "%.2f MB", mb)
        if (mb < 1000) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.0f MB", mb)
    }

    /** Main screen helper: MB as above, plus the GB value once past 1 GB. */
    fun formatBytesWithGB(bytes: Long): String {
        val mbText = formatBytes(bytes)
        val mb = bytes / (1024.0 * 1024.0)
        if (mb < 1024) return mbText
        val gb = mb / 1024.0
        return "$mbText  (≈ ${String.format(Locale.US, "%.2f GB", gb)})"
    }

    /** Live speed is always shown in MB/s so it matches the MB counter. */
    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec < 1024) return "$bytesPerSec B/s"
        val mbps = bytesPerSec / (1024.0 * 1024.0)
        if (mbps < 0.01) {
            val kbps = bytesPerSec / 1024.0
            return String.format(Locale.US, "%.1f KB/s", kbps)
        }
        if (mbps < 10) return String.format(Locale.US, "%.2f MB/s", mbps)
        return String.format(Locale.US, "%.1f MB/s", mbps)
    }

    fun formatDhaka(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(dhaka).format(dateTimeFmt)

    fun formatDhakaTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(dhaka).format(timeFmt)

    fun mb(bytes: Long): Double = bytes / (1024.0 * 1024.0)
}
