package com.example.mdm

import android.location.Location
import com.example.data.DeviceRecord
import com.example.data.GeoFenceStatus
import com.example.data.GeoFenceZone

data class GeoFenceCheckResult(
    val deviceId: String,
    val deviceName: String,
    val status: GeoFenceStatus,
    val matchedZone: GeoFenceZone? = null,
    val distanceMeters: Float? = null,
    val bearingDegrees: Float? = null,
    val lat: Double? = null,
    val lng: Double? = null
)

/**
 * Computes real WGS-84 distance and bearing between device coordinates and
 * authorized GeoFenceZone perimeters using Android's Location.distanceBetween.
 */
object GeoFenceEvaluator {

    fun distanceAndBearing(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Pair<Float, Float> {
        val out = FloatArray(2)
        Location.distanceBetween(lat1, lng1, lat2, lng2, out)
        val distance = out[0].coerceAtLeast(0f)
        val bearing = out[1]
        return distance to bearing
    }

    fun evaluateDevice(
        device: DeviceRecord,
        zones: List<GeoFenceZone>,
        overrideCoords: Pair<Double, Double>? = null
    ): GeoFenceCheckResult {
        val lat = overrideCoords?.first ?: device.lastLat
        val lng = overrideCoords?.second ?: device.lastLng

        val applicableZones = zones.filter { zone ->
            zone.enabled && (zone.targetDeviceIds.isEmpty() || zone.targetDeviceIds.contains(device.id))
        }

        if (applicableZones.isEmpty()) {
            return GeoFenceCheckResult(
                deviceId = device.id,
                deviceName = device.deviceName,
                status = GeoFenceStatus.UNKNOWN,
                lat = lat,
                lng = lng
            )
        }

        if (lat == null || lng == null) {
            return GeoFenceCheckResult(
                deviceId = device.id,
                deviceName = device.deviceName,
                status = GeoFenceStatus.UNKNOWN,
                matchedZone = applicableZones.first(),
                lat = null,
                lng = null
            )
        }

        // Compute distance to every applicable zone. Device is INSIDE if within any
        // assigned perimeter; otherwise BREACHED relative to the closest zone.
        val evaluations = applicableZones.map { zone ->
            val (dist, bearing) = distanceAndBearing(zone.centerLat, zone.centerLng, lat, lng)
            Triple(zone, dist, bearing)
        }

        val insideHit = evaluations
            .filter { (zone, dist, _) -> dist <= zone.radiusMeters.toFloat() }
            .minByOrNull { (_, dist, _) -> dist }

        return if (insideHit != null) {
            GeoFenceCheckResult(
                deviceId = device.id,
                deviceName = device.deviceName,
                status = GeoFenceStatus.INSIDE,
                matchedZone = insideHit.first,
                distanceMeters = insideHit.second,
                bearingDegrees = insideHit.third,
                lat = lat,
                lng = lng
            )
        } else {
            val closest = evaluations.minBy { (_, dist, _) -> dist }
            GeoFenceCheckResult(
                deviceId = device.id,
                deviceName = device.deviceName,
                status = GeoFenceStatus.BREACHED,
                matchedZone = closest.first,
                distanceMeters = closest.second,
                bearingDegrees = closest.third,
                lat = lat,
                lng = lng
            )
        }
    }

    fun formatDistance(meters: Float?): String {
        if (meters == null) return "—"
        return if (meters >= 1000f) {
            String.format(java.util.Locale.US, "%.2f km", meters / 1000f)
        } else {
            String.format(java.util.Locale.US, "%.0f m", meters)
        }
    }
}
