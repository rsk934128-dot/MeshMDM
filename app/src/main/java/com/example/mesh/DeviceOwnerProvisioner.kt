package com.example.mesh

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import com.example.mdm.MeshDeviceAdminReceiver
import org.json.JSONObject
import java.security.MessageDigest

data class EnterpriseProvisioningBundle(
    val componentName: String,
    val signatureChecksumUrlSafe: String,
    val jsonPayload: String
)

/**
 * Generates official Android Enterprise Device Owner QR provisioning JSON payloads
 * with the running APK's real URL-safe Base64 SHA-256 signing certificate checksum.
 */
object DeviceOwnerProvisioner {

    fun computeApkSignatureChecksumUrlSafe(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return ""
                val sigs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun buildProvisioningBundle(
        context: Context,
        downloadUrl: String,
        wifiSsid: String = "",
        wifiPassword: String = "",
        skipEncryption: Boolean = false,
        leaveSystemAppsEnabled: Boolean = true
    ): EnterpriseProvisioningBundle {
        val component = MeshDeviceAdminReceiver.componentName(context).flattenToString()
        val checksum = computeApkSignatureChecksumUrlSafe(context)
        val obj = JSONObject().apply {
            put("android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME", component)
            put("android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM", checksum)
            if (downloadUrl.isNotBlank()) {
                put("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION", downloadUrl.trim())
            }
            put("android.app.extra.PROVISIONING_SKIP_ENCRYPTION", skipEncryption)
            put("android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED", leaveSystemAppsEnabled)
            if (wifiSsid.isNotBlank()) {
                put("android.app.extra.PROVISIONING_WIFI_SSID", wifiSsid.trim())
                if (wifiPassword.isNotBlank()) {
                    put("android.app.extra.PROVISIONING_WIFI_PASSWORD", wifiPassword)
                    put("android.app.extra.PROVISIONING_WIFI_SECURITY_TYPE", "WPA")
                } else {
                    put("android.app.extra.PROVISIONING_WIFI_SECURITY_TYPE", "NONE")
                }
            }
        }
        return EnterpriseProvisioningBundle(
            componentName = component,
            signatureChecksumUrlSafe = checksum,
            jsonPayload = obj.toString(2)
        )
    }
}
