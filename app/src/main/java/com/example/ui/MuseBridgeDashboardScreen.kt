package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AudioAndSessionCard
import com.example.ui.components.ConnectionStatusCard
import com.example.ui.components.GestureRoutingCard
import com.example.ui.components.LockScreenUnlockCard
import com.example.ui.components.SetupChecklistCard
import com.example.ui.components.TelemetryAndActionsCard
import com.example.ui.theme.ColorTokens

@Composable
fun MuseBridgeDashboardScreen(
    viewModel: MuseBridgeViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStatus()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemStatus()
        viewModel.ensureBridgeServiceRunning()
    }

    val startupPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemStatus()
        viewModel.ensureBridgeServiceRunning()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
                viewModel.ensureBridgeServiceRunning()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val missingPermissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !uiState.readiness.hasBluetoothPermission
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !uiState.readiness.hasNotificationPermission
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missingPermissions.isNotEmpty()) {
            startupPermissionsLauncher.launch(missingPermissions.toTypedArray())
        }
        viewModel.notices.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val requestBluetoothPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            viewModel.refreshSystemStatus()
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshSystemStatus()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 840.dp

            if (isWideScreen) {
                // Canonical two-column adaptive layout for tablets & unfolded foldables
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            BridgeHeroHeader(
                                isServiceRunning = uiState.isServiceRunning,
                                cooldownRemainingSec = uiState.cooldownRemainingSec,
                                isCallSessionActive = uiState.isCallSessionActive
                            )
                        }
                        item {
                            ConnectionStatusCard(
                                glasses = uiState.glasses,
                                scoAudioState = uiState.scoAudioState,
                                isServiceRunning = uiState.isServiceRunning,
                                onRefresh = viewModel::refreshSystemStatus,
                                onOpenBluetoothSettings = { openBluetoothSettings(context) },
                                onRequestBluetoothPermission = requestBluetoothPermission
                            )
                        }
                        item {
                            GestureRoutingCard(
                                settings = uiState.settings,
                                isMuseInstalled = uiState.readiness.isMuseInstalled,
                                isGeminiInstalled = uiState.readiness.isGeminiInstalled,
                                onSelectDefaultTarget = viewModel::setDefaultTargetAssistant,
                                onSelectSingleTap = viewModel::setSingleTapAction,
                                onSelectDoubleTap = viewModel::setDoubleTapAction,
                                onSelectTripleTap = viewModel::setTripleTapAction
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            AudioAndSessionCard(
                                settings = uiState.settings,
                                onToggleSco = viewModel::setRouteBluetoothSco,
                                onToggleWake = viewModel::setWakeScreenOnTrigger,
                                onToggleVolumeSwipeEnd = viewModel::setVolumeSwipeToEndCall,
                                onToggleKeepMusicFocus = viewModel::setKeepMusicFocusedAfterHangUp
                            )
                        }
                        item {
                            LockScreenUnlockCard(
                                settings = uiState.settings,
                                savedPinLength = uiState.savedPinLength,
                                onToggleAutoUnlock = viewModel::setAutoUnlockAndRelock,
                                onToggleAutoConfirm = viewModel::setAutoConfirmPin,
                                onSavePin = viewModel::saveUnlockPin,
                                onClearPin = viewModel::clearUnlockPin
                            )
                        }
                        item {
                            SetupChecklistCard(
                                readiness = uiState.readiness,
                                onRequestBluetooth = requestBluetoothPermission,
                                onRequestNotifications = requestNotificationPermission,
                                onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                                onOpenAccessibilitySettings = { openAccessibilitySettings(context) },
                                onOpenNotificationListenerSettings = { openNotificationListenerSettings(context) },
                                onOpenAssistantSettings = { openVoiceAssistantSettings(context) },
                                onLaunchMuseTest = viewModel::fireTestMuseTrigger,
                                onLaunchGeminiTest = viewModel::fireTestGeminiTrigger
                            )
                        }
                        item {
                            TelemetryAndActionsCard(
                                cooldownRemainingSec = uiState.cooldownRemainingSec,
                                isCallSessionActive = uiState.isCallSessionActive,
                                triggerCount = uiState.triggerCount,
                                logs = uiState.eventLogs,
                                onTestMuseCall = viewModel::fireTestMuseTrigger,
                                onTestGeminiLive = viewModel::fireTestGeminiTrigger,
                                onEndAudioSession = viewModel::endAudioSession,
                                onClearLogs = viewModel::clearLogs
                            )
                        }
                    }
                }
            } else {
                // Mobile-first centered fluid column
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            BridgeHeroHeader(
                                isServiceRunning = uiState.isServiceRunning,
                                cooldownRemainingSec = uiState.cooldownRemainingSec,
                                isCallSessionActive = uiState.isCallSessionActive
                            )
                        }
                        item {
                            ConnectionStatusCard(
                                glasses = uiState.glasses,
                                scoAudioState = uiState.scoAudioState,
                                isServiceRunning = uiState.isServiceRunning,
                                onRefresh = viewModel::refreshSystemStatus,
                                onOpenBluetoothSettings = { openBluetoothSettings(context) },
                                onRequestBluetoothPermission = requestBluetoothPermission
                            )
                        }
                        item {
                            GestureRoutingCard(
                                settings = uiState.settings,
                                isMuseInstalled = uiState.readiness.isMuseInstalled,
                                isGeminiInstalled = uiState.readiness.isGeminiInstalled,
                                onSelectDefaultTarget = viewModel::setDefaultTargetAssistant,
                                onSelectSingleTap = viewModel::setSingleTapAction,
                                onSelectDoubleTap = viewModel::setDoubleTapAction,
                                onSelectTripleTap = viewModel::setTripleTapAction
                            )
                        }
                        item {
                            AudioAndSessionCard(
                                settings = uiState.settings,
                                onToggleSco = viewModel::setRouteBluetoothSco,
                                onToggleWake = viewModel::setWakeScreenOnTrigger,
                                onToggleVolumeSwipeEnd = viewModel::setVolumeSwipeToEndCall,
                                onToggleKeepMusicFocus = viewModel::setKeepMusicFocusedAfterHangUp
                            )
                        }
                        item {
                            LockScreenUnlockCard(
                                settings = uiState.settings,
                                savedPinLength = uiState.savedPinLength,
                                onToggleAutoUnlock = viewModel::setAutoUnlockAndRelock,
                                onToggleAutoConfirm = viewModel::setAutoConfirmPin,
                                onSavePin = viewModel::saveUnlockPin,
                                onClearPin = viewModel::clearUnlockPin
                            )
                        }
                        item {
                            SetupChecklistCard(
                                readiness = uiState.readiness,
                                onRequestBluetooth = requestBluetoothPermission,
                                onRequestNotifications = requestNotificationPermission,
                                onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                                onOpenAccessibilitySettings = { openAccessibilitySettings(context) },
                                onOpenNotificationListenerSettings = { openNotificationListenerSettings(context) },
                                onOpenAssistantSettings = { openVoiceAssistantSettings(context) },
                                onLaunchMuseTest = viewModel::fireTestMuseTrigger,
                                onLaunchGeminiTest = viewModel::fireTestGeminiTrigger
                            )
                        }
                        item {
                            TelemetryAndActionsCard(
                                cooldownRemainingSec = uiState.cooldownRemainingSec,
                                isCallSessionActive = uiState.isCallSessionActive,
                                triggerCount = uiState.triggerCount,
                                logs = uiState.eventLogs,
                                onTestMuseCall = viewModel::fireTestMuseTrigger,
                                onTestGeminiLive = viewModel::fireTestGeminiTrigger,
                                onEndAudioSession = viewModel::endAudioSession,
                                onClearLogs = viewModel::clearLogs
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BridgeHeroHeader(
    isServiceRunning: Boolean,
    cooldownRemainingSec: Int,
    isCallSessionActive: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val statusText = when {
        cooldownRemainingSec > 0 -> stringResource(R.string.status_cooldown, cooldownRemainingSec)
        isCallSessionActive -> stringResource(R.string.status_session_active)
        isServiceRunning -> stringResource(R.string.status_listening)
        else -> stringResource(R.string.status_standby)
    }

    val statusColor = when {
        cooldownRemainingSec > 0 -> ColorTokens.WarningAccent
        isCallSessionActive -> colorScheme.tertiary
        isServiceRunning -> colorScheme.primary
        else -> colorScheme.onSurfaceVariant
    }

    val statusBg = when {
        cooldownRemainingSec > 0 -> ColorTokens.WarningSurface
        isCallSessionActive -> colorScheme.tertiaryContainer
        isServiceRunning -> colorScheme.primaryContainer
        else -> colorScheme.surfaceContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bridge_header_card"),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.muse_bridge_green_1796919168203),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = statusBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("bridge_status_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }
        }
    }
}

private fun openBluetoothSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openAccessibilitySettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openNotificationListenerSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openVoiceAssistantSettings(context: Context) {
    val launched = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.isSuccess
    if (!launched) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
