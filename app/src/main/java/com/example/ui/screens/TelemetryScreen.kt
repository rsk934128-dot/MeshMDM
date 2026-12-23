package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SignalWifiOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.NetworkType
import com.example.data.UiState
import com.example.mdm.LocalUsageSnapshot
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRingGauge
import com.example.ui.components.formatGb
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors
import java.util.Locale

@Composable
fun TelemetryScreen(
    devicesState: UiState<List<DeviceRecord>>,
    usageSnapshot: LocalUsageSnapshot,
    thisDeviceId: String,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onEnrollDevice: () -> Unit,
    onExportReport: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    onSaveScreenTimeLimit: (deviceId: String, deviceName: String, limitMin: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val allDevices = (devicesState as? UiState.Success)?.data.orEmpty()
    val enrolledDevices = remember(allDevices) {
        val enrolled = allDevices.filter { it.parsedEnrollment == EnrollmentStatus.ENROLLED }
        if (enrolled.isNotEmpty()) enrolled else allDevices
    }

    var selectedSection by remember { mutableIntStateOf(0) }
    BackHandler(enabled = selectedSection == 1) {
        selectedSection = 0
    }

    var filterDeviceId by remember { mutableStateOf<String?>(null) }
    val scopedDevices = remember(enrolledDevices, filterDeviceId) {
        if (filterDeviceId == null) enrolledDevices
        else enrolledDevices.filter { it.id == filterDeviceId }.ifEmpty { enrolledDevices }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val headerBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (selectedSection == 0) strings.telemetryTitle else strings.appUsageTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedSection == 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mesh.onlineContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(mesh.online)
                                )
                                Text(
                                    text = strings.liveLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mesh.onOnlineContainer
                                )
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onExportReport,
                        enabled = enrolledDevices.isNotEmpty(),
                        modifier = Modifier.testTag("export_telemetry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = strings.exportReportButton,
                            tint = if (enrolledDevices.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                mesh.textMuted
                            }
                        )
                    }
                    if (selectedSection == 0) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sync_telemetry_dashboard_button")
                        ) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.syncNow, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    label = { Text(strings.telemetryModeHardware) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.MonitorHeart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("telemetry_mode_hardware")
                )
                FilterChip(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    label = { Text(strings.telemetryModeUsage) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.QueryStats,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("telemetry_mode_usage")
                )
            }
        }
    }

    if (selectedSection == 1 && devicesState is UiState.Success && enrolledDevices.isNotEmpty()) {
        AppUsageContent(
            devices = allDevices,
            usageSnapshot = usageSnapshot,
            thisDeviceId = thisDeviceId,
            isBusy = isBusy,
            onGrantUsageAccess = onGrantUsageAccess,
            onRefreshUsage = onRefreshUsage,
            onSaveScreenTimeLimit = onSaveScreenTimeLimit,
            headerContent = headerBlock
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            headerBlock()
        }

        when (devicesState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                ErrorStatePanel(message = devicesState.message, onRetry = onSyncNow)
            }
            is UiState.Success -> {
                if (enrolledDevices.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.MonitorHeart,
                            title = strings.noDevicesTitle,
                            body = strings.noDevicesBody,
                            actionLabel = strings.enrollThisDevice,
                            onAction = onEnrollDevice,
                            actionTag = "telemetry_enroll_button"
                        )
                    }
                } else {
                    if (enrolledDevices.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = filterDeviceId == null,
                                        onClick = { filterDeviceId = null },
                                        label = { Text(strings.allDevicesLabel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                                items(enrolledDevices, key = { it.id }) { dev ->
                                    FilterChip(
                                        selected = filterDeviceId == dev.id,
                                        onClick = { filterDeviceId = dev.id },
                                        label = { Text(dev.deviceName, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, mesh.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .testTag("telemetry_hero_banner")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_telemetry_banner_1798013833273),
                                contentDescription = stringResource(id = R.string.content_desc_telemetry_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    item {
                        FleetHealthScoreCard(devices = scopedDevices)
                    }

                    item {
                        BatteryHealthDashboardCard(devices = scopedDevices)
                    }

                    item {
                        StorageAndMemoryCard(devices = scopedDevices)
                    }

                    item {
                        NetworkConnectivityCard(devices = scopedDevices)
                    }

                    item {
                        ActiveSecurityComplianceCard(devices = scopedDevices)
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetHealthScoreCard(devices: List<DeviceRecord>) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val avgBattery = devices.map { it.batteryPercent.toFloat() }.average().toFloat()
    val avgStorageFreePct = devices.map { (1f - it.storageUsedPercent) * 100f }.average().toFloat()
    val onlineRatio = devices.count { it.parsedNetwork != NetworkType.OFFLINE }.toFloat() / devices.size.toFloat()
    val goodHealthRatio = devices.count {
        it.batteryHealth == "GOOD" || it.batteryHealth == "UNKNOWN"
    }.toFloat() / devices.size.toFloat()
    val compositeScore = (
        avgBattery * 0.35f +
            avgStorageFreePct * 0.25f +
            onlineRatio * 100f * 0.25f +
            goodHealthRatio * 100f * 0.15f
        ).toInt().coerceIn(0, 100)

    val scoreColor = when {
        compositeScore >= 75 -> mesh.online
        compositeScore >= 45 -> mesh.warning
        else -> MaterialTheme.colorScheme.error
    }

    val avgRamUsed = devices.map { it.ramUsedPercent }.average().toFloat().coerceIn(0f, 1f)
    val avgStorageUsed = devices.map { it.storageUsedPercent }.average().toFloat().coerceIn(0f, 1f)
    val avgCompliance = devices.map { it.complianceScore }.average().toInt().coerceIn(0, 100)
    val complianceColor = when {
        avgCompliance >= 75 -> mesh.online
        avgCompliance >= 45 -> mesh.warning
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.healthScoreLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusBadge(
                    label = "${devices.size} ${strings.kpiTotal.uppercase(Locale.getDefault())}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TelemetryRingGauge(
                    progress = compositeScore / 100f,
                    valueText = "$compositeScore",
                    label = strings.healthScoreLabel,
                    accentColor = scoreColor,
                    size = 72.dp,
                    strokeWidth = 7.dp
                )
                TelemetryRingGauge(
                    progress = avgCompliance / 100f,
                    valueText = "$avgCompliance%",
                    label = strings.complianceShortLabel,
                    accentColor = complianceColor,
                    size = 72.dp,
                    strokeWidth = 7.dp
                )
                TelemetryRingGauge(
                    progress = avgStorageUsed,
                    valueText = "${(avgStorageUsed * 100).toInt()}%",
                    label = strings.storage,
                    accentColor = MaterialTheme.colorScheme.primary,
                    size = 72.dp,
                    strokeWidth = 7.dp
                )
                TelemetryRingGauge(
                    progress = avgRamUsed,
                    valueText = "${(avgRamUsed * 100).toInt()}%",
                    label = strings.ram,
                    accentColor = mesh.warning,
                    size = 72.dp,
                    strokeWidth = 7.dp
                )
            }
        }
    }
}

@Composable
private fun BatteryHealthDashboardCard(devices: List<DeviceRecord>) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val avgBattery = devices.map { it.batteryPercent }.average().toInt()
    val chargingCount = devices.count { it.batteryCharging }
    val maxTemp = devices.maxOfOrNull { it.batteryTempC } ?: 0.0
    val lowBatteryCount = devices.count { it.batteryPercent <= 20L }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (chargingCount > 0) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                        contentDescription = null,
                        tint = mesh.online,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.batteryHealthSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$avgBattery%",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = mesh.online
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMiniStat(
                    label = strings.chargingCountLabel,
                    value = "$chargingCount",
                    accent = mesh.online,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMiniStat(
                    label = strings.maxTempLabel,
                    value = String.format(Locale.US, "%.1f°C", maxTemp),
                    accent = if (maxTemp >= 42.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMiniStat(
                    label = strings.lowBattAlertsLabel,
                    value = "$lowBatteryCount",
                    accent = if (lowBatteryCount > 0) MaterialTheme.colorScheme.error else mesh.textMuted,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                devices.forEach { dev ->
                    val barColor = when {
                        dev.batteryPercent <= 15L -> MaterialTheme.colorScheme.error
                        dev.batteryPercent <= 30L -> mesh.warning
                        else -> mesh.online
                    }
                    val healthHealthy = dev.batteryHealth == "GOOD"
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dev.deviceName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    label = dev.batteryHealth,
                                    containerColor = if (healthHealthy) mesh.onlineContainer else mesh.warningContainer,
                                    contentColor = if (healthHealthy) mesh.onOnlineContainer else mesh.onWarningContainer
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Thermostat,
                                    contentDescription = null,
                                    tint = mesh.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${dev.batteryTempC}°C",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${dev.batteryPercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = barColor
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (dev.batteryPercent / 100f).coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageAndMemoryCard(devices: List<DeviceRecord>) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val totalStorageMb = devices.sumOf { it.storageTotalMb }.coerceAtLeast(1L)
    val freeStorageMb = devices.sumOf { it.storageFreeMb }.coerceIn(0L, totalStorageMb)
    val usedStorageMb = (totalStorageMb - freeStorageMb).coerceAtLeast(0L)
    val usedRatio by animateFloatAsState(
        targetValue = (usedStorageMb.toFloat() / totalStorageMb.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "storage_used_ratio"
    )
    val usedColor = MaterialTheme.colorScheme.primary
    val freeColor = mesh.online

    val totalRamMb = devices.sumOf { it.ramTotalMb }.coerceAtLeast(1L)
    val freeRamMb = devices.sumOf { it.ramFreeMb }.coerceIn(0L, totalRamMb)
    val usedRamMb = (totalRamMb - freeRamMb).coerceAtLeast(0L)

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = usedColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.storageUsageSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${formatGb(usedStorageMb)} / ${formatGb(totalStorageMb)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Stacked horizontal bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                drawRoundRect(
                    color = freeColor.copy(alpha = 0.35f),
                    size = size,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val usedWidth = (size.width * usedRatio).coerceAtLeast(0f)
                if (usedWidth > 0f) {
                    drawRoundRect(
                        color = usedColor,
                        topLeft = Offset.Zero,
                        size = Size(usedWidth, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDotLabel(
                    color = usedColor,
                    text = "${strings.usedLabel}: ${formatGb(usedStorageMb)} (${(usedRatio * 100).toInt()}%)"
                )
                LegendDotLabel(
                    color = freeColor,
                    text = "${strings.freeLabel}: ${formatGb(freeStorageMb)}"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                devices.forEach { dev ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = dev.deviceName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(110.dp)
                        )
                        LinearProgressIndicator(
                            progress = { dev.storageUsedPercent },
                            color = if (dev.storageUsedPercent > 0.85f) MaterialTheme.colorScheme.error else usedColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "${formatGb(dev.storageFreeMb)} free",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val ramRatio by animateFloatAsState(
                targetValue = (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f),
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
                label = "ram_used_ratio"
            )
            val ramAccent = when {
                ramRatio > 0.85f -> MaterialTheme.colorScheme.error
                ramRatio >= 0.70f -> mesh.warning
                else -> mesh.online
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(12.dp)
                    .testTag("telemetry_memory_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = ramAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.memorySection,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${formatGb(usedRamMb)} / ${formatGb(totalRamMb)} (${(ramRatio * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = ramAccent
                    )
                }

                LinearProgressIndicator(
                    progress = { ramRatio },
                    color = ramAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { dev ->
                        val devRamTotal = dev.ramTotalMb.coerceAtLeast(1L)
                        val devRamUsed = (devRamTotal - dev.ramFreeMb.coerceIn(0L, devRamTotal)).coerceAtLeast(0L)
                        val devRamPct = dev.ramUsedPercent
                        val devRamColor = when {
                            devRamPct > 0.85f -> MaterialTheme.colorScheme.error
                            devRamPct >= 0.70f -> mesh.warning
                            else -> mesh.online
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = dev.deviceName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(110.dp)
                            )
                            LinearProgressIndicator(
                                progress = { devRamPct },
                                color = devRamColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = "${formatGb(devRamUsed)}/${formatGb(devRamTotal)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkConnectivityCard(devices: List<DeviceRecord>) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val wifiCount = devices.count { it.parsedNetwork == NetworkType.WIFI }
    val cellCount = devices.count { it.parsedNetwork == NetworkType.CELLULAR }
    val ethCount = devices.count { it.parsedNetwork == NetworkType.ETHERNET }
    val offlineCount = devices.count { it.parsedNetwork == NetworkType.OFFLINE }
    val total = devices.size.coerceAtLeast(1).toFloat()

    val wifiColor = MaterialTheme.colorScheme.primary
    val cellColor = mesh.online
    val ethColor = mesh.warning
    val offColor = MaterialTheme.colorScheme.error

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = wifiColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.networkSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(96.dp)) {
                        val stroke = 12.dp.toPx()
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(stroke / 2f, stroke / 2f)
                        val segments = listOf(
                            wifiCount to wifiColor,
                            cellCount to cellColor,
                            ethCount to ethColor,
                            offlineCount to offColor
                        )
                        var startAngle = -90f
                        segments.forEach { (count, color) ->
                            if (count > 0) {
                                val sweep = (count / total) * 360f
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Text(
                        text = "${devices.size - offlineCount}/${devices.size}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendCountRow(wifiColor, "Wi-Fi", wifiCount, devices.size)
                    LegendCountRow(cellColor, "Cellular", cellCount, devices.size)
                    LegendCountRow(ethColor, "Ethernet", ethCount, devices.size)
                    LegendCountRow(offColor, "Offline", offlineCount, devices.size)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                devices.forEach { dev ->
                    val netIcon = when (dev.parsedNetwork) {
                        NetworkType.WIFI -> Icons.Outlined.Wifi
                        NetworkType.CELLULAR -> Icons.Outlined.SignalCellularAlt
                        NetworkType.ETHERNET -> Icons.Outlined.Devices
                        NetworkType.OFFLINE -> Icons.Outlined.SignalWifiOff
                    }
                    val netColor = when (dev.parsedNetwork) {
                        NetworkType.WIFI -> wifiColor
                        NetworkType.CELLULAR -> cellColor
                        NetworkType.ETHERNET -> ethColor
                        NetworkType.OFFLINE -> offColor
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, mesh.borderSubtle.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = netIcon,
                                    contentDescription = dev.networkType,
                                    tint = netColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = dev.deviceName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${strings.localIpLabel}: ${dev.localIp.ifBlank { "—" }} · ${dev.networkType}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatTimestampShort(dev.lastSeenAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = mesh.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalMeshColors.current.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LegendDotLabel(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendCountRow(color: Color, label: String, count: Int, total: Int) {
    val pct = if (total > 0) (count * 100) / total else 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LegendDotLabel(color = color, text = label)
        Text(
            text = "$count ($pct%)",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
