
package com.example.dynamicisland

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

class MediaControllerHelper(
    private val context: Context,
    private val onChanged: (String) -> Unit
) {
    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null

    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publish()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publish()
        }

        override fun onSessionDestroyed() {
            controller = null
            onChanged("No music playing")
        }
    }

    private val sessionListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            handler.post {
                selectController(sessions)
            }
        }

    fun start() {
        try {
            manager = context.getSystemService(
                Context.MEDIA_SESSION_SERVICE
            ) as MediaSessionManager

            val component = ComponentName(
                context,
                IslandNotificationListener::class.java
            )

            manager?.addOnActiveSessionsChangedListener(
                sessionListener,
                component,
                handler
            )

            selectController(manager?.getActiveSessions(component))
        } catch (_: SecurityException) {
            onChanged("Enable notification access")
        } catch (_: Exception) {
            onChanged("No music available")
        }
    }

    private fun selectController(
        sessions: List<MediaController>?
    ) {
        val selected = sessions?.firstOrNull()

        if (controller?.sessionToken == selected?.sessionToken) {
            publish()
            return
        }

        try {
            controller?.unregisterCallback(callback)
        } catch (_: Exception) {
        }

        controller = selected

        controller?.registerCallback(callback)
        publish()
    }

    fun playPause() {
        val current = controller ?: return

        if (current.playbackState?.state ==
            PlaybackState.STATE_PLAYING
        ) {
            current.transportControls.pause()
        } else {
            current.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    private fun publish() {
        val metadata = controller?.metadata
        val state = controller?.playbackState

        val title = metadata?.getString(
            MediaMetadata.METADATA_KEY_TITLE
        ) ?: "Unknown title"

        val artist = metadata?.getString(
            MediaMetadata.METADATA_KEY_ARTIST
        ) ?: "Unknown artist"

        val playing =
            state?.state == PlaybackState.STATE_PLAYING

        onChanged(
            "$title • $artist • " +
                if (playing) "Playing" else "Paused"
        )
    }

    fun stop() {
        try {
            controller?.unregisterCallback(callback)
            manager?.removeOnActiveSessionsChangedListener(
                sessionListener
            )
        } catch (_: Exception) {
        }

        controller = null
        manager = null
        handler.removeCallbacksAndMessages(null)
    }
}
