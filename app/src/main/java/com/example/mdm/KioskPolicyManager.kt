package com.example.mdm

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isController: Boolean
)

data class LocalKioskSnapshot(
    val deviceOwner: Boolean = false,
    val lockTaskActive: Boolean = false,
    val restrictAppsControl: Boolean = false,
    val restrictModifyAccounts: Boolean = false,
    val restrictConfigWifi: Boolean = false,
    val restrictFactoryReset: Boolean = false,
    val restrictDebugging: Boolean = false,
    val restrictUnknownSources: Boolean = false
) {
    val restrictSettingsChanges: Boolean
        get() = restrictAppsControl || restrictModifyAccounts || restrictConfigWifi

    val activeRestrictionCount: Int
        get() = listOf(
            restrictAppsControl,
            restrictModifyAccounts,
            restrictConfigWifi,
            restrictFactoryReset,
            restrictDebugging,
            restrictUnknownSources
        ).count { it }
}

/**
 * Manages legitimate Android Enterprise Kiosk (Lock Task Mode) and UserManager restrictions
 * exclusively for devices where MeshMDM itself is provisioned as Device Owner.
 */
class KioskPolicyManager(context: Context) {
    private val appContext = context.applicationContext
    val controllerPackage: String = appContext.packageName

    fun isDeviceOwner(): Boolean = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
        dpm?.isDeviceOwnerApp(controllerPackage) == true
    }.getOrDefault(false)

    fun isLockTaskActive(): Boolean = runCatching {
        val am = appContext.getSystemService(ActivityManager::class.java)
        am != null && am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }.getOrDefault(false)

    fun isRestrictionActive(restrictionKey: String): Boolean = runCatching {
        val um = appContext.getSystemService(UserManager::class.java)
        um?.hasUserRestriction(restrictionKey) == true
    }.getOrDefault(false)

    fun snapshot(): LocalKioskSnapshot = LocalKioskSnapshot(
        deviceOwner = isDeviceOwner(),
        lockTaskActive = isLockTaskActive(),
        restrictAppsControl = isRestrictionActive(UserManager.DISALLOW_APPS_CONTROL),
        restrictModifyAccounts = isRestrictionActive(UserManager.DISALLOW_MODIFY_ACCOUNTS),
        restrictConfigWifi = isRestrictionActive(UserManager.DISALLOW_CONFIG_WIFI),
        restrictFactoryReset = isRestrictionActive(UserManager.DISALLOW_FACTORY_RESET),
        restrictDebugging = isRestrictionActive(UserManager.DISALLOW_DEBUGGING_FEATURES),
        restrictUnknownSources = isRestrictionActive(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES)
    )

    fun listLaunchableApps(): List<InstalledAppInfo> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        val apps = resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            InstalledAppInfo(
                packageName = pkg,
                label = label.ifBlank { pkg },
                isController = pkg == controllerPackage
            )
        }.distinctBy { it.packageName }
            .sortedWith(compareByDescending<InstalledAppInfo> { it.isController }.thenBy { it.label.lowercase() })

        return if (apps.any { it.isController }) {
            apps
        } else {
            listOf(InstalledAppInfo(controllerPackage, "MeshMDM", true)) + apps
        }
    }

    fun applyLockTaskPackages(allowedPackages: Set<String>): Result<Unit> = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
            ?: error("DevicePolicyManager unavailable")
        val component = MeshDeviceAdminReceiver.componentName(appContext)
        check(dpm.isDeviceOwnerApp(controllerPackage)) {
            "Device Owner required to enforce Lock Task allowlist"
        }
        val finalList = (allowedPackages + controllerPackage).take(50).toTypedArray()
        dpm.setLockTaskPackages(component, finalList)
    }

    fun setRestriction(restrictionKey: String, enabled: Boolean): Result<Unit> = runCatching {
        val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
            ?: error("DevicePolicyManager unavailable")
        val component = MeshDeviceAdminReceiver.componentName(appContext)
        check(dpm.isDeviceOwnerApp(controllerPackage)) {
            "Device Owner required to apply enterprise UserManager restrictions"
        }
        if (enabled) {
            dpm.addUserRestriction(component, restrictionKey)
        } else {
            dpm.clearUserRestriction(component, restrictionKey)
        }
    }

    fun clearAllOwnRestrictions() {
        if (!isDeviceOwner()) return
        val keys = listOf(
            UserManager.DISALLOW_APPS_CONTROL,
            UserManager.DISALLOW_MODIFY_ACCOUNTS,
            UserManager.DISALLOW_CONFIG_WIFI,
            UserManager.DISALLOW_FACTORY_RESET,
            UserManager.DISALLOW_DEBUGGING_FEATURES,
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES
        )
        keys.forEach { key -> runCatching { setRestriction(key, false) } }
        runCatching {
            val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
            val component = MeshDeviceAdminReceiver.componentName(appContext)
            dpm?.setLockTaskPackages(component, emptyArray())
        }
    }

    fun startKioskMode(activity: Activity, allowedPackages: Set<String>): Result<Boolean> {
        var deviceOwnerEnforced = false
        if (isDeviceOwner()) {
            applyLockTaskPackages(allowedPackages).onSuccess {
                deviceOwnerEnforced = true
            }
        }
        return runCatching {
            activity.startLockTask()
            deviceOwnerEnforced
        }
    }

    fun stopKioskMode(activity: Activity): Result<Unit> = runCatching {
        activity.stopLockTask()
    }
}
