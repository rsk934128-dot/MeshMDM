package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLog
import com.example.data.AuditSeverity
import com.example.data.CommandStatus
import com.example.data.CommandType
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.GeoFenceAction
import com.example.data.GeoFenceStatus
import com.example.data.GeoFenceZone
import com.example.data.MdmRepository
import com.example.data.PolicyProfile
import com.example.data.RemoteCommand
import com.example.data.UiState
import com.example.mdm.DeviceTelemetryCollector
import com.example.mdm.GeoFenceEvaluator
import com.example.mdm.InstalledAppInfo
import com.example.mdm.KioskPolicyManager
import com.example.mdm.LocalComplianceSnapshot
import com.example.mdm.LocalKioskSnapshot
import com.example.mdm.LocalUsageSnapshot
import com.example.mdm.MdmCertificateManager
import com.example.mdm.RemoteCommandExecutor
import com.example.mdm.UsageStatsCollector
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MdmViewModel(
    private val repository: MdmRepository,
    private val collector: DeviceTelemetryCollector,
    val commandExecutor: RemoteCommandExecutor,
    private val currentUserId: String,
    private val certificateManager: MdmCertificateManager = MdmCertificateManager(),
    val kioskPolicyManager: KioskPolicyManager? = null,
    private val usageStatsCollector: UsageStatsCollector? = null
) : ViewModel() {

    val thisDeviceId: String = collector.getStableDeviceId()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _localAdminActive = MutableStateFlow(collector.isAdminActive())
    val localAdminActive: StateFlow<Boolean> = _localAdminActive.asStateFlow()

    private val _localDeviceOwner = MutableStateFlow(collector.isDeviceOwner())
    val localDeviceOwner: StateFlow<Boolean> = _localDeviceOwner.asStateFlow()

    private val _localCompliance = MutableStateFlow(collector.collectCompliance())
    val localCompliance: StateFlow<LocalComplianceSnapshot> = _localCompliance.asStateFlow()

    private val _localKiosk = MutableStateFlow(kioskPolicyManager?.snapshot() ?: LocalKioskSnapshot())
    val localKiosk: StateFlow<LocalKioskSnapshot> = _localKiosk.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _localUsage = MutableStateFlow(LocalUsageSnapshot())
    val localUsage: StateFlow<LocalUsageSnapshot> = _localUsage.asStateFlow()

    private val _localCoordinates = MutableStateFlow(collector.readLastKnownCoordinates())
    val localCoordinates: StateFlow<Pair<Double, Double>?> = _localCoordinates.asStateFlow()

    private val _hasLocationPerm = MutableStateFlow(collector.hasLocationPermission())
    val hasLocationPerm: StateFlow<Boolean> = _hasLocationPerm.asStateFlow()

    private val _hasNotificationPerm = MutableStateFlow(commandExecutor.hasNotificationPermission())
    val hasNotificationPerm: StateFlow<Boolean> = _hasNotificationPerm.asStateFlow()

    private val _selectedHeartbeatSec = MutableStateFlow(60L)
    val selectedHeartbeatSec: StateFlow<Long> = _selectedHeartbeatSec.asStateFlow()

    private val _pendingWipePrompt = MutableStateFlow<String?>(null)
    val pendingWipePrompt: StateFlow<String?> = _pendingWipePrompt.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val processedCommandIds = mutableSetOf<String>()
    private val lastBreachedZoneByDevice = mutableMapOf<String, String>()

    val devicesState: StateFlow<UiState<List<DeviceRecord>>> = repository.observeDevices(currentUserId)
        .map<List<DeviceRecord>, UiState<List<DeviceRecord>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError("devices", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val commandsState: StateFlow<UiState<List<RemoteCommand>>> = repository.observeCommands(currentUserId)
        .map<List<RemoteCommand>, UiState<List<RemoteCommand>>> { list ->
            processIncomingCommandsForThisDevice(list)
            UiState.Success(list)
        }
        .catch { error -> emit(unwrapFirestoreError("commands", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = repository.observeAuditLogs(currentUserId)
        .map<List<AuditLog>, UiState<List<AuditLog>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError("audit_logs", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val geoFencesState: StateFlow<UiState<List<GeoFenceZone>>> = repository.observeGeoFences(currentUserId)
        .map<List<GeoFenceZone>, UiState<List<GeoFenceZone>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError("geofences", error)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        startForegroundHeartbeat()
        refreshInstalledApps()
        refreshUsageStats()
    }

    private fun unwrapFirestoreError(stream: String, error: Throwable): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error on $stream", root)
        return UiState.Error(root.message ?: "Unable to sync $stream")
    }

    fun refreshLocalCapabilities() {
        val compliance = collector.collectCompliance()
        _localAdminActive.value = compliance.adminActive
        _localDeviceOwner.value = compliance.deviceOwner
        _localCompliance.value = compliance
        refreshKioskState()
        refreshUsageStats()
        _hasLocationPerm.value = collector.hasLocationPermission()
        _localCoordinates.value = collector.readLastKnownCoordinates()
        _hasNotificationPerm.value = commandExecutor.hasNotificationPermission()

        val currentDevice = (devicesState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == thisDeviceId }
        if (currentDevice != null && (
                currentDevice.adminActive != compliance.adminActive ||
                    currentDevice.passwordCompliant != compliance.passwordCompliant ||
                    currentDevice.cameraDisabled != compliance.cameraDisabled ||
                    currentDevice.encryptionStatus != compliance.encryptionStatus
                )
        ) {
            enrollOrSyncThisDevice(forceEnroll = false)
        }
    }

    fun refreshKioskState() {
        kioskPolicyManager?.let { _localKiosk.value = it.snapshot() }
    }

    fun refreshInstalledApps() {
        val mgr = kioskPolicyManager ?: return
        viewModelScope.launch {
            _installedApps.value = mgr.listLaunchableApps()
        }
    }

    fun refreshUsageStats(syncToCloud: Boolean = false) {
        val usageCollector = usageStatsCollector ?: return
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                usageCollector.collectToday()
            }
            _localUsage.value = snap
            if (syncToCloud && snap.hasUsageAccess) {
                val result = repository.syncUsageSummary(
                    deviceId = thisDeviceId,
                    dailyScreenTimeMin = snap.totalMinutes,
                    topUsedAppLabel = snap.topAppLabel,
                    topUsedAppMin = snap.topAppMinutes
                )
                result.fold(
                    onSuccess = {
                        repository.appendAuditLog(
                            deviceId = thisDeviceId,
                            action = "USAGE_STATS_SYNCED",
                            severity = AuditSeverity.INFO,
                            details = "Synced ${snap.totalMinutes} min daily screen time · top=${snap.topAppLabel.ifBlank { "—" }}"
                        )
                        _snackbarEvents.tryEmit("App usage stats synced")
                    },
                    onFailure = { err ->
                        _snackbarEvents.tryEmit(err.message ?: "Failed to sync app usage")
                    }
                )
            }
        }
    }

    fun saveScreenTimeLimit(
        targetDeviceId: String,
        targetDeviceName: String,
        limitMin: Long
    ) {
        val bounded = limitMin.coerceIn(0L, 1440L)
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateScreenTimeLimit(targetDeviceId, bounded)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val label = targetDeviceName.ifBlank { targetDeviceId }
                    val limitText = if (bounded == 0L) "No Limit" else "${bounded}m/day"
                    repository.appendAuditLog(
                        deviceId = targetDeviceId,
                        action = "SCREEN_TIME_LIMIT_SET",
                        severity = AuditSeverity.INFO,
                        details = "Set daily screen time limit for $label to $limitText"
                    )
                    _snackbarEvents.tryEmit("Screen time limit saved ($limitText) for $label")
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to save screen time limit")
                }
            )
        }
    }

    fun refreshLocalCoordinates(): Pair<Double, Double>? {
        val coords = collector.readLastKnownCoordinates()
        _localCoordinates.value = coords
        return coords
    }

    fun saveGeoFence(zone: GeoFenceZone) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveGeoFence(zone)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val action = if (zone.id.isBlank()) "GEOFENCE_CREATED" else "GEOFENCE_UPDATED"
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = action,
                        severity = AuditSeverity.INFO,
                        details = "${zone.name} · ${zone.radiusMeters}m · ${zone.parsedAction.name}"
                    )
                    _snackbarEvents.tryEmit("Saved perimeter \"${zone.name}\"")
                    evaluateGeoFencesNow(notifyIfClear = false)
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to save geo-fence zone")
                }
            )
        }
    }

    fun toggleGeoFenceEnabled(zone: GeoFenceZone, enabled: Boolean) {
        if (zone.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.setGeoFenceEnabled(zone.id, enabled)
            result.fold(
                onSuccess = {
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = if (enabled) "GEOFENCE_ENABLED" else "GEOFENCE_PAUSED",
                        severity = AuditSeverity.INFO,
                        details = "${zone.name} set to enabled=$enabled"
                    )
                    _snackbarEvents.tryEmit(if (enabled) "${zone.name} active" else "${zone.name} paused")
                    if (enabled) evaluateGeoFencesNow(notifyIfClear = false)
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to update zone")
                }
            )
        }
    }

    fun deleteGeoFence(zone: GeoFenceZone) {
        if (zone.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.deleteGeoFence(zone.id)
            result.fold(
                onSuccess = {
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = "GEOFENCE_DELETED",
                        severity = AuditSeverity.WARNING,
                        details = "Removed geo-fence zone ${zone.name}"
                    )
                    _snackbarEvents.tryEmit("Deleted \"${zone.name}\"")
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to delete zone")
                }
            )
        }
    }

    fun evaluateGeoFencesNow(notifyIfClear: Boolean = true) {
        val zones = (geoFencesState.value as? UiState.Success)?.data.orEmpty()
        val devices = (devicesState.value as? UiState.Success)?.data.orEmpty()
        if (devices.isEmpty()) return

        val liveCoords = refreshLocalCoordinates()
        val activeZones = zones.filter { it.enabled }
        if (activeZones.isEmpty()) {
            if (notifyIfClear) _snackbarEvents.tryEmit("No active geo-fence zones to evaluate")
            return
        }

        viewModelScope.launch {
            var breachesTriggered = 0
            devices.filter { it.parsedEnrollment == EnrollmentStatus.ENROLLED }.forEach { device ->
                val override = if (device.id == thisDeviceId) liveCoords else null
                val eval = GeoFenceEvaluator.evaluateDevice(device, activeZones, override)
                val zoneName = eval.matchedZone?.name.orEmpty()

                val statusChanged = eval.status.name != device.geoFenceStatus ||
                    zoneName != device.geoFenceZoneName ||
                    (device.id == thisDeviceId && liveCoords != null)
                if (statusChanged) {
                    repository.updateDeviceGeoFenceStatus(
                        deviceId = device.id,
                        status = eval.status,
                        zoneName = zoneName,
                        lat = eval.lat,
                        lng = eval.lng
                    )
                }

                when (eval.status) {
                    GeoFenceStatus.INSIDE -> {
                        lastBreachedZoneByDevice.remove(device.id)
                    }
                    GeoFenceStatus.BREACHED -> {
                        val zone = eval.matchedZone ?: return@forEach
                        val prevKey = lastBreachedZoneByDevice[device.id]
                        if (prevKey != zone.id) {
                            lastBreachedZoneByDevice[device.id] = zone.id
                            breachesTriggered++
                            val distText = GeoFenceEvaluator.formatDistance(eval.distanceMeters)
                            val alertMsg = "Perimeter breach: ${device.deviceName} is $distText from ${zone.name}"
                            repository.appendAuditLog(
                                deviceId = device.id,
                                action = "GEOFENCE_BREACH",
                                severity = AuditSeverity.CRITICAL,
                                details = "$alertMsg · action=${zone.parsedAction.name}"
                            )
                            when (zone.parsedAction) {
                                GeoFenceAction.ALERT_ONLY -> {
                                    repository.dispatchCommand(
                                        deviceId = device.id,
                                        deviceName = device.deviceName,
                                        type = CommandType.NOTIFY,
                                        payloadMessage = alertMsg.take(240)
                                    )
                                }
                                GeoFenceAction.AUTO_LOCK -> {
                                    repository.dispatchCommand(
                                        deviceId = device.id,
                                        deviceName = device.deviceName,
                                        type = CommandType.LOCK,
                                        payloadMessage = "Auto-locked: exited ${zone.name} ($distText)".take(240)
                                    )
                                }
                                GeoFenceAction.NOTIFY_AND_LOCK -> {
                                    repository.dispatchCommand(
                                        deviceId = device.id,
                                        deviceName = device.deviceName,
                                        type = CommandType.NOTIFY,
                                        payloadMessage = alertMsg.take(240)
                                    )
                                    repository.dispatchCommand(
                                        deviceId = device.id,
                                        deviceName = device.deviceName,
                                        type = CommandType.LOCK,
                                        payloadMessage = "Auto-locked: exited ${zone.name} ($distText)".take(240)
                                    )
                                }
                            }
                        }
                    }
                    GeoFenceStatus.UNKNOWN -> Unit
                }
            }
            if (breachesTriggered > 0) {
                _snackbarEvents.tryEmit("Geo-fence breach detected on $breachesTriggered device(s)")
            } else if (notifyIfClear) {
                _snackbarEvents.tryEmit("Perimeter check complete")
            }
        }
    }

    fun toggleUserRestriction(restrictionKey: String, enabled: Boolean, label: String) {
        val mgr = kioskPolicyManager ?: return
        mgr.setRestriction(restrictionKey, enabled).fold(
            onSuccess = {
                refreshKioskState()
                viewModelScope.launch {
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = if (enabled) "RESTRICTION_ENABLED" else "RESTRICTION_CLEARED",
                        severity = AuditSeverity.WARNING,
                        details = "$label ($restrictionKey) set to $enabled"
                    )
                }
                _snackbarEvents.tryEmit(if (enabled) "$label locked" else "$label unlocked")
            },
            onFailure = { err ->
                refreshKioskState()
                _snackbarEvents.tryEmit(
                    "Device Owner required to enforce $label: ${err.message ?: "not provisioned"}"
                )
            }
        )
    }

    fun saveKioskPolicy(
        targetDeviceId: String,
        targetDeviceName: String,
        kioskModeEnabled: Boolean,
        allowedPackages: Set<String>,
        restrictSettingsChanges: Boolean,
        restrictFactoryReset: Boolean,
        restrictDebugging: Boolean,
        restrictUnknownSources: Boolean
    ) {
        val mgr = kioskPolicyManager
        val isSelf = targetDeviceId == thisDeviceId
        val finalPackages = if (mgr != null) {
            (allowedPackages + mgr.controllerPackage).distinct().take(50)
        } else {
            allowedPackages.distinct().take(50)
        }

        if (isSelf && mgr != null && mgr.isDeviceOwner()) {
            mgr.applyLockTaskPackages(finalPackages.toSet())
            refreshKioskState()
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateKioskPolicy(
                deviceId = targetDeviceId,
                kioskModeEnabled = kioskModeEnabled,
                allowedPackages = finalPackages,
                restrictSettingsChanges = restrictSettingsChanges,
                restrictFactoryReset = restrictFactoryReset,
                restrictDebugging = restrictDebugging,
                restrictUnknownSources = restrictUnknownSources
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val label = targetDeviceName.ifBlank { targetDeviceId }
                    repository.appendAuditLog(
                        deviceId = targetDeviceId,
                        action = "KIOSK_POLICY_SAVED",
                        severity = AuditSeverity.INFO,
                        details = "$label · kiosk=$kioskModeEnabled · ${finalPackages.size} allowed apps · resetLock=$restrictFactoryReset"
                    )
                    _snackbarEvents.tryEmit("Saved ${finalPackages.size} allowed apps for $label")
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to save kiosk policy")
                }
            )
        }
    }

    fun emitNotice(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun toggleCameraDisabled(disabled: Boolean) {
        val result = collector.setCameraDisabled(disabled)
        result.fold(
            onSuccess = {
                refreshLocalCapabilities()
                enrollOrSyncThisDevice(forceEnroll = false)
                viewModelScope.launch {
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = if (disabled) "CAMERA_DISABLED" else "CAMERA_ENABLED",
                        severity = AuditSeverity.WARNING,
                        details = "Updated DevicePolicyManager camera restriction to disabled=$disabled"
                    )
                }
                _snackbarEvents.tryEmit(
                    if (disabled) "Camera disabled by policy" else "Camera access restored"
                )
            },
            onFailure = { err ->
                refreshLocalCapabilities()
                _snackbarEvents.tryEmit(
                    "OS requires Device Owner / Profile Owner for camera toggle: ${err.message ?: "denied"}"
                )
            }
        )
    }

    private fun startForegroundHeartbeat() {
        viewModelScope.launch {
            while (isActive) {
                val interval = _selectedHeartbeatSec.value.coerceIn(15L, 3600L)
                delay(interval * 1000L)
                val thisDevice = (devicesState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.id == thisDeviceId }
                if (thisDevice != null && thisDevice.parsedEnrollment == EnrollmentStatus.ENROLLED) {
                    val base = collector.collect(
                        userId = currentUserId,
                        deviceName = thisDevice.deviceName,
                        enrollmentStatus = thisDevice.parsedEnrollment,
                        policyProfile = thisDevice.parsedPolicy,
                        heartbeatIntervalSec = interval
                    )
                    val snapshot = base.copy(
                        remoteLocked = thisDevice.remoteLocked,
                        certificateFingerprint = thisDevice.certificateFingerprint,
                        certificateStatus = thisDevice.certificateStatus,
                        revocationReason = thisDevice.revocationReason,
                        profileWiped = thisDevice.profileWiped,
                        kioskModeEnabled = thisDevice.kioskModeEnabled,
                        kioskAllowedPackages = thisDevice.kioskAllowedPackages,
                        restrictSettingsChanges = thisDevice.restrictSettingsChanges,
                        restrictFactoryReset = thisDevice.restrictFactoryReset,
                        restrictDebugging = thisDevice.restrictDebugging,
                        restrictUnknownSources = thisDevice.restrictUnknownSources,
                        screenTimeLimitMin = thisDevice.screenTimeLimitMin,
                        dailyScreenTimeMin = if (_localUsage.value.hasUsageAccess) {
                            _localUsage.value.totalMinutes
                        } else {
                            thisDevice.dailyScreenTimeMin
                        },
                        topUsedAppLabel = if (_localUsage.value.hasUsageAccess) {
                            _localUsage.value.topAppLabel
                        } else {
                            thisDevice.topUsedAppLabel
                        },
                        topUsedAppMin = if (_localUsage.value.hasUsageAccess) {
                            _localUsage.value.topAppMinutes
                        } else {
                            thisDevice.topUsedAppMin
                        },
                        lastLat = base.lastLat ?: thisDevice.lastLat,
                        lastLng = base.lastLng ?: thisDevice.lastLng,
                        geoFenceStatus = thisDevice.geoFenceStatus,
                        geoFenceZoneName = thisDevice.geoFenceZoneName
                    )
                    repository.enrollOrSyncDevice(thisDeviceId, snapshot)
                    evaluateGeoFencesNow(notifyIfClear = false)
                }
            }
        }
    }

    fun enrollOrSyncThisDevice(forceEnroll: Boolean = false) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = (devicesState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == thisDeviceId }
            val nextStatus = if (forceEnroll || existing == null) {
                EnrollmentStatus.ENROLLED
            } else {
                existing.parsedEnrollment
            }
            val nextPolicy = if (forceEnroll || existing == null) {
                PolicyProfile.CORPORATE
            } else {
                existing.parsedPolicy
            }
            val certInfo = if (forceEnroll || existing == null) {
                certificateManager.ensureCertificate(thisDeviceId)
            } else {
                val local = certificateManager.getCurrentCertificate(thisDeviceId)
                if (existing.certificateStatus == MdmCertificateManager.STATUS_REVOKED) {
                    local.copy(
                        status = MdmCertificateManager.STATUS_REVOKED,
                        fingerprint = existing.certificateFingerprint
                    )
                } else if (local.status == MdmCertificateManager.STATUS_ACTIVE) {
                    local
                } else if (nextStatus == EnrollmentStatus.ENROLLED) {
                    certificateManager.ensureCertificate(thisDeviceId)
                } else {
                    local
                }
            }
            val snapshot = collector.collect(
                userId = currentUserId,
                deviceName = existing?.deviceName,
                enrollmentStatus = nextStatus,
                policyProfile = nextPolicy,
                heartbeatIntervalSec = existing?.heartbeatIntervalSec ?: _selectedHeartbeatSec.value
            ).copy(
                remoteLocked = if (forceEnroll) false else existing?.remoteLocked ?: false,
                certificateFingerprint = certInfo.fingerprint,
                certificateStatus = certInfo.status,
                revocationReason = if (forceEnroll) "" else existing?.revocationReason.orEmpty(),
                profileWiped = if (forceEnroll) false else existing?.profileWiped ?: false,
                kioskModeEnabled = if (forceEnroll) false else existing?.kioskModeEnabled ?: false,
                kioskAllowedPackages = if (forceEnroll) emptyList() else existing?.kioskAllowedPackages.orEmpty(),
                restrictSettingsChanges = if (forceEnroll) false else existing?.restrictSettingsChanges ?: false,
                restrictFactoryReset = if (forceEnroll) false else existing?.restrictFactoryReset ?: false,
                restrictDebugging = if (forceEnroll) false else existing?.restrictDebugging ?: false,
                restrictUnknownSources = if (forceEnroll) false else existing?.restrictUnknownSources ?: false,
                screenTimeLimitMin = existing?.screenTimeLimitMin ?: 120L,
                dailyScreenTimeMin = if (_localUsage.value.hasUsageAccess) {
                    _localUsage.value.totalMinutes
                } else {
                    existing?.dailyScreenTimeMin ?: 0L
                },
                topUsedAppLabel = if (_localUsage.value.hasUsageAccess) {
                    _localUsage.value.topAppLabel
                } else {
                    existing?.topUsedAppLabel.orEmpty()
                },
                topUsedAppMin = if (_localUsage.value.hasUsageAccess) {
                    _localUsage.value.topAppMinutes
                } else {
                    existing?.topUsedAppMin ?: 0L
                },
                geoFenceStatus = existing?.geoFenceStatus ?: GeoFenceStatus.UNKNOWN.name,
                geoFenceZoneName = existing?.geoFenceZoneName.orEmpty()
            )

            val result = repository.enrollOrSyncDevice(thisDeviceId, snapshot)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val action = if (existing == null || forceEnroll) "DEVICE_ENROLLED" else "TELEMETRY_SYNC"
                    repository.appendAuditLog(
                        deviceId = thisDeviceId,
                        action = action,
                        severity = if (existing == null || forceEnroll) AuditSeverity.SUCCESS else AuditSeverity.INFO,
                        details = "${snapshot.deviceName} · ${snapshot.batteryPercent}% batt · ${snapshot.networkType}"
                    )
                    _snackbarEvents.tryEmit(
                        if (existing == null || forceEnroll) "Device enrolled & synced" else "Telemetry synced"
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Sync failed")
                }
            )
        }
    }

    fun dispatchCommand(
        device: DeviceRecord,
        commandType: CommandType,
        payloadMessage: String,
        armHardwareWipe: Boolean = false
    ) {
        dispatchCommandToDevices(
            devices = listOf(device),
            commandType = commandType,
            payloadMessage = payloadMessage,
            armHardwareWipe = armHardwareWipe
        )
    }

    fun dispatchCommandToDevices(
        devices: List<DeviceRecord>,
        commandType: CommandType,
        payloadMessage: String,
        armHardwareWipe: Boolean = false
    ) {
        if (devices.isEmpty()) return
        val finalPayload = if (commandType == CommandType.FACTORY_WIPE && armHardwareWipe) {
            val base = payloadMessage.trim()
            "${RemoteCommandExecutor.ARMED_WIPE_MARKER} $base".trim().take(240)
        } else {
            payloadMessage.trim().take(240)
        }

        viewModelScope.launch {
            _isBusy.value = true
            var successCount = 0
            devices.forEach { device ->
                val result = repository.dispatchCommand(
                    deviceId = device.id,
                    deviceName = device.deviceName,
                    type = commandType,
                    payloadMessage = finalPayload
                )
                result.fold(
                    onSuccess = {
                        successCount++
                        repository.appendAuditLog(
                            deviceId = device.id,
                            action = "CMD_${commandType.name}",
                            severity = when (commandType) {
                                CommandType.FACTORY_WIPE, CommandType.UNENROLL, CommandType.REVOKE_CERT -> AuditSeverity.CRITICAL
                                CommandType.LOCK, CommandType.REBOOT, CommandType.RING -> AuditSeverity.WARNING
                                CommandType.UNLOCK -> AuditSeverity.SUCCESS
                                else -> AuditSeverity.INFO
                            },
                            details = "Queued ${commandType.name} for ${device.deviceName}"
                        )
                    },
                    onFailure = { err ->
                        _snackbarEvents.tryEmit(err.message ?: "Failed to queue ${commandType.name}")
                    }
                )
            }
            _isBusy.value = false
            if (successCount > 0) {
                val label = if (successCount == 1) devices.first().deviceName else "$successCount devices"
                _snackbarEvents.tryEmit("${commandType.name} dispatched to $label")
            }
        }
    }

    fun authorizeCertificateRevocation(
        device: DeviceRecord,
        reason: String
    ) = authorizeCertificateRevocationBatch(listOf(device), reason)

    fun authorizeCertificateRevocationBatch(
        devices: List<DeviceRecord>,
        reason: String
    ) {
        if (devices.isEmpty()) return
        val cleanReason = reason.trim().ifBlank { "Authorized certificate revocation" }.take(200)
        viewModelScope.launch {
            _isBusy.value = true
            var queued = 0
            var failed = 0
            var lastError: String? = null
            devices.forEach { device ->
                val result = repository.dispatchCommand(
                    deviceId = device.id,
                    deviceName = device.deviceName,
                    type = CommandType.REVOKE_CERT,
                    payloadMessage = cleanReason
                )
                result.fold(
                    onSuccess = {
                        queued++
                        repository.appendAuditLog(
                            deviceId = device.id,
                            action = "CERT_REVOKE_AUTHORIZED",
                            severity = AuditSeverity.CRITICAL,
                            details = "Queued REVOKE_CERT for ${device.deviceName}: $cleanReason"
                        )
                    },
                    onFailure = { err ->
                        failed++
                        lastError = err.message
                    }
                )
            }
            _isBusy.value = false
            val msg = when {
                queued > 0 && failed == 0 && devices.size == 1 ->
                    "Certificate revocation queued for ${devices.first().deviceName}"
                queued > 0 && failed == 0 ->
                    "Certificate revocation queued for $queued devices"
                queued > 0 ->
                    "Queued $queued revocation(s), $failed failed"
                else -> lastError ?: "Failed to queue certificate revocation"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun authorizeUnenrollmentAndProfileWipe(
        device: DeviceRecord,
        reason: String,
        revokeCert: Boolean,
        wipeProfile: Boolean,
        releasePersonal: Boolean
    ) = authorizeUnenrollmentAndProfileWipeBatch(
        devices = listOf(device),
        reason = reason,
        revokeCert = revokeCert,
        wipeProfile = wipeProfile,
        releasePersonal = releasePersonal
    )

    fun authorizeUnenrollmentAndProfileWipeBatch(
        devices: List<DeviceRecord>,
        reason: String,
        revokeCert: Boolean,
        wipeProfile: Boolean,
        releasePersonal: Boolean
    ) {
        if (devices.isEmpty()) return
        val cleanReason = reason.trim().ifBlank { "Authorized server unenrollment" }.take(180)
        val flags = buildList {
            if (revokeCert) add("REVOKE_CERT")
            if (wipeProfile) add("WIPE_PROFILE")
            if (releasePersonal) add("RELEASE_PERSONAL")
        }.joinToString(",")
        val payload = "[$flags] $cleanReason".take(240)

        viewModelScope.launch {
            _isBusy.value = true
            var queued = 0
            var failed = 0
            var lastError: String? = null
            devices.forEach { device ->
                val result = repository.dispatchCommand(
                    deviceId = device.id,
                    deviceName = device.deviceName,
                    type = CommandType.UNENROLL,
                    payloadMessage = payload
                )
                result.fold(
                    onSuccess = {
                        queued++
                        repository.appendAuditLog(
                            deviceId = device.id,
                            action = "UNENROLL_AUTHORIZED",
                            severity = AuditSeverity.CRITICAL,
                            details = "Authorized unenrollment ($flags) for ${device.deviceName}: $cleanReason"
                        )
                    },
                    onFailure = { err ->
                        failed++
                        lastError = err.message
                    }
                )
            }
            _isBusy.value = false
            val msg = when {
                queued > 0 && failed == 0 && devices.size == 1 ->
                    "Unenrollment authorized for ${devices.first().deviceName}"
                queued > 0 && failed == 0 ->
                    "Unenrollment authorized for $queued devices"
                queued > 0 ->
                    "Authorized $queued unenrollment(s), $failed failed"
                else -> lastError ?: "Failed to authorize unenrollment"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    private fun processIncomingCommandsForThisDevice(commands: List<RemoteCommand>) {
        val pendingForMe = commands.filter { cmd ->
            cmd.deviceId == thisDeviceId &&
                cmd.parsedStatus == CommandStatus.PENDING &&
                cmd.id.isNotBlank() &&
                !processedCommandIds.contains(cmd.id)
        }
        pendingForMe.forEach { cmd ->
            processedCommandIds.add(cmd.id)
            viewModelScope.launch {
                val outcome = commandExecutor.execute(
                    type = cmd.parsedType,
                    message = cmd.payloadMessage,
                    onSyncTelemetry = { enrollOrSyncThisDevice(forceEnroll = false) },
                    onLockStateChanged = { locked ->
                        viewModelScope.launch {
                            repository.updateDeviceLockState(thisDeviceId, locked)
                        }
                    },
                    onWipeRequested = { msg ->
                        if (msg.contains(RemoteCommandExecutor.ARMED_WIPE_MARKER)) {
                            _pendingWipePrompt.value = msg.replace(RemoteCommandExecutor.ARMED_WIPE_MARKER, "").trim()
                        } else {
                            viewModelScope.launch {
                                repository.updateDeviceEnrollmentAndPolicy(
                                    deviceId = thisDeviceId,
                                    enrollmentStatus = EnrollmentStatus.RELEASED,
                                    policyProfile = PolicyProfile.PERSONAL
                                )
                                repository.updateDeviceLockState(thisDeviceId, false)
                            }
                        }
                    },
                    onReleasePolicy = {
                        viewModelScope.launch {
                            repository.updateDeviceEnrollmentAndPolicy(
                                deviceId = thisDeviceId,
                                enrollmentStatus = EnrollmentStatus.PERSONAL,
                                policyProfile = PolicyProfile.PERSONAL
                            )
                        }
                    },
                    onRevokeCertificate = { msg ->
                        certificateManager.revokeAndDeleteCertificate(thisDeviceId)
                        viewModelScope.launch {
                            repository.revokeCertificateAndUpdate(
                                deviceId = thisDeviceId,
                                reason = msg.ifBlank { "Authorized certificate revocation" },
                                wipeProfile = false,
                                releasePersonal = false
                            )
                            repository.appendAuditLog(
                                deviceId = thisDeviceId,
                                action = "CERT_KEY_DELETED",
                                severity = AuditSeverity.CRITICAL,
                                details = "AndroidKeyStore key deleted for $thisDeviceId"
                            )
                        }
                    },
                    onUnenroll = { msg, removeAdmin ->
                        val hasFlags = msg.startsWith("[") && msg.contains("]")
                        val flagsPart = if (hasFlags) msg.substringBefore("]").removePrefix("[") else ""
                        val cleanReason = if (hasFlags) msg.substringAfter("]").trim() else msg.trim()
                        val shouldRevokeCert = !hasFlags || flagsPart.contains("REVOKE_CERT")
                        val shouldWipeProfile = !hasFlags || flagsPart.contains("WIPE_PROFILE")
                        val shouldReleasePersonal = !hasFlags || flagsPart.contains("RELEASE_PERSONAL")

                        if (shouldRevokeCert) {
                            certificateManager.revokeAndDeleteCertificate(thisDeviceId)
                        }
                        if (shouldWipeProfile) {
                            runCatching { collector.setCameraDisabled(false) }
                            kioskPolicyManager?.clearAllOwnRestrictions()
                            removeAdmin()
                        }
                        val adminAfter = collector.isAdminActive()
                        _localAdminActive.value = adminAfter
                        _localCompliance.value = collector.collectCompliance()
                        refreshKioskState()

                        viewModelScope.launch {
                            if (shouldRevokeCert) {
                                repository.revokeCertificateAndUpdate(
                                    deviceId = thisDeviceId,
                                    reason = cleanReason.ifBlank { "Server-authorized unenrollment" },
                                    wipeProfile = shouldWipeProfile,
                                    releasePersonal = shouldReleasePersonal,
                                    adminActiveAfter = if (shouldWipeProfile) adminAfter else null
                                )
                            } else {
                                repository.updateDeviceEnrollmentAndPolicy(
                                    deviceId = thisDeviceId,
                                    enrollmentStatus = if (shouldReleasePersonal || shouldWipeProfile) {
                                        EnrollmentStatus.RELEASED
                                    } else {
                                        EnrollmentStatus.PERSONAL
                                    },
                                    policyProfile = PolicyProfile.PERSONAL,
                                    adminActive = adminAfter
                                )
                            }
                            if (shouldWipeProfile) {
                                repository.appendAuditLog(
                                    deviceId = thisDeviceId,
                                    action = "MDM_PROFILE_WIPED",
                                    severity = AuditSeverity.WARNING,
                                    details = "Cleared MDM policies, camera/lock flags, and deactivated Device Admin"
                                )
                            }
                        }
                    }
                )
                repository.completeCommand(cmd.id, outcome.status, outcome.note)
                repository.appendAuditLog(
                    deviceId = thisDeviceId,
                    action = "EXEC_${cmd.commandType}",
                    severity = when (outcome.status) {
                        CommandStatus.EXECUTED -> AuditSeverity.SUCCESS
                        CommandStatus.REQUIRES_ADMIN -> AuditSeverity.WARNING
                        CommandStatus.FAILED -> AuditSeverity.CRITICAL
                        CommandStatus.PENDING -> AuditSeverity.INFO
                    },
                    details = outcome.note
                )
            }
        }
    }

    fun dismissWipePromptSafeRelease() {
        _pendingWipePrompt.value = null
        viewModelScope.launch {
            repository.updateDeviceEnrollmentAndPolicy(
                deviceId = thisDeviceId,
                enrollmentStatus = EnrollmentStatus.RELEASED,
                policyProfile = PolicyProfile.PERSONAL
            )
            repository.updateDeviceLockState(thisDeviceId, false)
            repository.appendAuditLog(
                deviceId = thisDeviceId,
                action = "WIPE_SAFE_RELEASE",
                severity = AuditSeverity.WARNING,
                details = "Wipe converted to safe policy release without erasing device"
            )
            _snackbarEvents.tryEmit("Safe release completed")
        }
    }

    fun confirmExecuteHardwareWipe() {
        _pendingWipePrompt.value = null
        viewModelScope.launch {
            repository.appendAuditLog(
                deviceId = thisDeviceId,
                action = "HARDWARE_WIPE_TRIGGERED",
                severity = AuditSeverity.CRITICAL,
                details = "Executing DevicePolicyManager.wipeData(0)"
            )
            commandExecutor.executeHardwareFactoryWipe().onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Hardware wipe failed")
            }
        }
    }

    fun stopLocatorAlert() {
        commandExecutor.stopLocatorAlert()
    }

    fun updateHeartbeatInterval(intervalSec: Long) {
        _selectedHeartbeatSec.value = intervalSec
        viewModelScope.launch {
            val devices = (devicesState.value as? UiState.Success)?.data ?: return@launch
            if (devices.any { it.id == thisDeviceId }) {
                repository.updateHeartbeatInterval(thisDeviceId, intervalSec)
                _snackbarEvents.tryEmit("Heartbeat updated to ${intervalSec}s")
            }
        }
    }

    fun renameDevice(deviceId: String, newName: String) {
        viewModelScope.launch {
            val result = repository.updateDeviceName(deviceId, newName)
            result.fold(
                onSuccess = {
                    repository.appendAuditLog(
                        deviceId = deviceId,
                        action = "DEVICE_RENAMED",
                        severity = AuditSeverity.INFO,
                        details = "Updated device label to $newName"
                    )
                    _snackbarEvents.tryEmit("Device label saved")
                },
                onFailure = { err -> _snackbarEvents.tryEmit(err.message ?: "Rename failed") }
            )
        }
    }

    fun deleteDeviceRecord(deviceId: String) {
        viewModelScope.launch {
            val result = repository.deleteDevice(deviceId)
            result.fold(
                onSuccess = {
                    repository.appendAuditLog(
                        deviceId = deviceId,
                        action = "DEVICE_REMOVED",
                        severity = AuditSeverity.WARNING,
                        details = "Removed device record from console"
                    )
                    _snackbarEvents.tryEmit("Device removed")
                },
                onFailure = { err -> _snackbarEvents.tryEmit(err.message ?: "Delete failed") }
            )
        }
    }

    fun clearAllAuditLogs(logs: List<AuditLog>) {
        if (logs.isEmpty()) return
        viewModelScope.launch {
            val result = repository.clearAuditLogs(logs.map { it.id }.filter { it.isNotBlank() })
            result.onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to clear logs") }
        }
    }

    fun logReportExport(scopeName: String, formatName: String, deviceCount: Int, delivery: String) {
        viewModelScope.launch {
            repository.appendAuditLog(
                deviceId = thisDeviceId,
                action = "REPORT_EXPORTED",
                severity = AuditSeverity.INFO,
                details = "$delivery $scopeName ($formatName) for $deviceCount device(s)"
            )
        }
    }

    fun logMeshBridgeEvent(action: String, details: String, severity: AuditSeverity = AuditSeverity.INFO) {
        viewModelScope.launch {
            repository.appendAuditLog(
                deviceId = thisDeviceId,
                action = action,
                severity = severity,
                details = details
            )
        }
    }

    fun flushMeshOutboxToCloud(items: List<com.example.mesh.PendingBridgeItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { item ->
                repository.appendAuditLog(
                    deviceId = thisDeviceId,
                    action = item.action,
                    severity = AuditSeverity.SUCCESS,
                    details = "Bridge-synced: ${item.details}"
                )
            }
            _snackbarEvents.tryEmit("Synced ${items.size} offline mesh event(s) to Cloud")
        }
    }

    override fun onCleared() {
        super.onCleared()
        commandExecutor.stopLocatorAlert()
    }

    companion object {
        private const val TAG = "MdmViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
