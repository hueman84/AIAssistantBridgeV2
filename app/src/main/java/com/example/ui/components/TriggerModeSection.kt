package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GestureAction
import com.example.data.MuseBridgeSettings
import com.example.data.TargetAssistant

@Composable
fun GestureRoutingCard(
    settings: MuseBridgeSettings,
    isMuseInstalled: Boolean,
    isGeminiInstalled: Boolean,
    onSelectDefaultTarget: (TargetAssistant) -> Unit,
    onSelectSingleTap: (GestureAction) -> Unit,
    onSelectDoubleTap: (GestureAction) -> Unit,
    onSelectTripleTap: (GestureAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(true) }

    CollapsibleSectionCard(
        title = stringResource(R.string.section_gesture_routing),
        badge = settings.gestureSummaryBadge,
        icon = Icons.Rounded.TouchApp,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        headerTestTag = "section_gesture_routing_header",
        accentBorder = true,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Default Target Assistant Selector (for Hold Action / Notification Quick Trigger)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.target_assistant_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TargetAssistantPill(
                        title = stringResource(R.string.target_muse_name),
                        packageLabel = stringResource(R.string.target_muse_pkg),
                        installed = isMuseInstalled,
                        selected = settings.defaultTargetAssistant == TargetAssistant.MUSE,
                        icon = Icons.Rounded.Call,
                        onClick = { onSelectDefaultTarget(TargetAssistant.MUSE) },
                        testTag = "target_selector_muse",
                        modifier = Modifier.weight(1f)
                    )
                    TargetAssistantPill(
                        title = stringResource(R.string.target_gemini_name),
                        packageLabel = stringResource(R.string.target_gemini_pkg),
                        installed = isGeminiInstalled,
                        selected = settings.defaultTargetAssistant == TargetAssistant.GEMINI_LIVE,
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onSelectDefaultTarget(TargetAssistant.GEMINI_LIVE) },
                        testTag = "target_selector_gemini",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            // Per-Gesture Touchpad Action Dropdowns
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.gesture_routing_header),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.gesture_routing_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            GestureDropdownRow(
                gestureTitle = stringResource(R.string.gesture_single_tap_title),
                keycodeLabel = stringResource(R.string.gesture_single_tap_keycode),
                icon = Icons.Rounded.PlayArrow,
                selectedAction = settings.singleTapAction,
                onSelectAction = onSelectSingleTap,
                testTag = "gesture_dropdown_single"
            )

            GestureDropdownRow(
                gestureTitle = stringResource(R.string.gesture_double_tap_title),
                keycodeLabel = stringResource(R.string.gesture_double_tap_keycode),
                icon = Icons.Rounded.FastForward,
                selectedAction = settings.doubleTapAction,
                onSelectAction = onSelectDoubleTap,
                testTag = "gesture_dropdown_double"
            )

            GestureDropdownRow(
                gestureTitle = stringResource(R.string.gesture_triple_tap_title),
                keycodeLabel = stringResource(R.string.gesture_triple_tap_keycode),
                icon = Icons.Rounded.FastRewind,
                selectedAction = settings.tripleTapAction,
                onSelectAction = onSelectTripleTap,
                testTag = "gesture_dropdown_triple"
            )
        }
    }
}

@Composable
private fun TargetAssistantPill(
    title: String,
    packageLabel: String,
    installed: Boolean,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.outlineVariant,
        label = "target_border_$testTag"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer.copy(alpha = 0.55f) else colorScheme.surface,
        label = "target_bg_$testTag"
    )

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 66.dp)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) colorScheme.primary else colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = if (installed) {
                    stringResource(R.string.target_status_installed)
                } else {
                    stringResource(R.string.target_status_missing)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (installed) colorScheme.tertiary else colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = packageLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GestureDropdownRow(
    gestureTitle: String,
    keycodeLabel: String,
    icon: ImageVector,
    selectedAction: GestureAction,
    onSelectAction: (GestureAction) -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }
    val isMapped = selectedAction != GestureAction.NONE

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isMapped) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isMapped) colorScheme.primaryContainer else colorScheme.surfaceContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isMapped) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = gestureTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = keycodeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.DropdownList) { menuExpanded = true }
                        .testTag(testTag),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMapped) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isMapped) colorScheme.primary.copy(alpha = 0.55f) else colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = actionIcon(selectedAction),
                            contentDescription = null,
                            tint = if (isMapped) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = selectedAction.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMapped) colorScheme.primary else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(colorScheme.surfaceContainerHigh)
                ) {
                    GestureAction.entries.forEach { option ->
                        val isOptionSelected = option == selectedAction
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isOptionSelected) colorScheme.primary else colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = actionIcon(option),
                                    contentDescription = null,
                                    tint = if (isOptionSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (isOptionSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                menuExpanded = false
                                onSelectAction(option)
                            },
                            modifier = Modifier.testTag("${testTag}_${option.id.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

private fun actionIcon(action: GestureAction): ImageVector = when (action) {
    GestureAction.NONE -> Icons.Rounded.MusicNote
    GestureAction.MUSE_CALL -> Icons.Rounded.Call
    GestureAction.GEMINI_LIVE -> Icons.Rounded.AutoAwesome
}

/**
 * Unified collapsible container where the header bar and expanded options live seamlessly
 * inside a single bordered card so the header stays visually attached to its settings.
 */
@Composable
fun CollapsibleSectionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    headerTestTag: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    badgeColor: Color? = null,
    badgeContainerColor: Color? = null,
    icon: ImageVector? = null,
    accentBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "section_chevron_$headerTestTag"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> colorScheme.primary.copy(alpha = 0.6f)
            accentBorder -> colorScheme.primary.copy(alpha = 0.45f)
            else -> colorScheme.outline
        },
        label = "section_border_$headerTestTag"
    )
    val headerBgColor by animateColorAsState(
        targetValue = if (expanded) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer,
        label = "section_header_bg_$headerTestTag"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorScheme.surfaceContainer,
        border = BorderStroke(if (expanded || accentBorder) 1.25.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBgColor)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag(headerTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (expanded) colorScheme.primary else colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                if (badge != null) {
                    Surface(
                        color = badgeContainerColor ?: colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor ?: colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.cd_collapse_section else R.string.cd_expand_section
                    ),
                    tint = colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colorScheme.outline)
                    content()
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    badge: String? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )
        if (badge != null) {
            Surface(
                color = colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
