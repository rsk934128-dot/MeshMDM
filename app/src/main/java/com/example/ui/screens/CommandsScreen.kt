package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RingVolume
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.CommandStatus
import com.example.data.CommandType
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.RemoteCommand
import com.example.data.UiState
import com.example.ui.components.CommandStatusBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMeshColors

@Composable
fun CommandsScreen(
    devicesState: UiState<List<DeviceRecord>>,
    commandsState: UiState<List<RemoteCommand>>,
    isBusy: Boolean,
    onEnrollDevice: () -> Unit,
    onDispatchCommandToDevices: (List<DeviceRecord>, CommandType, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val allDevices = (devicesState as? UiState.Success)?.data.orEmpty()
    val commands = (commandsState as? UiState.Success)?.data.orEmpty()

    var enrolledOnly by remember { mutableStateOf(true) }
    val enrolledDevices = remember(allDevices) {
        allDevices.filter { it.parsedEnrollment == EnrollmentStatus.ENROLLED }
    }
    val devices = remember(allDevices, enrolledDevices, enrolledOnly) {
        if (enrolledOnly && enrolledDevices.isNotEmpty()) enrolledDevices else allDevices
    }

    var selectedIds by remember(devices.map { it.id }) {
        mutableStateOf(
            if (devices.isNotEmpty()) setOf(devices.first().id) else emptySet()
        )
    }
    val selectedDevices = devices.filter { it.id in selectedIds }
    val adminReadyCount = selectedDevices.count { it.adminActive }

    var messageText by remember { mutableStateOf("") }
    var selectedUtilityCommand by remember { mutableStateOf(CommandType.NOTIFY) }
    var showUnenrollConfirm by remember { mutableStateOf(false) }
    var showRebootConfirm by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var wipeConfirmationInput by remember { mutableStateOf("") }
    var armHardwareWipe by remember { mutableStateOf(false) }
    var queueFilterIndex by remember { mutableIntStateOf(0) }

    val filteredCommands = remember(commands, queueFilterIndex) {
        when (queueFilterIndex) {
            1 -> commands.filter { it.parsedStatus == CommandStatus.PENDING }
            2 -> commands.filter {
                it.parsedType == CommandType.LOCK ||
                    it.parsedType == CommandType.UNLOCK ||
                    it.parsedType == CommandType.REBOOT ||
                    it.parsedType == CommandType.FACTORY_WIPE
            }
            3 -> commands.filter { it.parsedStatus == CommandStatus.EXECUTED }
            else -> commands
        }
    }

    val utilityMeta = remember(strings) {
        listOf(
            CommandMeta(CommandType.SYNC_TELEMETRY, strings.cmdSync, strings.cmdSyncDesc, Icons.Outlined.Sync, false),
            CommandMeta(CommandType.NOTIFY, strings.cmdNotify, strings.cmdNotifyDesc, Icons.Outlined.NotificationsActive, false),
            CommandMeta(CommandType.RING, strings.cmdRing, strings.cmdRingDesc, Icons.Outlined.RingVolume, false),
            CommandMeta(CommandType.RELEASE_POLICY, strings.cmdRelease, strings.cmdReleaseDesc, Icons.Outlined.PersonOutline, false),
            CommandMeta(CommandType.UNENROLL, strings.cmdUnenroll, strings.cmdUnenrollDesc, Icons.Outlined.RemoveCircleOutline, true)
        )
    }

    if (showUnenrollConfirm && selectedDevices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showUnenrollConfirm = false },
            title = { Text(strings.confirmUnenrollTitle) },
            text = { Text(strings.confirmUnenrollBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showUnenrollConfirm = false
                        onDispatchCommandToDevices(selectedDevices, CommandType.UNENROLL, messageText, false)
                        messageText = ""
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

    if (showRebootConfirm && selectedDevices.isNotEmpty()) {
        val ownerReady = selectedDevices.count { it.deviceOwner }
        AlertDialog(
            onDismissRequest = { showRebootConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text(strings.confirmRebootTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.confirmRebootBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedDevices.joinToString(", ") { it.deviceName },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (ownerReady < selectedDevices.size) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = mesh.warningContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.rebootOwnerNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = mesh.onWarningContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRebootConfirm = false
                        val targets = selectedDevices
                        val msg = messageText
                        messageText = ""
                        onDispatchCommandToDevices(targets, CommandType.REBOOT, msg, false)
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("confirm_reboot_dispatch_button")
                ) {
                    Text(strings.rebootActionButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRebootConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showWipeConfirm && selectedDevices.isNotEmpty()) {
        val typedMatches = wipeConfirmationInput.trim().equals(strings.wipeConfirmWord, ignoreCase = true)
        AlertDialog(
            onDismissRequest = {
                showWipeConfirm = false
                wipeConfirmationInput = ""
                armHardwareWipe = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text(strings.confirmWipeTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.confirmWipeBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedDevices.joinToString(", ") { it.deviceName },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { armHardwareWipe = !armHardwareWipe }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = armHardwareWipe,
                            onCheckedChange = { armHardwareWipe = it },
                            modifier = Modifier.testTag("arm_wipe_checkbox")
                        )
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = strings.armHardwareWipeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.armHardwareWipeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedTextField(
                        value = wipeConfirmationInput,
                        onValueChange = { if (it.length <= 16) wipeConfirmationInput = it },
                        label = { Text(strings.wipeTypePrompt) },
                        placeholder = { Text(strings.wipeConfirmWord) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        val targets = selectedDevices
                        val msg = messageText
                        val armed = armHardwareWipe
                        wipeConfirmationInput = ""
                        armHardwareWipe = false
                        messageText = ""
                        onDispatchCommandToDevices(targets, CommandType.FACTORY_WIPE, msg, armed)
                    },
                    enabled = typedMatches && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_wipe_dispatch_button")
                ) {
                    Text(strings.wipeActionButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWipeConfirm = false
                        wipeConfirmationInput = ""
                        armHardwareWipe = false
                    }
                ) { Text(strings.cancel) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.commandCenterTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (devices.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Terminal,
                    title = strings.noDevicesTitle,
                    body = strings.noDevicesBody,
                    actionLabel = strings.enrollThisDevice,
                    onAction = onEnrollDevice,
                    actionTag = "commands_enroll_button"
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
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.selectTargetDevice,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { selectedIds = devices.map { it.id }.toSet() },
                                    modifier = Modifier.testTag("select_all_devices_button")
                                ) {
                                    Text(strings.selectAll, style = MaterialTheme.typography.labelMedium)
                                }
                                if (selectedIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = { selectedIds = emptySet() },
                                        modifier = Modifier.testTag("clear_selected_devices_button")
                                    ) {
                                        Text(strings.clearSelection, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(devices, key = { it.id }) { dev ->
                                val isSelected = dev.id in selectedIds
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedIds = if (isSelected) selectedIds - dev.id else selectedIds + dev.id
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = if (dev.remoteLocked) "${dev.deviceName} · ${strings.lockedBadge}"
                                            else dev.deviceName,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("target_chip_${dev.id}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(
                                    label = "${selectedDevices.size} ${strings.selectedCountSuffix}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                StatusBadge(
                                    label = "$adminReadyCount/${selectedDevices.size} ${strings.adminReadyLabel}",
                                    containerColor = if (selectedDevices.isNotEmpty() && adminReadyCount == selectedDevices.size) {
                                        mesh.onlineContainer
                                    } else {
                                        mesh.warningContainer
                                    },
                                    contentColor = if (selectedDevices.isNotEmpty() && adminReadyCount == selectedDevices.size) {
                                        mesh.onOnlineContainer
                                    } else {
                                        mesh.onWarningContainer
                                    },
                                    dotColor = if (selectedDevices.isNotEmpty() && adminReadyCount == selectedDevices.size) {
                                        mesh.online
                                    } else {
                                        mesh.warning
                                    }
                                )
                            }
                            if (allDevices.size > enrolledDevices.size) {
                                FilterChip(
                                    selected = enrolledOnly,
                                    onClick = { enrolledOnly = !enrolledOnly },
                                    label = { Text(strings.enrolledOnlyFilter) },
                                    modifier = Modifier.testTag("filter_enrolled_only_chip")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.securityControlsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecurityDispatchCard(
                            icon = Icons.Outlined.Lock,
                            title = strings.cmdLock,
                            accent = mesh.warning,
                            containerColor = mesh.warningContainer.copy(alpha = 0.72f),
                            enabled = selectedDevices.isNotEmpty() && !isBusy,
                            testTag = "quick_lock_button",
                            onClick = {
                                onDispatchCommandToDevices(selectedDevices, CommandType.LOCK, messageText, false)
                                messageText = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecurityDispatchCard(
                            icon = Icons.Outlined.LockOpen,
                            title = strings.cmdUnlock,
                            accent = mesh.online,
                            containerColor = mesh.onlineContainer.copy(alpha = 0.72f),
                            enabled = selectedDevices.isNotEmpty() && !isBusy,
                            testTag = "quick_unlock_button",
                            onClick = {
                                onDispatchCommandToDevices(selectedDevices, CommandType.UNLOCK, messageText, false)
                                messageText = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecurityDispatchCard(
                            icon = Icons.Outlined.RestartAlt,
                            title = strings.cmdReboot,
                            accent = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            enabled = selectedDevices.isNotEmpty() && !isBusy,
                            testTag = "quick_reboot_button",
                            onClick = { showRebootConfirm = true },
                            modifier = Modifier.weight(1f)
                        )
                        SecurityDispatchCard(
                            icon = Icons.Outlined.DeleteForever,
                            title = strings.cmdWipe,
                            accent = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            enabled = selectedDevices.isNotEmpty() && !isBusy,
                            testTag = "quick_wipe_button",
                            onClick = {
                                wipeConfirmationInput = ""
                                armHardwareWipe = false
                                showWipeConfirm = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, mesh.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.otherCommandsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { if (it.length <= 240) messageText = it },
                            label = { Text(strings.commandMessageLabel) },
                            placeholder = { Text(strings.commandMessageHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("command_message_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            utilityMeta.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { meta ->
                                        CommandOptionCard(
                                            meta = meta,
                                            selected = selectedUtilityCommand == meta.type,
                                            onClick = { selectedUtilityCommand = meta.type },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (selectedDevices.isEmpty()) return@Button
                                if (selectedUtilityCommand == CommandType.UNENROLL) {
                                    showUnenrollConfirm = true
                                } else {
                                    onDispatchCommandToDevices(
                                        selectedDevices,
                                        selectedUtilityCommand,
                                        messageText,
                                        false
                                    )
                                    messageText = ""
                                }
                            },
                            enabled = selectedDevices.isNotEmpty() && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = if (selectedUtilityCommand == CommandType.UNENROLL) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("dispatch_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${strings.dispatchToSelectedPrefix} (${selectedDevices.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.recentCommands,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            val filters = listOf(
                strings.filterAll,
                strings.filterPending,
                strings.filterSecurity,
                strings.filterExecuted
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters.size) { index ->
                    FilterChip(
                        selected = queueFilterIndex == index,
                        onClick = { queueFilterIndex = index },
                        label = { Text(filters[index]) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("queue_filter_$index")
                    )
                }
            }
        }

        when (commandsState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                ErrorStatePanel(message = commandsState.message, onRetry = {})
            }
            is UiState.Success -> {
                if (filteredCommands.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Terminal,
                            title = strings.noCommandsTitle,
                            body = strings.noCommandsBody
                        )
                    }
                } else {
                    items(filteredCommands, key = { it.id }) { cmd ->
                        CommandHistoryRow(cmd)
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityDispatchCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    containerColor: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.25.dp,
            color = if (enabled) accent.copy(alpha = 0.7f) else LocalMeshColors.current.borderSubtle
        ),
        modifier = modifier
            .height(104.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (enabled) accent.copy(alpha = 0.2f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (enabled) accent else LocalMeshColors.current.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else LocalMeshColors.current.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CommandMeta(
    val type: CommandType,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val isDestructive: Boolean
)

@Composable
private fun CommandOptionCard(
    meta: CommandMeta,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mesh = LocalMeshColors.current
    val accent = if (meta.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val borderColor = if (selected) accent else mesh.borderSubtle
    val bgColor = if (selected) {
        if (meta.isDestructive) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else MaterialTheme.colorScheme.background

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("cmd_option_${meta.type.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = meta.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CommandHistoryRow(cmd: RemoteCommand) {
    val mesh = LocalMeshColors.current
    val typeAccent = when (cmd.parsedType) {
        CommandType.FACTORY_WIPE, CommandType.UNENROLL, CommandType.REVOKE_CERT -> MaterialTheme.colorScheme.error
        CommandType.LOCK, CommandType.REBOOT -> mesh.warning
        CommandType.UNLOCK -> mesh.online
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${cmd.commandType} · ${cmd.deviceName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = typeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                CommandStatusBadge(cmd.parsedStatus)
            }
            if (cmd.payloadMessage.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = cmd.payloadMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cmd.resultNote.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = cmd.resultNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatTimestampShort(cmd.updatedAt ?: cmd.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = mesh.textMuted
            )
        }
    }
}
