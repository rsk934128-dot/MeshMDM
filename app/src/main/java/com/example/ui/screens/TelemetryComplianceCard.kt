package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CertificateStatus
import com.example.data.DeviceRecord
import com.example.data.GeoFenceStatus
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryRingGauge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveSecurityComplianceCard(devices: List<DeviceRecord>) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val avgCompliance = if (devices.isNotEmpty()) {
        devices.map { it.complianceScore }.average().toInt().coerceIn(0, 100)
    } else 0
    val compliantCount = devices.count { it.complianceScore >= 75L }
    val attentionCount = devices.count { it.complianceScore < 75L }
    val activeCertsCount = devices.count { it.parsedCertificateStatus == CertificateStatus.ACTIVE }

    val scoreColor = when {
        avgCompliance >= 75 -> mesh.online
        avgCompliance >= 45 -> mesh.warning
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("telemetry_security_compliance_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.securityComplianceSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    label = "$avgCompliance%",
                    containerColor = scoreColor.copy(alpha = 0.16f),
                    contentColor = scoreColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TelemetryRingGauge(
                    progress = avgCompliance / 100f,
                    valueText = "$avgCompliance%",
                    label = strings.complianceShortLabel,
                    accentColor = scoreColor,
                    size = 78.dp,
                    strokeWidth = 7.dp
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComplianceStatTile(
                        label = strings.compliantDevicesLabel,
                        value = "$compliantCount",
                        accent = mesh.online,
                        modifier = Modifier.weight(1f)
                    )
                    ComplianceStatTile(
                        label = strings.attentionNeededLabel,
                        value = "$attentionCount",
                        accent = if (attentionCount > 0) mesh.warning else mesh.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    ComplianceStatTile(
                        label = strings.certsActiveLabel,
                        value = "$activeCertsCount",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                devices.forEach { dev ->
                    val devScore = dev.complianceScore.toInt().coerceIn(0, 100)
                    val devColor = when {
                        devScore >= 75 -> mesh.online
                        devScore >= 45 -> mesh.warning
                        else -> MaterialTheme.colorScheme.error
                    }
                    val encrypted = dev.encryptionStatus == "ACTIVE" ||
                        dev.encryptionStatus == "ACTIVE_PER_USER" ||
                        dev.encryptionStatus == "ACTIVE_DEFAULT_KEY"

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, mesh.borderSubtle.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dev.deviceName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$devScore%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = devColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (devScore / 100f).coerceIn(0f, 1f) },
                                color = devColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    label = if (dev.deviceOwner) "OWNER" else if (dev.adminActive) "ADMIN" else "ADMIN OFF",
                                    containerColor = if (dev.adminActive || dev.deviceOwner) mesh.onlineContainer else MaterialTheme.colorScheme.errorContainer,
                                    contentColor = if (dev.adminActive || dev.deviceOwner) mesh.onOnlineContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                                StatusBadge(
                                    label = if (dev.passwordCompliant) "PWD OK" else "PWD OFF",
                                    containerColor = if (dev.passwordCompliant) mesh.onlineContainer else mesh.warningContainer,
                                    contentColor = if (dev.passwordCompliant) mesh.onOnlineContainer else mesh.onWarningContainer
                                )
                                StatusBadge(
                                    label = if (encrypted) "ENC OK" else "ENC ${dev.encryptionStatus.take(4).uppercase(Locale.getDefault())}",
                                    containerColor = if (encrypted) mesh.onlineContainer else mesh.warningContainer,
                                    contentColor = if (encrypted) mesh.onOnlineContainer else mesh.onWarningContainer
                                )
                                StatusBadge(
                                    label = if (dev.cameraDisabled) "CAM OFF" else "CAM ON",
                                    containerColor = if (dev.cameraDisabled) mesh.warningContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = if (dev.cameraDisabled) mesh.onWarningContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                when (dev.parsedCertificateStatus) {
                                    CertificateStatus.ACTIVE -> StatusBadge(
                                        label = "CERT OK",
                                        containerColor = mesh.onlineContainer,
                                        contentColor = mesh.onOnlineContainer
                                    )
                                    CertificateStatus.REVOKED -> StatusBadge(
                                        label = "CERT REVOKED",
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    CertificateStatus.NONE -> StatusBadge(
                                        label = "NO CERT",
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = mesh.textMuted
                                    )
                                }
                                if (dev.remoteLocked) {
                                    StatusBadge(
                                        label = strings.lockedBadge,
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                if (dev.kioskModeEnabled) {
                                    StatusBadge(
                                        label = "KIOSK",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                when (dev.parsedGeoFenceStatus) {
                                    GeoFenceStatus.BREACHED -> StatusBadge(
                                        label = "GEO BREACH",
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    GeoFenceStatus.INSIDE -> StatusBadge(
                                        label = "GEO OK",
                                        containerColor = mesh.onlineContainer,
                                        contentColor = mesh.onOnlineContainer
                                    )
                                    GeoFenceStatus.UNKNOWN -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplianceStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalMeshColors.current.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
