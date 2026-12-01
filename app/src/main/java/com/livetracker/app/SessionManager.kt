package com.livetracker.app

import android.net.TrafficStats

/**
 * Real session tracking using TrafficStats — the phone's own byte counters.
 * No fake or random numbers anywhere: every value comes from TrafficStats.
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

    fun start(newType: String) {
        if (active && type == newType) return
        // If type changed, close the old session first (caller saves history).
        baselineRx = TrafficStats.getTotalRxBytes()
        baselineTx = TrafficStats.getTotalTxBytes()
        if (baselineRx < 0) baselineRx = 0
        if (baselineTx < 0) baselineTx = 0
        lastRx = baselineRx
        lastTx = baselineTx
        type = newType
        startTimeMillis = System.currentTimeMillis()
        sessionBytes = 0L
        downloadSpeed = 0L
        uploadSpeed = 0L
        peakDownloadSpeed = 0L
        active = true
    }

    /** Sample once (called every 1 second). Returns true if counters moved. */
    fun sample(): Boolean {
        if (!active) return false
        val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0)
        val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0)
        // Counters can reset on reboot; guard against negative deltas.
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
