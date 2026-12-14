package com.example.dynamicisland

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float = 16f): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun openOverlaySettings() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(Color.rgb(13, 16, 24))
        }
        root.addView(text("Dynamic Island Pro", 27f))
        root.addView(text("جزيرتك الذكية  •  Your smart island", 14f))
        root.addView(text("OnePlus 7T  |  LineageOS 23.2  |  Android 16", 12f))
        root.addView(button("1. السماح بالظهور فوق التطبيقات / Overlay access") {
            openOverlaySettings()
        })
        root.addView(button("2. تفعيل قراءة الإشعارات / Notification access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        root.addView(button("3. تشغيل الجزيرة / Start Island") {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, IslandOverlayService::class.java))
            } else openOverlaySettings()
        })
        root.addView(button("إيقاف الجزيرة / Stop Island") {
            stopService(Intent(this, IslandOverlayService::class.java))
        })
        root.addView(text(
            "الخطوة الأولى تدعم الجزيرة العائمة والبطارية والإشعارات بعد منح الصلاحيات. " +
                "\nThis starter build provides the floating pill, battery status and notification preview after permissions are granted.",
            13f
        ))
        root.addView(text("خصوصيتك مهمة: لا يتم إرسال محتوى الإشعارات إلى أي خادم.", 12f))
        setContentView(root, ViewGroup.LayoutParams(-1, -1))
    }
}
