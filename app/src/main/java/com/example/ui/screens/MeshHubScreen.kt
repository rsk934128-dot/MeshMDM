package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceRecord
import com.example.data.NetworkType
import com.example.mesh.CryptoSelfTestReport
import com.example.mesh.MeshPacketLogEntry
import com.example.mesh.MeshRuntimeState
import com.example.mesh.QrCodeRenderer
import com.example.mesh.TrustedPeer
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class TopologyNodeUi(
    val id: String,
    val label: String,
    val ip: String,
    val hopCount: Int,
    val isCloud: Boolean,
    val isThisDevice: Boolean,
    val isGateway: Boolean,
    val isTrusted: Boolean,
    val viaId: String,
    val subtitle: String,
    val pos: Offset
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeshHubContent(
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    localFingerprint: String,
    meshState: MeshRuntimeState,
    trustedPeers: List<TrustedPeer>,
    selfTestReport: CryptoSelfTestReport?,
    pairingToken: String,
    onToggleRelay: (Boolean) -> Unit,
    onRunSelfTest: () -> Unit,
    onRotateMeshKey: () -> Unit,
    onImportPairingToken: (String) -> Result<TrustedPeer>,
    onRevokePeer: (String) -> Unit,
    onBroadcastBeacon: () -> Unit,
    onFlushOutbox: () -> Unit,
    onNotice: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var showPairingQr by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var pairingFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val pairingQrBitmap = remember(pairingToken, showPairingQr) {
        if (showPairingQr) QrCodeRenderer.renderQr(pairingToken, 512) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Hero Zero-Trust Mesh Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                1.dp,
                if (meshState.relayActive) mesh.online.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ),
            color = mesh.surfaceDeep,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                mesh.surfaceDeep,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(
                                label = if (meshState.gatewayOnline) strings.meshGatewayOnline else strings.meshGatewayOffline,
                                containerColor = if (meshState.gatewayOnline) mesh.onlineContainer else mesh.warningContainer,
                                contentColor = if (meshState.gatewayOnline) mesh.onOnlineContainer else mesh.onWarningContainer,
                                dotColor = if (meshState.gatewayOnline) mesh.online else mesh.warning
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.meshHeroTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.meshHeroSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = meshState.relayActive,
                            onCheckedChange = onToggleRelay,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = mesh.online
                            ),
                            modifier = Modifier.testTag("mesh_relay_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MeshMiniKpi(trustedPeers.size.toString(), strings.meshKpiTrusted, mesh.online, Modifier.weight(1f))
                        MeshMiniKpi(meshState.relayedPackets.toString(), strings.meshKpiRelayed, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        MeshMiniKpi(meshState.pendingOutbox.size.toString(), strings.meshKpiOutbox, if (meshState.pendingOutbox.isNotEmpty()) mesh.warning else mesh.textMuted, Modifier.weight(1f))
                        MeshMiniKpi(meshState.droppedPackets.toString(), strings.meshKpiDropped, if (meshState.droppedPackets > 0) MaterialTheme.colorScheme.error else mesh.textMuted, Modifier.weight(1f))
                    }
                }
            }
        }

        // Interactive Visual Mesh Topology Map
        MeshTopologyMapCard(
            devices = devices,
            thisDeviceId = thisDeviceId,
            meshState = meshState,
            trustedPeers = trustedPeers,
            selectedNodeId = selectedNodeId,
            onSelectNode = { selectedNodeId = it }
        )

        // Zero-Trust E2EE Crypto Engine Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.EnhancedEncryption, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.meshE2eeTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(strings.meshE2eeBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = mesh.surfaceDeep,
                    border = BorderStroke(1.dp, mesh.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EC P-256 FINGERPRINT", style = MaterialTheme.typography.labelSmall, color = mesh.textMuted)
                            Text(
                                text = localFingerprint,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(localFingerprint))
                                onNotice(strings.copiedSnackbar)
                            },
                            modifier = Modifier.testTag("copy_mesh_fp_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, strings.copyFingerprintDesc, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (selfTestReport != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selfTestReport.passed) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (selfTestReport.passed) "${strings.meshSelfTestPassed} (${selfTestReport.latencyMs}ms)" else strings.meshSelfTestFailed,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selfTestReport.passed) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "AES-256-GCM: ${if (selfTestReport.encryptDecryptOk) "OK" else "FAIL"} · ECDSA: ${if (selfTestReport.signatureOk) "OK" else "FAIL"} · Tamper Block: ${if (selfTestReport.tamperRejected) "OK" else "FAIL"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (selfTestReport.passed) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRunSelfTest,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mesh_self_test_button")
                    ) {
                        Icon(Icons.Outlined.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.meshRunSelfTest, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRotateMeshKey,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mesh_rotate_key_button")
                    ) {
                        Icon(Icons.Outlined.Key, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.meshRotateKey, maxLines = 1)
                    }
                }
            }
        }

        // Trusted Peer Handshake & Pairing Card (Real QR Code!)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(mesh.onlineContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.QrCode2, null, tint = mesh.online, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.meshPairingTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(strings.meshPairingBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showPairingQr = !showPairingQr },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mesh_toggle_qr_button")
                    ) {
                        Icon(Icons.Outlined.QrCode2, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.meshGenerateQr, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(pairingToken))
                            onNotice(strings.copiedSnackbar)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mesh_copy_token_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, pairingToken)
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, strings.meshPairingTitle)) }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mesh_share_token_button")
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                    }
                }

                AnimatedVisibility(visible = showPairingQr && pairingQrBitmap != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, mesh.borderSubtle),
                            modifier = Modifier.size(204.dp)
                        ) {
                            pairingQrBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = strings.meshPairingTitle,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                )
                            }
                        }
                        Text(
                            text = "MESHMDM-PAIR-v1 · 10m TTL",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = mesh.textMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        pairingFeedback = null
                    },
                    placeholder = { Text(strings.meshImportTokenHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mesh_token_input")
                )

                Button(
                    onClick = {
                        onImportPairingToken(tokenInput).fold(
                            onSuccess = { peer ->
                                tokenInput = ""
                                pairingFeedback = true to "Paired: ${peer.deviceName} (${peer.fingerprint.take(11)}…)"
                            },
                            onFailure = { err ->
                                pairingFeedback = false to (err.message ?: "Invalid pairing token")
                            }
                        )
                    },
                    enabled = tokenInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mesh_pair_node_button")
                ) {
                    Icon(Icons.Outlined.VerifiedUser, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.meshPairNodeButton)
                }

                pairingFeedback?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) mesh.online else MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider(color = mesh.borderSubtle)
                Text(strings.meshTrustedPeersTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                if (trustedPeers.isEmpty()) {
                    Text(strings.meshNoTrustedPeers, style = MaterialTheme.typography.bodySmall, color = mesh.textMuted)
                } else {
                    trustedPeers.forEach { peer ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = mesh.surfaceDeep,
                            border = BorderStroke(1.dp, mesh.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.deviceName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "${peer.fingerprint} · ${peer.nodeId.take(12)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRevokePeer(peer.nodeId) },
                                    modifier = Modifier.testTag("revoke_peer_${peer.nodeId}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, strings.meshRevokePeer, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hybrid Cloud-to-Mesh Bridge & Live Packet Feed
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (meshState.gatewayOnline) mesh.onlineContainer else mesh.warningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (meshState.gatewayOnline) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = if (meshState.gatewayOnline) mesh.online else mesh.warning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.meshBridgeTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(strings.meshBridgeBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onBroadcastBeacon,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mesh_broadcast_button")
                    ) {
                        Icon(Icons.Outlined.Radar, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.meshSendBeaconButton, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onFlushOutbox,
                        enabled = meshState.pendingOutbox.isNotEmpty() && meshState.gatewayOnline,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mesh_flush_outbox_button")
                    ) {
                        Icon(Icons.Outlined.CloudUpload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.meshFlushOutboxButton} (${meshState.pendingOutbox.size})", maxLines = 1)
                    }
                }

                HorizontalDivider(color = mesh.borderSubtle)
                Text(strings.meshPacketLogTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                if (meshState.packetLogs.isEmpty()) {
                    Text(strings.meshNoPacketsYet, style = MaterialTheme.typography.bodySmall, color = mesh.textMuted)
                } else {
                    meshState.packetLogs.take(6).forEach { log ->
                        MeshPacketRow(log)
                    }
                }
            }
        }
    }
}

@Composable
private fun MeshTopologyMapCard(
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    meshState: MeshRuntimeState,
    trustedPeers: List<TrustedPeer>,
    selectedNodeId: String?,
    onSelectNode: (String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val surfaceDeep = mesh.surfaceDeep
    val borderColor = mesh.borderSubtle

    val pulseTransition = rememberInfiniteTransition(label = "mesh_pulse")
    val packetT by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "packet_t"
    )

    val trustedIds = remember(trustedPeers) { trustedPeers.map { it.nodeId }.toSet() }

    val nodes = remember(devices, meshState.sightings, meshState.gatewayOnline, thisDeviceId, trustedIds, strings.meshCloudCoreLabel) {
        val list = mutableListOf<TopologyNodeUi>()
        // Cloud Core sits at top center (normalized 0..1 coordinates)
        list.add(
            TopologyNodeUi(
                id = "cloud_core",
                label = strings.meshCloudCoreLabel,
                ip = if (meshState.gatewayOnline) "Firestore Live" else "Offline Hold",
                hopCount = 0,
                isCloud = true,
                isThisDevice = false,
                isGateway = meshState.gatewayOnline,
                isTrusted = true,
                viaId = "",
                subtitle = if (meshState.gatewayOnline) "Synced · Encrypted" else "Buffering in Outbox",
                pos = Offset(0.5f, 0.16f)
            )
        )

        val mergedMap = linkedMapOf<String, TopologyNodeUi>()
        devices.forEach { d ->
            val isGw = d.parsedNetwork == NetworkType.WIFI || d.parsedNetwork == NetworkType.ETHERNET || d.parsedNetwork == NetworkType.CELLULAR
            val isSelf = d.id == thisDeviceId
            mergedMap[d.id] = TopologyNodeUi(
                id = d.id,
                label = d.deviceName.ifBlank { d.model }.take(14),
                ip = d.localIp.ifBlank { d.networkType },
                hopCount = if (isGw) 1 else 2,
                isCloud = false,
                isThisDevice = isSelf,
                isGateway = isGw,
                isTrusted = isSelf || trustedIds.contains(d.id) || d.certificateStatus == "ACTIVE",
                viaId = if (isGw) "cloud_core" else thisDeviceId,
                subtitle = "Batt ${d.batteryPercent}% · ${d.networkType}",
                pos = Offset(0.5f, 0.5f)
            )
        }
        meshState.sightings.forEach { s ->
            if (!mergedMap.containsKey(s.nodeId)) {
                mergedMap[s.nodeId] = TopologyNodeUi(
                    id = s.nodeId,
                    label = s.deviceName.take(14),
                    ip = s.ip.ifBlank { "LAN UDP" },
                    hopCount = s.hopCount.coerceAtLeast(1),
                    isCloud = false,
                    isThisDevice = false,
                    isGateway = s.isGateway,
                    isTrusted = s.isTrusted,
                    viaId = if (s.viaNodeId.isNotBlank() && s.viaNodeId != s.nodeId) s.viaNodeId else thisDeviceId,
                    subtitle = "LAN Peer · Hop ${s.hopCount}",
                    pos = Offset(0.5f, 0.78f)
                )
            }
        }
        val placed = mergedMap.values.toList()
        val count = placed.size.coerceAtLeast(1)
        placed.forEachIndexed { idx, node ->
            val angle = if (count == 1) PI / 2.0 else (PI * 0.18) + (idx.toDouble() / (count - 1).coerceAtLeast(1)) * (PI * 0.64)
            val radiusX = if (node.hopCount <= 1) 0.32f else 0.40f
            val radiusY = if (node.hopCount <= 1) 0.34f else 0.56f
            val cx = 0.5f + (cos(angle).toFloat() * radiusX)
            val cy = (0.28f + sin(angle).toFloat() * radiusY).coerceIn(0.46f, 0.86f)
            list.add(node.copy(pos = Offset(if (count == 1) 0.5f else cx.coerceIn(0.14f, 0.86f), cy)))
        }
        list
    }

    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Hub, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(strings.meshTopologyTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                StatusBadge(
                    label = "${(nodes.size - 1).coerceAtLeast(0)} NODES",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    dotColor = MaterialTheme.colorScheme.primary
                )
            }
            Text(strings.meshTopologyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(surfaceDeep)
                    .pointerInput(nodes) {
                        detectTapGestures { tap ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val hit = nodes.minByOrNull { n ->
                                hypot(n.pos.x * w - tap.x, n.pos.y * h - tap.y)
                            }
                            if (hit != null && hypot(hit.pos.x * w - tap.x, hit.pos.y * h - tap.y) < 52f) {
                                onSelectNode(hit.id)
                            } else {
                                onSelectNode(null)
                            }
                        }
                    }
                    .testTag("mesh_topology_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Concentric radar rings centered on Cloud Bridge
                    val origin = Offset(w * 0.5f, h * 0.16f)
                    listOf(0.28f, 0.52f, 0.76f).forEach { r ->
                        drawCircle(
                            color = borderColor.copy(alpha = 0.55f),
                            radius = h * r,
                            center = origin,
                            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                        )
                    }

                    val nodeLookup = nodes.associateBy { it.id }
                    // Draw relay links + animated packet pulses
                    nodes.filter { !it.isCloud }.forEach { node ->
                        val target = nodeLookup[node.viaId] ?: nodeLookup["cloud_core"] ?: return@forEach
                        val p1 = Offset(target.pos.x * w, target.pos.y * h)
                        val p2 = Offset(node.pos.x * w, node.pos.y * h)
                        val linkColor = when {
                            !node.isTrusted -> errorColor
                            node.isGateway -> mesh.online
                            else -> primaryColor
                        }
                        drawLine(
                            color = linkColor.copy(alpha = 0.5f),
                            start = p1,
                            end = p2,
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = if (node.hopCount > 1) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                        )
                        val pulsePos = Offset(
                            p1.x + (p2.x - p1.x) * packetT,
                            p1.y + (p2.y - p1.y) * packetT
                        )
                        if (meshState.relayActive || meshState.gatewayOnline) {
                            drawCircle(color = linkColor, radius = 4.dp.toPx(), center = pulsePos)
                        }
                    }

                    // Draw nodes
                    nodes.forEach { node ->
                        val c = Offset(node.pos.x * w, node.pos.y * h)
                        val isSelected = node.id == selectedNodeId
                        val fill = when {
                            node.isCloud && meshState.gatewayOnline -> primaryColor
                            node.isCloud -> mesh.warning
                            !node.isTrusted -> errorColor
                            node.isThisDevice -> mesh.online
                            node.isGateway -> primaryColor
                            else -> mesh.warning
                        }
                        if (isSelected || node.isThisDevice) {
                            drawCircle(
                                color = fill.copy(alpha = 0.25f),
                                radius = (if (isSelected) 26.dp else 22.dp).toPx(),
                                center = c
                            )
                        }
                        drawCircle(color = fill, radius = (if (node.isCloud) 16.dp else 13.dp).toPx(), center = c)
                        drawCircle(
                            color = surfaceDeep,
                            radius = (if (node.isCloud) 11.dp else 8.dp).toPx(),
                            center = c
                        )
                        drawCircle(color = fill, radius = 4.dp.toPx(), center = c)
                    }
                }

                // Compact node labels positioned gently
                nodes.forEach { node ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                    ) {
                        // Rendered cleanly below in the legend/inspector strip to avoid overlapping text
                    }
                }
            }

            // Legend + Node pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                nodes.forEach { node ->
                    val dot = when {
                        node.isCloud && meshState.gatewayOnline -> MaterialTheme.colorScheme.primary
                        node.isCloud -> mesh.warning
                        !node.isTrusted -> MaterialTheme.colorScheme.error
                        node.isThisDevice -> mesh.online
                        node.isGateway -> MaterialTheme.colorScheme.primary
                        else -> mesh.warning
                    }
                    Surface(
                        onClick = { onSelectNode(node.id) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (node.id == selectedNodeId) MaterialTheme.colorScheme.primaryContainer else mesh.surfaceDeep,
                        border = BorderStroke(1.dp, if (node.id == selectedNodeId) dot else mesh.borderSubtle),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(dot))
                            Text(
                                text = "${node.label}${if (!node.isCloud) " · H${node.hopCount}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedNode != null) {
                selectedNode?.let { n ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mesh.surfaceDeep,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(n.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                StatusBadge(
                                    label = if (n.isTrusted) "E2EE TRUSTED" else "UNTRUSTED",
                                    containerColor = if (n.isTrusted) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                                    contentColor = if (n.isTrusted) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    dotColor = if (n.isTrusted) mesh.online else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = "${n.ip} · ${n.subtitle} · Hop ${n.hopCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeshMiniKpi(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MeshPacketRow(entry: MeshPacketLogEntry) {
    val mesh = LocalMeshColors.current
    val badgeColor = when (entry.direction) {
        "DROP" -> MaterialTheme.colorScheme.error
        "RELAY" -> mesh.warning
        "RX" -> mesh.online
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.16f)) {
            Text(
                text = entry.direction,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${entry.packetType} · ${entry.senderName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.status} · Hop ${entry.hopCount}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = mesh.textMuted
            )
        }
    }
}
