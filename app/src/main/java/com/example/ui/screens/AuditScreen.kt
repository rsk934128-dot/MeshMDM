package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.AuditSeverity
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMeshColors

@Composable
fun AuditScreen(
    auditLogsState: UiState<List<AuditLog>>,
    onClearLogs: (List<AuditLog>) -> Unit
) {
    val strings = LocalAppStrings.current
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.auditTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedTab == 0 && logs.isNotEmpty()) {
                    TextButton(
                        onClick = { onClearLogs(logs) },
                        modifier = Modifier.testTag("clear_logs_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.clearLogs)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text(strings.tabLogs) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text(strings.tabGuide) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        if (selectedTab == 0) {
            when (auditLogsState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item {
                    ErrorStatePanel(message = auditLogsState.message, onRetry = {})
                }
                is UiState.Success -> {
                    if (logs.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.History,
                                title = strings.noLogsTitle,
                                body = strings.noLogsBody
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            AuditLogRow(log)
                        }
                    }
                }
            }
        } else {
            item {
                GuideCard(
                    icon = Icons.Outlined.CloudSync,
                    title = strings.guideSection1Title,
                    body = strings.guideSection1Body
                )
            }
            item {
                GuideCard(
                    icon = Icons.Outlined.PhonelinkSetup,
                    title = strings.guideSection2Title,
                    body = strings.guideSection2Body
                )
            }
            item {
                GuideCard(
                    icon = Icons.Outlined.Shield,
                    title = strings.guideSection3Title,
                    body = strings.guideSection3Body
                )
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = LocalMeshColors.current.warningContainer,
                    border = BorderStroke(1.dp, LocalMeshColors.current.warning.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = LocalMeshColors.current.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.guideSafetyTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = LocalMeshColors.current.onWarningContainer
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.guideSafetyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalMeshColors.current.onWarningContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogRow(log: AuditLog) {
    val mesh = LocalMeshColors.current
    val (bg, fg, dot) = when (log.parsedSeverity) {
        AuditSeverity.SUCCESS -> Triple(mesh.onlineContainer, mesh.onOnlineContainer, mesh.online)
        AuditSeverity.WARNING -> Triple(mesh.warningContainer, mesh.onWarningContainer, mesh.warning)
        AuditSeverity.CRITICAL -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error
        )
        AuditSeverity.INFO -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, mesh.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = log.action,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusBadge(label = log.severity, containerColor = bg, contentColor = fg, dotColor = dot)
            }
            if (log.details.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = log.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatTimestampShort(log.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = mesh.textMuted
            )
        }
    }
}

@Composable
private fun GuideCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalMeshColors.current.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
