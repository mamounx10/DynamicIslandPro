package com.example.dynamicisland

import android.content.Intent
import android.service.notification.NotificationListenerService

class IslandNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification?) {
        val n = sbn?.notification ?: return
        val extras = n.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val body = extras.getCharSequence("android.text")?.toString().orEmpty()
        val message = listOf(title, body).filter { it.isNotBlank() }.joinToString(" • ")
        if (message.isNotBlank()) {
            sendBroadcast(Intent(IslandOverlayService.ACTION_NOTIFICATION).putExtra(IslandOverlayService.EXTRA_TEXT, message))
        }
    }
}
