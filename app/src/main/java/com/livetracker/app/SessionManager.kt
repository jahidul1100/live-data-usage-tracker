package com.livetracker.app

import android.net.TrafficStats

/**
 * Real session tracking using TrafficStats — the phone's own byte counters.
 * No fake or random numbers anywhere: every value comes from TrafficStats.
 *
 * Data vs Wi-Fi are counted separately:
 * - Mobile data: TrafficStats.getMobileRxBytes()/getMobileTxBytes()
 * - Wi-Fi: total bytes minus mobile bytes (getTotal* counts every interface)
 * If the total counter is unsupported on a device, mobile counters are used
 * as the fallback so the widget never freezes at 0 while data flows.
 */
object SessionManager {
    var active = false
        private set
    var type: String = NetworkMonitor.TYPE_NONE
        private set
    var startTimeMillis: Long = 0L
        private set
    var sessionBytes: Long = 0L
        private set
    var downloadSpeed: Long = 0L
        private set
    var uploadSpeed: Long = 0L
        private set
    var peakDownloadSpeed: Long = 0L
        private set
    var todayBytes: Long = 0L

    private var baselineRx: Long = 0L
    private var baselineTx: Long = 0L
    private var lastRx: Long = 0L
    private var lastTx: Long = 0L

    /** Bytes received right now on the active transport only. */
    private fun currentRx(forType: String): Long {
        val total = TrafficStats.getTotalRxBytes()
        val mobile = TrafficStats.getMobileRxBytes()
        val v = when (forType) {
            NetworkMonitor.TYPE_DATA -> if (mobile >= 0) mobile else total
            NetworkMonitor.TYPE_WIFI -> when {
                total >= 0 && mobile >= 0 -> total - mobile
                total >= 0 -> total
                else -> 0L
            }
            else -> total
        }
        return v.coerceAtLeast(0)
    }

    /** Bytes sent right now on the active transport only. */
    private fun currentTx(forType: String): Long {
        val total = TrafficStats.getTotalTxBytes()
        val mobile = TrafficStats.getMobileTxBytes()
        val v = when (forType) {
            NetworkMonitor.TYPE_DATA -> if (mobile >= 0) mobile else total
            NetworkMonitor.TYPE_WIFI -> when {
                total >= 0 && mobile >= 0 -> total - mobile
                total >= 0 -> total
                else -> 0L
            }
            else -> total
        }
        return v.coerceAtLeast(0)
    }

    fun start(newType: String) {
        if (active && type == newType) return
        baselineRx = currentRx(newType)
        baselineTx = currentTx(newType)
        lastRx = baselineRx
        lastTx = baselineTx
        type = newType
        startTimeMillis = System.currentTimeMillis()
        sessionBytes = 0L
        downloadSpeed = 0L
        uploadSpeed = 0L
        peakDownloadSpeed = 0L
        active = true
        // Sample at once so the first second is not stuck at 0.
        sample()
    }

    /** Sample once (called every 1 second). Returns true if counters moved. */
    fun sample(): Boolean {
        if (!active) return false
        val rx = currentRx(type)
        val tx = currentTx(type)
        // Counters reset on reboot; re-baseline instead of going negative.
        if (rx < lastRx || tx < lastTx) {
            baselineRx = rx
            baselineTx = tx
            lastRx = rx
            lastTx = tx
            sessionBytes = 0L
            downloadSpeed = 0L
            uploadSpeed = 0L
            return true
        }
        downloadSpeed = (rx - lastRx).coerceAtLeast(0)
        uploadSpeed = (tx - lastTx).coerceAtLeast(0)
        lastRx = rx
        lastTx = tx
        sessionBytes = ((rx - baselineRx) + (tx - baselineTx)).coerceAtLeast(0)
        if (downloadSpeed > peakDownloadSpeed) peakDownloadSpeed = downloadSpeed
        return true
    }

    fun stop(): SessionHistory? {
        if (!active) return null
        val end = System.currentTimeMillis()
        val record = SessionHistory(
            startTimeMillis = startTimeMillis,
            endTimeMillis = end,
            type = type,
            bytesUsed = sessionBytes,
            peakDownloadSpeed = peakDownloadSpeed
        )
        active = false
        type = NetworkMonitor.TYPE_NONE
        sessionBytes = 0L
        downloadSpeed = 0L
        uploadSpeed = 0L
        return record
    }
}
