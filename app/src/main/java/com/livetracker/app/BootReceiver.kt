package com.livetracker.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        // Only resume if the master switch was left ON; otherwise stay off.
        if (Prefs.of(context).masterEnabled && NetworkMonitor.isConnected(context)) {
            LiveTrackerService.start(context)
        }
    }
}
