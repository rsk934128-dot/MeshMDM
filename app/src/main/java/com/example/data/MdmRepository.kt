package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MdmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeDevices(userId: String): Flow<List<DeviceRecord>> = flow {
        val path = "users/$userId/devices"
        emitAll(
            db.collection("users").document(userId).collection("devices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DeviceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastSeenAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeCommands(userId: String): Flow<List<RemoteCommand>> = flow {
        val path = "users/$userId/commands"
        emitAll(
            db.collection("users").document(userId).collection("commands")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RemoteCommand::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val path = "users/$userId/audit_logs"
        emitAll(
            db.collection("users").document(userId).collection("audit_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeGeoFences(userId: String): Flow<List<GeoFenceZone>> = flow {
        val path = "users/$userId/geofences"
        emitAll(
            db.collection("users").document(userId).collection("geofences")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GeoFenceZone::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun enrollOrSyncDevice(
        deviceId: String,
        telemetry: DeviceRecord
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            require(deviceId.isNotBlank() && deviceId.matches(ID_REGEX)) {
                "Invalid device identifier"
            }
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "deviceName" to telemetry.deviceName.take(60).ifBlank { "Android Device" },
                    "model" to telemetry.model.take(80).ifBlank { "Unknown" },
                    "manufacturer" to telemetry.manufacturer.take(60).ifBlank { "Unknown" },
                    "osVersion" to telemetry.osVersion.take(40).ifBlank { "Unknown" },
                    "securityPatch" to telemetry.securityPatch.take(40),
                    "sdkInt" to telemetry.sdkInt.coerceIn(1L, 100L),
                    "enrollmentStatus" to telemetry.enrollmentStatus,
                    "adminActive" to telemetry.adminActive,
                    "deviceOwner" to telemetry.deviceOwner,
                    "batteryPercent" to telemetry.batteryPercent.coerceIn(0L, 100L),
                    "batteryCharging" to telemetry.batteryCharging,
                    "batteryTempC" to telemetry.batteryTempC.coerceIn(-20.0, 100.0),
                    "batteryHealth" to telemetry.batteryHealth,
                    "storageTotalMb" to telemetry.storageTotalMb.coerceAtLeast(0L),
                    "storageFreeMb" to telemetry.storageFreeMb.coerceAtLeast(0L),
                    "ramTotalMb" to telemetry.ramTotalMb.coerceAtLeast(0L),
                    "ramFreeMb" to telemetry.ramFreeMb.coerceAtLeast(0L),
                    "networkType" to telemetry.networkType,
                    "localIp" to telemetry.localIp.take(64),
                    "policyProfile" to telemetry.policyProfile,
                    "heartbeatIntervalSec" to telemetry.heartbeatIntervalSec.coerceIn(10L, 3600L),
                    "locationLabel" to telemetry.locationLabel?.take(120),
                    "remoteLocked" to telemetry.remoteLocked,
                    "passwordCompliant" to telemetry.passwordCompliant,
                    "cameraDisabled" to telemetry.cameraDisabled,
                    "encryptionStatus" to telemetry.encryptionStatus,
                    "complianceScore" to telemetry.complianceScore.coerceIn(0L, 100L),
                    "certificateFingerprint" to telemetry.certificateFingerprint.take(128),
                    "certificateStatus" to telemetry.certificateStatus,
                    "revocationReason" to telemetry.revocationReason.take(240),
                    "profileWiped" to telemetry.profileWiped,
                    "kioskModeEnabled" to telemetry.kioskModeEnabled,
                    "kioskAllowedPackages" to telemetry.kioskAllowedPackages.take(50),
                    "restrictSettingsChanges" to telemetry.restrictSettingsChanges,
                    "restrictFactoryReset" to telemetry.restrictFactoryReset,
                    "restrictDebugging" to telemetry.restrictDebugging,
                    "restrictUnknownSources" to telemetry.restrictUnknownSources,
                    "screenTimeLimitMin" to telemetry.screenTimeLimitMin.coerceIn(0L, 1440L),
                    "dailyScreenTimeMin" to telemetry.dailyScreenTimeMin.coerceIn(0L, 14400L),
                    "topUsedAppLabel" to telemetry.topUsedAppLabel.take(80),
                    "topUsedAppMin" to telemetry.topUsedAppMin.coerceIn(0L, 14400L),
                    "lastLat" to telemetry.lastLat?.coerceIn(-90.0, 90.0),
                    "lastLng" to telemetry.lastLng?.coerceIn(-180.0, 180.0),
                    "geoFenceStatus" to telemetry.geoFenceStatus,
                    "geoFenceZoneName" to telemetry.geoFenceZoneName.take(60),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "deviceName" to telemetry.deviceName.take(60).ifBlank { "Android Device" },
                    "model" to telemetry.model.take(80).ifBlank { "Unknown" },
                    "manufacturer" to telemetry.manufacturer.take(60).ifBlank { "Unknown" },
                    "osVersion" to telemetry.osVersion.take(40).ifBlank { "Unknown" },
                    "securityPatch" to telemetry.securityPatch.take(40),
                    "sdkInt" to telemetry.sdkInt.coerceIn(1L, 100L),
                    "enrollmentStatus" to telemetry.enrollmentStatus,
                    "adminActive" to telemetry.adminActive,
                    "deviceOwner" to telemetry.deviceOwner,
                    "batteryPercent" to telemetry.batteryPercent.coerceIn(0L, 100L),
                    "batteryCharging" to telemetry.batteryCharging,
                    "batteryTempC" to telemetry.batteryTempC.coerceIn(-20.0, 100.0),
                    "batteryHealth" to telemetry.batteryHealth,
                    "storageTotalMb" to telemetry.storageTotalMb.coerceAtLeast(0L),
                    "storageFreeMb" to telemetry.storageFreeMb.coerceAtLeast(0L),
                    "ramTotalMb" to telemetry.ramTotalMb.coerceAtLeast(0L),
                    "ramFreeMb" to telemetry.ramFreeMb.coerceAtLeast(0L),
                    "networkType" to telemetry.networkType,
                    "localIp" to telemetry.localIp.take(64),
                    "policyProfile" to telemetry.policyProfile,
                    "heartbeatIntervalSec" to telemetry.heartbeatIntervalSec.coerceIn(10L, 3600L),
                    "locationLabel" to telemetry.locationLabel?.take(120),
                    "remoteLocked" to telemetry.remoteLocked,
                    "passwordCompliant" to telemetry.passwordCompliant,
                    "cameraDisabled" to telemetry.cameraDisabled,
                    "encryptionStatus" to telemetry.encryptionStatus,
                    "complianceScore" to telemetry.complianceScore.coerceIn(0L, 100L),
                    "certificateFingerprint" to telemetry.certificateFingerprint.take(128),
                    "certificateStatus" to telemetry.certificateStatus,
                    "revocationReason" to telemetry.revocationReason.take(240),
                    "profileWiped" to telemetry.profileWiped,
                    "kioskModeEnabled" to telemetry.kioskModeEnabled,
                    "kioskAllowedPackages" to telemetry.kioskAllowedPackages.take(50),
                    "restrictSettingsChanges" to telemetry.restrictSettingsChanges,
                    "restrictFactoryReset" to telemetry.restrictFactoryReset,
                    "restrictDebugging" to telemetry.restrictDebugging,
                    "restrictUnknownSources" to telemetry.restrictUnknownSources,
                    "screenTimeLimitMin" to telemetry.screenTimeLimitMin.coerceIn(0L, 1440L),
                    "dailyScreenTimeMin" to telemetry.dailyScreenTimeMin.coerceIn(0L, 14400L),
                    "topUsedAppLabel" to telemetry.topUsedAppLabel.take(80),
                    "topUsedAppMin" to telemetry.topUsedAppMin.coerceIn(0L, 14400L),
                    "lastLat" to telemetry.lastLat?.coerceIn(-90.0, 90.0),
                    "lastLng" to telemetry.lastLng?.coerceIn(-180.0, 180.0),
                    "geoFenceStatus" to telemetry.geoFenceStatus,
                    "geoFenceZoneName" to telemetry.geoFenceZoneName.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceEnrollmentAndPolicy(
        deviceId: String,
        enrollmentStatus: EnrollmentStatus,
        policyProfile: PolicyProfile,
        adminActive: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any?>(
                "enrollmentStatus" to enrollmentStatus.name,
                "policyProfile" to policyProfile.name,
                "adminActive" to adminActive,
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeenAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun revokeCertificateAndUpdate(
        deviceId: String,
        reason: String,
        wipeProfile: Boolean,
        releasePersonal: Boolean,
        adminActiveAfter: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any?>(
                "certificateStatus" to CertificateStatus.REVOKED.name,
                "revocationReason" to reason.trim().take(240),
                "revokedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeenAt" to FieldValue.serverTimestamp()
            )
            if (wipeProfile) {
                updates["profileWiped"] = true
                updates["remoteLocked"] = false
                updates["cameraDisabled"] = false
                updates["kioskModeEnabled"] = false
                updates["kioskAllowedPackages"] = emptyList<String>()
                updates["restrictSettingsChanges"] = false
                updates["restrictFactoryReset"] = false
                updates["restrictDebugging"] = false
                updates["restrictUnknownSources"] = false
                updates["policyProfile"] = PolicyProfile.PERSONAL.name
                if (adminActiveAfter != null) {
                    updates["adminActive"] = adminActiveAfter
                }
            }
            if (releasePersonal || wipeProfile) {
                updates["enrollmentStatus"] = EnrollmentStatus.RELEASED.name
                updates["policyProfile"] = PolicyProfile.PERSONAL.name
            }
            docRef.update(updates.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateKioskPolicy(
        deviceId: String,
        kioskModeEnabled: Boolean,
        allowedPackages: List<String>,
        restrictSettingsChanges: Boolean,
        restrictFactoryReset: Boolean,
        restrictDebugging: Boolean,
        restrictUnknownSources: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "kioskModeEnabled" to kioskModeEnabled,
                    "kioskAllowedPackages" to allowedPackages.distinct().take(50),
                    "restrictSettingsChanges" to restrictSettingsChanges,
                    "restrictFactoryReset" to restrictFactoryReset,
                    "restrictDebugging" to restrictDebugging,
                    "restrictUnknownSources" to restrictUnknownSources,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateScreenTimeLimit(
        deviceId: String,
        limitMin: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "screenTimeLimitMin" to limitMin.coerceIn(0L, 1440L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncUsageSummary(
        deviceId: String,
        dailyScreenTimeMin: Long,
        topUsedAppLabel: String,
        topUsedAppMin: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "dailyScreenTimeMin" to dailyScreenTimeMin.coerceIn(0L, 14400L),
                    "topUsedAppLabel" to topUsedAppLabel.take(80),
                    "topUsedAppMin" to topUsedAppMin.coerceIn(0L, 14400L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveGeoFence(zone: GeoFenceZone): Result<String> {
        val isCreate = zone.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/geofences"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("geofences")
            val docRef = if (isCreate) col.document() else col.document(zone.id)
            docPath = docRef.path
            val cleanName = zone.name.trim().take(60).ifBlank { "Authorized Zone" }
            val cleanLat = zone.centerLat.coerceIn(-90.0, 90.0)
            val cleanLng = zone.centerLng.coerceIn(-180.0, 180.0)
            val cleanRadius = zone.radiusMeters.coerceIn(50L, 50000L)
            val cleanTargets = zone.targetDeviceIds.distinct().take(50)
            if (isCreate) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "centerLat" to cleanLat,
                        "centerLng" to cleanLng,
                        "radiusMeters" to cleanRadius,
                        "enabled" to zone.enabled,
                        "actionOnExit" to zone.parsedAction.name,
                        "targetDeviceIds" to cleanTargets,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "centerLat" to cleanLat,
                        "centerLng" to cleanLng,
                        "radiusMeters" to cleanRadius,
                        "enabled" to zone.enabled,
                        "actionOnExit" to zone.parsedAction.name,
                        "targetDeviceIds" to cleanTargets,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setGeoFenceEnabled(zoneId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/geofences/$zoneId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("geofences").document(zoneId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGeoFence(zoneId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/geofences/$zoneId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("geofences").document(zoneId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceGeoFenceStatus(
        deviceId: String,
        status: GeoFenceStatus,
        zoneName: String,
        lat: Double? = null,
        lng: Double? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any?>(
                "geoFenceStatus" to status.name,
                "geoFenceZoneName" to zoneName.take(60),
                "lastGeoCheckAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeenAt" to FieldValue.serverTimestamp()
            )
            if (lat != null && lng != null) {
                updates["lastLat"] = lat.coerceIn(-90.0, 90.0)
                updates["lastLng"] = lng.coerceIn(-180.0, 180.0)
            }
            docRef.update(updates.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceLockState(
        deviceId: String,
        remoteLocked: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "remoteLocked" to remoteLocked,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceName(deviceId: String, newName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val clean = newName.trim().take(60)
            require(clean.isNotEmpty()) { "Device name cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "deviceName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHeartbeatInterval(deviceId: String, intervalSec: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "heartbeatIntervalSec" to intervalSec.coerceIn(10L, 3600L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("devices").document(deviceId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun dispatchCommand(
        deviceId: String,
        deviceName: String,
        type: CommandType,
        payloadMessage: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/commands"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("commands").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "deviceId" to deviceId,
                "deviceName" to deviceName.take(60).ifBlank { "Device" },
                "commandType" to type.name,
                "payloadMessage" to payloadMessage.trim().take(240),
                "status" to CommandStatus.PENDING.name,
                "resultNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeCommand(
        commandId: String,
        status: CommandStatus,
        resultNote: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/commands/$commandId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("commands").document(commandId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "resultNote" to resultNote.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendAuditLog(
        deviceId: String,
        action: String,
        severity: AuditSeverity,
        details: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/audit_logs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("audit_logs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "deviceId" to deviceId.take(128),
                "action" to action.take(80).ifBlank { "EVENT" },
                "severity" to severity.name,
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAuditLogs(logIds: List<String>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val batch = db.batch()
            logIds.take(400).forEach { id ->
                batch.delete(db.collection("users").document(uid).collection("audit_logs").document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/audit_logs")
            Result.failure(e)
        }
    }

    companion object {
        private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }
}
