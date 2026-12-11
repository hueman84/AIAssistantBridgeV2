package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MuseBridgeSettings
import com.example.ui.SystemReadinessState
import com.example.ui.theme.ColorTokens

@Composable
fun AudioAndSessionCard(
    settings: MuseBridgeSettings,
    onToggleSco: (Boolean) -> Unit,
    onToggleWake: (Boolean) -> Unit,
    onToggleVolumeSwipeEnd: (Boolean) -> Unit,
    onToggleKeepMusicFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }

    val activeCount = listOf(
        settings.routeBluetoothSco,
        settings.wakeScreenOnTrigger,
        settings.volumeSwipeToEndCall,
        settings.keepMusicFocusedAfterHangUp
    ).count { it }

    CollapsibleSectionCard(
        title = stringResource(R.string.section_audio_session),
        badge = "$activeCount/4 ON",
        icon = Icons.Rounded.Tune,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        headerTestTag = "section_audio_session_header",
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            SettingsToggleRow(
                icon = Icons.Outlined.GraphicEq,
                title = stringResource(R.string.toggle_sco_title),
                subtitle = stringResource(R.string.toggle_sco_desc),
                checked = settings.routeBluetoothSco,
                onCheckedChange = onToggleSco,
                testTag = "toggle_bluetooth_sco"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.Outlined.PhonelinkLock,
                title = stringResource(R.string.toggle_wake_title),
                subtitle = stringResource(R.string.toggle_wake_desc),
                checked = settings.wakeScreenOnTrigger,
                onCheckedChange = onToggleWake,
                testTag = "toggle_wake_screen"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.Outlined.VolumeDown,
                title = stringResource(R.string.toggle_volume_swipe_end_title),
                subtitle = stringResource(R.string.toggle_volume_swipe_end_desc),
                checked = settings.volumeSwipeToEndCall,
                onCheckedChange = onToggleVolumeSwipeEnd,
                testTag = "toggle_volume_swipe_end"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)
            SettingsToggleRow(
                icon = Icons.Outlined.MusicNote,
                title = stringResource(R.string.toggle_keep_music_focus_title),
                subtitle = stringResource(
                    if (settings.keepMusicFocusedAfterHangUp) {
                        R.string.toggle_keep_music_focus_desc_on
                    } else {
                        R.string.toggle_keep_music_focus_desc_off
                    }
                ),
                checked = settings.keepMusicFocusedAfterHangUp,
                onCheckedChange = onToggleKeepMusicFocus,
                testTag = "toggle_keep_music_focus"
            )
        }
    }
}

