package com.example.mdm

import android.Manifest
import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.NetworkType
import com.example.data.PolicyProfile
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.util.Locale

data class LocalComplianceSnapshot(
    val adminActive: Boolean,
    val deviceOwner: Boolean,
    val passwordCompliant: Boolean,
    val cameraDisabled: Boolean,
    val encryptionStatus: String,
    val complianceScore: Long
)

class DeviceTelemetryCollector(context: Context) {
    private val appContext = context.applicationContext

    fun getStableDeviceId(): String {
        val raw = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val seed = "${Build.MANUFACTURER}-${Build.MODEL}-${raw.ifBlank { "mesh-agent" }}"
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return "dev_$hash"
    }

    fun isAdminActive(): Boolean = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
        dpm?.isAdminActive(MeshDeviceAdminReceiver.componentName(appContext)) == true
    }.getOrDefault(false)

    fun isDeviceOwner(): Boolean = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
        dpm?.isDeviceOwnerApp(appContext.packageName) == true
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    fun isPasswordCompliant(): Boolean {
        val km = appContext.getSystemService(KeyguardManager::class.java)
        val secureLockscreen = runCatching { km?.isDeviceSecure == true }.getOrDefault(false)
        if (!isAdminActive()) return secureLockscreen
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
        val adminPasswordOk = runCatching { dpm?.isActivePasswordSufficient == true }.getOrNull()
        return adminPasswordOk ?: secureLockscreen
    }

    fun isCameraDisabled(): Boolean = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
        val component = MeshDeviceAdminReceiver.componentName(appContext)
        if (dpm != null && dpm.isAdminActive(component)) {
            dpm.getCameraDisabled(component)
        } else {
            false
        }
    }.getOrDefault(false)

    fun setCameraDisabled(disabled: Boolean): Result<Unit> = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
            ?: error("DevicePolicyManager unavailable")
        val component = MeshDeviceAdminReceiver.componentName(appContext)
        check(dpm.isAdminActive(component)) { "Activate Device Admin first" }
        dpm.setCameraDisabled(component, disabled)
    }

    fun getEncryptionStatus(): String = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java) ?: return "UNKNOWN"
        when (dpm.storageEncryptionStatus) {
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE -> "ACTIVE"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> "ACTIVE_PER_USER"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY -> "ACTIVE_DEFAULT_KEY"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVATING -> "ACTIVATING"
            DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE -> "INACTIVE"
            DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED -> "UNSUPPORTED"
            else -> "UNKNOWN"
        }
    }.getOrDefault("UNKNOWN")

    fun collectCompliance(): LocalComplianceSnapshot {
        val admin = isAdminActive()
        val owner = isDeviceOwner()
        val passwordOk = isPasswordCompliant()
        val cameraOff = isCameraDisabled()
        val encryption = getEncryptionStatus()
        val encrypted = encryption == "ACTIVE" || encryption == "ACTIVE_PER_USER" || encryption == "ACTIVE_DEFAULT_KEY"
        var score = 0L
        if (admin) score += 30L
        if (passwordOk) score += 35L
        if (encrypted) score += 35L
        return LocalComplianceSnapshot(
            adminActive = admin,
            deviceOwner = owner,
            passwordCompliant = passwordOk,
            cameraDisabled = cameraOff,
            encryptionStatus = encryption,
            complianceScore = score.coerceIn(0L, 100L)
        )
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    fun collect(
        userId: String,
        deviceName: String? = null,
        enrollmentStatus: EnrollmentStatus = EnrollmentStatus.ENROLLED,
        policyProfile: PolicyProfile = PolicyProfile.STANDARD,
        heartbeatIntervalSec: Long = 60L,
        includeLocation: Boolean = true
    ): DeviceRecord {
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) {
            ((level * 100L) / scale).coerceIn(0L, 100L)
        } else 0L
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = (tempTenths / 10.0).coerceIn(-20.0, 100.0)
        val healthCode = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val batteryHealth = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "GOOD"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "OVERHEAT"
            BatteryManager.BATTERY_HEALTH_DEAD -> "DEAD"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "OVER_VOLTAGE"
            BatteryManager.BATTERY_HEALTH_COLD -> "COLD"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "UNSPECIFIED_FAILURE"
            else -> "UNKNOWN"
        }

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotalMb = statFs?.let { (it.totalBytes / (1024L * 1024L)).coerceAtLeast(0L) } ?: 0L
        val storageFreeMb = statFs?.let { (it.availableBytes / (1024L * 1024L)).coerceAtLeast(0L) } ?: 0L

        val am = appContext.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val ramTotalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)
        val ramFreeMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)

        val networkType = detectNetworkType()
        val localIp = detectLocalIpv4()
        val coords = if (includeLocation && hasLocationPermission()) {
            readLastKnownCoordinates()
        } else null
        val locationLabel = coords?.let { (lat, lng) ->
            String.format(Locale.US, "%.4f, %.4f", lat, lng)
        }
        val compliance = collectCompliance()

        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            .ifBlank { "Android" }
        val model = Build.MODEL.orEmpty().ifBlank { "Device" }
        val resolvedName = deviceName?.takeIf { it.isNotBlank() } ?: "$manufacturer $model".take(60)
        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } else ""

        return DeviceRecord(
            id = getStableDeviceId(),
            userId = userId,
            deviceName = resolvedName.take(60),
            model = model.take(80),
            manufacturer = manufacturer.take(60),
            osVersion = (Build.VERSION.RELEASE ?: "Unknown").take(40),
            securityPatch = securityPatch.take(40),
            sdkInt = Build.VERSION.SDK_INT.toLong(),
            enrollmentStatus = enrollmentStatus.name,
            adminActive = compliance.adminActive,
            deviceOwner = compliance.deviceOwner,
            batteryPercent = batteryPercent,
            batteryCharging = isCharging,
            batteryTempC = tempC,
            batteryHealth = batteryHealth,
            storageTotalMb = storageTotalMb,
            storageFreeMb = storageFreeMb,
            ramTotalMb = ramTotalMb,
            ramFreeMb = ramFreeMb,
            networkType = networkType.name,
            localIp = localIp.take(64),
            policyProfile = policyProfile.name,
            heartbeatIntervalSec = heartbeatIntervalSec.coerceIn(10L, 3600L),
            locationLabel = locationLabel,
            lastLat = coords?.first,
            lastLng = coords?.second,
            passwordCompliant = compliance.passwordCompliant,
            cameraDisabled = compliance.cameraDisabled,
            encryptionStatus = compliance.encryptionStatus,
            complianceScore = compliance.complianceScore
        )
    }

    private fun detectNetworkType(): NetworkType = runCatching {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return NetworkType.OFFLINE
        val network = cm.activeNetwork ?: return NetworkType.OFFLINE
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkType.OFFLINE
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET
            else -> NetworkType.OFFLINE
        }
    }.getOrDefault(NetworkType.OFFLINE)

    private fun detectLocalIpv4(): String = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return ""
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            for (addr in intf.inetAddresses) {
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    return addr.hostAddress.orEmpty()
                }
            }
        }
        ""
    }.getOrDefault("")

    fun readLastKnownCoordinates(): Pair<Double, Double>? = runCatching {
        if (!hasLocationPermission()) return null
        val lm = appContext.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        val loc = providers.firstNotNullOfOrNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        } ?: return null
        loc.latitude to loc.longitude
    }.getOrNull()
}
