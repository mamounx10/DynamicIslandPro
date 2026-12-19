
package com.example.dynamicisland

import android.animation.ValueAnimator
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.view.animation.DecelerateInterpolator
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.database.ContentObserver
import android.media.AudioManager
import android.provider.Settings
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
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
    private var volumeLabel: TextView? = null
    private var networkLabel: TextView? = null
    private var bluetoothLabel: TextView? = null
    private var artworkView: ImageView? = null
    private var albumArt: Bitmap? = null
    private var controls: LinearLayout? = null

    private var previousButton: TextView? = null
    private var playButton: TextView? = null
    private var nextButton: TextView? = null

    private var mediaHelper: MediaControllerHelper? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private var expanded = false
    private var volumeActive = false
    private val volumeReset = Runnable {
        volumeActive = false
        render()
    }
    private var sizeAnimator: ValueAnimator? = null
    private var lastMessage = "Dynamic Island"
    private var notificationActive = false

    private val notificationReset = Runnable {
        notificationActive = false
        render()
    }
    private var mediaInfo = "No music playing"
    private var batteryLevel = -1
    private var lowBattery = false
    private var charging = false
    private var chargingEvent = ""
    private var previousCharging: Boolean? = null

    private val chargingReset = Runnable {
        chargingEvent = ""
        render()
    }


    private val volumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            volumeActive = true
            mainHandler.removeCallbacks(volumeReset)
            mainHandler.postDelayed(volumeReset, 2500)
            render()
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            mainHandler.post { render() }
        }

        override fun onLost(network: Network) {
            mainHandler.post { render() }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            capabilities: NetworkCapabilities
        ) {
            mainHandler.post { render() }
        }
    }


    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainHandler.post { render() }
        }
    }

    private fun getBluetoothStatus(): String {
        return try {
            val manager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = manager.adapter ?: return "Bluetooth unavailable"

            if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED
            ) {
                return "Bluetooth permission required"
            }

            if (!adapter.isEnabled) return "Bluetooth OFF"

            val device = adapter.bondedDevices.firstOrNull {
                it.bondState == BluetoothDevice.BOND_BONDED
            }

            if (device != null) {
                "Bluetooth ON • ${device.name ?: "Connected device"}"
            } else {
                "Bluetooth ON"
            }
        } catch (_: SecurityException) {
            "Bluetooth permission required"
        } catch (_: Exception) {
            "Bluetooth status unavailable"
        }
    }

    private val settingsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            render()
        }

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val message = intent?.getStringExtra(EXTRA_TEXT) ?: return
            lastMessage = message.take(180)
            notificationActive = true

            mainHandler.removeCallbacks(notificationReset)
        mainHandler.removeCallbacks(chargingReset)
            mainHandler.postDelayed(notificationReset, 5000)

            render()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent ?: return

            val level = intent.getIntExtra(
                BatteryManager.EXTRA_LEVEL, -1
            )
            val scale = intent.getIntExtra(
                BatteryManager.EXTRA_SCALE, 100
            )

            batteryLevel = if (level >= 0 && scale > 0) {
                (level * 100 / scale).coerceIn(0, 100)
            } else {
                -1
            }
            lowBattery = batteryLevel in 0..15

            val status = intent.getIntExtra(
                BatteryManager.EXTRA_STATUS, -1
            )

            val newCharging =
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            if (previousCharging != null && previousCharging != newCharging) {
                chargingEvent = if (newCharging) {
                    "⚡ Charger connected"
                } else {
                    "🔋 Charger disconnected"
                }

                if (newCharging && !expanded) {
                    expandForCharging()
                }

                mainHandler.removeCallbacks(chargingReset)
                mainHandler.postDelayed(chargingReset, 3500)
            }

            previousCharging = newCharging
            charging = newCharging

            render()
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("island_settings", MODE_PRIVATE)

        prefs.registerOnSharedPreferenceChangeListener(settingsListener)

        contentResolver.registerContentObserver(
            Settings.System.getUriFor("volume_music"),
            false,
            volumeObserver
        )

        registerLocalReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        registerLocalReceiver(
            notificationReceiver,
            IntentFilter(ACTION_NOTIFICATION)
        )

        registerLocalReceiver(
            bluetoothReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        )

        mediaHelper = MediaControllerHelper(this) { info, artwork ->
            mainHandler.post {
                mediaInfo = info
                albumArt = artwork
                render()
            }
        }

        mediaHelper?.start()

        try {
            val connectivity = getSystemService(
                CONNECTIVITY_SERVICE
            ) as ConnectivityManager
            connectivity.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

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

    private fun makeButton(
        text: String,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 19f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(5), dp(12), dp(5))
            isClickable = true
            setOnClickListener {
                action()
            }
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

        previousButton = makeButton("⏮") {
            mediaHelper?.previous()
        }

        playButton = makeButton("▶") {
            mediaHelper?.playPause()
        }

        nextButton = makeButton("⏭") {
            mediaHelper?.next()
        }

        volumeLabel = TextView(this).apply {
            setTextColor(Color.LTGRAY)
            textSize = 11f
            gravity = Gravity.CENTER
            visibility = View.GONE
        }

        networkLabel = TextView(this).apply {
            setTextColor(Color.LTGRAY)
            textSize = 11f
            gravity = Gravity.CENTER
        }

        bluetoothLabel = TextView(this).apply {
            setTextColor(Color.LTGRAY)
            textSize = 11f
            gravity = Gravity.CENTER
        }

        artworkView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }

        controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE

            addView(
                previousButton,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            addView(
                playButton,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            addView(
                nextButton,
                LinearLayout.LayoutParams(0, -2, 1f)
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

            addView(
                networkLabel,
                LinearLayout.LayoutParams(-1, dp(22))
            )

            addView(
                bluetoothLabel,
                LinearLayout.LayoutParams(-1, dp(22))
            )

            addView(
                volumeLabel,
                LinearLayout.LayoutParams(-1, dp(22))
            )

            addView(
                artworkView,
                LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                    gravity = Gravity.CENTER
                    bottomMargin = dp(5)
                }
            )

            addView(
                controls,
                LinearLayout.LayoutParams(-1, -2)
            )

            setOnClickListener {
                toggleExpanded()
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
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            y = dp(0)
        }

        wm.addView(island, params)
    }

    private fun expandForCharging() {
        if (expanded) return

        val oldWidth = params.width
        val oldHeight = params.height

        expanded = true
        render()

        val targetWidth = params.width
        val targetHeight = params.height

        params.width = oldWidth
        params.height = oldHeight

        try {
            island?.let { wm.updateViewLayout(it, params) }
        } catch (_: Exception) {
            expanded = false
            return
        }

        sizeAnimator?.cancel()

        sizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 300
            interpolator = DecelerateInterpolator()

            addUpdateListener { animator ->
                val progress = animator.animatedValue as Float
                params.width = (oldWidth + (targetWidth - oldWidth) * progress).toInt()
                params.height = (oldHeight + (targetHeight - oldHeight) * progress).toInt()

                try {
                    island?.let { wm.updateViewLayout(it, params) }
                } catch (_: Exception) {
                }
            }

            start()
        }

        mainHandler.postDelayed({
            if (chargingEvent.isBlank()) return@postDelayed

            val fromWidth = params.width
            val fromHeight = params.height
            val toWidth = dp(178)
            val toHeight = dp(40)

            expanded = false
            render()

            sizeAnimator?.cancel()
            sizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 300
                interpolator = DecelerateInterpolator()

                addUpdateListener { animator ->
                    val progress = animator.animatedValue as Float
                    params.width = (fromWidth + (toWidth - fromWidth) * progress).toInt()
                    params.height = (fromHeight + (toHeight - fromHeight) * progress).toInt()

                    try {
                        island?.let { wm.updateViewLayout(it, params) }
                    } catch (_: Exception) {
                    }
                }

                start()
            }
        }, 3500)
    }

    private fun toggleExpanded() {
        val oldWidth = params.width
        val oldHeight = params.height

        expanded = !expanded
        render()

        val targetWidth = params.width
        val targetHeight = params.height

        params.width = oldWidth
        params.height = oldHeight

        try {
            island?.let { wm.updateViewLayout(it, params) }
        } catch (_: Exception) {
            return
        }

        sizeAnimator?.cancel()

        sizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 250
            interpolator = DecelerateInterpolator()

            addUpdateListener { animator ->
                val progress = animator.animatedValue as Float

                params.width = (
                    oldWidth + (targetWidth - oldWidth) * progress
                ).toInt()

                params.height = (
                    oldHeight + (targetHeight - oldHeight) * progress
                ).toInt()

                try {
                    island?.let { wm.updateViewLayout(it, params) }
                } catch (_: Exception) {
                }
            }

            start()
        }
    }

    private fun getNetworkStatus(): String {
        return try {
            val connectivity = getSystemService(
                CONNECTIVITY_SERVICE
            ) as ConnectivityManager

            val network = connectivity.activeNetwork
                ?: return "🌐 No internet connection"

            val capabilities = connectivity.getNetworkCapabilities(network)
                ?: return "🌐 No internet connection"

            when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    "📶 Connected via Wi-Fi"

                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    "📱 Connected via mobile data"

                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                    "🔌 Connected via Ethernet"

                else -> "🌐 Connected"
            }
        } catch (_: Exception) {
            "🌐 Network status unavailable"
        }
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

        val hasMusic = mediaInfo != "No music playing" &&
            mediaInfo != "No music available" &&
            mediaInfo != "Enable notification access"

        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        val currentVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val volumePercent = currentVolume * 100 / maxVolume.coerceAtLeast(1)

        val displayText = if (expanded) {
            val mainText = if (hasMusic) mediaInfo else lastMessage

            "$mainText\n$batteryIcon $battery" +
                (if (lowBattery) "  ⚠️ Low battery" else "") +
                "    $time\nTap to collapse"
        } else {
            when {
                volumeActive -> "🔊  $volumePercent%"
                notificationActive -> "●  $lastMessage"
                lowBattery -> "⚠️  Low battery • $battery"
                charging -> "⚡  $battery"
                else -> "●  Dynamic Island"
            }
        }

        label?.text = if (chargingEvent.isNotBlank()) {
            chargingEvent + " • " + battery
        } else {
            displayText
        }

        networkLabel?.text = getNetworkStatus()
        networkLabel?.visibility = if (expanded) View.VISIBLE else View.GONE

        bluetoothLabel?.text = "ᛒ  ${getBluetoothStatus()}"
        bluetoothLabel?.visibility = if (expanded) View.VISIBLE else View.GONE

        volumeLabel?.text = "🔊 Media volume: $volumePercent%"
        volumeLabel?.visibility = if (expanded) View.VISIBLE else View.GONE

        artworkView?.setImageBitmap(albumArt)
        artworkView?.visibility = if (expanded && hasMusic && albumArt != null) {
            View.VISIBLE
        } else {
            View.GONE
        }

        controls?.visibility = if (expanded && hasMusic) {
            View.VISIBLE
        } else {
            View.GONE
        }

        playButton?.text = if (mediaInfo.contains("Playing")) {
            "⏸"
        } else {
            "▶"
        }

        val baseWidth = prefs.getInt("island_width", 178)
            .coerceIn(140, 320)

        val density = resources.displayMetrics.density
        val screenWidthDp = (resources.displayMetrics.widthPixels / density).toInt()

        val expandedWidth = (baseWidth + 100)
            .coerceAtMost(screenWidthDp - 24)

        params.width = dp(if (expanded) expandedWidth else baseWidth)

        params.height = dp(
            if (expanded) {
                if (hasMusic && albumArt != null) 166 else if (hasMusic) 116 else 82
            } else {
                40
            }
        )

        params.y = dp(
            prefs.getInt("island_position", 0).coerceIn(0, 80)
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
        mainHandler.removeCallbacks(notificationReset)
        mediaHelper?.stop()
        mediaHelper = null

        mainHandler.removeCallbacks(volumeReset)
        contentResolver.unregisterContentObserver(volumeObserver)

        try {
            val connectivity = getSystemService(
                CONNECTIVITY_SERVICE
            ) as ConnectivityManager
            connectivity.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        prefs.unregisterOnSharedPreferenceChangeListener(settingsListener)

        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {
        }

        try {
            unregisterReceiver(notificationReceiver)
        } catch (_: Exception) {
        }

        try {
            unregisterReceiver(bluetoothReceiver)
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
        controls = null
        artworkView = null
        volumeLabel = null
        networkLabel = null
        bluetoothLabel = null
        albumArt = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_NOTIFICATION =
            "com.example.dynamicisland.NOTIFICATION"

        const val EXTRA_TEXT = "text"
    }
}
