
package com.example.dynamicisland

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val packageName = sbn.packageName

        val title = extras.getCharSequence(
            Notification.EXTRA_TITLE
        )?.toString().orEmpty()

        val body = extras.getCharSequence(
            Notification.EXTRA_TEXT
        )?.toString().orEmpty()

        val artist = extras.getCharSequence(
            "android.subText"
        )?.toString().orEmpty()

        val isCall =
            notification.category == Notification.CATEGORY_CALL

        val isMedia =
            notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey("android.mediaSession") ||
            packageName.contains("music", ignoreCase = true) ||
            packageName.contains("spotify", ignoreCase = true)

        val message = when {
            isCall -> {
                "📞 ${listOf(title, body)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")}"
            }

            isMedia -> {
                val musicInfo = listOf(title, artist, body)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" • ")

                if (musicInfo.isBlank()) return
                "🎵 $musicInfo"
            }

            else -> {
                listOf(title, body)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
            }
        }

        if (message.isBlank()) return

        val intent = Intent(
            IslandOverlayService.ACTION_NOTIFICATION
        ).apply {
            setPackage(this@IslandNotificationListener.packageName)
            putExtra(IslandOverlayService.EXTRA_TEXT, message)
            putExtra("source_package", packageName)
            putExtra("is_media", isMedia)
            putExtra("is_call", isCall)
        }

        sendBroadcast(intent)
    }
}
