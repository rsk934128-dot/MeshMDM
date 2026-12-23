package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RingVolume
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.CommandType
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.ui.components.EnrollmentBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRingGauge
import com.example.ui.components.formatGb
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailSheet(
    device: DeviceRecord,
    isThisDevice: Boolean,
    onDismiss: () -> Unit,
    onSendCommand: (CommandType) -> Unit,
    onReEnroll: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRename by remember { mutableStateOf(false) }
    var renameValue by remember(device.deviceName) { mutableStateOf(device.deviceName) }
    var showUnenrollConfirm by remember { mutableStateOf(false) }
    var showRebootConfirm by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var wipeInput by remember { mutableStateOf("") }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(strings.renameDevice) },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { if (it.length <= 60) renameValue = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameValue.isNotBlank()) {
                            onRename(renameValue.trim())
                        }
                        showRename = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showUnenrollConfirm) {
        AlertDialog(
            onDismissRequest = { showUnenrollConfirm = false },
            title = { Text(strings.confirmUnenrollTitle) },
            text = { Text(strings.confirmUnenrollBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showUnenrollConfirm = false
                        onSendCommand(CommandType.UNENROLL)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showUnenrollConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showRebootConfirm) {
        AlertDialog(
            onDismissRequest = { showRebootConfirm = false },
            title = { Text(strings.confirmRebootTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.confirmRebootBody)
                    if (!device.deviceOwner) {
                        Text(
                            text = strings.rebootOwnerNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = mesh.warning
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRebootConfirm = false
                        onSendCommand(CommandType.REBOOT)
                        onDismiss()
                    }
                ) { Text(strings.rebootActionButton) }
            },
            dismissButton = {
                TextButton(onClick = { showRebootConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showWipeConfirm) {
        val matches = wipeInput.trim().equals(strings.wipeConfirmWord, ignoreCase = true)
        AlertDialog(
            onDismissRequest = {
                showWipeConfirm = false
                wipeInput = ""
            },
            title = { Text(strings.confirmWipeTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.confirmWipeBody)
                    OutlinedTextField(
                        value = wipeInput,
                        onValueChange = { if (it.length <= 16) wipeInput = it },
                        label = { Text(strings.wipeTypePrompt) },
                        placeholder = { Text(strings.wipeConfirmWord) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        wipeInput = ""
                        onSendCommand(CommandType.FACTORY_WIPE)
                        onDismiss()
                    },
                    enabled = matches,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) { Text(strings.wipeActionButton) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWipeConfirm = false
                        wipeInput = ""
                    }
                ) { Text(strings.cancel) }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = device.deviceName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { showRename = true }) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = strings.renameDevice,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = device.id,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = mesh.textMuted
                    )
                }
                EnrollmentBadge(device.parsedEnrollment)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TelemetryRingGauge(
                    progress = (device.batteryPercent / 100f).coerceIn(0f, 1f),
                    valueText = "${device.batteryPercent}%",
                    label = strings.battery,
                    accentColor = if (device.batteryPercent <= 20L) MaterialTheme.colorScheme.error else mesh.online
                )
                TelemetryRingGauge(
                    progress = device.storageUsedPercent,
                    valueText = "${(device.storageUsedPercent * 100).toInt()}%",
                    label = strings.storage,
                    accentColor = MaterialTheme.colorScheme.primary
                )
                TelemetryRingGauge(
                    progress = device.ramUsedPercent,
                    valueText = "${(device.ramUsedPercent * 100).toInt()}%",
                    label = strings.ram,
                    accentColor = mesh.warning
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, mesh.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpecRow(strings.osVersion, "Android ${device.osVersion} (API ${device.sdkInt})")
                    SpecRow(strings.securityPatch, device.securityPatch.ifBlank { "—" })
                    SpecRow(strings.temperature, "${device.batteryTempC} °C")
                    SpecRow(strings.storage, "${formatGb(device.storageFreeMb)} / ${formatGb(device.storageTotalMb)}")
                    SpecRow(strings.ram, "${formatGb(device.ramFreeMb)} / ${formatGb(device.ramTotalMb)}")
                    SpecRow(strings.network, "${device.networkType}${if (device.localIp.isNotBlank()) " · ${device.localIp}" else ""}")
                    SpecRow(strings.policyProfile, device.policyProfile)
                    SpecRow(strings.lastSeen, formatTimestampShort(device.lastSeenAt))
                    if (!device.locationLabel.isNullOrBlank()) {
                        SpecRow(strings.location, device.locationLabel)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(
                            label = if (device.adminActive) strings.adminActive else strings.adminInactive,
                            containerColor = if (device.adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (device.adminActive) mesh.onOnlineContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            dotColor = if (device.adminActive) mesh.online else mesh.textMuted
                        )
                        if (device.deviceOwner) {
                            StatusBadge(
                                label = strings.deviceOwner,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (device.remoteLocked) {
                            StatusBadge(
                                label = strings.lockedBadge,
                                containerColor = mesh.warningContainer,
                                contentColor = mesh.onWarningContainer,
                                dotColor = mesh.warning
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSendCommand(CommandType.SYNC_TELEMETRY) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSendCommand(CommandType.NOTIFY) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Notify", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSendCommand(CommandType.LOCK) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.cmdLock, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSendCommand(CommandType.UNLOCK) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.cmdUnlock, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showRebootConfirm = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.cmdReboot, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showWipeConfirm = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.cmdWipe, maxLines = 1)
                }
            }

            HorizontalDivider(color = mesh.borderSubtle)

            if (device.parsedEnrollment != EnrollmentStatus.ENROLLED && isThisDevice) {
                Button(
                    onClick = {
                        onReEnroll()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.reEnrollDevice)
                }
            } else {
                OutlinedButton(
                    onClick = { showUnenrollConfirm = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.cmdUnenroll)
                }
            }

            TextButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = mesh.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(strings.deleteRecord, color = mesh.textMuted)
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
