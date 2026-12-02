package com.livetracker.app

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class FloatingWidgetService : Service() {

    private var windowManager: WindowManager? = null
    private var widget: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var dotView: View? = null
    private var typeText: TextView? = null
    private var speedText: TextView? = null
    private var usageText: TextView? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != LiveTrackerService.ACTION_UPDATE) return
            val down = intent.getLongExtra(LiveTrackerService.EXTRA_DOWN, 0)
            val session = intent.getLongExtra(LiveTrackerService.EXTRA_SESSION, 0)
            val type = intent.getStringExtra(LiveTrackerService.EXTRA_TYPE) ?: ""
            val active = intent.getBooleanExtra(LiveTrackerService.EXTRA_ACTIVE, false)
            dotView?.visibility = if (active) View.VISIBLE else View.INVISIBLE
            typeText?.text = when {
                !active -> "বন্ধ আছে"
                type == NetworkMonitor.TYPE_WIFI -> "ওয়াইফাই • লাইভ"
                type == NetworkMonitor.TYPE_DATA -> "মোবাইল ডাটা • লাইভ"
                else -> "লাইভ"
            }
            speedText?.text = if (active) "↓ ${FormatUtils.formatSpeed(down)}" else "↓ 0.00 MB/s"
            val prefs = Prefs.of(this@FloatingWidgetService)
            usageText?.visibility = if (prefs.widgetShowUsage) View.VISIBLE else View.GONE
            usageText?.text = FormatUtils.formatBytes(session)
            applySizeAndOpacity()
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (android.provider.Settings.canDrawOverlays(this).not()) { stopSelf(); return }
        // The widget must never run alone and freeze at 0: if the master
        // switch is ON, make sure the tracker service is running too.
        if (Prefs.of(this).masterEnabled && NetworkMonitor.isConnected(this)) {
            LiveTrackerService.start(this)
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        widget = LayoutInflater.from(this).inflate(R.layout.widget_floating, null)
        dotView = widget?.findViewById(R.id.widgetDot)
        typeText = widget?.findViewById(R.id.widgetType)
        speedText = widget?.findViewById(R.id.widgetSpeed)
        usageText = widget?.findViewById(R.id.widgetUsage)
        val prefs = Prefs.of(this)
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.widgetX
            y = prefs.widgetY
        }
        widget?.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params?.x ?: 0; startY = params?.y ?: 0
                        touchX = e.rawX; touchY = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params?.x = startX + (e.rawX - touchX).toInt()
                        params?.y = startY + (e.rawY - touchY).toInt()
                        windowManager?.updateViewLayout(widget, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        Prefs.of(this@FloatingWidgetService).apply {
                            widgetX = params?.x ?: 0; widgetY = params?.y ?: 0
                        }
                        return true
                    }
                }
                return false
            }
        })
        windowManager?.addView(widget, params)
        applySizeAndOpacity()
        val filter = IntentFilter(LiveTrackerService.ACTION_UPDATE)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
    }

    private fun applySizeAndOpacity() {
        val prefs = Prefs.of(this)
        val sizeSp = when (prefs.widgetSize) { 0 -> 12f; 2 -> 18f; else -> 15f }
        speedText?.textSize = sizeSp + 1f
        usageText?.textSize = sizeSp - 2f
        typeText?.textSize = sizeSp - 4f
        widget?.alpha = (prefs.widgetOpacity / 100f).coerceIn(0.3f, 1f)
    }

    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (_: Exception) { }
        try { widget?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, FloatingWidgetService::class.java))
        }
        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingWidgetService::class.java))
        }
    }
}
