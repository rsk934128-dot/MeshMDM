package com.example.mesh

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class TrustedPeer(
    val nodeId: String,
    val deviceName: String,
    val publicKeyBase64: String,
    val fingerprint: String,
    val pairedAtMs: Long,
    val lastIp: String = "",
    val lastHopCount: Int = 1
)

/**
 * Manages cryptographically paired Trusted Peer nodes and generates/verifies
 * short-lived Zero-Trust pairing tokens for QR / offline handshake.
 */
class TrustedPeerStore(
    context: Context,
    private val crypto: MeshCryptoEngine
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun listPeers(): List<TrustedPeer> {
        val raw = prefs.getString(PREF_PEERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TrustedPeer(
                            nodeId = o.getString("nodeId"),
                            deviceName = o.optString("deviceName", "Mesh Node"),
                            publicKeyBase64 = o.getString("pubKey"),
                            fingerprint = o.optString("fp", ""),
                            pairedAtMs = o.optLong("pairedAt", 0L),
                            lastIp = o.optString("lastIp", ""),
                            lastHopCount = o.optInt("lastHop", 1)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getPublicKeyFor(nodeId: String): String? =
        listPeers().firstOrNull { it.nodeId == nodeId }?.publicKeyBase64

    fun upsertPeer(peer: TrustedPeer) {
        val current = listPeers().filterNot { it.nodeId == peer.nodeId }.toMutableList()
        current.add(0, peer)
        persist(current)
    }

    fun removePeer(nodeId: String) {
        persist(listPeers().filterNot { it.nodeId == nodeId })
    }

    fun generatePairingToken(localNodeId: String, localDeviceName: String): String {
        val expiresAt = System.currentTimeMillis() + TOKEN_TTL_MS
        val payload = JSONObject().apply {
            put("v", 1)
            put("nodeId", localNodeId)
            put("name", localDeviceName)
            put("pk", crypto.getPublicKeyBase64())
            put("fp", crypto.getLocalFingerprint())
            put("gk", crypto.getOrCreateMeshGroupKeyBase64())
            put("exp", expiresAt)
        }.toString()
        return "$TOKEN_PREFIX$payload"
    }

    fun importPairingToken(rawToken: String, adoptGroupKey: Boolean = true): Result<TrustedPeer> = runCatching {
        val trimmed = rawToken.trim()
        require(trimmed.startsWith(TOKEN_PREFIX)) {
            "Invalid pairing token prefix. Scan or paste a MESHMDM-PAIR-v1 token."
        }
        val json = JSONObject(trimmed.removePrefix(TOKEN_PREFIX))
        val nodeId = json.getString("nodeId")
        val name = json.optString("name", "Mesh Node").take(60)
        val pubKey = json.getString("pk")
        val groupKey = json.optString("gk", "")
        val exp = json.optLong("exp", 0L)
        require(pubKey.isNotBlank()) { "Pairing token missing EC public key" }
        require(exp == 0L || System.currentTimeMillis() <= exp) { "Pairing token has expired" }

        val computedFp = crypto.fingerprintFromBase64(pubKey)
        val claimedFp = json.optString("fp", computedFp)
        require(claimedFp.equals(computedFp, ignoreCase = true)) {
            "Fingerprint verification failed — possible tampering"
        }

        if (adoptGroupKey && groupKey.isNotBlank()) {
            crypto.setMeshGroupKeyBase64(groupKey)
        }

        val peer = TrustedPeer(
            nodeId = nodeId,
            deviceName = name,
            publicKeyBase64 = pubKey,
            fingerprint = computedFp,
            pairedAtMs = System.currentTimeMillis()
        )
        upsertPeer(peer)
        peer
    }

    private fun persist(peers: List<TrustedPeer>) {
        val arr = JSONArray()
        peers.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("nodeId", p.nodeId)
                    put("deviceName", p.deviceName)
                    put("pubKey", p.publicKeyBase64)
                    put("fp", p.fingerprint)
                    put("pairedAt", p.pairedAtMs)
                    put("lastIp", p.lastIp)
                    put("lastHop", p.lastHopCount)
                }
            )
        }
        prefs.edit().putString(PREF_PEERS, arr.toString()).apply()
    }

    companion object {
        const val TOKEN_PREFIX = "MESHMDM-PAIR-v1:"
        private const val TOKEN_TTL_MS = 10 * 60 * 1000L
        private const val PREFS_NAME = "meshmdm_trusted_peers"
        private const val PREF_PEERS = "peers_json"
    }
}
