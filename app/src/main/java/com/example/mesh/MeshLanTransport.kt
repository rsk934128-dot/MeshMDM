package com.example.mesh

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID

data class MeshPeerSighting(
    val nodeId: String,
    val deviceName: String,
    val ip: String,
    val hopCount: Int,
    val viaNodeId: String,
    val isTrusted: Boolean,
    val isGateway: Boolean,
    val lastSeenMs: Long
)

data class MeshPacketLogEntry(
    val id: String,
    val packetType: String,
    val senderName: String,
    val direction: String, // TX, RX, RELAY, DROP
    val status: String,
    val hopCount: Int,
    val timestampMs: Long
)

data class PendingBridgeItem(
    val id: String,
    val action: String,
    val details: String,
    val createdAtMs: Long
)

data class MeshRuntimeState(
    val relayActive: Boolean = false,
    val gatewayOnline: Boolean = false,
    val verifiedPackets: Int = 0,
    val relayedPackets: Int = 0,
    val droppedPackets: Int = 0,
    val lastBroadcastMs: Long = 0L,
    val sightings: List<MeshPeerSighting> = emptyList(),
    val packetLogs: List<MeshPacketLogEntry> = emptyList(),
    val pendingOutbox: List<PendingBridgeItem> = emptyList(),
    val lastError: String? = null
)

/**
 * Hybrid Cloud-to-Mesh LAN transport:
 * - Sends/receives AES-256-GCM encrypted, ECDSA-signed MeshPackets over Wi-Fi LAN UDP (port 47891)
 * - Relays verified packets across multi-hop nodes while dropping untrusted or tampered packets
 * - Buffers offline events in a persistent Outbox queue until real internet (NET_CAPABILITY_VALIDATED) returns
 */
