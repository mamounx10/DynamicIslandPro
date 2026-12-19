
package com.example.dynamicisland

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IslandOverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var params: WindowManager.LayoutParams

    private var island: LinearLayout? = null
    private var label: TextView? = null
    private var expanded = false
    private var lastMessage = "Dynamic Island"
    private var batteryLevel = -1
    private var charging = false

    private val settingsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            render()
        }

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val message = intent?.getStringExtra(EXTRA_TEXT) ?: return
            lastMessage = message.take(180)
            render()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent ?: return

            batteryLevel = intent.getIntExtra(
                BatteryManager.EXTRA_LEVEL, -1
            )

            val status = intent.getIntExtra(
                BatteryManager.EXTRA_STATUS, -1
            )

            charging =
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            render()
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("island_settings", MODE_PRIVATE)

        prefs.registerOnSharedPreferenceChangeListener(settingsListener)

        registerLocalReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        registerLocalReceiver(
            notificationReceiver,
            IntentFilter(ACTION_NOTIFICATION)
        )

        render()
    }

    private fun registerLocalReceiver(
        receiver: BroadcastReceiver,
        filter: IntentFilter
    ) {
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun createBackground(): GradientDrawable {
        val color = prefs.getInt("island_color", Color.BLACK)

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(40).toFloat()
            setStroke(dp(1), Color.rgb(55, 55, 60))
        }
    }

    private fun ensureOverlay() {
        if (island != null) return

        label = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            gravity = Gravity.CENTER
            maxLines = 3
            setTypeface(
                Typeface.create("sans-serif-medium", Typeface.NORMAL)
            )
        }

        island = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = createBackground()
            elevation = dp(10).toFloat()

            addView(
                label,
                LinearLayout.LayoutParams(-1, -2)
            )

            setOnClickListener {
                expanded = !expanded
                render()
            }
        }

        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            dp(178),
            dp(40),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(8)
        }

        wm.addView(island, params)
    }

    private fun render() {
        ensureOverlay()

        val time = SimpleDateFormat(
            "HH:mm",
            Locale.getDefault()
        ).format(Date())

        val battery = if (batteryLevel >= 0) {
            "$batteryLevel%"
        } else {
            "--%"
        }

        val batteryIcon = if (charging) "⚡" else "🔋"

        val displayText = if (expanded) {
            "●  $lastMessage\n$batteryIcon $battery    $time\nTap to collapse"
        } else {
            if (charging) {
                "⚡  $battery"
            } else {
                "●  Dynamic Island"
            }
        }

        label?.text = displayText

        val baseWidth = prefs.getInt("island_width", 178)
            .coerceIn(140, 320)

        val screenWidth = resources.displayMetrics.widthPixels
        val expandedWidth = (baseWidth + 100)
            .coerceAtMost(screenWidth / resources.displayMetrics.density.toInt() - 24)

        val wantedWidth = dp(
            if (expanded) expandedWidth else baseWidth
        )

        val wantedHeight = dp(
            if (expanded) 82 else 40
        )

        params.width = wantedWidth
        params.height = wantedHeight

        params.y = dp(
            prefs.getInt("island_position", 8).coerceIn(0, 80)
        )

        island?.background = createBackground()

        try {
            island?.let {
                wm.updateViewLayout(it, params)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(settingsListener)

        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {
        }

        try {
            unregisterReceiver(notificationReceiver)
        } catch (_: Exception) {
        }

        island?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }

        island = null
        label = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_NOTIFICATION =
            "com.example.dynamicisland.NOTIFICATION"

        const val EXTRA_TEXT = "text"
    }
}
D