@Composable
fun SetupChecklistCard(
    readiness: SystemReadinessState,
    onRequestBluetooth: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onLaunchMuseTest: () -> Unit,
    onLaunchGeminiTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val completedCount = listOf(
        readiness.hasBluetoothPermission,
        readiness.hasNotificationPermission,
        readiness.isBatteryOptimizationIgnored,
        readiness.isAccessibilityEnabled,
        readiness.isMediaListenerEnabled,
        readiness.isMuseInstalled
    ).count { it }

    var expanded by rememberSaveable { mutableStateOf(completedCount < 6) }

    CollapsibleSectionCard(
        title = stringResource(R.string.section_setup_checklist),
        badge = "$completedCount/6 READY",
        badgeColor = if (completedCount == 6) colorScheme.primary else ColorTokens.WarningAccent,
        badgeContainerColor = if (completedCount == 6) {
            colorScheme.primaryContainer
        } else {
            ColorTokens.WarningSurface
        },
        icon = Icons.Rounded.VerifiedUser,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        headerTestTag = "section_setup_checklist_header",
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            ChecklistItemRow(
                icon = Icons.Outlined.Bluetooth,
                title = stringResource(R.string.checklist_bt_title),
                subtitle = stringResource(
                    if (readiness.hasBluetoothPermission) R.string.checklist_bt_ok
                    else R.string.checklist_bt_missing
                ),
                isComplete = readiness.hasBluetoothPermission,
                actionLabel = stringResource(R.string.action_grant),
                onAction = onRequestBluetooth,
                testTag = "checklist_bluetooth_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.NotificationsActive,
                title = stringResource(R.string.checklist_notif_title),
                subtitle = stringResource(
                    if (readiness.hasNotificationPermission) R.string.checklist_notif_ok
                    else R.string.checklist_notif_missing
                ),
                isComplete = readiness.hasNotificationPermission,
                actionLabel = stringResource(R.string.action_grant),
                onAction = onRequestNotifications,
                testTag = "checklist_notification_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.BatteryChargingFull,
                title = stringResource(R.string.checklist_battery_title),
                subtitle = stringResource(
                    if (readiness.isBatteryOptimizationIgnored) R.string.checklist_battery_ok
                    else R.string.checklist_battery_missing
                ),
                isComplete = readiness.isBatteryOptimizationIgnored,
                actionLabel = stringResource(R.string.action_configure),
                onAction = onOpenBatterySettings,
                testTag = "checklist_battery_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.AccessibilityNew,
                title = stringResource(R.string.checklist_a11y_title),
                subtitle = stringResource(
                    if (readiness.isAccessibilityEnabled) R.string.checklist_a11y_ok
                    else R.string.checklist_a11y_missing
                ),
                isComplete = readiness.isAccessibilityEnabled,
                actionLabel = stringResource(R.string.action_configure),
                onAction = onOpenAccessibilitySettings,
                testTag = "checklist_accessibility_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.MusicNote,
                title = stringResource(R.string.checklist_media_listener_title),
                subtitle = stringResource(
                    if (readiness.isMediaListenerEnabled) R.string.checklist_media_listener_ok
                    else R.string.checklist_media_listener_missing
                ),
                isComplete = readiness.isMediaListenerEnabled,
                actionLabel = stringResource(R.string.action_configure),
                onAction = onOpenNotificationListenerSettings,
                testTag = "checklist_media_listener_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.RecordVoiceOver,
                title = stringResource(R.string.checklist_assist_title),
                subtitle = stringResource(R.string.checklist_assist_desc),
                isComplete = false,
                showNeutralStatus = true,
                actionLabel = stringResource(R.string.action_configure),
                onAction = onOpenAssistantSettings,
                testTag = "checklist_assistant_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Outlined.SmartToy,
                title = stringResource(R.string.checklist_muse_title),
                subtitle = stringResource(
                    if (readiness.isMuseInstalled) R.string.checklist_muse_installed
                    else R.string.checklist_muse_missing
                ),
                isComplete = readiness.isMuseInstalled,
                actionLabel = if (readiness.isMuseInstalled) "Launch" else "Test",
                alwaysShowAction = true,
                onAction = onLaunchMuseTest,
                testTag = "checklist_muse_action"
            )
            HorizontalDivider(color = colorScheme.outlineVariant)

            ChecklistItemRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.checklist_gemini_title),
                subtitle = stringResource(
                    if (readiness.isGeminiInstalled) R.string.checklist_gemini_installed
                    else R.string.checklist_gemini_missing
                ),
                isComplete = readiness.isGeminiInstalled,
                showNeutralStatus = !readiness.isGeminiInstalled,
                actionLabel = if (readiness.isGeminiInstalled) "Launch" else "Test",
                alwaysShowAction = true,
                onAction = onLaunchGeminiTest,
                testTag = "checklist_gemini_action"
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colorScheme.onPrimary,
                checkedTrackColor = colorScheme.primary
            )
        )
    }
}

@Composable
private fun ChecklistItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isComplete: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
    showNeutralStatus: Boolean = false,
    alwaysShowAction: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = when {
                isComplete -> Icons.Rounded.CheckCircle
                showNeutralStatus -> icon
                else -> Icons.Rounded.ErrorOutline
            },
            contentDescription = null,
            tint = when {
                isComplete -> colorScheme.tertiary
                showNeutralStatus -> colorScheme.secondary
                else -> ColorTokens.WarningAccent
            },
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        if (!isComplete || alwaysShowAction) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary
                )
            }
        } else {
            Spacer(modifier = Modifier.size(8.dp))
        }
    }
}
