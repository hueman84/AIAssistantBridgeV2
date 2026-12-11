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
        instanceRef = java.lang.ref.WeakReference(this)
        refreshTrackedMusicPackage(applicationContext)
    }

    override fun onListenerDisconnected() {
        isConnected = false
        instanceRef = java.lang.ref.WeakReference(null)
        super.onListenerDisconnected()
    }

    companion object {
        @Volatile
        private var isConnected: Boolean = false

        @Volatile
        private var instanceRef: java.lang.ref.WeakReference<MuseMediaListenerService?> =
            java.lang.ref.WeakReference(null)

        @Volatile
        private var lastExternalMusicPackage: String? = null

        private val GEMINI_NOTIF_END_KEYWORDS = listOf(
            "end",
            "stop",
            "hang up",
            "disconnect",
            "close",
            "exit",
            "leave",
            "finish"
        )

        private val GEMINI_NOTIF_EXCLUDED_ACTION_KEYWORDS = listOf(
            "mute",
            "unmute",
            "hold",
            "pause",
            "resume",
            "camera",
            "video",
            "share"
        )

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

        fun isConnectedListener(): Boolean = isConnected && instanceRef.get() != null

        /**
         * Returns true if Google Gemini / Google App currently has an active ongoing
         * Gemini Live session notification posted in the status bar.
         */
        fun isGeminiLiveNotificationActive(): Boolean {
            return findActiveGeminiLiveNotification() != null
        }

        /**
         * Attempts to end an active Gemini Live session immediately by invoking the
         * "End" / "Stop" action on Gemini Live's ongoing foreground notification.
         * Works even while Gemini is minimized or behind the lock screen.
         */
        fun endGeminiLiveViaNotification(): String? {
            val sbn = findActiveGeminiLiveNotification() ?: return null
            val actions = sbn.notification?.actions ?: return null
            val endAction = actions.firstOrNull { action ->
                val title = action.title?.toString()?.trim()?.lowercase().orEmpty()
                if (title.isBlank()) return@firstOrNull false
                if (GEMINI_NOTIF_EXCLUDED_ACTION_KEYWORDS.any { title.contains(it) }) {
                    return@firstOrNull false
                }
                GEMINI_NOTIF_END_KEYWORDS.any { title.contains(it) }
            } ?: return null

            val actionLabel = endAction.title?.toString()?.trim().orEmpty().ifBlank { "End" }
            val sent = runCatching {
                endAction.actionIntent?.send()
                true
            }.getOrDefault(false)
            return if (sent) actionLabel else null
        }

        private fun findActiveGeminiLiveNotification(): android.service.notification.StatusBarNotification? {
            val service = instanceRef.get() ?: return null
            if (!isConnected) return null
            val notifications = runCatching { service.activeNotifications }.getOrNull() ?: return null

            return notifications.firstOrNull { sbn ->
                if (!BridgeRuntimeState.isGeminiPackage(sbn.packageName)) return@firstOrNull false
                val notif = sbn.notification ?: return@firstOrNull false
                val extras = notif.extras
                val title = extras?.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.lowercase().orEmpty()
                val text = extras?.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString()?.lowercase().orEmpty()
                val subText = extras?.getCharSequence(android.app.Notification.EXTRA_SUB_TEXT)?.toString()?.lowercase().orEmpty()
                val actionTitles = notif.actions?.joinToString(" ") {
                    it.title?.toString()?.lowercase().orEmpty()
                }.orEmpty()
                val combined = "$title $text $subText $actionTitles"

                val hasLiveHint = combined.contains("live") ||
                    combined.contains("gemini") && (
                        combined.contains("listening") ||
                            combined.contains("speaking") ||
                            combined.contains("on hold") ||
                            combined.contains("muted") ||
                            combined.contains("in conversation")
                        )
                val hasSessionControlAction = notif.actions?.any { action ->
                    val act = action.title?.toString()?.lowercase().orEmpty()
                    act.contains("end") || act.contains("hold") || act.contains("mute") || act.contains("pause")
                } == true

                val isOngoingOrCall = sbn.isOngoing ||
                    (notif.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0 ||
                    (notif.flags and android.app.Notification.FLAG_FOREGROUND_SERVICE) != 0 ||
                    notif.category == android.app.Notification.CATEGORY_CALL

                isOngoingOrCall && (hasLiveHint || hasSessionControlAction)
            }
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
