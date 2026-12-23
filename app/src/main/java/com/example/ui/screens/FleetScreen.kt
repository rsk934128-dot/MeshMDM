package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SignalWifiOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommandStatus
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.NetworkType
import com.example.data.RemoteCommand
import com.example.data.UiState
import com.example.mesh.CryptoSelfTestReport
import com.example.mesh.MeshRuntimeState
import com.example.mesh.TrustedPeer
import com.example.ui.components.ActiveRingBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EnrollmentBadge
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatGb
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMeshColors

@Composable
fun FleetScreen(
    devicesState: UiState<List<DeviceRecord>>,
    commandsState: UiState<List<RemoteCommand>>,
    thisDeviceId: String,
    isBusy: Boolean,
    isAlertActive: Boolean,
    onStopAlert: () -> Unit,
    onEnrollOrSync: (Boolean) -> Unit,
    onDeviceSelected: (DeviceRecord) -> Unit,
    localMeshFingerprint: String = "",
    meshState: MeshRuntimeState = MeshRuntimeState(),
    trustedPeers: List<TrustedPeer> = emptyList(),
    selfTestReport: CryptoSelfTestReport? = null,
    pairingToken: String = "",
    onToggleMeshRelay: (Boolean) -> Unit = {},
    onRunMeshSelfTest: () -> Unit = {},
    onRotateMeshKey: () -> Unit = {},
    onImportPairingToken: (String) -> Result<TrustedPeer> = { Result.failure(IllegalStateException("Mesh unavailable")) },
    onRevokePeer: (String) -> Unit = {},
    onBroadcastMeshBeacon: () -> Unit = {},
    onFlushMeshOutbox: () -> Unit = {},
    onNotice: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val devices = (devicesState as? UiState.Success)?.data.orEmpty()
    val commands = (commandsState as? UiState.Success)?.data.orEmpty()
    val pendingCount = commands.count { it.parsedStatus == CommandStatus.PENDING }
    val enrolledCount = devices.count { it.parsedEnrollment == EnrollmentStatus.ENROLLED }
    val avgBattery = if (devices.isNotEmpty()) {
        devices.map { it.batteryPercent }.average().toInt()
    } else 0
    val thisDeviceExists = devices.any { it.id == thisDeviceId }

    var activeSection by remember { mutableIntStateOf(0) }
    BackHandler(enabled = activeSection != 0) {
        activeSection = 0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnimatedVisibility(visible = isAlertActive) {
                ActiveRingBanner(
                    onStop = onStopAlert,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    leadingIcon = { Icon(Icons.Outlined.Devices, null, modifier = Modifier.size(18.dp)) },
                    label = { Text(strings.fleetViewList, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("fleet_mode_list")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    leadingIcon = { Icon(Icons.Outlined.Hub, null, modifier = Modifier.size(18.dp)) },
                    label = { Text(strings.fleetViewMesh, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = mesh.onlineContainer,
                        selectedLabelColor = mesh.onOnlineContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("fleet_mode_mesh")
                )
            }
        }

        if (activeSection == 1) {
            item {
                MeshHubContent(
                    devices = devices,
                    thisDeviceId = thisDeviceId,
                    localFingerprint = localMeshFingerprint,
                    meshState = meshState,
                    trustedPeers = trustedPeers,
                    selfTestReport = selfTestReport,
                    pairingToken = pairingToken,
                    onToggleRelay = onToggleMeshRelay,
                    onRunSelfTest = onRunMeshSelfTest,
                    onRotateMeshKey = onRotateMeshKey,
                    onImportPairingToken = onImportPairingToken,
                    onRevokePeer = onRevokePeer,
                    onBroadcastBeacon = onBroadcastMeshBeacon,
                    onFlushOutbox = onFlushMeshOutbox,
                    onNotice = onNotice
                )
            }
        } else {

        item {
            HeroControlBanner(
                enrolledCount = enrolledCount,
                thisDeviceExists = thisDeviceExists,
                isBusy = isBusy,
                onAction = { onEnrollOrSync(!thisDeviceExists) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    value = devices.size.toString(),
                    label = strings.kpiTotal,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    value = enrolledCount.toString(),
                    label = strings.kpiEnrolled,
                    accent = mesh.online,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    value = pendingCount.toString(),
                    label = strings.kpiPending,
                    accent = if (pendingCount > 0) mesh.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    value = if (devices.isNotEmpty()) "$avgBattery%" else "—",
                    label = strings.kpiBattery,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (devicesState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                ErrorStatePanel(
                    message = devicesState.message,
                    onRetry = { onEnrollOrSync(false) }
                )
            }
            is UiState.Success -> {
                if (devices.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Devices,
                            title = strings.noDevicesTitle,
                            body = strings.noDevicesBody,
                            actionLabel = strings.enrollThisDevice,
                            onAction = { onEnrollOrSync(true) },
                            actionTag = "enroll_empty_button"
                        )
                    }
                } else {
                    items(devices, key = { it.id }) { device ->
                        DeviceFleetCard(
                            device = device,
                            isThisDevice = device.id == thisDeviceId,
                            onClick = { onDeviceSelected(device) }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HeroControlBanner(
    enrolledCount: Int,
    thisDeviceExists: Boolean,
    isBusy: Boolean,
    onAction: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_mdm_hero),
                contentDescription = stringResource(id = R.string.content_desc_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                mesh.surfaceDeep.copy(alpha = 0.94f),
                                mesh.surfaceDeep.copy(alpha = 0.78f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        label = "$enrolledCount ONLINE",
                        containerColor = mesh.onlineContainer,
                        contentColor = mesh.onOnlineContainer,
                        dotColor = mesh.online
                    )
                }

                Column {
                    Text(
                        text = strings.heroTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.heroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onAction,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag(if (thisDeviceExists) "sync_now_button" else "enroll_device_button")
                ) {
                    Icon(
                        imageVector = if (thisDeviceExists) Icons.Outlined.Sync else Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (thisDeviceExists) strings.syncNow else strings.enrollThisDevice,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeviceFleetCard(
    device: DeviceRecord,
    isThisDevice: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val networkIcon = when (device.parsedNetwork) {
        NetworkType.WIFI -> Icons.Outlined.Wifi
        NetworkType.CELLULAR -> Icons.Outlined.SignalCellularAlt
        NetworkType.ETHERNET -> Icons.Outlined.Devices
        NetworkType.OFFLINE -> Icons.Outlined.SignalWifiOff
    }
    val batteryColor = when {
        device.batteryPercent <= 15L -> MaterialTheme.colorScheme.error
        device.batteryPercent <= 30L -> mesh.warning
        else -> mesh.online
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isThisDevice) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else mesh.borderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("device_card_${device.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = device.deviceName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isThisDevice) {
                                StatusBadge(
                                    label = strings.thisDeviceTag,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = "${device.manufacturer} ${device.model} · Android ${device.osVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                EnrollmentBadge(device.parsedEnrollment)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniProgressStat(
                    icon = if (device.batteryCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                    label = strings.battery,
                    value = "${device.batteryPercent}%",
                    progress = (device.batteryPercent / 100f).coerceIn(0f, 1f),
                    accent = batteryColor,
                    modifier = Modifier.weight(1f)
                )
                MiniProgressStat(
                    icon = Icons.Outlined.Storage,
                    label = strings.storage,
                    value = "${formatGb(device.storageFreeMb)} free",
                    progress = device.storageUsedPercent,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MiniProgressStat(
                    icon = Icons.Outlined.Memory,
                    label = strings.ram,
                    value = "${(device.ramUsedPercent * 100).toInt()}%",
                    progress = device.ramUsedPercent,
                    accent = mesh.warning,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = if (device.adminActive) strings.adminActive else strings.adminInactive,
                        containerColor = if (device.adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (device.adminActive) mesh.onOnlineContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        dotColor = if (device.adminActive) mesh.online else mesh.textMuted
                    )
                    if (device.remoteLocked) {
                        StatusBadge(
                            label = strings.lockedBadge,
                            containerColor = mesh.warningContainer,
                            contentColor = mesh.onWarningContainer,
                            dotColor = mesh.warning
                        )
                    }
                    if (device.deviceOwner) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = strings.deviceOwner,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = networkIcon,
                        contentDescription = device.networkType,
                        tint = if (device.parsedNetwork == NetworkType.OFFLINE) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = formatTimestampShort(device.lastSeenAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = mesh.textMuted
                )
            }
        }
    }
}

@Composable
private fun MiniProgressStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalMeshColors.current.textMuted,
            maxLines = 1
        )
    }
}
