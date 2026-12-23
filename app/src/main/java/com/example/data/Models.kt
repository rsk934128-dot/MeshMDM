package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EnrollmentStatus { ENROLLED, PERSONAL, RELEASED }
enum class PolicyProfile { CORPORATE, STANDARD, PERSONAL }
enum class NetworkType { WIFI, CELLULAR, ETHERNET, OFFLINE }
enum class CommandType {
    SYNC_TELEMETRY,
    NOTIFY,
    RING,
    LOCK,
    UNLOCK,
    REBOOT,
    FACTORY_WIPE,
    RELEASE_POLICY,
    REVOKE_CERT,
    UNENROLL
}
enum class CertificateStatus { ACTIVE, REVOKED, NONE }
enum class CommandStatus { PENDING, EXECUTED, FAILED, REQUIRES_ADMIN }
enum class AuditSeverity { INFO, SUCCESS, WARNING, CRITICAL }
enum class GeoFenceAction { ALERT_ONLY, AUTO_LOCK, NOTIFY_AND_LOCK }
enum class GeoFenceStatus { INSIDE, BREACHED, UNKNOWN }

inline fun <reified T : Enum<T>> safeEnum(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback

@Keep
@IgnoreExtraProperties
data class DeviceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val model: String = "",
    val manufacturer: String = "",
    val osVersion: String = "",
    val securityPatch: String = "",
    val sdkInt: Long = 0L,
    val enrollmentStatus: String = EnrollmentStatus.ENROLLED.name,
    val adminActive: Boolean = false,
    val deviceOwner: Boolean = false,
    val batteryPercent: Long = 0L,
    val batteryCharging: Boolean = false,
    val batteryTempC: Double = 0.0,
    val batteryHealth: String = "GOOD",
    val storageTotalMb: Long = 0L,
    val storageFreeMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val ramFreeMb: Long = 0L,
    val networkType: String = NetworkType.OFFLINE.name,
    val localIp: String = "",
    val policyProfile: String = PolicyProfile.STANDARD.name,
    val heartbeatIntervalSec: Long = 60L,
    val locationLabel: String? = null,
    val remoteLocked: Boolean = false,
    val passwordCompliant: Boolean = false,
    val cameraDisabled: Boolean = false,
    val encryptionStatus: String = "UNKNOWN",
    val complianceScore: Long = 0L,
    val certificateFingerprint: String = "",
    val certificateStatus: String = CertificateStatus.NONE.name,
    val revocationReason: String = "",
    val profileWiped: Boolean = false,
    val revokedAt: Timestamp? = null,
    val kioskModeEnabled: Boolean = false,
    val kioskAllowedPackages: List<String> = emptyList(),
    val restrictSettingsChanges: Boolean = false,
    val restrictFactoryReset: Boolean = false,
    val restrictDebugging: Boolean = false,
    val restrictUnknownSources: Boolean = false,
    val screenTimeLimitMin: Long = 120L,
    val dailyScreenTimeMin: Long = 0L,
    val topUsedAppLabel: String = "",
    val topUsedAppMin: Long = 0L,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val geoFenceStatus: String = GeoFenceStatus.UNKNOWN.name,
    val geoFenceZoneName: String = "",
    @ServerTimestamp val lastGeoCheckAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
) {
    val parsedEnrollment: EnrollmentStatus
        get() = safeEnum(enrollmentStatus, EnrollmentStatus.ENROLLED)

    val parsedPolicy: PolicyProfile
        get() = safeEnum(policyProfile, PolicyProfile.STANDARD)

    val parsedNetwork: NetworkType
        get() = safeEnum(networkType, NetworkType.OFFLINE)

    val parsedCertificateStatus: CertificateStatus
        get() = safeEnum(certificateStatus, CertificateStatus.NONE)

    val parsedGeoFenceStatus: GeoFenceStatus
        get() = safeEnum(geoFenceStatus, GeoFenceStatus.UNKNOWN)

    val storageUsedPercent: Float
        get() = if (storageTotalMb > 0L) {
            ((storageTotalMb - storageFreeMb).coerceAtLeast(0L).toFloat() / storageTotalMb.toFloat())
                .coerceIn(0f, 1f)
        } else 0f

    val ramUsedPercent: Float
        get() = if (ramTotalMb > 0L) {
            ((ramTotalMb - ramFreeMb).coerceAtLeast(0L).toFloat() / ramTotalMb.toFloat())
                .coerceIn(0f, 1f)
        } else 0f
}

@Keep
@IgnoreExtraProperties
data class RemoteCommand(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val commandType: String = CommandType.SYNC_TELEMETRY.name,
    val payloadMessage: String = "",
    val status: String = CommandStatus.PENDING.name,
    val resultNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: CommandType
        get() = safeEnum(commandType, CommandType.SYNC_TELEMETRY)

    val parsedStatus: CommandStatus
        get() = safeEnum(status, CommandStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceId: String = "",
    val action: String = "",
    val severity: String = AuditSeverity.INFO.name,
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedSeverity: AuditSeverity
        get() = safeEnum(severity, AuditSeverity.INFO)
}

@Keep
@IgnoreExtraProperties
data class GeoFenceZone(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val centerLat: Double = 0.0,
    val centerLng: Double = 0.0,
    val radiusMeters: Long = 250L,
    val enabled: Boolean = true,
    val actionOnExit: String = GeoFenceAction.ALERT_ONLY.name,
    val targetDeviceIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAction: GeoFenceAction
        get() = safeEnum(actionOnExit, GeoFenceAction.ALERT_ONLY)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
