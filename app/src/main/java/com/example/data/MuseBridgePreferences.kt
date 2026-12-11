package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.museBridgeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "muse_bridge_preferences"
)

enum class TargetAssistant(
    val id: String,
    val displayName: String,
    val shortLabel: String
) {
    MUSE(
        id = "MUSE",
        displayName = "Meta Muse Call",
        shortLabel = "Muse"
    ),
    GEMINI_LIVE(
        id = "GEMINI_LIVE",
        displayName = "Google Gemini Live",
        shortLabel = "Gemini Live"
    );

    companion object {
        fun fromId(id: String?): TargetAssistant {
            return entries.firstOrNull { it.id == id } ?: MUSE
        }
    }
}

enum class GestureAction(
    val id: String,
    val displayName: String,
    val shortLabel: String
) {
    NONE(
        id = "NONE",
        displayName = "None (Pass through to media)",
        shortLabel = "Media"
    ),
    MUSE_CALL(
        id = "MUSE_CALL",
        displayName = "Meta Muse Call",
        shortLabel = "Muse"
    ),
    GEMINI_LIVE(
        id = "GEMINI_LIVE",
        displayName = "Google Gemini Live",
        shortLabel = "Gemini"
    );

    fun toTargetAssistant(): TargetAssistant? = when (this) {
        NONE -> null
        MUSE_CALL -> TargetAssistant.MUSE
        GEMINI_LIVE -> TargetAssistant.GEMINI_LIVE
    }

    companion object {
        fun fromId(id: String?, fallback: GestureAction): GestureAction {
            return entries.firstOrNull { it.id == id } ?: fallback
        }
    }
}

data class MuseBridgeSettings(
    val defaultTargetAssistant: TargetAssistant = TargetAssistant.MUSE,
    val singleTapAction: GestureAction = GestureAction.NONE,
    val doubleTapAction: GestureAction = GestureAction.MUSE_CALL,
    val tripleTapAction: GestureAction = GestureAction.GEMINI_LIVE,
    val routeBluetoothSco: Boolean = false,
    val wakeScreenOnTrigger: Boolean = true,
    val triggerAgainToEndSession: Boolean = true,
    val volumeSwipeToEndCall: Boolean = true,
    val primeSilentAudio: Boolean = true,
    val autoReclaimMediaFocus: Boolean = true,
    val cooldownSeconds: Int = 5,
    val autoUnlockAndRelock: Boolean = false,
    val autoConfirmPin: Boolean = true,
    val keepMusicFocusedAfterHangUp: Boolean = false
) {
    val requiresMediaSession: Boolean
        get() = singleTapAction != GestureAction.NONE ||
            doubleTapAction != GestureAction.NONE ||
            tripleTapAction != GestureAction.NONE

    val gestureSummaryBadge: String
        get() {
            val parts = buildList {
                if (singleTapAction != GestureAction.NONE) add("1× ${singleTapAction.shortLabel}")
                if (doubleTapAction != GestureAction.NONE) add("2× ${doubleTapAction.shortLabel}")
                if (tripleTapAction != GestureAction.NONE) add("3× ${tripleTapAction.shortLabel}")
            }
            return if (parts.isEmpty()) "ASSIST ONLY" else parts.joinToString(" · ")
        }
}

class MuseBridgePreferences(private val context: Context) {

    private object Keys {
        val DEFAULT_TARGET_ASSISTANT = stringPreferencesKey("default_target_assistant")
        val SINGLE_TAP_ACTION = stringPreferencesKey("single_tap_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val TRIPLE_TAP_ACTION = stringPreferencesKey("triple_tap_action")
        val FORCE_LEGACY_SCO = booleanPreferencesKey("force_legacy_sco_routing")
        val WAKE_SCREEN_ON_TRIGGER = booleanPreferencesKey("wake_screen_on_trigger")
        val VOLUME_SWIPE_TO_END = booleanPreferencesKey("volume_swipe_to_end_call")
        val AUTO_UNLOCK_AND_RELOCK = booleanPreferencesKey("auto_unlock_and_relock")
        val AUTO_CONFIRM_PIN = booleanPreferencesKey("auto_confirm_pin")
        val KEEP_MUSIC_FOCUSED_AFTER_HANGUP = booleanPreferencesKey("keep_music_focused_after_hangup")
    }

    val settingsFlow: Flow<MuseBridgeSettings> = context.museBridgeDataStore.data.map { prefs ->
        MuseBridgeSettings(
            defaultTargetAssistant = TargetAssistant.fromId(prefs[Keys.DEFAULT_TARGET_ASSISTANT]),
            singleTapAction = GestureAction.fromId(prefs[Keys.SINGLE_TAP_ACTION], GestureAction.NONE),
            doubleTapAction = GestureAction.fromId(prefs[Keys.DOUBLE_TAP_ACTION], GestureAction.MUSE_CALL),
            tripleTapAction = GestureAction.fromId(prefs[Keys.TRIPLE_TAP_ACTION], GestureAction.GEMINI_LIVE),
            routeBluetoothSco = prefs[Keys.FORCE_LEGACY_SCO] ?: false,
            wakeScreenOnTrigger = prefs[Keys.WAKE_SCREEN_ON_TRIGGER] ?: true,
            // Always enabled behind the scenes for reliable hands-free operation
            triggerAgainToEndSession = true,
            volumeSwipeToEndCall = prefs[Keys.VOLUME_SWIPE_TO_END] ?: true,
            primeSilentAudio = true,
            autoReclaimMediaFocus = true,
            cooldownSeconds = 5,
            autoUnlockAndRelock = prefs[Keys.AUTO_UNLOCK_AND_RELOCK] ?: false,
            autoConfirmPin = prefs[Keys.AUTO_CONFIRM_PIN] ?: true,
            keepMusicFocusedAfterHangUp = prefs[Keys.KEEP_MUSIC_FOCUSED_AFTER_HANGUP] ?: false
        )
    }

    suspend fun setDefaultTargetAssistant(target: TargetAssistant) {
        context.museBridgeDataStore.edit { it[Keys.DEFAULT_TARGET_ASSISTANT] = target.id }
    }

    suspend fun setSingleTapAction(action: GestureAction) {
        context.museBridgeDataStore.edit { it[Keys.SINGLE_TAP_ACTION] = action.id }
    }

    suspend fun setDoubleTapAction(action: GestureAction) {
        context.museBridgeDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.id }
    }

    suspend fun setTripleTapAction(action: GestureAction) {
        context.museBridgeDataStore.edit { it[Keys.TRIPLE_TAP_ACTION] = action.id }
    }

    suspend fun setRouteBluetoothSco(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.FORCE_LEGACY_SCO] = enabled }
    }

    suspend fun setWakeScreenOnTrigger(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.WAKE_SCREEN_ON_TRIGGER] = enabled }
    }

    suspend fun setVolumeSwipeToEndCall(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.VOLUME_SWIPE_TO_END] = enabled }
    }

    suspend fun setAutoUnlockAndRelock(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.AUTO_UNLOCK_AND_RELOCK] = enabled }
    }

    suspend fun setAutoConfirmPin(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.AUTO_CONFIRM_PIN] = enabled }
    }

    suspend fun setKeepMusicFocusedAfterHangUp(enabled: Boolean) {
        context.museBridgeDataStore.edit { it[Keys.KEEP_MUSIC_FOCUSED_AFTER_HANGUP] = enabled }
    }
}
