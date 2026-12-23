package com.example.mdm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CommandStatus
import com.example.data.CommandType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CommandExecutionOutcome(
    val status: CommandStatus,
    val note: String
)

class RemoteCommandExecutor(context: Context) {
    private val appContext = context.applicationContext
    private var activeRingtone: Ringtone? = null

    private val _isAlertActive = MutableStateFlow(false)
    val isAlertActive: StateFlow<Boolean> = _isAlertActive.asStateFlow()

    init {
        ensureNotificationChannel()
    }

    fun execute(
        type: CommandType,
        message: String,
        onSyncTelemetry: () -> Unit,
        onLockStateChanged: (Boolean) -> Unit,
        onWipeRequested: (String) -> Unit,
        onReleasePolicy: () -> Unit,
        onRevokeCertificate: (String) -> Unit = {},
        onUnenroll: (String, () -> Boolean) -> Unit
    ): CommandExecutionOutcome {
        return when (type) {
            CommandType.SYNC_TELEMETRY -> {
                onSyncTelemetry()
                CommandExecutionOutcome(
                    CommandStatus.EXECUTED,
                    "Live telemetry snapshot synced to server"
                )
            }

            CommandType.NOTIFY -> {
                val body = message.ifBlank { "Authorized alert received from MeshMDM console." }
                val posted = postAlertNotification("MeshMDM Remote Alert", body)
                if (posted) {
                    CommandExecutionOutcome(CommandStatus.EXECUTED, "Notification displayed: $body".take(200))
                } else {
                    CommandExecutionOutcome(
                        CommandStatus.FAILED,
                        "Notification permission disabled on device"
                    )
                }
            }

            CommandType.RING -> {
                startLocatorAlert()
                val msg = message.ifBlank { "Locator alert ringing on device" }
                postAlertNotification("MeshMDM Locator Alert", msg)
                CommandExecutionOutcome(CommandStatus.EXECUTED, "Locator ringtone & vibration started")
            }

            CommandType.LOCK -> {
                val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
                val component = MeshDeviceAdminReceiver.componentName(appContext)
                if (dpm != null && dpm.isAdminActive(component)) {
                    runCatching { dpm.lockNow() }.fold(
                        onSuccess = {
                            onLockStateChanged(true)
                            CommandExecutionOutcome(
                                CommandStatus.EXECUTED,
                                "Device screen locked via DevicePolicyManager.lockNow()"
                            )
                        },
                        onFailure = { err ->
                            CommandExecutionOutcome(
                                CommandStatus.FAILED,
                                "Lock failed: ${err.message ?: "unknown"}".take(200)
                            )
                        }
                    )
                } else {
                    onLockStateChanged(true)
                    postAlertNotification(
                        "MDM Lock Policy Flagged",
                        message.ifBlank { "Activate Device Admin in Policies tab to enforce hardware screen lock." }
                    )
                    CommandExecutionOutcome(
                        CommandStatus.REQUIRES_ADMIN,
                        "Lock policy flagged; activate Device Admin for immediate screen lock"
                    )
                }
            }

            CommandType.UNLOCK -> {
                stopLocatorAlert()
                onLockStateChanged(false)
                val noteMsg = message.ifBlank {
                    "MDM lock policy released — device cleared for normal user unlock."
                }
                postAlertNotification("MeshMDM Device Unlocked", noteMsg)
                CommandExecutionOutcome(
                    CommandStatus.EXECUTED,
                    "MDM lock policy cleared; user can unlock normally (OS blocks silent credential bypass)"
                )
            }

            CommandType.REBOOT -> {
                val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
                val component = MeshDeviceAdminReceiver.componentName(appContext)
                if (dpm != null && dpm.isDeviceOwnerApp(appContext.packageName)) {
                    postAlertNotification(
                        "MeshMDM Remote Reboot",
                        message.ifBlank { "Device reboot requested by administrator." }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        runCatching { dpm.reboot(component) }.fold(
                            onSuccess = {
                                CommandExecutionOutcome(
                                    CommandStatus.EXECUTED,
                                    "Hardware reboot initiated via DevicePolicyManager.reboot()"
                                )
                            },
                            onFailure = { err ->
                                CommandExecutionOutcome(
                                    CommandStatus.FAILED,
                                    "Reboot failed: ${err.message ?: "unknown"}".take(200)
                                )
                            }
                        )
                    } else {
                        CommandExecutionOutcome(
                            CommandStatus.FAILED,
                            "DevicePolicyManager.reboot() requires Android 7.0+ (API 24+)"
                        )
                    }
                } else {
                    postAlertNotification(
                        "Reboot Requested (Device Owner Required)",
                        message.ifBlank { "Android requires Device Owner provisioning for silent remote reboot." }
                    )
                    CommandExecutionOutcome(
                        CommandStatus.REQUIRES_ADMIN,
                        "Device Owner required to execute DevicePolicyManager.reboot()"
                    )
                }
            }

            CommandType.FACTORY_WIPE -> {
                val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
                val component = MeshDeviceAdminReceiver.componentName(appContext)
                if (dpm != null && dpm.isAdminActive(component)) {
                    onWipeRequested(message)
                    CommandExecutionOutcome(
                        CommandStatus.EXECUTED,
                        if (message.contains(ARMED_WIPE_MARKER)) {
                            "Hardware wipe awaiting final on-device confirmation"
                        } else {
                            "Safe wipe staged: profile cleared without erasing local test device"
                        }
                    )
                } else {
                    CommandExecutionOutcome(
                        CommandStatus.REQUIRES_ADMIN,
                        "Activate Device Admin with wipe-data policy before executing factory wipe"
                    )
                }
            }

            CommandType.RELEASE_POLICY -> {
                onLockStateChanged(false)
                onReleasePolicy()
                CommandExecutionOutcome(
                    CommandStatus.EXECUTED,
                    "Device transitioned to Personal / Released status"
                )
            }

            CommandType.REVOKE_CERT -> {
                onRevokeCertificate(message)
                postAlertNotification(
                    "Device Certificate Revoked",
                    message.ifBlank { "Enrollment certificate revoked by authorized server command." }
                )
                CommandExecutionOutcome(
                    CommandStatus.EXECUTED,
                    "AndroidKeyStore enrollment certificate deleted & marked REVOKED"
                )
            }

            CommandType.UNENROLL -> {
                stopLocatorAlert()
                onLockStateChanged(false)
                var adminRemoved = false
                onUnenroll(message) {
                    adminRemoved = removeDeviceAdminIfActive()
                    adminRemoved
                }
                postAlertNotification(
                    "MDM Profile Unenrolled",
                    "Server-authorized unenrollment completed. Certificate and management profile updated."
                )
                val adminNote = if (adminRemoved) " & Device Admin removed" else ""
                CommandExecutionOutcome(
                    CommandStatus.EXECUTED,
                    "Authorized unenrollment executed$adminNote via server command"
                )
            }
        }
    }

