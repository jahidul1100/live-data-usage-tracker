package com.livetracker.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar
import java.util.TimeZone

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var adapter: HistoryAdapter
    private lateinit var tvDown: TextView
    private lateinit var tvUp: TextView
    private lateinit var tvSession: TextView
    private lateinit var tvSessionSub: TextView
    private lateinit var tvType: TextView
    private lateinit var tvToday: TextView
    private lateinit var switchMaster: Switch

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != LiveTrackerService.ACTION_UPDATE) return
            val down = intent.getLongExtra(LiveTrackerService.EXTRA_DOWN, 0)
            val up = intent.getLongExtra(LiveTrackerService.EXTRA_UP, 0)
            val session = intent.getLongExtra(LiveTrackerService.EXTRA_SESSION, 0)
            val type = intent.getStringExtra(LiveTrackerService.EXTRA_TYPE) ?: ""
            val active = intent.getBooleanExtra(LiveTrackerService.EXTRA_ACTIVE, false)
            tvDown.text = "↓ ${FormatUtils.formatSpeed(down)}"
            tvUp.text = "↑ ${FormatUtils.formatSpeed(up)}"
            tvSession.text = FormatUtils.formatBytes(session)
            val mb = session / (1024.0 * 1024.0)
            tvSessionSub.text = if (mb >= 1024) {
                String.format(java.util.Locale.US, "≈ %.2f GB", mb / 1024.0)
            } else ""
            tvType.text = when {
                !active -> "বন্ধ আছে"
                type == NetworkMonitor.TYPE_WIFI -> "ওয়াইফাই"
                type == NetworkMonitor.TYPE_DATA -> "মোবাইল ডাটা"
                else -> "সংযোগের অপেক্ষায়"
            }
            loadToday()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs.of(this)

        tvDown = findViewById(R.id.tvDown)
        tvUp = findViewById(R.id.tvUp)
        tvSession = findViewById(R.id.tvSession)
        tvSessionSub = findViewById(R.id.tvSessionSub)
        tvType = findViewById(R.id.tvType)
        tvToday = findViewById(R.id.tvToday)
        switchMaster = findViewById(R.id.switchMaster)

        switchMaster.isChecked = prefs.masterEnabled
        switchMaster.setOnCheckedChangeListener { _, checked ->
            prefs.masterEnabled = checked
            if (checked) {
                requestIgnoreBatteryOptimizations()
                ensureTrackerRunning()
                Toast.makeText(this, "ট্র্যাকার চালু হয়েছে", Toast.LENGTH_SHORT).show()
            } else {
                LiveTrackerService.stop(this)
                FloatingWidgetService.stop(this)
                Toast.makeText(this, "ট্র্যাকার বন্ধ হয়েছে", Toast.LENGTH_SHORT).show()
            }
            loadHistory()
        }

        findViewById<Button>(R.id.btnWidget).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                Toast.makeText(this, "স্ক্রিনের উপরে দেখানোর অনুমতি দিন", Toast.LENGTH_LONG).show()
            } else {
                // Start the tracker first, otherwise the widget freezes at 0.
                if (prefs.masterEnabled) LiveTrackerService.start(this)
                FloatingWidgetService.start(this)
                Toast.makeText(this, "ভাসমান বাক্স চালু হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnPermissions).setOnClickListener {
            // Usage access + notification permission are granted from system screens.
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            HistoryDatabase.get(this).dao().clearAll()
            loadHistory()
            Toast.makeText(this, "ইতিহাস মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
        }

        // Widget size
        val spinner = findViewById<Spinner>(R.id.spinnerSize)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("ছোট", "মাঝারি", "বড়"))
        spinner.setSelection(prefs.widgetSize)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { prefs.widgetSize = pos }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        val seek = findViewById<SeekBar>(R.id.seekOpacity)
        seek.progress = prefs.widgetOpacity
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) {
                prefs.widgetOpacity = v.coerceIn(30, 100)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        val showUsage = findViewById<Switch>(R.id.switchShowUsage)
        showUsage.isChecked = prefs.widgetShowUsage
        showUsage.setOnCheckedChangeListener { _, c -> prefs.widgetShowUsage = c }

        findViewById<Button>(R.id.btnPosTop).setOnClickListener {
            prefs.widgetX = 100; prefs.widgetY = 100
            Toast.makeText(this, "উপরে বসানো হয়েছে", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnPosLeft).setOnClickListener {
            prefs.widgetX = 0; prefs.widgetY = 600
            Toast.makeText(this, "বাম পাশে বসানো হয়েছে", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnPosRight).setOnClickListener {
            prefs.widgetX = 800; prefs.widgetY = 600
            Toast.makeText(this, "ডান পাশে বসানো হয়েছে", Toast.LENGTH_SHORT).show()
        }

        val rv = findViewById<RecyclerView>(R.id.rvHistory)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = HistoryAdapter(emptyList())
        rv.adapter = adapter
        loadHistory()
        loadToday()
        // If the master switch was left ON, the tracker must be running
        // whenever the app opens — otherwise the widget freezes at 0.
        ensureTrackerRunning()
    }

    /** Start the tracker (and the widget) when the master switch is ON. */
    private fun ensureTrackerRunning() {
        if (!prefs.masterEnabled) return
        if (NetworkMonitor.isConnected(this)) LiveTrackerService.start(this)
        if (Settings.canDrawOverlays(this)) FloatingWidgetService.start(this)
    }

    /** Ask the system not to kill the tracker in the background. */
    private fun requestIgnoreBatteryOptimizations() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        ensureTrackerRunning()
        val filter = IntentFilter(LiveTrackerService.ACTION_UPDATE)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
        loadHistory()
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(receiver) } catch (_: Exception) { }
    }

    private fun loadHistory() {
        val all = HistoryDatabase.get(this).dao().getAll()
        adapter.update(all)
    }

    private fun loadToday() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka"))
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val list = HistoryDatabase.get(this).dao().getSince(cal.timeInMillis)
        var total = SessionManager.sessionBytes
        for (s in list) total += s.bytesUsed
        tvToday.text = "আজ মোট: ${FormatUtils.formatBytes(total)}"
    }
}
