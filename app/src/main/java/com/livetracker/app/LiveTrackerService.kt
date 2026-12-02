package com.livetracker.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class LiveTrackerService : Service() {

    companion object {
        const val ACTION_UPDATE = "com.livetracker.app.UPDATE"
        const val EXTRA_DOWN = "down"
        const val EXTRA_UP = "up"
        const val EXTRA_SESSION = "session"
        const val EXTRA_TYPE = "type"
        const val EXTRA_ACTIVE = "active"
        const val CHANNEL_ID = "live_tracker_channel"
        const val NOTIF_ID = 1001

        fun start(context: Context) {
            val i = Intent(context, LiveTrackerService::class.java)
            context.startForegroundService(i)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LiveTrackerService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var callback: ConnectivityManager.NetworkCallback? = null

    private val tick = object : Runnable {
        override fun run() {
            val prefs = Prefs.of(this@LiveTrackerService)
            // Master switch is the gate: if it is off, stop everything.
            if (!prefs.masterEnabled) {
                finishSessionAndStop()
                return
            }
            val type = NetworkMonitor.currentType(this@LiveTrackerService)
            if (type == NetworkMonitor.TYPE_NONE) {
                if (SessionManager.active) saveAndCloseSession()
            } else {
                if (!SessionManager.active || SessionManager.type != type) {
                    if (SessionManager.active) saveAndCloseSession()
                    // start() samples at once, so the first second is live.
                    SessionManager.start(type)
                } else {
                    SessionManager.sample()
                }
            }
            broadcast()
            updateNotification()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("চালু হচ্ছে…"))
        callback = NetworkMonitor.register(this) { type ->
            // Close the old session ONLY when the transport really changed
            // (Wi-Fi <-> mobile data). Signal-strength updates that keep the
            // same transport must never reset the session counter to 0.
            if (SessionManager.active && type != NetworkMonitor.TYPE_NONE
                && type != SessionManager.type) {
                saveAndCloseSession()
            }
        }
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        callback?.let { NetworkMonitor.unregister(this, it) }
        saveAndCloseSession()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun saveAndCloseSession() {
        val record = SessionManager.stop() ?: return
        if (record.bytesUsed > 0 || record.endTimeMillis - record.startTimeMillis >= 1000) {
            try { HistoryDatabase.get(this).dao().insert(record) } catch (_: Exception) { }
        }
    }

    private fun finishSessionAndStop() {
        saveAndCloseSession()
        handler.removeCallbacks(tick)
        stopSelf()
    }

    private fun broadcast() {
        val i = Intent(ACTION_UPDATE)
        i.setPackage(packageName)
        i.putExtra(EXTRA_DOWN, SessionManager.downloadSpeed)
        i.putExtra(EXTRA_UP, SessionManager.uploadSpeed)
        i.putExtra(EXTRA_SESSION, SessionManager.sessionBytes)
        i.putExtra(EXTRA_TYPE, SessionManager.type)
        i.putExtra(EXTRA_ACTIVE, SessionManager.active)
        sendBroadcast(i)
    }

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(CHANNEL_ID, "লাইভ ট্র্যাকার", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("লাইভ ট্র্যাকার")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification() {
        val text = if (SessionManager.active) {
            "↓ ${FormatUtils.formatSpeed(SessionManager.downloadSpeed)}  •  ${FormatUtils.formatBytes(SessionManager.sessionBytes)}"
        } else {
            "সংযোগের অপেক্ষায়…"
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text))
    }
}
