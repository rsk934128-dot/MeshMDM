package com.example.mesh

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class MeshPacket(
    val packetId: String,
    val senderId: String,
    val senderName: String,
    val packetType: String,
    val hopCount: Int,
    val ttl: Int,
    val viaNodeId: String,
    val timestampMs: Long,
    val ivBase64: String,
    val cipherBase64: String,
    val signatureBase64: String,
    val pubKeyBase64: String
) {
    fun signingPayload(): ByteArray {
        return "$packetId|$senderId|$packetType|$ttl|$timestampMs|$ivBase64|$cipherBase64".toByteArray(Charsets.UTF_8)
    }

    fun toJsonString(): String {
        return JSONObject().apply {
            put("id", packetId)
            put("src", senderId)
            put("name", senderName)
            put("type", packetType)
            put("hop", hopCount)
            put("ttl", ttl)
            put("via", viaNodeId)
            put("ts", timestampMs)
            put("iv", ivBase64)
            put("ct", cipherBase64)
            put("sig", signatureBase64)
            put("pk", pubKeyBase64)
        }.toString()
    }

    companion object {
        fun fromJsonString(raw: String): MeshPacket? = runCatching {
            val obj = JSONObject(raw)
            MeshPacket(
                packetId = obj.getString("id"),
                senderId = obj.getString("src"),
                senderName = obj.optString("name", "Node"),
                packetType = obj.getString("type"),
                hopCount = obj.optInt("hop", 0),
                ttl = obj.optInt("ttl", 3),
                viaNodeId = obj.optString("via", obj.getString("src")),
                timestampMs = obj.optLong("ts", 0L),
                ivBase64 = obj.getString("iv"),
                cipherBase64 = obj.getString("ct"),
                signatureBase64 = obj.getString("sig"),
                pubKeyBase64 = obj.getString("pk")
            )
        }.getOrNull()
    }
}

enum class VerifyStatus {
    VERIFIED_TRUSTED,
    VERIFIED_SELF,
    UNTRUSTED_NODE,
    INVALID_SIGNATURE,
    DECRYPT_FAILED,
    EXPIRED_TTL
}

data class MeshVerificationResult(
    val status: VerifyStatus,
    val decryptedPayload: String? = null,
    val fingerprint: String = ""
)

data class CryptoSelfTestReport(
    val passed: Boolean,
    val encryptDecryptOk: Boolean,
    val signatureOk: Boolean,
    val tamperRejected: Boolean,
    val latencyMs: Long,
    val localFingerprint: String
)

/**
 * Zero-Trust E2EE engine for MeshMDM packets:
 * - AES-256-GCM authenticated encryption using a shared 256-bit mesh session key
 * - ECDSA (SHA256withECDSA) node signatures backed by AndroidKeyStore EC P-256 keys
 */