class MeshLanTransport(
    context: Context,
    private val crypto: MeshCryptoEngine,
    private val peerStore: TrustedPeerStore,
    private val localNodeId: String,
    private val localDeviceName: String
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seenPacketIds = LinkedHashSet<String>()

    private var listenerJob: Job? = null
    private var beaconJob: Job? = null
    private var socket: DatagramSocket? = null

    private val _state = MutableStateFlow(
        MeshRuntimeState(
            gatewayOnline = isInternetValidated(),
            pendingOutbox = loadOutbox()
        )
    )
    val state: StateFlow<MeshRuntimeState> = _state.asStateFlow()

    fun refreshGatewayStatus(): Boolean {
        val online = isInternetValidated()
        _state.update { it.copy(gatewayOnline = online) }
        return online
    }

    fun isInternetValidated(): Boolean = runCatching {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    fun startRelay() {
        if (_state.value.relayActive) return
        _state.update { it.copy(relayActive = true, lastError = null, gatewayOnline = isInternetValidated()) }
        listenerJob = scope.launch { runUdpListener() }
        beaconJob = scope.launch {
            while (isActive && _state.value.relayActive) {
                refreshGatewayStatus()
                broadcastSignedPacket(
                    packetType = "BEACON",
                    payload = JSONObject().apply {
                        put("gw", isInternetValidated())
                        put("ts", System.currentTimeMillis())
                    }.toString()
                )
                delay(BEACON_INTERVAL_MS)
            }
        }
    }

    fun stopRelay() {
        _state.update { it.copy(relayActive = false) }
        beaconJob?.cancel()
        beaconJob = null
        listenerJob?.cancel()
        listenerJob = null
        runCatching { socket?.close() }
        socket = null
    }

    fun broadcastSignedPacketAsync(
        packetType: String,
        payload: String,
        ttl: Int = 3,
        onResult: (Boolean) -> Unit = {}
    ) {
        scope.launch(Dispatchers.IO) {
            val ok = broadcastSignedPacket(packetType, payload, ttl)
            launch(Dispatchers.Main) { onResult(ok) }
        }
    }

    fun broadcastSignedPacket(packetType: String, payload: String, ttl: Int = 3): Boolean {
        val packet = crypto.encryptAndSign(localNodeId, localDeviceName, packetType, payload, ttl)
            ?: run {
                _state.update { it.copy(lastError = "Unable to encrypt mesh packet") }
                return false
            }
        markSeen(packet.packetId)
        val raw = packet.toJsonString().toByteArray(Charsets.UTF_8)
        val sent = sendUdpBroadcast(raw)
        if (sent) {
            _state.update {
                it.copy(
                    lastBroadcastMs = System.currentTimeMillis(),
                    verifiedPackets = it.verifiedPackets + 1,
                    packetLogs = (listOf(
                        MeshPacketLogEntry(
                            id = packet.packetId,
                            packetType = packetType,
                            senderName = localDeviceName,
                            direction = "TX",
                            status = "E2EE OK",
                            hopCount = 0,
                            timestampMs = System.currentTimeMillis()
                        )
                    ) + it.packetLogs).take(MAX_LOGS)
                )
            }
        } else {
            // Queue locally when LAN broadcast is unavailable so the Hybrid Bridge flushes it later
            enqueueOutbox(action = "MESH_$packetType", details = "Offline-staged E2EE packet (${packet.packetId.take(8)})")
        }
        return sent
    }

    fun enqueueOutbox(action: String, details: String) {
        val item = PendingBridgeItem(
            id = UUID.randomUUID().toString().take(12),
            action = action,
            details = details,
            createdAtMs = System.currentTimeMillis()
        )
        val updated = (listOf(item) + _state.value.pendingOutbox).take(50)
        saveOutbox(updated)
        _state.update { it.copy(pendingOutbox = updated) }
    }

    fun drainOutboxForCloudFlush(): List<PendingBridgeItem> {
        val snapshot = _state.value.pendingOutbox
        if (snapshot.isNotEmpty()) {
            saveOutbox(emptyList())
            _state.update { it.copy(pendingOutbox = emptyList()) }
        }
        return snapshot
    }

    private fun runUdpListener() {
        var udp: DatagramSocket? = null
        try {
            udp = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                soTimeout = 1500
                bind(InetSocketAddress(MESH_PORT))
            }
            socket = udp
            val buf = ByteArray(8192)
            while (listenerJob?.isActive == true && _state.value.relayActive) {
                val dp = DatagramPacket(buf, buf.size)
                try {
                    udp.receive(dp)
                } catch (_: java.net.SocketTimeoutException) {
                    continue
                }
                val text = String(dp.data, dp.offset, dp.length, Charsets.UTF_8)
                val senderIp = dp.address?.hostAddress.orEmpty()
                handleIncomingPacket(text, senderIp)
            }
        } catch (e: Exception) {
            if (_state.value.relayActive) {
                Log.w(TAG, "UDP mesh listener error: ${e.message}")
                _state.update { it.copy(lastError = e.localizedMessage ?: "LAN UDP unavailable") }
            }
        } finally {
            runCatching { udp?.close() }
        }
    }

    private fun handleIncomingPacket(raw: String, senderIp: String) {
        val packet = MeshPacket.fromJsonString(raw) ?: return
        if (packet.senderId == localNodeId) return
        if (!markSeen(packet.packetId)) return

        val verification = crypto.verifyAndDecrypt(packet, localNodeId) { nodeId ->
            peerStore.getPublicKeyFor(nodeId)
        }
        val now = System.currentTimeMillis()
        when (verification.status) {
            VerifyStatus.VERIFIED_TRUSTED -> {
                val isGw = runCatching {
                    JSONObject(verification.decryptedPayload.orEmpty()).optBoolean("gw", false)
                }.getOrDefault(false)
                val sighting = MeshPeerSighting(
                    nodeId = packet.senderId,
                    deviceName = packet.senderName,
                    ip = senderIp,
                    hopCount = packet.hopCount + 1,
                    viaNodeId = packet.viaNodeId,
                    isTrusted = true,
                    isGateway = isGw,
                    lastSeenMs = now
                )
                _state.update { st ->
                    val merged = (listOf(sighting) + st.sightings.filterNot { it.nodeId == packet.senderId })
                        .take(20)
                    st.copy(
                        verifiedPackets = st.verifiedPackets + 1,
                        sightings = merged,
                        packetLogs = (listOf(
                            MeshPacketLogEntry(
                                id = packet.packetId,
                                packetType = packet.packetType,
                                senderName = packet.senderName,
                                direction = "RX",
                                status = "VERIFIED",
                                hopCount = packet.hopCount + 1,
                                timestampMs = now
                            )
                        ) + st.packetLogs).take(MAX_LOGS)
                    )
                }
                // Multi-hop relay if TTL allows
                if (packet.hopCount + 1 < packet.ttl) {
                    val forwarded = packet.copy(
                        hopCount = packet.hopCount + 1,
                        viaNodeId = localNodeId
                    )
                    if (sendUdpBroadcast(forwarded.toJsonString().toByteArray(Charsets.UTF_8))) {
                        _state.update { st ->
                            st.copy(
                                relayedPackets = st.relayedPackets + 1,
                                packetLogs = (listOf(
                                    MeshPacketLogEntry(
                                        id = "${packet.packetId}_r",
                                        packetType = packet.packetType,
                                        senderName = packet.senderName,
                                        direction = "RELAY",
                                        status = "HOP ${forwarded.hopCount}",
                                        hopCount = forwarded.hopCount,
                                        timestampMs = now
                                    )
                                ) + st.packetLogs).take(MAX_LOGS)
                            )
                        }
                    }
                }
            }
            else -> {
                // Zero-Trust enforcement: drop untrusted / tampered / expired packets immediately
                val sighting = MeshPeerSighting(
                    nodeId = packet.senderId,
                    deviceName = packet.senderName,
                    ip = senderIp,
                    hopCount = packet.hopCount + 1,
                    viaNodeId = packet.viaNodeId,
                    isTrusted = false,
                    isGateway = false,
                    lastSeenMs = now
                )
                _state.update { st ->
                    val merged = (listOf(sighting) + st.sightings.filterNot { it.nodeId == packet.senderId })
                        .take(20)
                    st.copy(
                        droppedPackets = st.droppedPackets + 1,
                        sightings = merged,
                        packetLogs = (listOf(
                            MeshPacketLogEntry(
                                id = packet.packetId,
                                packetType = packet.packetType,
                                senderName = packet.senderName,
                                direction = "DROP",
                                status = verification.status.name,
                                hopCount = packet.hopCount + 1,
                                timestampMs = now
                            )
                        ) + st.packetLogs).take(MAX_LOGS)
                    )
                }
            }
        }
    }

    private fun sendUdpBroadcast(payload: ByteArray): Boolean = runCatching {
        val tx = DatagramSocket().apply { broadcast = true }
        tx.use {
            val addr = InetAddress.getByName("255.255.255.255")
            it.send(DatagramPacket(payload, payload.size, addr, MESH_PORT))
        }
        true
    }.getOrDefault(false)

    private fun markSeen(packetId: String): Boolean = synchronized(seenPacketIds) {
        if (!seenPacketIds.add(packetId)) return false
        if (seenPacketIds.size > 128) {
            val first = seenPacketIds.firstOrNull()
            if (first != null) seenPacketIds.remove(first)
        }
        true
    }

    private fun loadOutbox(): List<PendingBridgeItem> {
        val raw = prefs.getString(PREF_OUTBOX, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PendingBridgeItem(
                            id = o.getString("id"),
                            action = o.getString("action"),
                            details = o.optString("details", ""),
                            createdAtMs = o.optLong("ts", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveOutbox(items: List<PendingBridgeItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("action", item.action)
                    put("details", item.details)
                    put("ts", item.createdAtMs)
                }
            )
        }
        prefs.edit().putString(PREF_OUTBOX, arr.toString()).apply()
    }

    companion object {
        private const val TAG = "MeshLanTransport"
        const val MESH_PORT = 47891
        private const val BEACON_INTERVAL_MS = 12_000L
        private const val MAX_LOGS = 25
        private const val PREFS_NAME = "meshmdm_bridge_outbox"
        private const val PREF_OUTBOX = "pending_items_json"
    }
}