    fun executeHardwareFactoryWipe(): Result<Unit> {
        return runCatching {
            val dpm = appContext.getSystemService(DevicePolicyManager::class.java)
                ?: error("DevicePolicyManager unavailable")
            val component = MeshDeviceAdminReceiver.componentName(appContext)
            check(dpm.isAdminActive(component)) { "Device Admin must be active to wipe device" }
            dpm.wipeData(0)
        }
    }

    fun removeDeviceAdminIfActive(): Boolean {
        return runCatching {
            val dpm = appContext.getSystemService(DevicePolicyManager::class.java) ?: return false
            val component = MeshDeviceAdminReceiver.componentName(appContext)
            if (dpm.isAdminActive(component)) {
                dpm.removeActiveAdmin(component)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun startLocatorAlert() {
        stopLocatorAlert()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(appContext, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            }
            activeRingtone = ringtone
            ringtone?.play()
        }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            val pattern = longArrayOf(0, 450, 250, 450, 250, 450)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }
        _isAlertActive.value = true
    }

    fun stopLocatorAlert() {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.cancel()
        }
        _isAlertActive.value = false
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = appContext.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val nm = appContext.getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun postAlertNotification(title: String, body: String): Boolean {
        if (!hasNotificationPermission()) return false
        return runCatching {
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(appContext).notify(ALERT_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_ID = "meshmdm_remote_alerts"
        const val ARMED_WIPE_MARKER = "[ARMED_WIPE]"
        private const val ALERT_NOTIFICATION_ID = 4201
    }
}
