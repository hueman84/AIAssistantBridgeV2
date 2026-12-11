package com.example.bridge

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.text.TextUtils

/**
 * Lightweight NotificationListenerService used solely to query Android's MediaSessionManager
 * active media controllers so a single-tap on Ray-Ban Meta glasses can directly invoke
 * transportControls.play() on the user's paused music app (Spotify, YouTube Music, etc.)
 * after hanging up a Meta Muse call.
 */
class MuseMediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        refreshTrackedMusicPackage(applicationContext)
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    companion object {
        @Volatile
        private var isConnected: Boolean = false

        @Volatile
        private var lastExternalMusicPackage: String? = null

        fun isEnabled(context: Context): Boolean {
            if (isConnected) return true
            val expected = ComponentName(context, MuseMediaListenerService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabled)
            while (splitter.hasNext()) {
                val entry = ComponentName.unflattenFromString(splitter.next())
                if (entry == expected) return true
            }
            return false
        }

        fun lastTrackedMusicPackage(): String? = lastExternalMusicPackage

        fun refreshTrackedMusicPackage(context: Context) {
            if (!isEnabled(context)) return
            val controllers = getExternalMusicControllers(context)
            val playing = controllers.firstOrNull { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
            }
            val candidate = playing ?: controllers.firstOrNull { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_STOPPED
            }
            if (candidate != null && !candidate.packageName.isNullOrBlank()) {
                lastExternalMusicPackage = candidate.packageName
            }
        }

        /**
         * Directly invokes transportControls.play() on the user's active/paused music player.
         * Returns the app's display name if a matching MediaController was found and signaled,
         * or null if Notification Access isn't enabled or no external media controller is active.
         */
        fun resumeExternalMusicPlayer(context: Context): String? {
            if (!isEnabled(context)) return null
            val controllers = getExternalMusicControllers(context)
            if (controllers.isEmpty()) return null

            val preferredPkg = lastExternalMusicPackage
            val target = controllers.firstOrNull { it.packageName == preferredPkg }
                ?: controllers.firstOrNull { controller ->
                    val state = controller.playbackState?.state
                    state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_STOPPED
                }
                ?: controllers.firstOrNull { controller ->
                    val actions = controller.playbackState?.actions ?: 0L
                    (actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE)) != 0L
                }
                ?: controllers.first()

            lastExternalMusicPackage = target.packageName

            return runCatching {
                target.transportControls.play()
                resolveAppLabel(context, target.packageName)
            }.getOrNull()
        }

        private fun getExternalMusicControllers(context: Context): List<MediaController> {
            return runCatching {
                val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
                val component = ComponentName(context, MuseMediaListenerService::class.java)
                val ownPkg = context.packageName
                manager.getActiveSessions(component).filter { controller ->
                    val pkg = controller.packageName
                    !pkg.isNullOrBlank() &&
                        pkg != ownPkg &&
                        pkg != BridgeRuntimeState.MUSE_PACKAGE_NAME &&
                        !BridgeRuntimeState.isGeminiPackage(pkg)
                }
            }.getOrDefault(emptyList())
        }

        private fun resolveAppLabel(context: Context, packageName: String): String {
            return runCatching {
                val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
                context.packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packageName)
        }
    }
}
