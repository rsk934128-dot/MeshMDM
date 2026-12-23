package com.example.auth

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppSigningFingerprints(
    val sha1: String,
    val sha256: String,
    val packageName: String
)

object AppSignatureHelper {
    private const val EXPECTED_AI_STUDIO_DEBUG_SHA1 =
        "74:59:56:8F:B7:50:3C:CC:22:E1:4E:E2:AC:79:9A:D7:66:87:DE:9E"

    fun readSigningFingerprints(context: Context): AppSigningFingerprints? {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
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
            } ?: return null

            AppSigningFingerprints(
                sha1 = digestHex(certBytes, "SHA-1"),
                sha256 = digestHex(certBytes, "SHA-256"),
                packageName = pkg
            )
        }.getOrNull()
    }

    fun matchesExpectedDebugKey(sha1: String?): Boolean {
        if (sha1.isNullOrBlank()) return false
        return sha1.equals(EXPECTED_AI_STUDIO_DEBUG_SHA1, ignoreCase = true)
    }

    private fun digestHex(bytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        return digest.joinToString(":") { b -> "%02X".format(b) }
    }
}
