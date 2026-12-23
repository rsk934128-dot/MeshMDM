package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.BiometricAvailability
import com.example.data.DeviceRecord
import com.example.data.GeoFenceZone
import com.example.data.RemoteCommand
import com.example.data.UiState
import com.example.mdm.InstalledAppInfo
import com.example.mdm.LocalComplianceSnapshot
import com.example.mdm.LocalKioskSnapshot
import com.example.mdm.MeshDeviceAdminReceiver
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRingGauge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoliciesScreen(
    compliance: LocalComplianceSnapshot,
    kioskState: LocalKioskSnapshot,
    installedApps: List<InstalledAppInfo>,
    controllerPackage: String,
    devicesState: UiState<List<DeviceRecord>>,
    commandsState: UiState<List<RemoteCommand>>,
    geoFencesState: UiState<List<GeoFenceZone>>,
    localCoordinates: Pair<Double, Double>?,
    thisDeviceId: String,
    isBusy: Boolean,
    adminActive: Boolean,
    deviceOwner: Boolean,
    hasLocationPerm: Boolean,
    hasNotificationPerm: Boolean,
    selectedHeartbeatSec: Long,
    onAuditNow: () -> Unit,
    onExportReport: () -> Unit,
    onToggleCameraDisabled: (Boolean) -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onToggleRestriction: (String, Boolean, String) -> Unit,
    onStartKiosk: (Set<String>) -> Unit,
    onExitKiosk: () -> Unit,
    onSaveKioskPolicy: (String, String, Boolean, Set<String>, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRefreshCurrentLocation: () -> Pair<Double, Double>?,
    onSaveGeoFence: (GeoFenceZone) -> Unit,
    onToggleGeoFence: (GeoFenceZone, Boolean) -> Unit,
    onDeleteGeoFence: (GeoFenceZone) -> Unit,
    onEvaluateGeoFences: () -> Unit,
    onAuthorizeRevokeCert: (List<DeviceRecord>, String) -> Unit,
    onAuthorizeUnenroll: (List<DeviceRecord>, String, Boolean, Boolean, Boolean) -> Unit,
    onReenrollThisDevice: () -> Unit,
    onRequestEnableAdmin: () -> Unit,
    onDisableAdmin: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onHeartbeatChanged: (Long) -> Unit,
    onCopiedNotice: (String) -> Unit,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    biometricLockEnabled: Boolean = false,
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onTestBiometricPrompt: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val component = MeshDeviceAdminReceiver.componentName(context).flattenToShortString()
    val adbCommand = "adb shell dpm set-device-owner $component"
    val intervals = listOf(30L, 60L, 120L, 300L)

    var selectedSection by remember { mutableIntStateOf(0) }
    BackHandler(enabled = selectedSection != 0) {
        selectedSection = 0
    }

    val score = compliance.complianceScore.coerceIn(0L, 100L)
    val scoreAccent = when {
        score >= 75L -> mesh.online
        score >= 45L -> mesh.warning
        else -> MaterialTheme.colorScheme.error
    }
    val encryptionActive = isEncryptionActive(compliance.encryptionStatus)
    val fleetDevices = (devicesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (selectedSection) {
                        0 -> strings.policiesTitle
                        1 -> strings.kioskTitle
                        2 -> strings.geoFenceTitle
                        else -> strings.unenrollViewTitle
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (selectedSection == 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onExportReport,
                            enabled = fleetDevices.isNotEmpty(),
                            modifier = Modifier.testTag("export_compliance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = strings.exportReportButton,
                                tint = if (fleetDevices.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    mesh.textMuted
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onAuditNow,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audit_policies_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(strings.checkPoliciesButton, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    label = { Text(strings.policiesModeCompliance) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("policies_mode_compliance")
                )
                FilterChip(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    label = { Text(strings.policiesModeKiosk) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = mesh.warningContainer,
                        selectedLabelColor = mesh.onWarningContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("policies_mode_kiosk")
                )
                FilterChip(
                    selected = selectedSection == 2,
                    onClick = { selectedSection = 2 },
                    label = { Text(strings.policiesModeGeoFence) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("policies_mode_geofence")
                )
                FilterChip(
                    selected = selectedSection == 3,
                    onClick = { selectedSection = 3 },
                    label = { Text(strings.policiesModeUnenroll) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("policies_mode_unenroll")
                )
            }
        }

        if (selectedSection == 1) {
            item {
                KioskPolicyContent(
                    kioskState = kioskState,
                    installedApps = installedApps,
                    devices = fleetDevices,
                    thisDeviceId = thisDeviceId,
                    controllerPackage = controllerPackage,
                    isBusy = isBusy,
                    onToggleRestriction = onToggleRestriction,
                    onStartKiosk = onStartKiosk,
                    onExitKiosk = onExitKiosk,
                    onSavePolicy = onSaveKioskPolicy
                )
            }
        } else if (selectedSection == 2) {
            item {
                GeoFencePolicyContent(
                    geoFencesState = geoFencesState,
                    devices = fleetDevices,
                    thisDeviceId = thisDeviceId,
                    localCoordinates = localCoordinates,
                    hasLocationPerm = hasLocationPerm,
                    isBusy = isBusy,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onRefreshCurrentLocation = onRefreshCurrentLocation,
                    onSaveZone = onSaveGeoFence,
                    onToggleZone = onToggleGeoFence,
                    onDeleteZone = onDeleteGeoFence,
                    onCheckNow = onEvaluateGeoFences
                )
            }
        } else if (selectedSection == 3) {
            item {
                UnenrollmentContentItems(
                    devicesState = devicesState,
                    commandsState = commandsState,
                    thisDeviceId = thisDeviceId,
                    isBusy = isBusy,
                    onAuthorizeRevokeCert = onAuthorizeRevokeCert,
                    onAuthorizeUnenroll = onAuthorizeUnenroll,
                    onReenrollThisDevice = onReenrollThisDevice,
                    onCopiedNotice = onCopiedNotice
                )
            }
        } else {

        // Compliance Score Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, scoreAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TelemetryRingGauge(
                        progress = score / 100f,
                        valueText = "${score}%",
                        label = strings.complianceScoreLabel,
                        accentColor = scoreAccent,
                        size = 86.dp,
                        strokeWidth = 8.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = scoreAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.complianceScoreLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                label = if (adminActive) strings.adminActive else strings.adminInactive,
                                containerColor = if (adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (adminActive) mesh.onOnlineContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                dotColor = if (adminActive) mesh.online else mesh.textMuted
                            )
                            StatusBadge(
                                label = if (compliance.passwordCompliant) "PWD OK" else "PWD OFF",
                                containerColor = if (compliance.passwordCompliant) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (compliance.passwordCompliant) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer,
                                dotColor = if (compliance.passwordCompliant) mesh.online else MaterialTheme.colorScheme.error
                            )
                            StatusBadge(
                                label = if (encryptionActive) "ENC ON" else "ENC ${compliance.encryptionStatus}",
                                containerColor = if (encryptionActive) mesh.onlineContainer else mesh.warningContainer,
                                contentColor = if (encryptionActive) mesh.onOnlineContainer else mesh.onWarningContainer,
                                dotColor = if (encryptionActive) mesh.online else mesh.warning
                            )
                            StatusBadge(
                                label = if (compliance.cameraDisabled) "CAM OFF" else "CAM ON",
                                containerColor = if (compliance.cameraDisabled) mesh.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (compliance.cameraDisabled) mesh.onWarningContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                dotColor = if (compliance.cameraDisabled) mesh.warning else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Password & Screen Lock Policy Card
        item {
            ComplianceChecklistCard(
                icon = Icons.Outlined.Password,
                iconTint = if (compliance.passwordCompliant) mesh.online else MaterialTheme.colorScheme.error,
                iconContainer = if (compliance.passwordCompliant) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                title = strings.passwordPolicyTitle,
                body = strings.passwordPolicyBody,
                badgeLabel = if (compliance.passwordCompliant) strings.compliantLabel else strings.nonCompliantLabel,
                badgeContainer = if (compliance.passwordCompliant) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                badgeContent = if (compliance.passwordCompliant) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer,
                badgeDot = if (compliance.passwordCompliant) mesh.online else MaterialTheme.colorScheme.error,
                footer = {
                    OutlinedButton(
                        onClick = onOpenSecuritySettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_security_settings_button")
                    ) {
                        Text(strings.setScreenLockAction)
                    }
                }
            )
        }

        // Fingerprint / Biometric App Lock Card
        item {
            val bioAvailable = biometricAvailability == BiometricAvailability.AVAILABLE
            val bioBadgeLabel = when {
                !bioAvailable && biometricAvailability == BiometricAvailability.NONE_ENROLLED ->
                    strings.biometricNotEnrolledBadge
                !bioAvailable -> strings.biometricUnavailableBadge
                biometricLockEnabled -> strings.biometricEnabledBadge
                else -> strings.biometricDisabledBadge
            }
            val bioAccent = when {
                bioAvailable && biometricLockEnabled -> mesh.online
                biometricAvailability == BiometricAvailability.NONE_ENROLLED -> mesh.warning
                else -> MaterialTheme.colorScheme.primary
            }
            val bioContainer = when {
                bioAvailable && biometricLockEnabled -> mesh.onlineContainer
                biometricAvailability == BiometricAvailability.NONE_ENROLLED -> mesh.warningContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val bioOnContainer = when {
                bioAvailable && biometricLockEnabled -> mesh.onOnlineContainer
                biometricAvailability == BiometricAvailability.NONE_ENROLLED -> mesh.onWarningContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            ComplianceChecklistCard(
                icon = Icons.Outlined.Fingerprint,
                iconTint = bioAccent,
                iconContainer = bioContainer,
                title = strings.biometricCardTitle,
                body = strings.biometricCardBody,
                badgeLabel = bioBadgeLabel,
                badgeContainer = bioContainer,
                badgeContent = bioOnContainer,
                badgeDot = bioAccent,
                trailingControl = {
                    Switch(
                        checked = bioAvailable && biometricLockEnabled,
                        onCheckedChange = onToggleBiometricLock,
                        enabled = bioAvailable,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = mesh.online
                        ),
                        modifier = Modifier.testTag("biometric_lock_switch")
                    )
                },
                footer = if (bioAvailable) {
                    {
                        OutlinedButton(
                            onClick = onTestBiometricPrompt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("test_biometric_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fingerprint,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.biometricTestButton)
                        }
                    }
                } else {
                    {
                        OutlinedButton(
                            onClick = onOpenSecuritySettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("setup_biometric_button")
                        ) {
                            Text(strings.setScreenLockAction)
                        }
                    }
                }
            )
        }

        // Camera Restriction Policy Card
        item {
            ComplianceChecklistCard(
                icon = if (compliance.cameraDisabled) Icons.Outlined.NoPhotography else Icons.Outlined.PhotoCamera,
                iconTint = if (compliance.cameraDisabled) mesh.warning else MaterialTheme.colorScheme.primary,
                iconContainer = if (compliance.cameraDisabled) mesh.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                title = strings.cameraPolicyTitle,
                body = strings.cameraPolicyBody,
                badgeLabel = if (compliance.cameraDisabled) strings.cameraDisabledLabel else strings.cameraAllowedLabel,
                badgeContainer = if (compliance.cameraDisabled) mesh.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                badgeContent = if (compliance.cameraDisabled) mesh.onWarningContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                badgeDot = if (compliance.cameraDisabled) mesh.warning else MaterialTheme.colorScheme.primary,
                trailingControl = {
                    Switch(
                        checked = compliance.cameraDisabled,
                        onCheckedChange = onToggleCameraDisabled,
                        enabled = adminActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = mesh.warning
                        ),
                        modifier = Modifier.testTag("camera_policy_switch")
                    )
                }
            )
        }

        // Storage Encryption Policy Card
        item {
            val encColor = encryptionStatusColor(compliance.encryptionStatus, mesh.online, mesh.warning, MaterialTheme.colorScheme.error, mesh.textMuted)
            val encContainer = encryptionStatusContainer(compliance.encryptionStatus, mesh.onlineContainer, mesh.warningContainer, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.surfaceVariant)
            val encContent = encryptionStatusContent(compliance.encryptionStatus, mesh.onOnlineContainer, mesh.onWarningContainer, MaterialTheme.colorScheme.onErrorContainer, MaterialTheme.colorScheme.onSurfaceVariant)

            ComplianceChecklistCard(
                icon = Icons.Outlined.EnhancedEncryption,
                iconTint = encColor,
                iconContainer = encContainer,
                title = strings.encryptionPolicyTitle,
                body = strings.encryptionPolicyBody,
                badgeLabel = compliance.encryptionStatus,
                badgeContainer = encContainer,
                badgeContent = encContent,
                badgeDot = encColor
            )
        }

        // Remote Lock & Wipe Policy Readiness Card
        item {
            ComplianceChecklistCard(
                icon = Icons.Outlined.Lock,
                iconTint = if (adminActive) mesh.online else mesh.textMuted,
                iconContainer = if (adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                title = strings.forceLockPolicyTitle,
                body = strings.forceLockPolicyBody,
                badgeLabel = if (adminActive) strings.adminReadyLabel else strings.adminInactive,
                badgeContainer = if (adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                badgeContent = if (adminActive) mesh.onOnlineContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                badgeDot = if (adminActive) mesh.online else mesh.textMuted
            )
        }

        // Fleet Compliance Matrix Card
        if (fleetDevices.isNotEmpty()) {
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
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.fleetComplianceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        fleetDevices.forEachIndexed { index, device ->
                            if (index > 0) {
                                HorizontalDivider(color = mesh.borderSubtle)
                            }
                            FleetComplianceRow(device = device)
                        }
                    }
                }
            }
        }

        // Enrollment Banner Art
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, mesh.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_device_enroll),
                    contentDescription = stringResource(id = R.string.content_desc_enroll_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Android Device Admin Activation Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (adminActive) mesh.online.copy(alpha = 0.5f) else mesh.borderSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = if (adminActive) mesh.online else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.deviceAdminCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            label = if (adminActive) strings.adminActive else strings.adminInactive,
                            containerColor = if (adminActive) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (adminActive) mesh.onOnlineContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            dotColor = if (adminActive) mesh.online else mesh.textMuted
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.deviceAdminCardBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    if (adminActive) {
                        OutlinedButton(
                            onClick = onDisableAdmin,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("disable_admin_button")
                        ) {
                            Text(strings.disableDeviceAdmin)
                        }
                    } else {
                        Button(
                            onClick = onRequestEnableAdmin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("enable_admin_button")
                        ) {
                            Text(strings.enableDeviceAdmin)
                        }
                    }
                }
            }
        }

        // Device Owner ADB Provisioning Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mesh.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.deviceOwnerCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (deviceOwner) {
                            StatusBadge(
                                label = "ACTIVE",
                                containerColor = mesh.onlineContainer,
                                contentColor = mesh.onOnlineContainer,
                                dotColor = mesh.online
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.deviceOwnerCardBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mesh.surfaceDeep,
                        border = BorderStroke(1.dp, mesh.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = adbCommand,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(adbCommand))
                                    onCopiedNotice(strings.copiedSnackbar)
                                },
                                modifier = Modifier.testTag("copy_adb_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = strings.copyCommand,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Official Android Enterprise Device Owner QR Provisioning Card
        item {
            DeviceOwnerQrCard(onCopiedNotice = onCopiedNotice)
        }

        // Telemetry Heartbeat Interval Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mesh.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.heartbeatInterval,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        intervals.forEach { sec ->
                            FilterChip(
                                selected = selectedHeartbeatSec == sec,
                                onClick = { onHeartbeatChanged(sec) },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("heartbeat_chip_${sec}")
                            )
                        }
                    }
                }
            }
        }

        // Permissions
        item {
            PermissionRowCard(
                icon = Icons.Outlined.Notifications,
                title = strings.notificationPermissionTitle,
                body = strings.notificationPermissionBody,
                granted = hasNotificationPerm,
                actionLabel = strings.grantNotification,
                onGrant = onRequestNotificationPermission,
                testTag = "grant_notification_button"
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Outlined.LocationOn,
                title = strings.locationConsentTitle,
                body = strings.locationConsentBody,
                granted = hasLocationPerm,
                actionLabel = strings.grantLocation,
                onGrant = onRequestLocationPermission,
                testTag = "grant_location_button"
            )
        }
        }
    }
}

@Composable
private fun ComplianceChecklistCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    body: String,
    badgeLabel: String,
    badgeContainer: Color,
    badgeContent: Color,
    badgeDot: Color,
    trailingControl: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null
) {
    val mesh = LocalMeshColors.current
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
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    StatusBadge(
                        label = badgeLabel,
                        containerColor = badgeContainer,
                        contentColor = badgeContent,
                        dotColor = badgeDot
                    )
                }
                if (trailingControl != null) {
                    Box(contentAlignment = Alignment.Center) {
                        trailingControl()
                    }
                }
            }
            if (footer != null) {
                footer()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FleetComplianceRow(device: DeviceRecord) {
    val mesh = LocalMeshColors.current
    val score = device.complianceScore.coerceIn(0L, 100L)
    val encActive = isEncryptionActive(device.encryptionStatus)
    val scoreColor = when {
        score >= 75L -> mesh.online
        score >= 45L -> mesh.warning
        else -> MaterialTheme.colorScheme.error
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = device.deviceName.ifBlank { device.model },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${score}%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = scoreColor
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusBadge(
                label = if (device.passwordCompliant) "PWD OK" else "PWD OFF",
                containerColor = if (device.passwordCompliant) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (device.passwordCompliant) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer,
                dotColor = if (device.passwordCompliant) mesh.online else MaterialTheme.colorScheme.error
            )
            StatusBadge(
                label = if (device.cameraDisabled) "CAM OFF" else "CAM ON",
                containerColor = if (device.cameraDisabled) mesh.warningContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (device.cameraDisabled) mesh.onWarningContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                dotColor = if (device.cameraDisabled) mesh.warning else MaterialTheme.colorScheme.primary
            )
            StatusBadge(
                label = "ENC ${device.encryptionStatus}",
                containerColor = if (encActive) mesh.onlineContainer else mesh.warningContainer,
                contentColor = if (encActive) mesh.onOnlineContainer else mesh.onWarningContainer,
                dotColor = if (encActive) mesh.online else mesh.warning
            )
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    body: String,
    granted: Boolean,
    actionLabel: String,
    onGrant: () -> Unit,
    testTag: String
) {
    val mesh = LocalMeshColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (granted) mesh.onlineContainer else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) mesh.online else MaterialTheme.colorScheme.primary,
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
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (granted) {
                StatusBadge(
                    label = "ON",
                    containerColor = mesh.onlineContainer,
                    contentColor = mesh.onOnlineContainer,
                    dotColor = mesh.online
                )
            } else {
                OutlinedButton(
                    onClick = onGrant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun isEncryptionActive(status: String): Boolean =
    status == "ACTIVE" || status == "ACTIVE_PER_USER" || status == "ACTIVE_DEFAULT_KEY"

private fun encryptionStatusColor(
    status: String,
    online: Color,
    warning: Color,
    error: Color,
    muted: Color
): Color = when (status) {
    "ACTIVE", "ACTIVE_PER_USER", "ACTIVE_DEFAULT_KEY" -> online
    "ACTIVATING" -> warning
    "INACTIVE" -> error
    else -> muted
}

private fun encryptionStatusContainer(
    status: String,
    onlineContainer: Color,
    warningContainer: Color,
    errorContainer: Color,
    surfaceVariant: Color
): Color = when (status) {
    "ACTIVE", "ACTIVE_PER_USER", "ACTIVE_DEFAULT_KEY" -> onlineContainer
    "ACTIVATING" -> warningContainer
    "INACTIVE" -> errorContainer
    else -> surfaceVariant
}

private fun encryptionStatusContent(
    status: String,
    onOnlineContainer: Color,
    onWarningContainer: Color,
    onErrorContainer: Color,
    onSurfaceVariant: Color
): Color = when (status) {
    "ACTIVE", "ACTIVE_PER_USER", "ACTIVE_DEFAULT_KEY" -> onOnlineContainer
    "ACTIVATING" -> onWarningContainer
    "INACTIVE" -> onErrorContainer
    else -> onSurfaceVariant
}
