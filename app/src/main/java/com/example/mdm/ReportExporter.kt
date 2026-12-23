package com.example.mdm

import android.content.Context
import android.net.Uri
import com.example.data.DeviceRecord
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    CSV("CSV", "csv", "text/csv"),
    JSON("JSON", "json", "application/json")
}

enum class ReportScope(val slug: String) {
    COMBINED("full-report"),
    TELEMETRY("telemetry"),
    COMPLIANCE("compliance")
}

data class GeneratedReport(
    val fileName: String,
    val mimeType: String,
    val content: String,
    val deviceCount: Int,
    val fieldCount: Int
)

object ReportExporter {

    private fun isoTimestamp(timestamp: Timestamp?): String {
        if (timestamp == null) return ""
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(timestamp.toDate())
        }.getOrDefault("")
    }

    private fun fileStamp(): String {
        return SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    }

    fun generate(
        devices: List<DeviceRecord>,
        format: ExportFormat,
        scope: ReportScope
    ): GeneratedReport {
        val fileName = "meshmdm-${scope.slug}-${fileStamp()}.${format.extension}"
        val (content, fields) = when (format) {
            ExportFormat.CSV -> buildCsv(devices, scope)
            ExportFormat.JSON -> buildJson(devices, scope)
        }
        return GeneratedReport(
            fileName = fileName,
            mimeType = format.mimeType,
            content = content,
            deviceCount = devices.size,
            fieldCount = fields
        )
    }

    private fun csvCell(value: Any?): String {
        val text = value?.toString().orEmpty()
        return if (text.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${text.replace("\"", "\"\"")}\""
        } else {
            text
        }
    }

    private fun buildCsv(devices: List<DeviceRecord>, scope: ReportScope): Pair<String, Int> {
        val headers = buildList {
            add("deviceId")
            add("deviceName")
            add("manufacturer")
            add("model")
            add("osVersion")
            add("securityPatch")
            add("enrollmentStatus")
            if (scope == ReportScope.TELEMETRY || scope == ReportScope.COMBINED) {
                add("batteryPercent")
                add("batteryCharging")
                add("batteryHealth")
                add("batteryTempC")
                add("storageTotalMb")
                add("storageFreeMb")
                add("ramTotalMb")
                add("ramFreeMb")
                add("networkType")
                add("localIp")
                add("heartbeatIntervalSec")
                add("locationLabel")
            }
            if (scope == ReportScope.COMPLIANCE || scope == ReportScope.COMBINED) {
                add("policyProfile")
                add("adminActive")
                add("deviceOwner")
                add("remoteLocked")
                add("passwordCompliant")
                add("cameraDisabled")
                add("encryptionStatus")
                add("complianceScore")
                add("certificateStatus")
                add("certificateFingerprint")
                add("profileWiped")
                add("revocationReason")
                add("revokedAt")
            }
            add("lastSeenAt")
        }

        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { csvCell(it) }).append('\n')

        devices.forEach { d ->
            val row = buildList<Any?> {
                add(d.id)
                add(d.deviceName)
                add(d.manufacturer)
                add(d.model)
                add(d.osVersion)
                add(d.securityPatch)
                add(d.enrollmentStatus)
                if (scope == ReportScope.TELEMETRY || scope == ReportScope.COMBINED) {
                    add(d.batteryPercent)
                    add(d.batteryCharging)
                    add(d.batteryHealth)
                    add(d.batteryTempC)
                    add(d.storageTotalMb)
                    add(d.storageFreeMb)
                    add(d.ramTotalMb)
                    add(d.ramFreeMb)
                    add(d.networkType)
                    add(d.localIp)
                    add(d.heartbeatIntervalSec)
                    add(d.locationLabel.orEmpty())
                }
                if (scope == ReportScope.COMPLIANCE || scope == ReportScope.COMBINED) {
                    add(d.policyProfile)
                    add(d.adminActive)
                    add(d.deviceOwner)
                    add(d.remoteLocked)
                    add(d.passwordCompliant)
                    add(d.cameraDisabled)
                    add(d.encryptionStatus)
                    add(d.complianceScore)
                    add(d.certificateStatus)
                    add(d.certificateFingerprint)
                    add(d.profileWiped)
                    add(d.revocationReason)
                    add(isoTimestamp(d.revokedAt))
                }
                add(isoTimestamp(d.lastSeenAt))
            }
            sb.append(row.joinToString(",") { csvCell(it) }).append('\n')
        }
        return sb.toString() to headers.size
    }

    private fun buildJson(devices: List<DeviceRecord>, scope: ReportScope): Pair<String, Int> {
        val generatedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val summary = JSONObject().apply {
            put("deviceCount", devices.size)
            if (devices.isNotEmpty()) {
                put("avgBatteryPercent", devices.map { it.batteryPercent }.average())
                put("avgComplianceScore", devices.map { it.complianceScore }.average())
                put("adminActiveCount", devices.count { it.adminActive })
                put("passwordCompliantCount", devices.count { it.passwordCompliant })
                put("cameraDisabledCount", devices.count { it.cameraDisabled })
                put("revokedCertCount", devices.count { it.certificateStatus == MdmCertificateManager.STATUS_REVOKED })
            }
        }

        var fieldCount = 0
        val devicesArray = JSONArray()
        devices.forEach { d ->
            val obj = JSONObject().apply {
                put("deviceId", d.id)
                put("deviceName", d.deviceName)
                put("manufacturer", d.manufacturer)
                put("model", d.model)
                put("osVersion", d.osVersion)
                put("securityPatch", d.securityPatch)
                put("enrollmentStatus", d.enrollmentStatus)

                if (scope == ReportScope.TELEMETRY || scope == ReportScope.COMBINED) {
                    put("telemetry", JSONObject().apply {
                        put("batteryPercent", d.batteryPercent)
                        put("batteryCharging", d.batteryCharging)
                        put("batteryHealth", d.batteryHealth)
                        put("batteryTempC", d.batteryTempC)
                        put("storageTotalMb", d.storageTotalMb)
                        put("storageFreeMb", d.storageFreeMb)
                        put("ramTotalMb", d.ramTotalMb)
                        put("ramFreeMb", d.ramFreeMb)
                        put("networkType", d.networkType)
                        put("localIp", d.localIp)
                        put("heartbeatIntervalSec", d.heartbeatIntervalSec)
                        put("locationLabel", d.locationLabel ?: JSONObject.NULL)
                    })
                }

                if (scope == ReportScope.COMPLIANCE || scope == ReportScope.COMBINED) {
                    put("compliance", JSONObject().apply {
                        put("policyProfile", d.policyProfile)
                        put("adminActive", d.adminActive)
                        put("deviceOwner", d.deviceOwner)
                        put("remoteLocked", d.remoteLocked)
                        put("passwordCompliant", d.passwordCompliant)
                        put("cameraDisabled", d.cameraDisabled)
                        put("encryptionStatus", d.encryptionStatus)
                        put("complianceScore", d.complianceScore)
                        put("certificateStatus", d.certificateStatus)
                        put("certificateFingerprint", d.certificateFingerprint)
                        put("profileWiped", d.profileWiped)
                        put("revocationReason", d.revocationReason)
                        put("revokedAt", isoTimestamp(d.revokedAt).ifBlank { JSONObject.NULL })
                    })
                }

                put("lastSeenAt", isoTimestamp(d.lastSeenAt).ifBlank { JSONObject.NULL })
            }
            if (fieldCount == 0) {
                fieldCount = when (scope) {
                    ReportScope.TELEMETRY -> 20
                    ReportScope.COMPLIANCE -> 21
                    ReportScope.COMBINED -> 33
                }
            }
            devicesArray.put(obj)
        }

        val root = JSONObject().apply {
            put("app", "MeshMDM")
            put("reportScope", scope.name)
            put("generatedAt", generatedAt)
            put("summary", summary)
            put("devices", devicesArray)
        }

        return root.toString(2) to fieldCount
    }

    fun writeToUri(context: Context, uri: Uri, content: String): Result<Unit> {
        return runCatching {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Unable to open output stream for selected location")
            stream.use { os ->
                OutputStreamWriter(os, StandardCharsets.UTF_8).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            }
        }
    }
}
