package com.example.ui.screens

import android.os.UserManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WifiLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceRecord
import com.example.mdm.InstalledAppInfo
import com.example.mdm.LocalKioskSnapshot
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors

private val ANDROID_PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KioskPolicyContent(
    kioskState: LocalKioskSnapshot,
    installedApps: List<InstalledAppInfo>,
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    controllerPackage: String,
    isBusy: Boolean,
    onToggleRestriction: (restrictionKey: String, enabled: Boolean, label: String) -> Unit,
    onStartKiosk: (Set<String>) -> Unit,
    onExitKiosk: () -> Unit,
    onSavePolicy: (
        targetDeviceId: String,
        targetDeviceName: String,
        kioskModeEnabled: Boolean,
        allowedPackages: Set<String>,
        restrictSettingsChanges: Boolean,
        restrictFactoryReset: Boolean,
        restrictDebugging: Boolean,
        restrictUnknownSources: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    var filterLockedOnly by remember { mutableStateOf(false) }
    val lockedDevices = remember(devices) {
        devices.filter { it.remoteLocked || it.kioskModeEnabled }
    }
    val visibleDevices = remember(devices, lockedDevices, filterLockedOnly) {
        if (filterLockedOnly && lockedDevices.isNotEmpty()) lockedDevices else devices
    }

    var selectedDeviceId by remember(devices, thisDeviceId) {
        mutableStateOf(
            devices.firstOrNull { it.remoteLocked || it.kioskModeEnabled }?.id
                ?: devices.firstOrNull { it.id == thisDeviceId }?.id
                ?: devices.firstOrNull()?.id
                ?: thisDeviceId
        )
    }

    val targetDevice = remember(visibleDevices, devices, selectedDeviceId) {
        visibleDevices.firstOrNull { it.id == selectedDeviceId }
            ?: devices.firstOrNull { it.id == selectedDeviceId }
            ?: visibleDevices.firstOrNull()
    }
    val isTargetingSelf = targetDevice == null || targetDevice.id == thisDeviceId
    val resolvedTargetId = targetDevice?.id ?: thisDeviceId
    val resolvedTargetName = targetDevice?.deviceName?.ifBlank { targetDevice.model } ?: "This Device"

    var selectedPackages by remember(resolvedTargetId, targetDevice?.kioskAllowedPackages, controllerPackage) {
        mutableStateOf(
            (targetDevice?.kioskAllowedPackages.orEmpty().toSet() + controllerPackage)
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var customPackageInput by remember { mutableStateOf("") }
    var customPackageError by remember { mutableStateOf<String?>(null) }

    var draftKioskEnabled by remember(resolvedTargetId, targetDevice?.kioskModeEnabled, kioskState.lockTaskActive) {
        mutableStateOf(
            if (isTargetingSelf) (kioskState.lockTaskActive || targetDevice?.kioskModeEnabled == true)
            else (targetDevice?.kioskModeEnabled == true)
        )
    }
    var draftAppsControl by remember(resolvedTargetId, kioskState.restrictAppsControl, targetDevice?.restrictSettingsChanges) {
        mutableStateOf(
            (isTargetingSelf && kioskState.restrictAppsControl) || (targetDevice?.restrictSettingsChanges == true)
        )
    }
    var draftModifyAccounts by remember(resolvedTargetId, kioskState.restrictModifyAccounts) {
        mutableStateOf(isTargetingSelf && kioskState.restrictModifyAccounts)
    }
    var draftConfigWifi by remember(resolvedTargetId, kioskState.restrictConfigWifi) {
        mutableStateOf(isTargetingSelf && kioskState.restrictConfigWifi)
    }
    var draftFactoryReset by remember(resolvedTargetId, kioskState.restrictFactoryReset, targetDevice?.restrictFactoryReset) {
        mutableStateOf(
            (isTargetingSelf && kioskState.restrictFactoryReset) || (targetDevice?.restrictFactoryReset == true)
        )
    }
    var draftDebugging by remember(resolvedTargetId, kioskState.restrictDebugging, targetDevice?.restrictDebugging) {
        mutableStateOf(
            (isTargetingSelf && kioskState.restrictDebugging) || (targetDevice?.restrictDebugging == true)
        )
    }
    var draftUnknownSources by remember(resolvedTargetId, kioskState.restrictUnknownSources, targetDevice?.restrictUnknownSources) {
        mutableStateOf(
            (isTargetingSelf && kioskState.restrictUnknownSources) || (targetDevice?.restrictUnknownSources == true)
        )
    }

    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    val draftRestrictionCount = listOf(
        draftAppsControl,
        draftModifyAccounts,
        draftConfigWifi,
        draftFactoryReset,
        draftDebugging,
        draftUnknownSources
    ).count { it }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Target Locked Device Selector Card
        if (devices.isNotEmpty()) {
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
                                imageVector = Icons.Outlined.Devices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.kioskTargetDeviceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FilterChip(
                            selected = filterLockedOnly,
                            onClick = { filterLockedOnly = !filterLockedOnly },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("${strings.kioskFilterLockedOnly} (${lockedDevices.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mesh.warningContainer,
                                selectedLabelColor = mesh.onWarningContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kiosk_filter_locked_chip")
                        )
                    }

                    if (filterLockedOnly && lockedDevices.isEmpty()) {
                        Text(
                            text = strings.kioskNoLockedDevicesNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = mesh.warning
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleDevices.forEach { dev ->
                            val isSelected = dev.id == resolvedTargetId
                            val isLocked = dev.remoteLocked || dev.kioskModeEnabled
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedDeviceId = dev.id },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Outlined.PhonelinkLock else Icons.Outlined.Smartphone,
                                        contentDescription = null,
                                        tint = if (isLocked) mesh.warning else LocalMeshColors.current.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dev.deviceName.ifBlank { dev.model },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isLocked) mesh.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = if (isLocked) mesh.onWarningContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("kiosk_target_device_${dev.id}")
                            )
                        }
                    }

                    if (!isTargetingSelf) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.kioskRemoteTargetNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Device Owner / Screen Pinning Readiness Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (kioskState.deviceOwner) mesh.onlineContainer.copy(alpha = 0.5f) else mesh.warningContainer.copy(alpha = 0.45f),
            border = BorderStroke(
                1.dp,
                if (kioskState.deviceOwner) mesh.online.copy(alpha = 0.5f) else mesh.warning.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (kioskState.deviceOwner) mesh.onlineContainer else mesh.warningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (kioskState.deviceOwner) mesh.online else mesh.warning,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(
                        label = if (kioskState.deviceOwner) strings.kioskOwnerActiveBadge else strings.kioskOwnerRequiredBadge,
                        containerColor = if (kioskState.deviceOwner) mesh.onlineContainer else mesh.warningContainer,
                        contentColor = if (kioskState.deviceOwner) mesh.onOnlineContainer else mesh.onWarningContainer,
                        dotColor = if (kioskState.deviceOwner) mesh.online else mesh.warning
                    )
                    Text(
                        text = strings.kioskOwnerNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Kiosk Mode Control Hero Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (draftKioskEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else mesh.borderSubtle
            ),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhonelinkLock,
                            contentDescription = null,
                            tint = if (draftKioskEnabled) mesh.online else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = resolvedTargetName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.kioskTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = mesh.textMuted
                            )
                        }
                    }
                    StatusBadge(
                        label = if (if (isTargetingSelf) kioskState.lockTaskActive else draftKioskEnabled) {
                            strings.kioskActiveBadge
                        } else {
                            strings.kioskStandardBadge
                        },
                        containerColor = if (if (isTargetingSelf) kioskState.lockTaskActive else draftKioskEnabled) {
                            mesh.onlineContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (if (isTargetingSelf) kioskState.lockTaskActive else draftKioskEnabled) {
                            mesh.onOnlineContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        dotColor = if (if (isTargetingSelf) kioskState.lockTaskActive else draftKioskEnabled) {
                            mesh.online
                        } else {
                            mesh.textMuted
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KioskStatChip(
                        label = strings.allowedAppsCountLabel,
                        value = selectedPackages.size.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KioskStatChip(
                        label = strings.activeRestrictionsCountLabel,
                        value = draftRestrictionCount.toString(),
                        accent = if (draftRestrictionCount > 0) mesh.warning else mesh.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isTargetingSelf) {
                        if (kioskState.lockTaskActive) {
                            Button(
                                onClick = {
                                    draftKioskEnabled = false
                                    onExitKiosk()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("toggle_kiosk_mode_button")
                            ) {
                                Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.exitKioskButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Button(
                                onClick = {
                                    draftKioskEnabled = true
                                    onStartKiosk(selectedPackages)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("toggle_kiosk_mode_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.startKioskButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { draftKioskEnabled = !draftKioskEnabled },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("toggle_remote_kiosk_flag_button")
                        ) {
                            Icon(
                                imageVector = if (draftKioskEnabled) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (draftKioskEnabled) strings.exitKioskButton else strings.startKioskButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSavePolicy(
                                resolvedTargetId,
                                resolvedTargetName,
                                draftKioskEnabled,
                                selectedPackages,
                                draftAppsControl || draftModifyAccounts || draftConfigWifi,
                                draftFactoryReset,
                                draftDebugging,
                                draftUnknownSources
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("save_kiosk_policy_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveKioskPolicyButton, maxLines = 1)
                    }
                }
            }
        }

        // Allowed Applications Allowlist Card (Per-Device + Custom Package Entry)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.kioskAllowlistTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        TextButton(
                            onClick = {
                                selectedPackages = installedApps.map { it.packageName }.take(49).toSet() + controllerPackage
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.selectAll)
                        }
                        TextButton(
                            onClick = { selectedPackages = setOf(controllerPackage) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.clearSelection)
                        }
                    }
                }
                Text(
                    text = strings.kioskAllowlistSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Add custom package ID (for apps on remote locked devices)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPackageInput,
                        onValueChange = {
                            customPackageInput = it.trim()
                            customPackageError = null
                        },
                        placeholder = { Text(strings.kioskCustomPackageHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        isError = customPackageError != null,
                        supportingText = if (customPackageError != null) {
                            { Text(customPackageError.orEmpty()) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kiosk_custom_package_input")
                    )
                    Button(
                        onClick = {
                            val candidate = customPackageInput.trim()
                            if (!candidate.matches(ANDROID_PACKAGE_REGEX)) {
                                customPackageError = strings.kioskInvalidPackageError
                            } else if (selectedPackages.size >= 50) {
                                customPackageError = "Maximum 50 packages allowed"
                            } else {
                                selectedPackages = selectedPackages + candidate
                                customPackageInput = ""
                                customPackageError = null
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .testTag("kiosk_add_package_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.kioskAddPackageButton)
                    }
                }

                // Active selected packages chips (removable for non-controller packages)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedPackages.sortedByDescending { it == controllerPackage }.forEach { pkg ->
                        val isCtrl = pkg == controllerPackage
                        InputChip(
                            selected = true,
                            onClick = {
                                if (!isCtrl) selectedPackages = selectedPackages - pkg
                            },
                            label = {
                                Text(
                                    text = if (isCtrl) "$pkg · ${strings.controllerLockedLabel}" else pkg,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = if (!isCtrl) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove $pkg",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = if (isCtrl) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    mesh.surfaceDeep
                                },
                                selectedLabelColor = if (isCtrl) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("allowed_pkg_chip_$pkg")
                        )
                    }
                }

                HorizontalDivider(color = mesh.borderSubtle)

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text(strings.kioskSearchHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kiosk_app_search_input")
                )

                filteredApps.take(40).forEachIndexed { idx, app ->
                    if (idx > 0) HorizontalDivider(color = mesh.borderSubtle)
                    val checked = app.isController || selectedPackages.contains(app.packageName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !app.isController) {
                                selectedPackages = if (checked) {
                                    selectedPackages - app.packageName
                                } else {
                                    (selectedPackages + app.packageName).take(50).toSet()
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = !app.isController,
                            onCheckedChange = { isChecked ->
                                if (!app.isController) {
                                    selectedPackages = if (isChecked) {
                                        (selectedPackages + app.packageName).take(50).toSet()
                                    } else {
                                        selectedPackages - app.packageName
                                    }
                                }
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = mesh.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (app.isController) {
                            Spacer(Modifier.width(6.dp))
                            StatusBadge(
                                label = strings.controllerLockedLabel,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Settings & System Restrictions Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.kioskRestrictionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                RestrictionToggleRow(
                    icon = Icons.Outlined.Apps,
                    title = strings.restrictAppsControlTitle,
                    subtitle = strings.restrictAppsControlDesc,
                    checked = draftAppsControl,
                    onCheckedChange = { enabled ->
                        draftAppsControl = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_APPS_CONTROL, enabled, strings.restrictAppsControlTitle)
                        }
                    },
                    testTag = "restrict_apps_control_switch"
                )
                HorizontalDivider(color = mesh.borderSubtle)
                RestrictionToggleRow(
                    icon = Icons.Outlined.ManageAccounts,
                    title = strings.restrictAccountsTitle,
                    subtitle = strings.restrictAccountsDesc,
                    checked = draftModifyAccounts,
                    onCheckedChange = { enabled ->
                        draftModifyAccounts = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_MODIFY_ACCOUNTS, enabled, strings.restrictAccountsTitle)
                        }
                    },
                    testTag = "restrict_accounts_switch"
                )
                HorizontalDivider(color = mesh.borderSubtle)
                RestrictionToggleRow(
                    icon = Icons.Outlined.WifiLock,
                    title = strings.restrictWifiTitle,
                    subtitle = strings.restrictWifiDesc,
                    checked = draftConfigWifi,
                    onCheckedChange = { enabled ->
                        draftConfigWifi = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_CONFIG_WIFI, enabled, strings.restrictWifiTitle)
                        }
                    },
                    testTag = "restrict_wifi_switch"
                )
                HorizontalDivider(color = mesh.borderSubtle)
                RestrictionToggleRow(
                    icon = Icons.Outlined.RestartAlt,
                    title = strings.restrictResetTitle,
                    subtitle = strings.restrictResetDesc,
                    checked = draftFactoryReset,
                    onCheckedChange = { enabled ->
                        draftFactoryReset = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_FACTORY_RESET, enabled, strings.restrictResetTitle)
                        }
                    },
                    testTag = "restrict_reset_switch"
                )
                HorizontalDivider(color = mesh.borderSubtle)
                RestrictionToggleRow(
                    icon = Icons.Outlined.BugReport,
                    title = strings.restrictDebuggingTitle,
                    subtitle = strings.restrictDebuggingDesc,
                    checked = draftDebugging,
                    onCheckedChange = { enabled ->
                        draftDebugging = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES, enabled, strings.restrictDebuggingTitle)
                        }
                    },
                    testTag = "restrict_debugging_switch"
                )
                HorizontalDivider(color = mesh.borderSubtle)
                RestrictionToggleRow(
                    icon = Icons.Outlined.Lock,
                    title = strings.restrictUnknownTitle,
                    subtitle = strings.restrictUnknownDesc,
                    checked = draftUnknownSources,
                    onCheckedChange = { enabled ->
                        draftUnknownSources = enabled
                        if (isTargetingSelf && kioskState.deviceOwner) {
                            onToggleRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, enabled, strings.restrictUnknownTitle)
                        }
                    },
                    testTag = "restrict_unknown_switch"
                )
            }
        }
    }
}

@Composable
private fun KioskStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val mesh = LocalMeshColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = mesh.surfaceDeep,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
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
private fun RestrictionToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val mesh = LocalMeshColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) mesh.warningContainer else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) mesh.warning else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = mesh.warning
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
