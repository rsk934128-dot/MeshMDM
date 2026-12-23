package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyOff
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CertificateStatus
import com.example.data.CommandType
import com.example.data.DeviceRecord
import com.example.data.RemoteCommand
import com.example.data.UiState
import com.example.ui.components.CommandStatusBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EnrollmentBadge
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors

private enum class PendingAuthAction {
    UNENROLL_AND_WIPE,
    REVOKE_CERT_ONLY
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnenrollmentContentItems(
    devicesState: UiState<List<DeviceRecord>>,
    commandsState: UiState<List<RemoteCommand>>,
    thisDeviceId: String,
    isBusy: Boolean,
    onAuthorizeRevokeCert: (List<DeviceRecord>, String) -> Unit,
    onAuthorizeUnenroll: (List<DeviceRecord>, String, Boolean, Boolean, Boolean) -> Unit,
    onReenrollThisDevice: () -> Unit,
    onCopiedNotice: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val clipboard = LocalClipboardManager.current

    val devices = (devicesState as? UiState.Success)?.data.orEmpty()
    val commands = (commandsState as? UiState.Success)?.data.orEmpty()
    val revocationQueue = remember(commands) {
        commands.filter {
            it.parsedType == CommandType.UNENROLL || it.parsedType == CommandType.REVOKE_CERT
        }
    }

    var selectedDeviceIds by remember(devices.map { it.id }) {
        val initial = devices.firstOrNull { it.id == thisDeviceId }?.id
            ?: devices.firstOrNull()?.id
        mutableStateOf(if (initial != null) setOf(initial) else emptySet())
    }
    val selectedDevices = remember(devices, selectedDeviceIds) {
        devices.filter { selectedDeviceIds.contains(it.id) }
    }

    var certFilter by remember { mutableIntStateOf(0) } // 0 All, 1 Active, 2 Revoked, 3 Wiped
    val filteredDevices = remember(devices, certFilter) {
        when (certFilter) {
            1 -> devices.filter { it.parsedCertificateStatus == CertificateStatus.ACTIVE }
            2 -> devices.filter { it.parsedCertificateStatus == CertificateStatus.REVOKED }
            3 -> devices.filter { it.profileWiped }
            else -> devices
        }
    }

    var revokeCertChecked by remember { mutableStateOf(true) }
    var wipeProfileChecked by remember { mutableStateOf(true) }
    var releasePersonalChecked by remember { mutableStateOf(true) }
    var reasonText by remember { mutableStateOf("") }
    var pendingDialogAction by remember { mutableStateOf<PendingAuthAction?>(null) }
    var confirmWordInput by remember { mutableStateOf("") }

    val activeCertsCount = devices.count { it.parsedCertificateStatus == CertificateStatus.ACTIVE }
    val revokedCertsCount = devices.count { it.parsedCertificateStatus == CertificateStatus.REVOKED }
    val wipedProfilesCount = devices.count { it.profileWiped }

    val impactActiveCerts = selectedDevices.count { it.parsedCertificateStatus == CertificateStatus.ACTIVE }
    val impactAdmins = selectedDevices.count { it.adminActive || it.deviceOwner }
    val impactLockedOrKiosk = selectedDevices.count { it.remoteLocked || it.kioskModeEnabled }

    val workflowStep = when {
        pendingDialogAction != null -> 2
        selectedDevices.isNotEmpty() && (revokeCertChecked || wipeProfileChecked || releasePersonalChecked) -> 1
        else -> 0
    }

    val reasonPresets = listOf(
        strings.reasonContractEnded,
        strings.reasonDeviceReturned,
        strings.reasonLostCompromised,
        strings.reasonUpgrade
    )

    if (pendingDialogAction != null && selectedDevices.isNotEmpty()) {
        val action = pendingDialogAction!!
        val requiredWord = if (action == PendingAuthAction.UNENROLL_AND_WIPE) {
            strings.unenrollConfirmWord
        } else {
            strings.revokeConfirmWord
        }
        val canConfirm = confirmWordInput.trim().equals(requiredWord, ignoreCase = true)

        AlertDialog(
            onDismissRequest = {
                pendingDialogAction = null
                confirmWordInput = ""
            },
            icon = {
                Icon(
                    imageVector = if (action == PendingAuthAction.UNENROLL_AND_WIPE) {
                        Icons.Outlined.PhonelinkErase
                    } else {
                        Icons.Outlined.KeyOff
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(strings.confirmAuthTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.confirmAuthBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${selectedDevices.size} ${strings.selectedCountSuffix}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            selectedDevices.take(4).forEach { dev ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = dev.deviceName.ifBlank { dev.model },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (dev.certificateFingerprint.isNotBlank()) {
                                        Text(
                                            text = dev.certificateFingerprint,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (selectedDevices.size > 4) {
                                Text(
                                    text = "+${selectedDevices.size - 4} more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mesh.textMuted
                                )
                            }
                            Text(
                                text = if (action == PendingAuthAction.UNENROLL_AND_WIPE) {
                                    buildList {
                                        if (revokeCertChecked) add(strings.optRevokeCertTitle)
                                        if (wipeProfileChecked) add(strings.optWipeProfileTitle)
                                        if (releasePersonalChecked) add(strings.optReleaseZeroTouchTitle)
                                    }.joinToString(" · ")
                                } else {
                                    strings.optRevokeCertTitle
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedTextField(
                        value = confirmWordInput,
                        onValueChange = { confirmWordInput = it },
                        label = { Text("${strings.unenrollTypePrompt}: $requiredWord") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unenroll_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalReason = reasonText.trim().ifBlank {
                            if (action == PendingAuthAction.UNENROLL_AND_WIPE) {
                                "Server-authorized unenrollment"
                            } else {
                                "Authorized certificate revocation"
                            }
                        }
                        if (action == PendingAuthAction.UNENROLL_AND_WIPE) {
                            onAuthorizeUnenroll(
                                selectedDevices,
                                finalReason,
                                revokeCertChecked,
                                wipeProfileChecked,
                                releasePersonalChecked
                            )
                        } else {
                            onAuthorizeRevokeCert(selectedDevices, finalReason)
                        }
                        pendingDialogAction = null
                        confirmWordInput = ""
                        reasonText = ""
                    },
                    enabled = canConfirm && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("unenroll_confirm_button")
                ) {
                    Text(requiredWord)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDialogAction = null
                        confirmWordInput = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Security Banner Artwork
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .testTag("unenroll_hero_banner")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_security_unenroll_1798013834146),
                contentDescription = stringResource(id = R.string.content_desc_security_unenroll),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Security Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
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
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.unenrollBannerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = strings.unenrollBannerBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CertKpiCard(
                label = strings.kpiActiveCerts,
                count = activeCertsCount,
                accent = mesh.online,
                modifier = Modifier.weight(1f)
            )
            CertKpiCard(
                label = strings.kpiRevokedCerts,
                count = revokedCertsCount,
                accent = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
            CertKpiCard(
                label = strings.kpiProfilesWiped,
                count = wipedProfilesCount,
                accent = mesh.warning,
                modifier = Modifier.weight(1f)
            )
        }

        when (devicesState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> {
                EmptyStatePanel(
                    icon = Icons.Outlined.GppBad,
                    title = strings.unenrollViewTitle,
                    body = devicesState.message
                )
            }
            is UiState.Success -> {
                if (devices.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.PhonelinkErase,
                        title = strings.noDevicesTitle,
                        body = strings.noDevicesBody,
                        actionLabel = strings.enrollThisDevice,
                        onAction = onReenrollThisDevice,
                        actionTag = "unenroll_empty_enroll_button"
                    )
                } else {
                    // 3-Step Authorization Workflow Card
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
                            Text(
                                text = strings.unenrollWorkflowTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkflowStepPill(
                                    index = 1,
                                    label = strings.workflowStepSelect,
                                    active = workflowStep >= 0,
                                    completed = workflowStep >= 1,
                                    modifier = Modifier.weight(1f)
                                )
                                WorkflowStepPill(
                                    index = 2,
                                    label = strings.workflowStepAuthorize,
                                    active = workflowStep >= 1,
                                    completed = workflowStep >= 2,
                                    modifier = Modifier.weight(1f)
                                )
                                WorkflowStepPill(
                                    index = 3,
                                    label = strings.workflowStepComplete,
                                    active = workflowStep >= 2,
                                    completed = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(color = mesh.borderSubtle)

                            // Multi-device Target Selector with Select All / Clear
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.selectTargetDevice} (${selectedDevices.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (devices.size > 1) {
                                    TextButton(
                                        onClick = {
                                            selectedDeviceIds = if (selectedDeviceIds.size == devices.size) {
                                                emptySet()
                                            } else {
                                                devices.map { it.id }.toSet()
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("unenroll_select_all_button")
                                    ) {
                                        Text(
                                            text = if (selectedDeviceIds.size == devices.size) {
                                                strings.clearSelection
                                            } else {
                                                strings.selectAll
                                            }
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                devices.forEach { dev ->
                                    val isSelected = selectedDeviceIds.contains(dev.id)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedDeviceIds = if (isSelected) {
                                                selectedDeviceIds - dev.id
                                            } else {
                                                selectedDeviceIds + dev.id
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Smartphone,
                                                contentDescription = null,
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
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("unenroll_target_${dev.id}")
                                    )
                                }
                            }

                            // Pre-Flight Impact Summary
                            if (selectedDevices.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, mesh.borderSubtle.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unenroll_impact_summary")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.unenrollImpactTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ImpactStatChip(
                                                label = strings.kpiActiveCerts,
                                                value = if (revokeCertChecked) "$impactActiveCerts" else "0",
                                                accent = if (revokeCertChecked && impactActiveCerts > 0) MaterialTheme.colorScheme.error else mesh.textMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                            ImpactStatChip(
                                                label = strings.adminRemovedOnWipeLabel,
                                                value = if (wipeProfileChecked) "$impactAdmins" else "0",
                                                accent = if (wipeProfileChecked && impactAdmins > 0) mesh.warning else mesh.textMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                            ImpactStatChip(
                                                label = strings.policiesModeKiosk,
                                                value = if (wipeProfileChecked) "$impactLockedOrKiosk" else "0",
                                                accent = if (wipeProfileChecked && impactLockedOrKiosk > 0) MaterialTheme.colorScheme.primary else mesh.textMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Authorization Checkboxes
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AuthOptionRow(
                                    title = strings.optRevokeCertTitle,
                                    subtitle = strings.optRevokeCertDesc,
                                    checked = revokeCertChecked,
                                    onCheckedChange = { revokeCertChecked = it },
                                    testTag = "opt_revoke_cert_checkbox"
                                )
                                AuthOptionRow(
                                    title = strings.optWipeProfileTitle,
                                    subtitle = strings.optWipeProfileDesc,
                                    checked = wipeProfileChecked,
                                    onCheckedChange = { wipeProfileChecked = it },
                                    testTag = "opt_wipe_profile_checkbox"
                                )
                                AuthOptionRow(
                                    title = strings.optReleaseZeroTouchTitle,
                                    subtitle = strings.optReleaseZeroTouchDesc,
                                    checked = releasePersonalChecked,
                                    onCheckedChange = { releasePersonalChecked = it },
                                    testTag = "opt_release_personal_checkbox"
                                )
                            }

                            // Reason Presets + Note Field
                            Text(
                                text = strings.revocationReasonLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                reasonPresets.forEach { preset ->
                                    FilterChip(
                                        selected = reasonText == preset,
                                        onClick = { reasonText = preset },
                                        label = { Text(preset) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = reasonText,
                                onValueChange = { reasonText = it.take(180) },
                                placeholder = { Text(strings.revocationReasonHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("revocation_reason_input")
                            )

                            // Action Buttons
                            val hasActionSelected = revokeCertChecked || wipeProfileChecked || releasePersonalChecked
                            val countSuffix = if (selectedDevices.size > 1) " (${selectedDevices.size})" else ""
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        confirmWordInput = ""
                                        pendingDialogAction = PendingAuthAction.UNENROLL_AND_WIPE
                                    },
                                    enabled = selectedDevices.isNotEmpty() && hasActionSelected && !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("authorize_unenroll_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text("${strings.authorizeUnenrollButton}$countSuffix")
                                }

                                OutlinedButton(
                                    onClick = {
                                        confirmWordInput = ""
                                        pendingDialogAction = PendingAuthAction.REVOKE_CERT_ONLY
                                    },
                                    enabled = selectedDevices.isNotEmpty() && !isBusy,
                                    border = BorderStroke(1.dp, mesh.warning.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mesh.warning),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("revoke_cert_only_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("${strings.revokeCertOnlyButton}$countSuffix")
                                }
                            }
                        }
                    }

                    // Managed Certificates & Profiles List with Status Filters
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
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.managedCertsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to strings.filterAll,
                                    1 to strings.certFilterActive,
                                    2 to strings.certFilterRevoked,
                                    3 to strings.certFilterWiped
                                ).forEach { (idx, label) ->
                                    FilterChip(
                                        selected = certFilter == idx,
                                        onClick = { certFilter = idx },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cert_filter_$idx")
                                    )
                                }
                            }

                            if (filteredDevices.isEmpty()) {
                                Text(
                                    text = strings.noDevicesTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mesh.textMuted,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                filteredDevices.forEachIndexed { idx, device ->
                                    if (idx > 0) HorizontalDivider(color = mesh.borderSubtle)
                                    val isTargeted = selectedDeviceIds.contains(device.id)
                                    DeviceCertificateCard(
                                        device = device,
                                        isThisDevice = device.id == thisDeviceId,
                                        isSelected = isTargeted,
                                        isBusy = isBusy,
                                        onToggleTarget = {
                                            selectedDeviceIds = if (isTargeted) {
                                                selectedDeviceIds - device.id
                                            } else {
                                                selectedDeviceIds + device.id
                                            }
                                        },
                                        onCopyFingerprint = { fp ->
                                            clipboard.setText(AnnotatedString(fp))
                                            onCopiedNotice(strings.copiedSnackbar)
                                        },
                                        onReenroll = onReenrollThisDevice
                                    )
                                }
                            }
                        }
                    }

                    // Recent Revocation & Unenrollment Queue
                    if (revocationQueue.isNotEmpty()) {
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
                                        imageVector = Icons.Outlined.RemoveCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = strings.unenrollQueueTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                revocationQueue.take(10).forEachIndexed { idx, cmd ->
                                    if (idx > 0) HorizontalDivider(color = mesh.borderSubtle)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${cmd.commandType} · ${cmd.deviceName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            CommandStatusBadge(cmd.parsedStatus)
                                        }
                                        val note = cmd.resultNote.ifBlank { cmd.payloadMessage }
                                        if (note.isNotBlank()) {
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formatTimestampShort(cmd.updatedAt ?: cmd.createdAt),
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
        }
    }
}

@Composable
private fun ImpactStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val mesh = LocalMeshColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = mesh.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CertKpiCard(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val mesh = LocalMeshColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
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
private fun WorkflowStepPill(
    index: Int,
    label: String,
    active: Boolean,
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val mesh = LocalMeshColors.current
    val bg = when {
        completed -> mesh.onlineContainer
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        completed -> mesh.onOnlineContainer
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (completed) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = mesh.online,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$index",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg
                    )
                }
            }
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val mesh = LocalMeshColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (checked) MaterialTheme.colorScheme.surfaceContainerHigh else mesh.surfaceDeep,
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else mesh.borderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceCertificateCard(
    device: DeviceRecord,
    isThisDevice: Boolean,
    isSelected: Boolean,
    isBusy: Boolean,
    onToggleTarget: () -> Unit,
    onCopyFingerprint: (String) -> Unit,
    onReenroll: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val certStatus = device.parsedCertificateStatus

    data class CertBadgeStyle(
        val label: String,
        val bg: Color,
        val fg: Color,
        val dot: Color
    )

    val badge = when (certStatus) {
        CertificateStatus.ACTIVE -> CertBadgeStyle(
            strings.certActiveLabel,
            mesh.onlineContainer,
            mesh.onOnlineContainer,
            mesh.online
        )
        CertificateStatus.REVOKED -> CertBadgeStyle(
            strings.certRevokedLabel,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error
        )
        CertificateStatus.NONE -> CertBadgeStyle(
            strings.certNoneLabel,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            mesh.textMuted
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = device.deviceName.ifBlank { device.model },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isThisDevice) {
                    Spacer(Modifier.width(6.dp))
                    StatusBadge(
                        label = strings.thisDeviceTag,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            FilterChip(
                selected = isSelected,
                onClick = onToggleTarget,
                label = { Text(strings.quickSelectDevice) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cert_quick_select_${device.id}")
            )
        }

        if (device.certificateFingerprint.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SHA-256: ${device.certificateFingerprint}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onCopyFingerprint(device.certificateFingerprint) },
                    modifier = Modifier.testTag("copy_cert_fp_${device.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = strings.copyFingerprintDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusBadge(
                label = badge.label,
                containerColor = badge.bg,
                contentColor = badge.fg,
                dotColor = badge.dot
            )
            EnrollmentBadge(device.parsedEnrollment)
            if (device.profileWiped) {
                StatusBadge(
                    label = strings.profileWipedBadge,
                    containerColor = mesh.warningContainer,
                    contentColor = mesh.onWarningContainer,
                    dotColor = mesh.warning
                )
            }
        }

        if (device.revocationReason.isNotBlank()) {
            Text(
                text = "${device.revocationReason} · ${formatTimestampShort(device.revokedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isThisDevice && (certStatus != CertificateStatus.ACTIVE || device.profileWiped)) {
            OutlinedButton(
                onClick = onReenroll,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reissue_cert_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(strings.reissueCertButton)
            }
        }
    }
}
