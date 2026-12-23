package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceRecord
import com.example.data.EnrollmentStatus
import com.example.data.GeoFenceAction
import com.example.data.GeoFenceStatus
import com.example.data.GeoFenceZone
import com.example.data.UiState
import com.example.mdm.GeoFenceCheckResult
import com.example.mdm.GeoFenceEvaluator
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMeshColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeoFencePolicyContent(
    geoFencesState: UiState<List<GeoFenceZone>>,
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    localCoordinates: Pair<Double, Double>?,
    hasLocationPerm: Boolean,
    isBusy: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefreshCurrentLocation: () -> Pair<Double, Double>?,
    onSaveZone: (GeoFenceZone) -> Unit,
    onToggleZone: (GeoFenceZone, Boolean) -> Unit,
    onDeleteZone: (GeoFenceZone) -> Unit,
    onCheckNow: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val zones = (geoFencesState as? UiState.Success)?.data.orEmpty()
    val enrolledDevices = remember(devices) {
        val enrolled = devices.filter { it.parsedEnrollment == EnrollmentStatus.ENROLLED }
        if (enrolled.isNotEmpty()) enrolled else devices
    }

    var focusedZoneId by remember { mutableStateOf<String?>(null) }
    var editingZone by remember { mutableStateOf<GeoFenceZone?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val activeZones = remember(zones) { zones.filter { it.enabled } }
    val focusedZone = remember(zones, focusedZoneId) {
        zones.firstOrNull { it.id == focusedZoneId }
            ?: activeZones.firstOrNull()
            ?: zones.firstOrNull()
    }

    val evaluations = remember(enrolledDevices, activeZones, localCoordinates, thisDeviceId) {
        enrolledDevices.map { dev ->
            val override = if (dev.id == thisDeviceId) localCoordinates else null
            GeoFenceEvaluator.evaluateDevice(dev, activeZones, override)
        }
    }

    val insideCount = evaluations.count { it.status == GeoFenceStatus.INSIDE }
    val breachedCount = evaluations.count { it.status == GeoFenceStatus.BREACHED }

    if (showEditor) {
        GeoFenceEditorDialog(
            initialZone = editingZone,
            devices = enrolledDevices,
            thisDeviceId = thisDeviceId,
            onRefreshCurrentLocation = onRefreshCurrentLocation,
            onDismiss = { showEditor = false },
            onSave = { zone ->
                showEditor = false
                onSaveZone(zone)
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Perimeter Artwork Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .testTag("geofence_hero_banner")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_geofence_radar_1798013833437),
                contentDescription = stringResource(id = R.string.content_desc_geofence_radar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtitle + actions
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, mesh.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.geoFenceSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCheckNow,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("geofence_check_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.geoFenceCheckNowButton, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            editingZone = null
                            showEditor = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("geofence_new_zone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.geoFenceNewZoneButton, maxLines = 1)
                    }
                }
            }
        }

        // Foreground Location Consent Card
        if (!hasLocationPerm) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = mesh.warningContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, mesh.warning.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = mesh.warning,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = strings.geoFencePermissionBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onRequestLocationPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("geofence_grant_location_button")
                    ) {
                        Text(strings.grantLocation)
                    }
                }
            }
        }

        // KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GeoKpiCard(
                label = strings.geoFenceKpiZones,
                value = "${activeZones.size}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            GeoKpiCard(
                label = strings.geoFenceKpiInside,
                value = "$insideCount",
                accent = mesh.online,
                modifier = Modifier.weight(1f)
            )
            GeoKpiCard(
                label = strings.geoFenceKpiBreached,
                value = "$breachedCount",
                accent = if (breachedCount > 0) MaterialTheme.colorScheme.error else mesh.textMuted,
                modifier = Modifier.weight(1f)
            )
        }

        when (geoFencesState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorStatePanel(message = geoFencesState.message, onRetry = onCheckNow)
            is UiState.Success -> {
                if (zones.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Radar,
                        title = strings.geoFenceNoZonesTitle,
                        body = strings.geoFenceNoZonesBody,
                        actionLabel = strings.geoFenceNewZoneButton,
                        onAction = {
                            editingZone = null
                            showEditor = true
                        },
                        actionTag = "geofence_empty_new_zone_button"
                    )
                } else {
                    // Perimeter Radar Visualization Card
                    if (focusedZone != null) {
                        PerimeterRadarCard(
                            zone = focusedZone,
                            devices = enrolledDevices,
                            thisDeviceId = thisDeviceId,
                            localCoordinates = localCoordinates
                        )
                    }

                    // Configured Zones List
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
                            Text(
                                text = strings.geoFenceActiveZonesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            zones.forEachIndexed { idx, zone ->
                                if (idx > 0) {
                                    HorizontalDivider(color = mesh.borderSubtle)
                                }
                                GeoFenceZoneRow(
                                    zone = zone,
                                    isFocused = focusedZone?.id == zone.id,
                                    onSelect = { focusedZoneId = zone.id },
                                    onToggle = { enabled -> onToggleZone(zone, enabled) },
                                    onEdit = {
                                        editingZone = zone
                                        showEditor = true
                                    },
                                    onDelete = { onDeleteZone(zone) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fleet Perimeter Status Card
        if (enrolledDevices.isNotEmpty()) {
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.geoFenceFleetStatusTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    evaluations.forEachIndexed { idx, eval ->
                        if (idx > 0) {
                            HorizontalDivider(color = mesh.borderSubtle)
                        }
                        DevicePerimeterRow(
                            result = eval,
                            isThisDevice = eval.deviceId == thisDeviceId
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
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

@Composable
private fun PerimeterRadarCard(
    zone: GeoFenceZone,
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    localCoordinates: Pair<Double, Double>?
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val plottedDevices = remember(zone, devices, thisDeviceId, localCoordinates) {
        devices.mapNotNull { dev ->
            val lat = if (dev.id == thisDeviceId) localCoordinates?.first ?: dev.lastLat else dev.lastLat
            val lng = if (dev.id == thisDeviceId) localCoordinates?.second ?: dev.lastLng else dev.lastLng
            if (lat == null || lng == null) return@mapNotNull null
            val (dist, bearing) = GeoFenceEvaluator.distanceAndBearing(
                zone.centerLat, zone.centerLng, lat, lng
            )
            Triple(dev, dist, bearing)
        }
    }

    val hasBreach = plottedDevices.any { (_, dist, _) -> dist > zone.radiusMeters.toFloat() }
    val primaryColor = if (hasBreach) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val safeColor = mesh.online
    val gridColor = mesh.borderSubtle.copy(alpha = 0.55f)
    val errorColor = MaterialTheme.colorScheme.error

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Radar,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = zone.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.4f, %.4f · %s",
                                zone.centerLat,
                                zone.centerLng,
                                GeoFenceEvaluator.formatDistance(zone.radiusMeters.toFloat())
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = mesh.textMuted
                        )
                    }
                }
                StatusBadge(
                    label = if (hasBreach) strings.geoFenceBreachedBadge else strings.geoFenceInsideBadge,
                    containerColor = if (hasBreach) MaterialTheme.colorScheme.errorContainer else mesh.onlineContainer,
                    contentColor = if (hasBreach) MaterialTheme.colorScheme.onErrorContainer else mesh.onOnlineContainer,
                    dotColor = if (hasBreach) errorColor else safeColor
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(mesh.surfaceDeep),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = min(size.width, size.height) * 0.42f
                    val zoneR = maxR * 0.62f

                    // Crosshair lines
                    drawLine(gridColor, Offset(center.x, 12f), Offset(center.x, size.height - 12f), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(12f, center.y), Offset(size.width - 12f, center.y), strokeWidth = 1.dp.toPx())

                    // Outer radar ring (dashed)
                    drawCircle(
                        color = gridColor,
                        radius = maxR,
                        center = center,
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    )

                    // Authorized perimeter fill + stroke
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.14f),
                        radius = zoneR,
                        center = center
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.85f),
                        radius = zoneR,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Center anchor pin
                    drawCircle(
                        color = primaryColor,
                        radius = 5.dp.toPx(),
                        center = center
                    )

                    // Plot real device positions relative to zone center
                    plottedDevices.forEach { (_, dist, bearing) ->
                        val normalized = (dist / zone.radiusMeters.toFloat()).coerceIn(0f, 1.55f)
                        val pxR = (zoneR * normalized).coerceAtMost(maxR * 1.05f)
                        val rad = (bearing - 90f) * (PI / 180.0)
                        val dx = (cos(rad) * pxR).toFloat()
                        val dy = (sin(rad) * pxR).toFloat()
                        val dotColor = if (dist <= zone.radiusMeters.toFloat()) safeColor else errorColor
                        val dotPos = Offset(center.x + dx, center.y + dy)
                        drawCircle(color = dotColor.copy(alpha = 0.30f), radius = 12.dp.toPx(), center = dotPos)
                        drawCircle(color = dotColor, radius = 5.5.dp.toPx(), center = dotPos)
                    }
                }

                if (plottedDevices.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = strings.geoFenceNoFixNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = mesh.textMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoFenceZoneRow(
    zone: GeoFenceZone,
    isFocused: Boolean,
    onSelect: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val actionLabel = when (zone.parsedAction) {
        GeoFenceAction.ALERT_ONLY -> strings.geoFenceActionAlertOnly
        GeoFenceAction.AUTO_LOCK -> strings.geoFenceActionAutoLock
        GeoFenceAction.NOTIFY_AND_LOCK -> strings.geoFenceActionNotifyLock
    }
    val actionIcon = when (zone.parsedAction) {
        GeoFenceAction.ALERT_ONLY -> Icons.Outlined.NotificationsActive
        GeoFenceAction.AUTO_LOCK -> Icons.Outlined.Lock
        GeoFenceAction.NOTIFY_AND_LOCK -> Icons.Outlined.Shield
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isFocused) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("geofence_zone_row_${zone.id}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = zone.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.4f, %.4f · %s",
                            zone.centerLat,
                            zone.centerLng,
                            GeoFenceEvaluator.formatDistance(zone.radiusMeters.toFloat())
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = mesh.textMuted
                    )
                }
                Switch(
                    checked = zone.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = mesh.online
                    ),
                    modifier = Modifier.testTag("geofence_toggle_${zone.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        tint = if (zone.parsedAction == GeoFenceAction.ALERT_ONLY) {
                            mesh.warning
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = mesh.textMuted
                    )
                    Text(
                        text = if (zone.targetDeviceIds.isEmpty()) {
                            strings.geoFenceAllDevicesTarget
                        } else {
                            "${zone.targetDeviceIds.size} device(s)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = mesh.textMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("geofence_edit_${zone.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit zone",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("geofence_delete_${zone.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete zone",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicePerimeterRow(
    result: GeoFenceCheckResult,
    isThisDevice: Boolean
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    val badgeLabel = when (result.status) {
        GeoFenceStatus.INSIDE -> strings.geoFenceInsideBadge
        GeoFenceStatus.BREACHED -> strings.geoFenceBreachedBadge
        GeoFenceStatus.UNKNOWN -> strings.geoFenceUnknownBadge
    }
    val container = when (result.status) {
        GeoFenceStatus.INSIDE -> mesh.onlineContainer
        GeoFenceStatus.BREACHED -> MaterialTheme.colorScheme.errorContainer
        GeoFenceStatus.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (result.status) {
        GeoFenceStatus.INSIDE -> mesh.onOnlineContainer
        GeoFenceStatus.BREACHED -> MaterialTheme.colorScheme.onErrorContainer
        GeoFenceStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dot = when (result.status) {
        GeoFenceStatus.INSIDE -> mesh.online
        GeoFenceStatus.BREACHED -> MaterialTheme.colorScheme.error
        GeoFenceStatus.UNKNOWN -> mesh.textMuted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = result.deviceName.ifBlank { result.deviceId },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isThisDevice) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            val zoneText = result.matchedZone?.name ?: "—"
            val distText = GeoFenceEvaluator.formatDistance(result.distanceMeters)
            Text(
                text = if (result.distanceMeters != null) {
                    "$zoneText · ${strings.geoFenceDistanceLabel}: $distText"
                } else {
                    zoneText
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = mesh.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        StatusBadge(
            label = badgeLabel,
            containerColor = container,
            contentColor = content,
            dotColor = dot
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeoFenceEditorDialog(
    initialZone: GeoFenceZone?,
    devices: List<DeviceRecord>,
    thisDeviceId: String,
    onRefreshCurrentLocation: () -> Pair<Double, Double>?,
    onDismiss: () -> Unit,
    onSave: (GeoFenceZone) -> Unit
) {
    val strings = LocalAppStrings.current
    val mesh = LocalMeshColors.current

    var name by remember { mutableStateOf(initialZone?.name.orEmpty()) }
    var latText by remember {
        mutableStateOf(
            initialZone?.let { String.format(Locale.US, "%.5f", it.centerLat) }.orEmpty()
        )
    }
    var lngText by remember {
        mutableStateOf(
            initialZone?.let { String.format(Locale.US, "%.5f", it.centerLng) }.orEmpty()
        )
    }
    var radiusMeters by remember { mutableLongStateOf(initialZone?.radiusMeters ?: 250L) }
    var actionOnExit by remember {
        mutableStateOf(initialZone?.parsedAction ?: GeoFenceAction.NOTIFY_AND_LOCK)
    }
    var selectedTargets by remember {
        mutableStateOf(initialZone?.targetDeviceIds?.toSet().orEmpty())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val radiusPresets = remember { listOf(100L, 250L, 500L, 1000L, 2000L, 5000L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.geoFenceEditZoneTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(strings.geoFenceZoneNameLabel) },
                    placeholder = { Text(strings.geoFenceZoneNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("geofence_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = {
                            latText = it
                            errorMsg = null
                        },
                        label = { Text(strings.geoFenceLatLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("geofence_lat_input")
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = {
                            lngText = it
                            errorMsg = null
                        },
                        label = { Text(strings.geoFenceLngLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("geofence_lng_input")
                    )
                }

                OutlinedButton(
                    onClick = {
                        val coords = onRefreshCurrentLocation()
                        if (coords != null) {
                            latText = String.format(Locale.US, "%.5f", coords.first)
                            lngText = String.format(Locale.US, "%.5f", coords.second)
                            errorMsg = null
                        } else {
                            errorMsg = strings.geoFenceNoFixNotice
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("geofence_use_device_loc_button")
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.geoFenceUseCurrentLocButton)
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.geoFenceRadiusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = GeoFenceEvaluator.formatDistance(radiusMeters.toFloat()),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        radiusPresets.forEach { preset ->
                            FilterChip(
                                selected = radiusMeters == preset,
                                onClick = { radiusMeters = preset },
                                label = { Text(GeoFenceEvaluator.formatDistance(preset.toFloat())) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Slider(
                        value = radiusMeters.coerceIn(50L, 5000L).toFloat(),
                        onValueChange = { raw ->
                            radiusMeters = ((raw / 50f).roundToLong() * 50L).coerceIn(50L, 5000L)
                        },
                        valueRange = 50f..5000f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.geoFenceActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val options = listOf(
                            GeoFenceAction.ALERT_ONLY to strings.geoFenceActionAlertOnly,
                            GeoFenceAction.AUTO_LOCK to strings.geoFenceActionAutoLock,
                            GeoFenceAction.NOTIFY_AND_LOCK to strings.geoFenceActionNotifyLock
                        )
                        options.forEach { (action, label) ->
                            FilterChip(
                                selected = actionOnExit == action,
                                onClick = { actionOnExit = action },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (action == GeoFenceAction.ALERT_ONLY) {
                                        mesh.warningContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                    selectedLabelColor = if (action == GeoFenceAction.ALERT_ONLY) {
                                        mesh.onWarningContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("geofence_action_${action.name.lowercase()}")
                            )
                        }
                    }
                }

                if (devices.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.geoFenceTargetsLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = selectedTargets.isEmpty(),
                                onClick = { selectedTargets = emptySet() },
                                label = { Text(strings.geoFenceAllDevicesTarget) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            devices.forEach { dev ->
                                val picked = selectedTargets.contains(dev.id)
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedTargets = if (picked) {
                                            selectedTargets - dev.id
                                        } else {
                                            selectedTargets + dev.id
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (dev.id == thisDeviceId) {
                                                "${dev.deviceName} *"
                                            } else {
                                                dev.deviceName
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.trim().toDoubleOrNull()
                    val lng = lngText.trim().toDoubleOrNull()
                    if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                        errorMsg = strings.geoFenceInvalidCoordsError
                        return@Button
                    }
                    onSave(
                        GeoFenceZone(
                            id = initialZone?.id.orEmpty(),
                            name = name.trim().ifBlank { "Authorized Zone" },
                            centerLat = lat,
                            centerLng = lng,
                            radiusMeters = radiusMeters.coerceIn(50L, 50000L),
                            enabled = initialZone?.enabled ?: true,
                            actionOnExit = actionOnExit.name,
                            targetDeviceIds = selectedTargets.toList()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_geofence_zone_button")
            ) {
                Text(strings.geoFenceSaveZoneButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}
