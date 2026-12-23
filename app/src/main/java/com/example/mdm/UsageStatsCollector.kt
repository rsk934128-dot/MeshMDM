package com.example.mdm

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.util.Calendar

data class AppUsageItem(
    val packageName: String,
    val appLabel: String,
    val foregroundMinutes: Long
)

data class LocalUsageSnapshot(
    val hasUsageAccess: Boolean = false,
    val totalMinutes: Long = 0L,
    val apps: List<AppUsageItem> = emptyList()
) {
    val topAppLabel: String
        get() = apps.firstOrNull()?.appLabel.orEmpty()

    val topAppMinutes: Long
        get() = apps.firstOrNull()?.foregroundMinutes ?: 0L
}

/**
 * Queries real on-device daily foreground application usage via Android's UsageStatsManager.
 * Requires the user to enable Usage Access for MeshMDM in System Settings.
 */
class UsageStatsCollector(context: Context) {
    private val appContext = context.applicationContext

    fun hasUsageAccess(): Boolean = runCatching {
        val appOps = appContext.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun collectToday(): LocalUsageSnapshot {
        val granted = hasUsageAccess()
        if (!granted) return LocalUsageSnapshot(hasUsageAccess = false)

        val usm = appContext.getSystemService(UsageStatsManager::class.java)
            ?: return LocalUsageSnapshot(hasUsageAccess = true)
        val pm = appContext.packageManager

        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val rawStats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
        }.getOrDefault(emptyList())

        val aggregatedMs = mutableMapOf<String, Long>()
        rawStats.forEach { stat ->
            val pkg = stat.packageName ?: return@forEach
            val fg = stat.totalTimeInForeground
            if (fg > 0L) {
                aggregatedMs[pkg] = (aggregatedMs[pkg] ?: 0L) + fg
            }
        }

        val items = aggregatedMs.entries
            .map { (pkg, ms) ->
                val mins = (ms / 60_000L).coerceAtLeast(1L)
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                AppUsageItem(
                    packageName = pkg,
                    appLabel = label.ifBlank { pkg }.take(60),
                    foregroundMinutes = mins
                )
            }
            .sortedByDescending { it.foregroundMinutes }
            .take(15)

        val totalMinutes = (aggregatedMs.values.sum() / 60_000L).coerceIn(0L, 14400L)
        return LocalUsageSnapshot(
            hasUsageAccess = true,
            totalMinutes = totalMinutes,
            apps = items
        )
    }
}
