
package com.example.dynamicisland

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("island_settings", MODE_PRIVATE)
    }

    private val bg = Color.rgb(10, 12, 19)
    private val card = Color.rgb(23, 26, 37)
    private val accent = Color.rgb(110, 95, 255)
    private var english = false
    private lateinit var preview: TextView
    private lateinit var widthValue: TextView
    private lateinit var positionValue: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = Color.WHITE,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun cardView(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(17), dp(18), dp(17))
            background = rounded(card, 22)
        }
    }

    private fun addGap(parent: LinearLayout, height: Int = 13) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun addButton(parent: LinearLayout, title: String, action: () -> Unit) {
        val b = Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = rounded(accent, 15)
            setOnClickListener { action() }
        }
        parent.addView(b, LinearLayout.LayoutParams(-1, dp(52)).apply {
            topMargin = dp(7)
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        english = prefs.getBoolean("english", false)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(30))
        }

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)

        content.addView(text("DYNAMIC ISLAND", 12f, accent, true))
        addGap(content, 7)

        val heading = text(
            if (english) "Your smart island" else "جزيرتك الذكية",
            29f, Color.WHITE, true
        )
        content.addView(heading)
        addGap(content, 5)

        content.addView(text(
            if (english) "Personalize your phone experience" else "خصّص تجربة هاتفك بالطريقة التي تحبها",
            14f, Color.LTGRAY
        ))

        addGap(content, 24)

        // Live preview
        val previewCard = cardView()
        previewCard.addView(text(
            if (english) "LIVE PREVIEW" else "معاينة الجزيرة",
            12f, Color.LTGRAY, true
        ))
        addGap(previewCard, 18)

        val previewArea = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(20), dp(10), dp(20))
            background = rounded(Color.rgb(5, 6, 10), 18)
        }

        preview = text("●  Dynamic Island     82%", 13f, Color.WHITE, true)
        preview.gravity = Gravity.CENTER
        preview.setPadding(dp(25), dp(12), dp(25), dp(12))
        preview.background = rounded(Color.BLACK, 40)
        previewArea.addView(preview)
        previewCard.addView(previewArea, LinearLayout.LayoutParams(-1, dp(105)))

        addGap(content)
        content.addView(previewCard)

        addGap(content, 18)

        // Island settings
        val settings = cardView()
        settings.addView(text(
            if (english) "APPEARANCE" else "المظهر والتخصيص",
            16f, Color.WHITE, true
        ))
        addGap(settings, 15)

        widthValue = text("", 14f)
        settings.addView(widthValue)

        val width = SeekBar(this).apply {
            max = 180
            progress = prefs.getInt("island_width", 178) - 140
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                    val value = p + 140
                    widthValue.text =
                        (if (english) "Island width: " else "عرض الجزيرة: ") + value + " dp"
                    prefs.edit().putInt("island_width", value).apply()
                    updatePreview(value)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        settings.addView(width)

        addGap(settings, 14)
        positionValue = text("", 14f)
        settings.addView(positionValue)

        val position = SeekBar(this).apply {
            max = 80
            progress = prefs.getInt("island_position", 8)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                    positionValue.text =
                        (if (english) "Top spacing: " else "المسافة من الأعلى: ") + p + " dp"
                    prefs.edit().putInt("island_position", p).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        settings.addView(position)

        addGap(settings, 14)
        settings.addView(text(
            if (english) "Island color" else "لون الجزيرة",
            14f, Color.WHITE
        ))

        val colors = listOf(
            "Black" to Color.BLACK,
            "Purple" to Color.rgb(110, 95, 255),
            "Blue" to Color.rgb(35, 120, 255),
            "Green" to Color.rgb(20, 180, 125)
        )

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        colors.forEach { (name, color) ->
            val chip = TextView(this).apply {
                text = "  ●  "
                textSize = 20f
                setTextColor(color)
                setPadding(dp(8), dp(12), dp(8), dp(12))
                setOnClickListener {
                    prefs.edit().putInt("island_color", color).apply()
                    preview.background = rounded(color, 40)
                }
            }
            colorRow.addView(chip)
        }
        settings.addView(colorRow)

        content.addView(settings)

        addGap(content, 18)

        // Controls
        val controls = cardView()
        controls.addView(text(
            if (english) "ISLAND CONTROLS" else "التحكم بالجزيرة",
            16f, Color.WHITE, true
        ))

        addButton(controls,
            if (english) "Start Dynamic Island" else "تشغيل الجزيرة"
        ) {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, IslandOverlayService::class.java))
            } else {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:$packageName")
                ))
            }
        }

        addButton(controls,
            if (english) "Stop Dynamic Island" else "إيقاف الجزيرة"
        ) {
            stopService(Intent(this, IslandOverlayService::class.java))
        }

        addButton(controls,
            if (english) "Notification access" else "إعدادات الوصول للإشعارات"
        ) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        addButton(controls,
            if (english) "Grant Bluetooth permission" else "السماح بصلاحية البلوتوث"
        ) {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                val permission = android.Manifest.permission.BLUETOOTH_CONNECT

                if (checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(permission), 301)
                } else {
                    Toast.makeText(
                        this,
                        if (english) "Bluetooth permission already granted" else "صلاحية البلوتوث مفعّلة مسبقاً",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                Toast.makeText(
                    this,
                    if (english) "Bluetooth permission is not required" else "لا تحتاج إلى هذه الصلاحية على إصدار أندرويد الحالي",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        addButton(controls,
            if (english) "Switch language" else "تغيير اللغة / Switch language"
        ) {
            english = !english
            prefs.edit().putBoolean("english", english).apply()
            recreate()
        }

        content.addView(controls)

        addGap(content, 20)
        val footer = text(
            "DYNAMIC ISLAND PRO  •  OnePlus 7T",
            11f, Color.GRAY
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)

        widthValue.text =
            (if (english) "Island width: " else "عرض الجزيرة: ") +
            prefs.getInt("island_width", 178) + " dp"

        positionValue.text =
            (if (english) "Top spacing: " else "المسافة من الأعلى: ") +
            prefs.getInt("island_position", 8) + " dp"

        preview.background = rounded(
            prefs.getInt("island_color", Color.BLACK), 40
        )
    }

    private fun updatePreview(width: Int) {
        val params = preview.layoutParams
        params?.width = dp(width)
        if (params != null) preview.layoutParams = params
    }
}


