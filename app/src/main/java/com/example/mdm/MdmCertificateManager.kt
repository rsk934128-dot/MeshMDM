package com.example.mdm

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest

data class DeviceCertificateInfo(
    val alias: String,
    val status: String,
    val fingerprint: String
)

/**
 * Manages a real hardware/OS-backed EC identity key in AndroidKeyStore per managed device ID.
 * During authorized server unenrollment or certificate revocation, the key entry is deleted
 * from AndroidKeyStore and reported as REVOKED to Firestore.
 */
class MdmCertificateManager {

    private fun aliasFor(deviceId: String): String {
        val safe = deviceId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)
        return "meshmdm_cert_${safe.ifBlank { "default" }}"
    }

    fun getCurrentCertificate(deviceId: String): DeviceCertificateInfo {
        val alias = aliasFor(deviceId)
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (!ks.containsAlias(alias)) {
                DeviceCertificateInfo(alias = alias, status = STATUS_NONE, fingerprint = "")
            } else {
                val cert = ks.getCertificate(alias)
                val encoded = cert?.publicKey?.encoded
                if (encoded == null) {
                    DeviceCertificateInfo(alias = alias, status = STATUS_NONE, fingerprint = "")
                } else {
                    DeviceCertificateInfo(
                        alias = alias,
                        status = STATUS_ACTIVE,
                        fingerprint = formatSha256Fingerprint(encoded)
                    )
                }
            }
        }.getOrDefault(DeviceCertificateInfo(alias = alias, status = STATUS_NONE, fingerprint = ""))
    }

    fun ensureCertificate(deviceId: String): DeviceCertificateInfo {
        val existing = getCurrentCertificate(deviceId)
        if (existing.status == STATUS_ACTIVE && existing.fingerprint.isNotBlank()) {
            return existing
        }
        val alias = aliasFor(deviceId)
        return runCatching {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC,
                KEYSTORE_PROVIDER
            )
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
            kpg.initialize(spec)
            val kp = kpg.generateKeyPair()
            DeviceCertificateInfo(
                alias = alias,
                status = STATUS_ACTIVE,
                fingerprint = formatSha256Fingerprint(kp.public.encoded)
            )
        }.getOrDefault(
            DeviceCertificateInfo(alias = alias, status = STATUS_NONE, fingerprint = "")
        )
    }

    fun revokeAndDeleteCertificate(deviceId: String): Boolean {
        val alias = aliasFor(deviceId)
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun formatSha256Fingerprint(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.take(12).joinToString(":") { "%02X".format(it) }
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_REVOKED = "REVOKED"
        const val STATUS_NONE = "NONE"
    }
}
