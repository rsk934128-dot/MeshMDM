package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceRecord
import com.example.mdm.AppUsageItem
import com.example.mdm.LocalUsageSnapshot
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRingGauge
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUsageContent(
    devices: List<DeviceRecord>,
    usageSnapshot: LocalUsageSnapshot,
    thisDeviceId: String,
    isBusy: Boolean,
    onGrantUsageAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    onSaveScreenTimeLimit: (deviceId: String, deviceName: String, limitMin: Long) -> Unit,
    headerContent: @Composable () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    var lockedOnly by remember { mutableStateOf(false) }
    val lockedDevices = remember(devices) {
        devices.filter { it.remoteLocked || it.kioskModeEnabled }
    }
    val visibleDevices = remember(devices, lockedDevices, lockedOnly) {
        if (lockedOnly && lockedDevices.isNotEmpty()) lockedDevices else devices
    }

    var selectedDeviceId by remember {
        mutableStateOf(
            lockedDevices.firstOrNull()?.id
                ?: devices.firstOrNull { it.id == thisDeviceId }?.id
                ?: devices.firstOrNull()?.id
                ?: thisDeviceId
        )
    }

    LaunchedEffect(visibleDevices) {
        if (visibleDevices.isNotEmpty() && visibleDevices.none { it.id == selectedDeviceId }) {
            selectedDeviceId = visibleDevices.first().id
        }
    }

    val selectedDevice = visibleDevices.firstOrNull { it.id == selectedDeviceId }
        ?: devices.firstOrNull { it.id == selectedDeviceId }
    val isTargetingSelf = selectedDeviceId == thisDeviceId

    var draftLimitMin by remember(selectedDeviceId) {
        mutableLongStateOf(selectedDevice?.screenTimeLimitMin ?: 120L)
    }
    LaunchedEffect(selectedDevice?.id, selectedDevice?.screenTimeLimitMin) {
        selectedDevice?.let { draftLimitMin = it.screenTimeLimitMin.coerceIn(0L, 1440L) }
    }

    val usedMinutes = if (isTargetingSelf && usageSnapshot.hasUsageAccess) {
        usageSnapshot.totalMinutes
    } else {
        selectedDevice?.dailyScreenTimeMin ?: 0L
    }

    val activeLimitMin = draftLimitMin
    val ratio = if (activeLimitMin > 0L) {
        (usedMinutes.toFloat() / activeLimitMin.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val statusColor = when {
        activeLimitMin == 0L -> MaterialTheme.colorScheme.primary
        usedMinutes >= activeLimitMin -> MaterialTheme.colorScheme.error
        usedMinutes >= (activeLimitMin * 0.75f) -> mesh.warning
        else -> mesh.online
    }
    val statusContainer = when {
        activeLimitMin == 0L -> MaterialTheme.colorScheme.primaryContainer
        usedMinutes >= activeLimitMin -> MaterialTheme.colorScheme.errorContainer
        usedMinutes >= (activeLimitMin * 0.75f) -> mesh.warningContainer
        else -> mesh.onlineContainer
    }
    val statusOnContainer = when {
        activeLimitMin == 0L -> MaterialTheme.colorScheme.onPrimaryContainer
        usedMinutes >= activeLimitMin -> MaterialTheme.colorScheme.onErrorContainer
        usedMinutes >= (activeLimitMin * 0.75f) -> mesh.onWarningContainer
        else -> mesh.onOnlineContainer
    }
    val statusBadgeText = when {
        activeLimitMin == 0L -> strings.unlimitedLabel
        usedMinutes >= activeLimitMin -> strings.overLimitBadge
        usedMinutes >= (activeLimitMin * 0.75f) -> strings.nearLimitBadge
        else -> strings.withinLimitBadge
    }

    val presetLimits = remember {
        listOf(30L, 60L, 120L, 180L, 240L, 0L)
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            headerContent()
        }

        // Target Device Selector Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mesh.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.selectTargetDevice,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FilterChip(
                            selected = lockedOnly,
                            onClick = { lockedOnly = !lockedOnly },
                            label = { Text(strings.kioskFilterLockedOnly) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mesh.warningContainer,
                                selectedLabelColor = mesh.onWarningContainer,
                                selectedLeadingIconColor = mesh.onWarningContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("usage_filter_locked_only")
                        )
                    }

                    if (lockedOnly && lockedDevices.isEmpty()) {
                        Text(
                            text = strings.kioskNoLockedDevicesNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = mesh.textMuted
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleDevices, key = { it.id }) { dev ->
                            val isSelected = dev.id == selectedDeviceId
                            val isLocked = dev.remoteLocked || dev.kioskModeEnabled
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedDeviceId = dev.id },
                                label = {
                                    Text(
                                        text = if (dev.id == thisDeviceId) "${dev.deviceName} · ${strings.thisDeviceTag}" else dev.deviceName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = if (isLocked) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = strings.lockedBadge,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("usage_device_chip_${dev.id}")
                            )
                        }
                    }
                }
            }
        }

        // Usage Access Permission Card (only for this device when permission is missing)
        if (isTargetingSelf && !usageSnapshot.hasUsageAccess) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = mesh.warningContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, mesh.warning.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = mesh.warning,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = strings.usageAccessTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = strings.usageAccessBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGrantUsageAccess,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("grant_usage_access_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QueryStats,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.grantUsageAccessButton)
                        }
                    }
                }
            }
        }

        // Screen Time Limit Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = strings.screenTimeLimitTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusBadge(
                            label = statusBadgeText,
                            containerColor = statusContainer,
                            contentColor = statusOnContainer
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        TelemetryRingGauge(
                            progress = if (activeLimitMin > 0L) ratio else 0f,
                            valueText = if (activeLimitMin > 0L) {
                                "${(ratio * 100).toInt()}%"
                            } else {
                                "∞"
                            },
                            label = strings.screenTimeUsedLabel,
                            accentColor = statusColor,
                            size = 94.dp,
                            strokeWidth = 9.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatMinutes(usedMinutes),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (activeLimitMin > 0L) {
                                    "${strings.screenTimeLimitTitle}: ${formatMinutes(activeLimitMin)}"
                                } else {
                                    strings.unlimitedLabel
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedDevice != null) {
                                Text(
                                    text = "${strings.lastSeen}: ${formatTimestampShort(selectedDevice.lastSeenAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mesh.textMuted
                                )
                            }
                        }
                    }

                    // Preset limit chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presetLimits.forEach { preset ->
                            val chipLabel = if (preset == 0L) strings.unlimitedLabel else formatMinutes(preset)
                            FilterChip(
                                selected = draftLimitMin == preset,
                                onClick = { draftLimitMin = preset },
                                label = { Text(chipLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("screen_time_preset_$preset")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "0m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = mesh.textMuted
                            )
                            Text(
                                text = if (draftLimitMin == 0L) strings.unlimitedLabel else formatMinutes(draftLimitMin),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "8h",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = mesh.textMuted
                            )
                        }
                        Slider(
                            value = draftLimitMin.coerceIn(0L, 480L).toFloat(),
                            onValueChange = { raw ->
                                draftLimitMin = ((raw / 15f).roundToLong() * 15L).coerceIn(0L, 480L)
                            },
                            valueRange = 0f..480f,
                            steps = 31,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("screen_time_limit_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isTargetingSelf) {
                            OutlinedButton(
                                onClick = onRefreshUsage,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("refresh_usage_stats_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.syncNow, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                val targetName = selectedDevice?.deviceName ?: selectedDeviceId
                                onSaveScreenTimeLimit(selectedDeviceId, targetName, draftLimitMin)
                            },
                            enabled = !isBusy && selectedDevice != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_screen_time_limit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.saveLimitButton, maxLines = 1)
                        }
                    }
                }
            }
        }

        // App breakdown for this device OR last synced summary for remote fleet device
        if (isTargetingSelf) {
            if (usageSnapshot.hasUsageAccess) {
                if (usageSnapshot.apps.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.HourglassTop,
                            title = strings.noUsageDataTitle,
                            body = strings.noUsageDataBody,
                            actionLabel = strings.syncNow,
                            onAction = onRefreshUsage,
                            actionTag = "empty_refresh_usage_button"
                        )
                    }
                } else {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, mesh.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Apps,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = strings.topAppsTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${usageSnapshot.apps.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = mesh.textMuted
                                    )
                                }

                                val maxAppMinutes = usageSnapshot.apps.maxOfOrNull { it.foregroundMinutes }?.coerceAtLeast(1L) ?: 1L
                                val totalForPct = usageSnapshot.totalMinutes.coerceAtLeast(1L)

                                usageSnapshot.apps.forEach { app ->
                                    UsageAppRow(
                                        item = app,
                                        barFraction = (app.foregroundMinutes.toFloat() / maxAppMinutes.toFloat()).coerceIn(0f, 1f),
                                        sharePercent = ((app.foregroundMinutes * 100L) / totalForPct).toInt().coerceIn(0, 100)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedDevice != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, mesh.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QueryStats,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.remoteUsageSummaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryMetricBox(
                                label = strings.screenTimeUsedLabel,
                                value = formatMinutes(selectedDevice.dailyScreenTimeMin),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricBox(
                                label = strings.topAppLabelText,
                                value = selectedDevice.topUsedAppLabel.ifBlank { "—" },
                                subValue = if (selectedDevice.topUsedAppMin > 0L) {
                                    formatMinutes(selectedDevice.topUsedAppMin)
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageAppRow(
    item: AppUsageItem,
    barFraction: Float,
    sharePercent: Int
) {
    val mesh = LocalMeshColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = mesh.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMinutes(item.foregroundMinutes),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$sharePercent%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = mesh.textMuted
                )
            }
        }
        LinearProgressIndicator(
            progress = { barFraction },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subValue: String? = null
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalMeshColors.current.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subValue != null) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatMinutes(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(0L)
    val hours = safe / 60L
    val mins = safe % 60L
    return when {
        hours == 0L -> "${mins}m"
        mins == 0L -> "${hours}h"
        else -> "${hours}h ${mins}m"
    }
}
