package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bridge.BluetoothGlassesMonitor
import com.example.bridge.BridgeLogEntry
import com.example.bridge.BridgeRuntimeState
import com.example.bridge.GlassesConnectionState
import com.example.bridge.MuseCallAccessibilityService
import com.example.bridge.MuseMediaListenerService
import com.example.bridge.MuseTriggerController
import com.example.bridge.MuseTriggerService
import com.example.bridge.ScoAudioState
import com.example.bridge.TriggerSource
import com.example.R
import com.example.data.GestureAction
import com.example.data.MuseBridgePreferences
import com.example.data.MuseBridgeSettings
import com.example.data.SecurePinStorage
import com.example.data.TargetAssistant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SystemReadinessState(
    val hasBluetoothPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isBatteryOptimizationIgnored: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isMediaListenerEnabled: Boolean = false,
    val isMuseInstalled: Boolean = false,
    val isGeminiInstalled: Boolean = false
)

data class MuseBridgeUiState(
    val settings: MuseBridgeSettings = MuseBridgeSettings(),
    val glasses: GlassesConnectionState = GlassesConnectionState(),
    val readiness: SystemReadinessState = SystemReadinessState(),
    val savedPinLength: Int = 0,
    val isServiceRunning: Boolean = false,
    val isCallSessionActive: Boolean = false,
    val cooldownRemainingSec: Int = 0,
    val scoAudioState: ScoAudioState = ScoAudioState.IDLE,
    val triggerCount: Int = 0,
    val eventLogs: List<BridgeLogEntry> = emptyList()
)

class MuseBridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = MuseBridgePreferences(appContext)
    private val securePinStorage = SecurePinStorage(appContext)
    private val bluetoothMonitor = BluetoothGlassesMonitor(appContext)
    private val readinessFlow = MutableStateFlow(readSystemReadiness())
    private val savedPinLengthFlow = MutableStateFlow(securePinStorage.savedPinLength())

    val notices: SharedFlow<String> = BridgeRuntimeState.userNotices

    private val runtimeCombined = combine(
        BridgeRuntimeState.isServiceRunning,
        BridgeRuntimeState.isCallSessionActive,
        BridgeRuntimeState.cooldownRemainingSec,
        BridgeRuntimeState.scoAudioState,
        BridgeRuntimeState.triggerCount,
        BridgeRuntimeState.eventLogs
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val logs = values[5] as List<BridgeLogEntry>
        RuntimeSnapshot(
            isServiceRunning = values[0] as Boolean,
            isCallSessionActive = values[1] as Boolean,
            cooldownRemainingSec = values[2] as Int,
            scoAudioState = values[3] as ScoAudioState,
            triggerCount = values[4] as Int,
            eventLogs = logs
        )
    }

    val uiState: StateFlow<MuseBridgeUiState> = combine(
        preferences.settingsFlow,
        bluetoothMonitor.state,
        combine(readinessFlow, BridgeRuntimeState.isAccessibilityConnected) { readiness, a11yLive ->
            readiness.copy(isAccessibilityEnabled = readiness.isAccessibilityEnabled || a11yLive)
        },
        savedPinLengthFlow,
        runtimeCombined
    ) { settings, glasses, readiness, pinLength, runtime ->
        val syncedGlasses = glasses.copy(
            hasBluetoothPermission = glasses.hasBluetoothPermission || readiness.hasBluetoothPermission
        )
        MuseBridgeUiState(
            settings = settings,
            glasses = syncedGlasses,
            readiness = readiness,
            savedPinLength = pinLength,
            isServiceRunning = runtime.isServiceRunning,
            isCallSessionActive = runtime.isCallSessionActive,
            cooldownRemainingSec = runtime.cooldownRemainingSec,
            scoAudioState = runtime.scoAudioState,
            triggerCount = runtime.triggerCount,
            eventLogs = runtime.eventLogs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MuseBridgeUiState(
            glasses = bluetoothMonitor.state.value,
            readiness = readSystemReadiness(),
            savedPinLength = securePinStorage.savedPinLength()
        )
    )

    init {
        bluetoothMonitor.start()
        refreshSystemStatus()
        ensureBridgeServiceRunning()
    }

    override fun onCleared() {
        bluetoothMonitor.stop()
        super.onCleared()
    }

    fun refreshSystemStatus() {
        readinessFlow.value = readSystemReadiness()
        savedPinLengthFlow.value = securePinStorage.savedPinLength()
        bluetoothMonitor.refresh()
    }

    fun ensureBridgeServiceRunning() {
        if (!BridgeRuntimeState.isServiceRunning.value) {
            runCatching { MuseTriggerService.start(appContext) }
        }
    }

    fun setDefaultTargetAssistant(target: TargetAssistant) {
        viewModelScope.launch {
            preferences.setDefaultTargetAssistant(target)
        }
    }

    fun setSingleTapAction(action: GestureAction) {
        viewModelScope.launch {
            preferences.setSingleTapAction(action)
        }
    }

    fun setDoubleTapAction(action: GestureAction) {
        viewModelScope.launch {
            preferences.setDoubleTapAction(action)
        }
    }

    fun setTripleTapAction(action: GestureAction) {
        viewModelScope.launch {
            preferences.setTripleTapAction(action)
        }
    }

    fun setRouteBluetoothSco(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setRouteBluetoothSco(enabled)
        }
    }

    fun setWakeScreenOnTrigger(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setWakeScreenOnTrigger(enabled)
        }
    }

    fun setVolumeSwipeToEndCall(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setVolumeSwipeToEndCall(enabled)
        }
    }

    fun setKeepMusicFocusedAfterHangUp(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setKeepMusicFocusedAfterHangUp(enabled)
        }
    }

    fun setAutoUnlockAndRelock(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoUnlockAndRelock(enabled)
        }
    }

    fun setAutoConfirmPin(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoConfirmPin(enabled)
        }
    }

    fun saveUnlockPin(pinChars: CharArray) {
        val saved = securePinStorage.savePin(pinChars)
        savedPinLengthFlow.value = securePinStorage.savedPinLength()
        if (saved && savedPinLengthFlow.value >= SecurePinStorage.MIN_PIN_LENGTH) {
            BridgeRuntimeState.emitNotice(appContext.getString(R.string.pin_saved_notice))
        } else {
            BridgeRuntimeState.emitNotice(appContext.getString(R.string.pin_save_failed_notice))
        }
    }

    fun clearUnlockPin() {
        securePinStorage.clearPin()
        savedPinLengthFlow.value = 0
        BridgeRuntimeState.emitNotice(appContext.getString(R.string.pin_cleared_notice))
    }

    fun fireTestMuseTrigger() {
        MuseTriggerController.handleTrigger(
            context = appContext,
            source = TriggerSource.IN_APP_TEST,
            settings = uiState.value.settings,
            targetAssistant = TargetAssistant.MUSE
        )
    }

    fun fireTestGeminiTrigger() {
        MuseTriggerController.handleTrigger(
            context = appContext,
            source = TriggerSource.IN_APP_TEST_GEMINI,
            settings = uiState.value.settings,
            targetAssistant = TargetAssistant.GEMINI_LIVE
        )
    }

    fun endAudioSession() {
        MuseTriggerController.endAudioSession(appContext, reason = "Dashboard control")
    }

    fun clearLogs() {
        BridgeRuntimeState.clearLogs()
    }

    private fun readSystemReadiness(): SystemReadinessState {
        val btGranted = BluetoothGlassesMonitor.hasBluetoothConnectPermission(appContext)
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val batteryIgnored = powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false
        val accessibilityEnabled = MuseCallAccessibilityService.isEnabledInSystemSettings(appContext)
        val mediaListenerEnabled = MuseMediaListenerService.isEnabled(appContext)
        val museInstalled = MuseTriggerController.isMuseAppInstalled(appContext)
        val geminiInstalled = MuseTriggerController.isGeminiAppInstalled(appContext)

        return SystemReadinessState(
            hasBluetoothPermission = btGranted,
            hasNotificationPermission = notifGranted,
            isBatteryOptimizationIgnored = batteryIgnored,
            isAccessibilityEnabled = accessibilityEnabled,
            isMediaListenerEnabled = mediaListenerEnabled,
            isMuseInstalled = museInstalled,
            isGeminiInstalled = geminiInstalled
        )
    }

    private data class RuntimeSnapshot(
        val isServiceRunning: Boolean,
        val isCallSessionActive: Boolean,
        val cooldownRemainingSec: Int,
        val scoAudioState: ScoAudioState,
        val triggerCount: Int,
        val eventLogs: List<BridgeLogEntry>
    )
}