class MeshCryptoEngine(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun ensureIdentityKey() {
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (!ks.containsAlias(KEY_ALIAS)) {
                val kpg = KeyPairGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_EC,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                )
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .build()
                kpg.initialize(spec)
                kpg.generateKeyPair()
            }
        }
    }

    fun getPublicKeyBase64(): String {
        ensureIdentityKey()
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val cert = ks.getCertificate(KEY_ALIAS) ?: return ""
            Base64.encodeToString(cert.publicKey.encoded, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun getLocalFingerprint(): String {
        val pubB64 = getPublicKeyBase64()
        if (pubB64.isBlank()) return "UNAVAILABLE"
        return fingerprintFromBase64(pubB64)
    }

    fun fingerprintFromBase64(pubKeyBase64: String): String = runCatching {
        val bytes = Base64.decode(pubKeyBase64, Base64.NO_WRAP)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        digest.take(10).joinToString(":") { "%02X".format(it) }
    }.getOrDefault("UNKNOWN")

    fun getOrCreateMeshGroupKeyBase64(): String {
        val existing = prefs.getString(PREF_GROUP_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        return rotateMeshGroupKey()
    }

    fun setMeshGroupKeyBase64(keyBase64: String): Boolean {
        val bytes = runCatching { Base64.decode(keyBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
        if (bytes.size != 32) return false
        prefs.edit().putString(PREF_GROUP_KEY, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
        return true
    }

    fun rotateMeshGroupKey(): String {
        val key = ByteArray(32).also { secureRandom.nextBytes(it) }
        val encoded = Base64.encodeToString(key, Base64.NO_WRAP)
        prefs.edit().putString(PREF_GROUP_KEY, encoded).apply()
        return encoded
    }

    private fun getPrivateKey(): PrivateKey? {
        ensureIdentityKey()
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            ks.getKey(KEY_ALIAS, null) as? PrivateKey
        }.getOrNull()
    }

    private fun getSecretKeySpec(): SecretKeySpec {
        val raw = Base64.decode(getOrCreateMeshGroupKeyBase64(), Base64.NO_WRAP)
        return SecretKeySpec(raw, "AES")
    }

    fun encryptAndSign(
        senderId: String,
        senderName: String,
        packetType: String,
        plaintextPayload: String,
        ttl: Int = 3
    ): MeshPacket? = runCatching {
        val privateKey = getPrivateKey() ?: return null
        val pubKeyB64 = getPublicKeyBase64().takeIf { it.isNotBlank() } ?: return null
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKeySpec(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plaintextPayload.toByteArray(Charsets.UTF_8))

        val packetId = UUID.randomUUID().toString().replace("-", "").take(16)
        val ts = System.currentTimeMillis()
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        val draft = MeshPacket(
            packetId = packetId,
            senderId = senderId,
            senderName = senderName,
            packetType = packetType,
            hopCount = 0,
            ttl = ttl.coerceIn(1, 6),
            viaNodeId = senderId,
            timestampMs = ts,
            ivBase64 = ivB64,
            cipherBase64 = ctB64,
            signatureBase64 = "",
            pubKeyBase64 = pubKeyB64
        )
        val signer = Signature.getInstance(SIGN_ALGORITHM)
        signer.initSign(privateKey)
        signer.update(draft.signingPayload())
        val sigB64 = Base64.encodeToString(signer.sign(), Base64.NO_WRAP)
        draft.copy(signatureBase64 = sigB64)
    }.getOrNull()

    fun verifyAndDecrypt(
        packet: MeshPacket,
        localNodeId: String,
        trustedPublicKeyLookup: (String) -> String?
    ): MeshVerificationResult {
        if (packet.hopCount > packet.ttl) {
            return MeshVerificationResult(VerifyStatus.EXPIRED_TTL)
        }
        val fp = fingerprintFromBase64(packet.pubKeyBase64)
        val isSelf = packet.senderId == localNodeId && packet.pubKeyBase64 == getPublicKeyBase64()
        val expectedPubKeyB64 = if (isSelf) packet.pubKeyBase64 else trustedPublicKeyLookup(packet.senderId)
        if (expectedPubKeyB64 == null || expectedPubKeyB64 != packet.pubKeyBase64) {
            return MeshVerificationResult(VerifyStatus.UNTRUSTED_NODE, fingerprint = fp)
        }
        val sigValid = runCatching {
            val pubBytes = Base64.decode(expectedPubKeyB64, Base64.NO_WRAP)
            val pubKey: PublicKey = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(pubBytes))
            val verifier = Signature.getInstance(SIGN_ALGORITHM)
            verifier.initVerify(pubKey)
            verifier.update(packet.signingPayload())
            verifier.verify(Base64.decode(packet.signatureBase64, Base64.NO_WRAP))
        }.getOrDefault(false)

        if (!sigValid) {
            return MeshVerificationResult(VerifyStatus.INVALID_SIGNATURE, fingerprint = fp)
        }

        val decrypted = runCatching {
            val iv = Base64.decode(packet.ivBase64, Base64.NO_WRAP)
            val ct = Base64.decode(packet.cipherBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getSecretKeySpec(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrNull() ?: return MeshVerificationResult(VerifyStatus.DECRYPT_FAILED, fingerprint = fp)

        return MeshVerificationResult(
            status = if (isSelf) VerifyStatus.VERIFIED_SELF else VerifyStatus.VERIFIED_TRUSTED,
            decryptedPayload = decrypted,
            fingerprint = fp
        )
    }

    fun runSecuritySelfTest(localNodeId: String, localName: String): CryptoSelfTestReport {
        val startNs = System.nanoTime()
        val sample = "{\"probe\":\"zero-trust\",\"node\":\"$localNodeId\"}"
        val packet = encryptAndSign(localNodeId, localName, "E2EE_TEST", sample)
            ?: return CryptoSelfTestReport(false, false, false, false, 0L, getLocalFingerprint())

        val validResult = verifyAndDecrypt(packet, localNodeId) { null }
        val encryptOk = validResult.status == VerifyStatus.VERIFIED_SELF && validResult.decryptedPayload == sample
        val sigOk = encryptOk

        // Flip 1 byte in ciphertext and confirm ECDSA + AES-GCM reject the tampered packet
        val ctBytes = Base64.decode(packet.cipherBase64, Base64.NO_WRAP)
        ctBytes[0] = (ctBytes[0].toInt() xor 0xFF).toByte()
        val tampered = packet.copy(cipherBase64 = Base64.encodeToString(ctBytes, Base64.NO_WRAP))
        val tamperedResult = verifyAndDecrypt(tampered, localNodeId) { null }
        val tamperRejected = tamperedResult.status == VerifyStatus.INVALID_SIGNATURE ||
            tamperedResult.status == VerifyStatus.DECRYPT_FAILED

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return CryptoSelfTestReport(
            passed = encryptOk && sigOk && tamperRejected,
            encryptDecryptOk = encryptOk,
            signatureOk = sigOk,
            tamperRejected = tamperRejected,
            latencyMs = elapsedMs,
            localFingerprint = getLocalFingerprint()
        )
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "meshmdm_zero_trust_ec_v1"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val SIGN_ALGORITHM = "SHA256withECDSA"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "meshmdm_crypto_prefs"
        private const val PREF_GROUP_KEY = "mesh_group_key_b64"
    }
}
