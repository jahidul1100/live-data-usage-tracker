package com.livetracker.app

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("live_tracker_prefs", Context.MODE_PRIVATE)

    var masterEnabled: Boolean
        get() = sp.getBoolean("master_enabled", false)
        set(v) = sp.edit().putBoolean("master_enabled", v).apply()

    var widgetSize: Int // 0 small, 1 medium, 2 large
        get() = sp.getInt("widget_size", 1)
        set(v) = sp.edit().putInt("widget_size", v).apply()

    var widgetOpacity: Int // 30..100
        get() = sp.getInt("widget_opacity", 85)
        set(v) = sp.edit().putInt("widget_opacity", v).apply()

    var widgetShowUsage: Boolean
        get() = sp.getBoolean("widget_show_usage", true)
        set(v) = sp.edit().putBoolean("widget_show_usage", v).apply()

    var widgetX: Int
        get() = sp.getInt("widget_x", 0)
        set(v) = sp.edit().putInt("widget_x", v).apply()

    var widgetY: Int
        get() = sp.getInt("widget_y", 100)
        set(v) = sp.edit().putInt("widget_y", v).apply()

    companion object {
        fun of(context: Context) = Prefs(context.applicationContext)
    }
}
