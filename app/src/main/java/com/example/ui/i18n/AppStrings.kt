package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val toggleLabel: String) {
    EN("en", "বাংলা"),
    BN("bn", "EN")
}

@Immutable
interface AppStrings {
    val appName: String
    val authSubtitle: String
    val authBullet1: String
    val authBullet2: String
    val authBullet3: String
    val signInWithGoogle: String
    val signingIn: String
    val signOut: String
    val legalFooter: String
    val navFleet: String
    val navCommands: String
    val navPolicies: String
    val navAudit: String
    val heroTitle: String
    val heroSubtitle: String
    val kpiTotal: String
    val kpiEnrolled: String
    val kpiPending: String
    val kpiBattery: String
    val enrollThisDevice: String
    val syncNow: String
    val activeAlertStop: String
    val activeAlertPrefix: String
    val thisDeviceTag: String
    val enrolled: String
    val personal: String
    val released: String
    val adminActive: String
    val adminInactive: String
    val deviceOwner: String
    val noDevicesTitle: String
    val noDevicesBody: String
    val battery: String
    val storage: String
    val ram: String
    val network: String
    val osVersion: String
    val securityPatch: String
    val temperature: String
    val lastSeen: String
    val location: String
    val policyProfile: String
    val commandCenterTitle: String
    val selectTargetDevice: String
    val commandMessageLabel: String
    val commandMessageHint: String
    val dispatchCommand: String
    val recentCommands: String
    val noCommandsTitle: String
    val noCommandsBody: String
    val cmdSync: String
    val cmdSyncDesc: String
    val cmdNotify: String
    val cmdNotifyDesc: String
    val cmdRing: String
    val cmdRingDesc: String
    val cmdLock: String
    val cmdLockDesc: String
    val cmdRelease: String
    val cmdReleaseDesc: String
    val cmdUnenroll: String
    val cmdUnenrollDesc: String
    val policiesTitle: String
    val deviceAdminCardTitle: String
    val deviceAdminCardBody: String
    val enableDeviceAdmin: String
    val disableDeviceAdmin: String
    val deviceOwnerCardTitle: String
    val deviceOwnerCardBody: String
    val copyCommand: String
    val copiedSnackbar: String
    val heartbeatInterval: String
    val locationConsentTitle: String
    val locationConsentBody: String
    val grantLocation: String
    val notificationPermissionTitle: String
    val notificationPermissionBody: String
    val grantNotification: String
    val auditTitle: String
    val clearLogs: String
    val noLogsTitle: String
    val noLogsBody: String
    val tabLogs: String
    val tabGuide: String
    val guideSection1Title: String
    val guideSection1Body: String
    val guideSection2Title: String
    val guideSection2Body: String
    val guideSection3Title: String
    val guideSection3Body: String
    val guideSafetyTitle: String
    val guideSafetyBody: String
    val detailTitle: String
    val quickActions: String
    val confirmUnenrollTitle: String
    val confirmUnenrollBody: String
    val confirm: String
    val cancel: String
    val reEnrollDevice: String
    val deleteRecord: String
    val errorRetry: String
    val statusPending: String
    val statusExecuted: String
    val statusFailed: String
    val statusRequiresAdmin: String
    val renameDevice: String
    val save: String
    val securityControlsTitle: String
    val otherCommandsTitle: String
    val selectAll: String
    val clearSelection: String
    val selectedCountSuffix: String
    val adminReadyLabel: String
    val lockedBadge: String
    val cmdUnlock: String
    val cmdUnlockDesc: String
    val cmdWipe: String
    val cmdWipeDesc: String
    val confirmWipeTitle: String
    val confirmWipeBody: String
    val wipeTypePrompt: String
    val wipeConfirmWord: String
    val armHardwareWipeLabel: String
    val armHardwareWipeDesc: String
    val wipeActionButton: String
    val pendingWipeTitle: String
    val pendingWipeBody: String
    val executeWipeNow: String
    val markSafeReleased: String
    val filterAll: String
    val filterPending: String
    val filterSecurity: String
    val filterExecuted: String
    val dispatchToSelectedPrefix: String
    val navTelemetry: String
    val telemetryTitle: String
    val liveLabel: String
    val allDevicesLabel: String
    val healthScoreLabel: String
    val batteryHealthSection: String
    val chargingCountLabel: String
    val maxTempLabel: String
    val lowBattAlertsLabel: String
    val storageUsageSection: String
    val usedLabel: String
    val freeLabel: String
    val memorySection: String
    val networkSection: String
    val localIpLabel: String
    val batteryHealthStatusLabel: String
    val complianceScoreLabel: String
    val checkPoliciesButton: String
    val passwordPolicyTitle: String
    val passwordPolicyBody: String
    val compliantLabel: String
    val nonCompliantLabel: String
    val setScreenLockAction: String
    val cameraPolicyTitle: String
    val cameraPolicyBody: String
    val cameraDisabledLabel: String
    val cameraAllowedLabel: String
    val encryptionPolicyTitle: String
    val encryptionPolicyBody: String
    val forceLockPolicyTitle: String
    val forceLockPolicyBody: String
    val fleetComplianceTitle: String
    val policiesModeCompliance: String
    val policiesModeUnenroll: String
    val unenrollViewTitle: String
    val unenrollBannerTitle: String
    val unenrollBannerBody: String
    val kpiActiveCerts: String
    val kpiRevokedCerts: String
    val kpiProfilesWiped: String
    val unenrollWorkflowTitle: String
    val workflowStepSelect: String
    val workflowStepAuthorize: String
    val workflowStepComplete: String
    val optRevokeCertTitle: String
    val optRevokeCertDesc: String
    val optWipeProfileTitle: String
    val optWipeProfileDesc: String
    val optReleaseZeroTouchTitle: String
    val optReleaseZeroTouchDesc: String
    val revocationReasonLabel: String
    val revocationReasonHint: String
    val reasonContractEnded: String
    val reasonDeviceReturned: String
    val reasonLostCompromised: String
    val reasonUpgrade: String
    val authorizeUnenrollButton: String
    val revokeCertOnlyButton: String
    val confirmAuthTitle: String
    val confirmAuthBody: String
    val unenrollTypePrompt: String
    val unenrollConfirmWord: String
    val revokeConfirmWord: String
    val managedCertsTitle: String
    val certActiveLabel: String
    val certRevokedLabel: String
    val certNoneLabel: String
    val profileWipedBadge: String
    val reissueCertButton: String
    val unenrollQueueTitle: String
    val cmdRevokeCert: String
    val exportReportButton: String
    val exportDialogTitle: String
    val exportDialogSubtitle: String
    val exportScopeLabel: String
    val exportFormatLabel: String
    val scopeCombined: String
    val scopeTelemetry: String
    val scopeCompliance: String
    val exportSaveButton: String
    val exportShareButton: String
    val policiesModeKiosk: String
    val kioskTitle: String
    val kioskOwnerActiveBadge: String
    val kioskOwnerRequiredBadge: String
    val kioskOwnerNotice: String
    val kioskActiveBadge: String
    val kioskStandardBadge: String
    val startKioskButton: String
    val exitKioskButton: String
    val saveKioskPolicyButton: String
    val kioskRestrictionsTitle: String
    val restrictAppsControlTitle: String
    val restrictAppsControlDesc: String
    val restrictAccountsTitle: String
    val restrictAccountsDesc: String
    val restrictWifiTitle: String
    val restrictWifiDesc: String
    val restrictResetTitle: String
    val restrictResetDesc: String
    val restrictDebuggingTitle: String
    val restrictDebuggingDesc: String
    val restrictUnknownTitle: String
    val restrictUnknownDesc: String
    val kioskAllowlistTitle: String
    val kioskAllowlistSubtitle: String
    val kioskSearchHint: String
    val controllerLockedLabel: String
    val allowedAppsCountLabel: String
    val activeRestrictionsCountLabel: String
    val kioskTargetDeviceTitle: String
    val kioskFilterLockedOnly: String
    val kioskCustomPackageHint: String
    val kioskAddPackageButton: String
    val kioskInvalidPackageError: String
    val kioskRemoteTargetNote: String
    val kioskNoLockedDevicesNote: String
    val telemetryModeHardware: String
    val telemetryModeUsage: String
    val appUsageTitle: String
    val usageAccessTitle: String
    val usageAccessBody: String
    val grantUsageAccessButton: String
    val screenTimeLimitTitle: String
    val screenTimeUsedLabel: String
    val unlimitedLabel: String
    val saveLimitButton: String
    val withinLimitBadge: String
    val nearLimitBadge: String
    val overLimitBadge: String
    val topAppsTitle: String
    val noUsageDataTitle: String
    val noUsageDataBody: String
    val remoteUsageSummaryTitle: String
    val topAppLabelText: String
    val policiesModeGeoFence: String
    val geoFenceTitle: String
    val geoFenceSubtitle: String
    val geoFencePermissionBody: String
    val geoFenceKpiZones: String
    val geoFenceKpiInside: String
    val geoFenceKpiBreached: String
    val geoFenceRadarTitle: String
    val geoFenceNoFixNotice: String
    val geoFenceCheckNowButton: String
    val geoFenceNewZoneButton: String
    val geoFenceEditZoneTitle: String
    val geoFenceZoneNameLabel: String
    val geoFenceZoneNameHint: String
    val geoFenceLatLabel: String
    val geoFenceLngLabel: String
    val geoFenceUseCurrentLocButton: String
    val geoFenceRadiusLabel: String
    val geoFenceActionLabel: String
    val geoFenceActionAlertOnly: String
    val geoFenceActionAutoLock: String
    val geoFenceActionNotifyLock: String
    val geoFenceTargetsLabel: String
    val geoFenceAllDevicesTarget: String
    val geoFenceSaveZoneButton: String
    val geoFenceInvalidCoordsError: String
    val geoFenceActiveZonesTitle: String
    val geoFenceNoZonesTitle: String
    val geoFenceNoZonesBody: String
    val geoFenceFleetStatusTitle: String
    val geoFenceInsideBadge: String
    val geoFenceBreachedBadge: String
    val geoFenceUnknownBadge: String
    val geoFenceDistanceLabel: String
    val cmdReboot: String
    val cmdRebootDesc: String
    val confirmRebootTitle: String
    val confirmRebootBody: String
    val rebootActionButton: String
    val rebootOwnerNote: String
    val enrolledOnlyFilter: String
    val securityComplianceSection: String
    val compliantDevicesLabel: String
    val attentionNeededLabel: String
    val avgRamUsedLabel: String
    val certsActiveLabel: String
    val complianceShortLabel: String
    val unenrollImpactTitle: String
    val certFilterActive: String
    val certFilterRevoked: String
    val certFilterWiped: String
    val copyFingerprintDesc: String
    val quickSelectDevice: String
    val adminRemovedOnWipeLabel: String
    val signInCancelledHint: String
    val signingFingerprintTitle: String
    val signingFingerprintHint: String
    val copySha1Button: String
    val copySha256Button: String
    val sha1MatchesBadge: String
    val sha1MismatchBadge: String
    val biometricLockTitle: String
    val biometricLockSubtitle: String
    val biometricUnlockButton: String
    val biometricSwitchAccount: String
    val biometricPromptTitle: String
    val biometricPromptSubtitle: String
    val biometricPromptNegative: String
    val biometricCardTitle: String
    val biometricCardBody: String
    val biometricEnabledBadge: String
    val biometricDisabledBadge: String
    val biometricNotEnrolledBadge: String
    val biometricUnavailableBadge: String
    val biometricTestButton: String
    val biometricLockNowDesc: String
    val biometricEnableSuccess: String
    val biometricNotEnrolledMsg: String
    val fleetViewList: String
    val fleetViewMesh: String
    val meshHeroTitle: String
    val meshHeroSubtitle: String
    val meshGatewayOnline: String
    val meshGatewayOffline: String
    val meshRelayStart: String
    val meshRelayStop: String
    val meshKpiTrusted: String
    val meshKpiRelayed: String
    val meshKpiOutbox: String
    val meshKpiDropped: String
    val meshTopologyTitle: String
    val meshTopologyHint: String
    val meshCloudCoreLabel: String
    val meshE2eeTitle: String
    val meshE2eeBody: String
    val meshRunSelfTest: String
    val meshRotateKey: String
    val meshSelfTestPassed: String
    val meshSelfTestFailed: String
    val meshPairingTitle: String
    val meshPairingBody: String
    val meshGenerateQr: String
    val meshImportTokenHint: String
    val meshPairNodeButton: String
    val meshTrustedPeersTitle: String
    val meshNoTrustedPeers: String
    val meshRevokePeer: String
    val meshBridgeTitle: String
    val meshBridgeBody: String
    val meshSendBeaconButton: String
    val meshFlushOutboxButton: String
    val meshPacketLogTitle: String
    val meshNoPacketsYet: String
    val doQrCardTitle: String
    val doQrCardBody: String
    val doQrUrlLabel: String
    val doQrWifiSsidLabel: String
    val doQrWifiPassLabel: String
    val doQrSkipEncLabel: String
    val doQrLeaveAppsLabel: String
    val doQrCopyJson: String
    val doQrShareJson: String
    val doQrChecksumLabel: String
    val doQrScanHint: String
}

object EnglishStrings : AppStrings {
    override val appName = "MeshMDM"
    override val authSubtitle = "Authorized Enterprise Device Management & Live Telemetry Console"
    override val authBullet1 = "Live hardware telemetry: battery, storage, RAM, network & OS patch"
    override val authBullet2 = "Instant remote commands: sync, notify, ring alert & Device Admin lock"
    override val authBullet3 = "Official server-authorized policy release & remote unenrollment"
    override val signInWithGoogle = "Sign in with Google"
    override val signingIn = "Connecting…"
    override val signOut = "Sign out"
    override val legalFooter = "Authorized enterprise administration only. Zero unauthorized bypass tools."
    override val navFleet = "Fleet"
    override val navCommands = "Commands"
    override val navPolicies = "Policies"
    override val navAudit = "Audit"
    override val heroTitle = "Control Plane Online"
    override val heroSubtitle = "Real-time Firestore sync · Encrypted per-account isolation"
    override val kpiTotal = "Devices"
    override val kpiEnrolled = "Enrolled"
    override val kpiPending = "Pending"
    override val kpiBattery = "Avg Batt"
    override val enrollThisDevice = "Enroll Device"
    override val syncNow = "Sync Now"
    override val activeAlertStop = "Stop Alert"
    override val activeAlertPrefix = "Remote ring alert active"
    override val thisDeviceTag = "THIS DEVICE"
    override val enrolled = "Enrolled"
    override val personal = "Personal"
    override val released = "Released"
    override val adminActive = "Admin Active"
    override val adminInactive = "Admin Off"
    override val deviceOwner = "Device Owner"
    override val noDevicesTitle = "No devices enrolled yet"
    override val noDevicesBody = "Enroll this Android device to start reporting real hardware telemetry and receiving remote commands."
    override val battery = "Battery"
    override val storage = "Storage"
    override val ram = "Memory"
    override val network = "Network"
    override val osVersion = "Android OS"
    override val securityPatch = "Security Patch"
    override val temperature = "Temp"
    override val lastSeen = "Last Check-in"
    override val location = "Location"
    override val policyProfile = "Policy Profile"
    override val commandCenterTitle = "Remote Command Console"
    override val selectTargetDevice = "Target Device"
    override val commandMessageLabel = "Payload message (optional)"
    override val commandMessageHint = "e.g., Security policy refresh scheduled"
    override val dispatchCommand = "Send Command"
    override val recentCommands = "Command Queue & History"
    override val noCommandsTitle = "No remote commands yet"
    override val noCommandsBody = "Select a device above and send a live command to see real-time status execution."
    override val cmdSync = "Sync Telemetry"
    override val cmdSyncDesc = "Pull fresh battery, storage, RAM & network snapshot"
    override val cmdNotify = "Send Notification"
    override val cmdNotifyDesc = "Push a high-priority system alert notification"
    override val cmdRing = "Ring & Vibrate"
    override val cmdRingDesc = "Sound audible locator alert on the device"
    override val cmdLock = "Lock Screen"
    override val cmdLockDesc = "Execute DevicePolicyManager.lockNow()"
    override val cmdRelease = "Mark Personal"
    override val cmdReleaseDesc = "Transition enrollment to Personal / Released mode"
    override val cmdUnenroll = "Remote Unenroll"
    override val cmdUnenrollDesc = "Officially release MDM profile & deactivate admin"
    override val policiesTitle = "Device Admin & Policies"
    override val deviceAdminCardTitle = "Android Device Admin"
    override val deviceAdminCardBody = "Grants legitimate remote screen-locking via DevicePolicyManager. Users can deactivate it anytime or via server unenrollment."
    override val enableDeviceAdmin = "Activate Admin"
    override val disableDeviceAdmin = "Deactivate Admin"
    override val deviceOwnerCardTitle = "Device Owner (Enterprise)"
    override val deviceOwnerCardBody = "For full Android Enterprise zero-touch control on a freshly reset test device, provision MeshMDM as Device Owner via ADB:"
    override val copyCommand = "Copy ADB"
    override val copiedSnackbar = "Copied to clipboard"
    override val heartbeatInterval = "Telemetry Interval"
    override val locationConsentTitle = "Coarse Location Telemetry"
    override val locationConsentBody = "Optional foreground-only location sharing for device fleet check-ins."
    override val grantLocation = "Allow"
    override val notificationPermissionTitle = "Alert Notifications"
    override val notificationPermissionBody = "Required on Android 13+ to display remote NOTIFY commands."
    override val grantNotification = "Enable"
    override val auditTitle = "Audit Trail & Guide"
    override val clearLogs = "Clear"
    override val noLogsTitle = "Audit log is empty"
    override val noLogsBody = "Enrollments, syncs, commands, and unenrollment events are permanently recorded here."
    override val tabLogs = "Audit Logs"
    override val tabGuide = "Architecture"
    override val guideSection1Title = "1. Remote Unenrollment (Server Command)"
    override val guideSection1Body = "Authorized MDM servers (like Intune, Knox Manage, or MeshMDM) keep the device registered under its management record. When released, the server sends an UNENROLL command—once online, the client removes its active policy profile and deactivates Device Admin safely."
    override val guideSection2Title = "2. Zero-Touch & Device Owner"
    override val guideSection2Body = "On corporate devices linked via Android Zero-Touch or Apple DEP, marking a device as 'Released' or 'Personal' on the enterprise portal ensures it sets up as a standard personal phone after a factory reset."
    override val guideSection3Title = "3. Real-Time Command Transport"
    override val guideSection3Body = "MeshMDM uses Firestore real-time snapshot listeners (mirroring MQTT/WebSocket push semantics) so commands queue safely while offline and execute immediately when connectivity returns."
    override val guideSafetyTitle = "Security & Legal Notice"
    override val guideSafetyBody = "Only authorized server-side unenrollment is legitimate and safe. Hardware exploits, EDL flashing, or unauthorized bypass tools on locked/stolen devices are illegal and risk permanently bricking the device."
    override val detailTitle = "Device Details"
    override val quickActions = "Quick Remote Actions"
    override val confirmUnenrollTitle = "Authorize Remote Unenrollment?"
    override val confirmUnenrollBody = "This sends an official UNENROLL command to release the MDM policy profile and remove Device Admin if active."
    override val confirm = "Unenroll"
    override val cancel = "Cancel"
    override val reEnrollDevice = "Re-enroll Device"
    override val deleteRecord = "Remove Record"
    override val errorRetry = "Retry"
    override val statusPending = "PENDING"
    override val statusExecuted = "EXECUTED"
    override val statusFailed = "FAILED"
    override val statusRequiresAdmin = "NEEDS ADMIN"
    override val renameDevice = "Device Label"
    override val save = "Save"
    override val securityControlsTitle = "Security Dispatch Actions"
    override val otherCommandsTitle = "Telemetry & Utilities"
    override val selectAll = "Select All"
    override val clearSelection = "Clear"
    override val selectedCountSuffix = "selected"
    override val adminReadyLabel = "Admin Ready"
    override val lockedBadge = "LOCKED"
    override val cmdUnlock = "Unlock"
    override val cmdUnlockDesc = "Clear active MDM lock policy & notify user to unlock"
    override val cmdWipe = "Factory Wipe"
    override val cmdWipeDesc = "Reset device data via DevicePolicyManager.wipeData()"
    override val confirmWipeTitle = "Authorize Factory Wipe?"
    override val confirmWipeBody = "This will dispatch a FACTORY_WIPE command to the selected device(s). All user data can be permanently erased if hardware wipe is armed."
    override val wipeTypePrompt = "Type WIPE to confirm authorization"
    override val wipeConfirmWord = "WIPE"
    override val armHardwareWipeLabel = "Arm Live Hardware Wipe"
    override val armHardwareWipeDesc = "When off, the client stages a safe release & audit entry without erasing this test device."
    override val wipeActionButton = "Dispatch Wipe"
    override val pendingWipeTitle = "Hardware Wipe Request Received"
    override val pendingWipeBody = "An admin dispatched FACTORY_WIPE for this device. Confirm below only if you truly want to execute DevicePolicyManager.wipeData(0)."
    override val executeWipeNow = "Erase Device Now"
    override val markSafeReleased = "Safe Release Only"
    override val filterAll = "All"
    override val filterPending = "Pending"
    override val filterSecurity = "Security"
    override val filterExecuted = "Executed"
    override val dispatchToSelectedPrefix = "Dispatch"
    override val navTelemetry = "Telemetry"
    override val telemetryTitle = "Live Telemetry"
    override val liveLabel = "LIVE"
    override val allDevicesLabel = "All Enrolled"
    override val healthScoreLabel = "Fleet Health"
    override val batteryHealthSection = "Battery Health"
    override val chargingCountLabel = "Charging"
    override val maxTempLabel = "Peak Temp"
    override val lowBattAlertsLabel = "Low Batt"
    override val storageUsageSection = "Storage Usage"
    override val usedLabel = "Used"
    override val freeLabel = "Free"
    override val memorySection = "RAM Allocation"
    override val networkSection = "Network Connectivity"
    override val localIpLabel = "IP"
    override val batteryHealthStatusLabel = "Health"
    override val complianceScoreLabel = "Policy Compliance"
    override val checkPoliciesButton = "Audit Now"
    override val passwordPolicyTitle = "Password & Screen Lock"
    override val passwordPolicyBody = "Verifies a secure PIN, pattern, password, or biometric lock is configured via KeyguardManager & DevicePolicyManager."
    override val compliantLabel = "COMPLIANT"
    override val nonCompliantLabel = "ACTION NEEDED"
    override val setScreenLockAction = "Security Settings"
    override val cameraPolicyTitle = "Camera Restriction"
    override val cameraPolicyBody = "Tracks and controls DevicePolicyManager.getCameraDisabled() for enterprise camera compliance."
    override val cameraDisabledLabel = "DISABLED"
    override val cameraAllowedLabel = "ALLOWED"
    override val encryptionPolicyTitle = "Storage Encryption"
    override val encryptionPolicyBody = "Real device encryption state reported by DevicePolicyManager.getStorageEncryptionStatus()."
    override val forceLockPolicyTitle = "Remote Lock Policy"
    override val forceLockPolicyBody = "Declares force-lock & wipe-data admin capabilities in device_admin_policies.xml."
    override val fleetComplianceTitle = "Fleet Compliance Matrix"
    override val policiesModeCompliance = "Compliance"
    override val policiesModeUnenroll = "Unenroll"
    override val unenrollViewTitle = "Server-Authorized Unenrollment"
    override val unenrollBannerTitle = "Cryptographic Revocation & Safe Release"
    override val unenrollBannerBody = "Revokes the device's AndroidKeyStore enrollment certificate, clears active MDM policies, and safely deactivates Device Admin without exploits or silent lock bypasses."
    override val kpiActiveCerts = "Active Certs"
    override val kpiRevokedCerts = "Revoked"
    override val kpiProfilesWiped = "Wiped"
    override val unenrollWorkflowTitle = "Unenrollment Workflow"
    override val workflowStepSelect = "Select"
    override val workflowStepAuthorize = "Authorize"
    override val workflowStepComplete = "Execute"
    override val optRevokeCertTitle = "Revoke Device Certificate"
    override val optRevokeCertDesc = "Delete the device's AndroidKeyStore EC identity key & mark REVOKED."
    override val optWipeProfileTitle = "Wipe MDM Profile & Policies"
    override val optWipeProfileDesc = "Clear lock/camera restrictions, reset to Personal profile & deactivate admin."
    override val optReleaseZeroTouchTitle = "Release for Personal Setup"
    override val optReleaseZeroTouchDesc = "Mark RELEASED in the fleet registry so future resets skip MDM setup."
    override val revocationReasonLabel = "Authorization Reason"
    override val revocationReasonHint = "Optional audit note (e.g. Ticket #4821)"
    override val reasonContractEnded = "Contract Ended"
    override val reasonDeviceReturned = "Device Returned"
    override val reasonLostCompromised = "Compromised"
    override val reasonUpgrade = "Hardware Upgrade"
    override val authorizeUnenrollButton = "Authorize Unenroll & Wipe"
    override val revokeCertOnlyButton = "Revoke Cert Only"
    override val confirmAuthTitle = "Confirm Server Authorization"
    override val confirmAuthBody = "This queues an audited server command that executes immediately on online devices and cannot be undone once keys are deleted."
    override val unenrollTypePrompt = "Type word to confirm"
    override val unenrollConfirmWord = "UNENROLL"
    override val revokeConfirmWord = "REVOKE"
    override val managedCertsTitle = "Device Certificates & Profiles"
    override val certActiveLabel = "CERT ACTIVE"
    override val certRevokedLabel = "CERT REVOKED"
    override val certNoneLabel = "NO CERT"
    override val profileWipedBadge = "PROFILE WIPED"
    override val reissueCertButton = "Re-issue & Enroll"
    override val unenrollQueueTitle = "Revocation & Unenrollment Queue"
    override val cmdRevokeCert = "Revoke Certificate"
    override val exportReportButton = "Export"
    override val exportDialogTitle = "Export Fleet Report"
    override val exportDialogSubtitle = "Save live telemetry stats and Device Admin compliance data using Android's system file picker (no storage permission required)."
    override val exportScopeLabel = "Report Scope"
    override val exportFormatLabel = "File Format"
    override val scopeCombined = "Combined"
    override val scopeTelemetry = "Telemetry"
    override val scopeCompliance = "Compliance"
    override val exportSaveButton = "Save"
    override val exportShareButton = "Share Report Text"
    override val policiesModeKiosk = "Kiosk"
    override val kioskTitle = "Kiosk & App Locking"
    override val kioskOwnerActiveBadge = "DEVICE OWNER"
    override val kioskOwnerRequiredBadge = "PINNING PREVIEW"
    override val kioskOwnerNotice = "Provision MeshMDM as Device Owner via ADB on a reset device to enforce full Lock Task allowlists and system restrictions. Without Device Owner, Start Kiosk uses Android Screen Pinning preview."
    override val kioskActiveBadge = "KIOSK ACTIVE"
    override val kioskStandardBadge = "STANDARD MODE"
    override val startKioskButton = "Start Kiosk Mode"
    override val exitKioskButton = "Exit Kiosk Mode"
    override val saveKioskPolicyButton = "Save Policy"
    override val kioskRestrictionsTitle = "Settings & System Restrictions"
    override val restrictAppsControlTitle = "Lock App Controls"
    override val restrictAppsControlDesc = "DISALLOW_APPS_CONTROL · Prevents force-stopping or clearing managed apps."
    override val restrictAccountsTitle = "Lock Account Changes"
    override val restrictAccountsDesc = "DISALLOW_MODIFY_ACCOUNTS · Prevents adding or removing accounts."
    override val restrictWifiTitle = "Lock Wi-Fi Settings"
    override val restrictWifiDesc = "DISALLOW_CONFIG_WIFI · Prevents changing Wi-Fi networks."
    override val restrictResetTitle = "Block Factory Reset"
    override val restrictResetDesc = "DISALLOW_FACTORY_RESET · Prevents reset from Settings menu."
    override val restrictDebuggingTitle = "Block USB Debugging"
    override val restrictDebuggingDesc = "DISALLOW_DEBUGGING_FEATURES · Applies only under MeshMDM Device Owner."
    override val restrictUnknownTitle = "Block Unknown Sources"
    override val restrictUnknownDesc = "DISALLOW_INSTALL_UNKNOWN_SOURCES · Prevents sideloading APKs."
    override val kioskAllowlistTitle = "Allowed Applications"
    override val kioskAllowlistSubtitle = "Only checked apps can run during Lock Task mode. MeshMDM stays pinned as controller."
    override val kioskSearchHint = "Filter installed apps…"
    override val controllerLockedLabel = "CONTROLLER"
    override val allowedAppsCountLabel = "Allowed Apps"
    override val activeRestrictionsCountLabel = "Restrictions"
    override val kioskTargetDeviceTitle = "Target Locked Device"
    override val kioskFilterLockedOnly = "Locked Only"
    override val kioskCustomPackageHint = "Add package ID (e.g. com.company.pos)"
    override val kioskAddPackageButton = "Add"
    override val kioskInvalidPackageError = "Enter a valid package ID (e.g. com.example.app)"
    override val kioskRemoteTargetNote = "Configuring remote device allowlist. Changes sync to Firestore and apply when the device checks in."
    override val kioskNoLockedDevicesNote = "No locked devices found. Showing all fleet devices."
    override val telemetryModeHardware = "Hardware"
    override val telemetryModeUsage = "App Usage"
    override val appUsageTitle = "App Usage & Screen Time"
    override val usageAccessTitle = "Usage Access Required"
    override val usageAccessBody = "Enable Usage Access for MeshMDM in Android Settings to read real daily foreground app usage via UsageStatsManager."
    override val grantUsageAccessButton = "Grant Access"
    override val screenTimeLimitTitle = "Daily Screen Time Limit"
    override val screenTimeUsedLabel = "Today"
    override val unlimitedLabel = "No Limit"
    override val saveLimitButton = "Save Limit"
    override val withinLimitBadge = "WITHIN LIMIT"
    override val nearLimitBadge = "NEAR LIMIT"
    override val overLimitBadge = "OVER LIMIT"
    override val topAppsTitle = "Top Applications Today"
    override val noUsageDataTitle = "No foreground usage recorded yet"
    override val noUsageDataBody = "Use apps on this device today and tap Refresh to inspect real UsageStatsManager activity."
    override val remoteUsageSummaryTitle = "Last Synced Usage Summary"
    override val topAppLabelText = "Most Used App"
    override val policiesModeGeoFence = "Geo-Fence"
    override val geoFenceTitle = "Geo-Fencing Policies"
    override val geoFenceSubtitle = "Define authorized location perimeters and auto-lock or alert on exit."
    override val geoFencePermissionBody = "Grant foreground location access to evaluate real coordinates against active perimeters during check-ins."
    override val geoFenceKpiZones = "Active Zones"
    override val geoFenceKpiInside = "Inside"
    override val geoFenceKpiBreached = "Breached"
    override val geoFenceRadarTitle = "Perimeter Radar"
    override val geoFenceNoFixNotice = "No GPS fix reported yet for the selected zone."
    override val geoFenceCheckNowButton = "Check Now"
    override val geoFenceNewZoneButton = "New Zone"
    override val geoFenceEditZoneTitle = "Configure Perimeter Zone"
    override val geoFenceZoneNameLabel = "Zone Name"
    override val geoFenceZoneNameHint = "e.g., HQ Office Campus"
    override val geoFenceLatLabel = "Latitude"
    override val geoFenceLngLabel = "Longitude"
    override val geoFenceUseCurrentLocButton = "Use Device Location"
    override val geoFenceRadiusLabel = "Authorized Radius"
    override val geoFenceActionLabel = "On Perimeter Exit"
    override val geoFenceActionAlertOnly = "Alert Only"
    override val geoFenceActionAutoLock = "Auto-Lock"
    override val geoFenceActionNotifyLock = "Alert + Lock"
    override val geoFenceTargetsLabel = "Target Devices"
    override val geoFenceAllDevicesTarget = "All Enrolled"
    override val geoFenceSaveZoneButton = "Save Zone"
    override val geoFenceInvalidCoordsError = "Enter valid latitude (-90..90) and longitude (-180..180)"
    override val geoFenceActiveZonesTitle = "Configured Zones"
    override val geoFenceNoZonesTitle = "No geo-fence zones yet"
    override val geoFenceNoZonesBody = "Create an authorized perimeter to monitor device locations and trigger alerts or automatic locking on exit."
    override val geoFenceFleetStatusTitle = "Fleet Perimeter Status"
    override val geoFenceInsideBadge = "INSIDE"
    override val geoFenceBreachedBadge = "BREACHED"
    override val geoFenceUnknownBadge = "NO FIX"
    override val geoFenceDistanceLabel = "Distance"
    override val cmdReboot = "Reboot"
    override val cmdRebootDesc = "Restart device via DevicePolicyManager.reboot()"
    override val confirmRebootTitle = "Reboot Selected Devices?"
    override val confirmRebootBody = "This queues an authorized REBOOT command for the selected device(s). Active sessions will restart once executed."
    override val rebootActionButton = "Dispatch Reboot"
    override val rebootOwnerNote = "Silent hardware reboot requires MeshMDM provisioned as Android Enterprise Device Owner."
    override val enrolledOnlyFilter = "Enrolled Only"
    override val securityComplianceSection = "Active Security Compliance"
    override val compliantDevicesLabel = "Compliant"
    override val attentionNeededLabel = "Attention"
    override val avgRamUsedLabel = "RAM Usage"
    override val certsActiveLabel = "Certs OK"
    override val complianceShortLabel = "Security"
    override val unenrollImpactTitle = "Pre-Flight Impact Summary"
    override val certFilterActive = "Active"
    override val certFilterRevoked = "Revoked"
    override val certFilterWiped = "Wiped"
    override val copyFingerprintDesc = "Copy SHA-256 fingerprint"
    override val quickSelectDevice = "Select"
    override val adminRemovedOnWipeLabel = "Admins"
    override val signInCancelledHint = "Sign-in was cancelled or rejected. If this keeps happening on a GitHub APK, verify the SHA-1 fingerprint below is added in Firebase Console."
    override val signingFingerprintTitle = "App Signing Fingerprint"
    override val signingFingerprintHint = "Add this APK's SHA-1 fingerprint in Firebase Console → Project Settings → Android App if Google Sign-In doesn't enter the app."
    override val copySha1Button = "Copy SHA-1"
    override val copySha256Button = "Copy SHA-256"
    override val sha1MatchesBadge = "KEY MATCH"
    override val sha1MismatchBadge = "CUSTOM KEY"
    override val biometricLockTitle = "Fingerprint Lock Active"
    override val biometricLockSubtitle = "Verify with your fingerprint or screen lock to open MeshMDM."
    override val biometricUnlockButton = "Unlock with Fingerprint"
    override val biometricSwitchAccount = "Sign out / Switch account"
    override val biometricPromptTitle = "Unlock MeshMDM"
    override val biometricPromptSubtitle = "Confirm your fingerprint or device credential"
    override val biometricPromptNegative = "Cancel"
    override val biometricCardTitle = "Fingerprint App Lock"
    override val biometricCardBody = "Protects your signed-in MeshMDM console with Android BiometricPrompt (fingerprint / screen lock) on app launch and resume."
    override val biometricEnabledBadge = "ON"
    override val biometricDisabledBadge = "OFF"
    override val biometricNotEnrolledBadge = "NOT SET UP"
    override val biometricUnavailableBadge = "UNAVAILABLE"
    override val biometricTestButton = "Verify Fingerprint"
    override val biometricLockNowDesc = "Lock app with fingerprint"
    override val biometricEnableSuccess = "Fingerprint lock enabled"
    override val biometricNotEnrolledMsg = "Add a fingerprint or screen lock in Android Settings first."
    override val fleetViewList = "Fleet List"
    override val fleetViewMesh = "Mesh Hub"
    override val meshHeroTitle = "Zero-Trust Mesh Relay"
    override val meshHeroSubtitle = "AES-256-GCM · ECDSA P-256 · Offline LAN UDP (47891)"
    override val meshGatewayOnline = "GATEWAY ONLINE"
    override val meshGatewayOffline = "OFFLINE MESH"
    override val meshRelayStart = "Start Relay"
    override val meshRelayStop = "Stop Relay"
    override val meshKpiTrusted = "Trusted"
    override val meshKpiRelayed = "Hops"
    override val meshKpiOutbox = "Outbox"
    override val meshKpiDropped = "Dropped"
    override val meshTopologyTitle = "Visual Mesh Topology"
    override val meshTopologyHint = "Tap any node to inspect IP, E2EE trust, hop path & gateway role."
    override val meshCloudCoreLabel = "Cloud Bridge"
    override val meshE2eeTitle = "Zero-Trust E2EE Crypto"
    override val meshE2eeBody = "Every mesh packet is encrypted with AES-256-GCM and signed with your AndroidKeyStore EC P-256 identity key."
    override val meshRunSelfTest = "Run Tamper Test"
    override val meshRotateKey = "Rotate Key"
    override val meshSelfTestPassed = "E2EE & Tamper Defense PASSED"
    override val meshSelfTestFailed = "Security self-test failed"
    override val meshPairingTitle = "Trusted Peer Handshake"
    override val meshPairingBody = "Share this signed pairing QR/token with another MeshMDM device to authorize encrypted peer-to-peer relay."
    override val meshGenerateQr = "Show Pairing QR"
    override val meshImportTokenHint = "Paste MESHMDM-PAIR-v1:… token"
    override val meshPairNodeButton = "Trust & Pair Node"
    override val meshTrustedPeersTitle = "Authorized Trusted Peers"
    override val meshNoTrustedPeers = "No peers paired yet. Untrusted LAN packets are automatically dropped."
    override val meshRevokePeer = "Revoke"
    override val meshBridgeTitle = "Hybrid Cloud-to-Mesh Bridge"
    override val meshBridgeBody = "Buffers offline events until validated internet returns, then flushes pending logs to Firestore and broadcasts policies."
    override val meshSendBeaconButton = "Broadcast E2EE"
    override val meshFlushOutboxButton = "Flush to Cloud"
    override val meshPacketLogTitle = "Live Mesh Packet Feed"
    override val meshNoPacketsYet = "Start LAN Relay or broadcast an E2EE beacon to inspect real packets."
    override val doQrCardTitle = "Enterprise Device Owner QR"
    override val doQrCardBody = "Tap 6 times on a factory-reset Android welcome screen and scan this official provisioning QR to grant Device Owner control."
    override val doQrUrlLabel = "APK Download URL (HTTPS)"
    override val doQrWifiSsidLabel = "Wi-Fi SSID (optional)"
    override val doQrWifiPassLabel = "Wi-Fi Password (optional)"
    override val doQrSkipEncLabel = "Skip encryption step"
    override val doQrLeaveAppsLabel = "Keep all system apps"
    override val doQrCopyJson = "Copy JSON"
    override val doQrShareJson = "Share"
    override val doQrChecksumLabel = "Signature Checksum (URL-Safe Base64 SHA-256)"
    override val doQrScanHint = "Provisioning QR uses this APK's live signing certificate checksum."
}

object BengaliStrings : AppStrings {
    override val appName = "MeshMDM"
    override val authSubtitle = "অনুমোদিত এন্টারপ্রাইজ ডিভাইস ম্যানেজমেন্ট ও লাইভ টেলিমেট্রি কনসোল"
    override val authBullet1 = "রিয়েল-টাইম টেলিমেট্রি: ব্যাটারি, স্টোরেজ, RAM, নেটওয়ার্ক ও OS প্যাচ"
    override val authBullet2 = "ইনস্ট্যান্ট রিমোট কমান্ড: সিঙ্ক, নোটিফিকেশন, রিং অ্যালার্ট ও লক"
    override val authBullet3 = "অফিসিয়াল সার্ভার-অনুমোদিত পলিসি রিলিজ ও আন-এনরোলমেন্ট"
    override val signInWithGoogle = "Google দিয়ে সাইন ইন করুন"
    override val signingIn = "সংযোগ হচ্ছে…"
    override val signOut = "সাইন আউট"
    override val legalFooter = "শুধুমাত্র বৈধ ডিভাইস ম্যানেজমেন্টের জন্য। কোনো অবৈধ বাইপাস টুল নেই।"
    override val navFleet = "ডিভাইস"
    override val navCommands = "কমান্ড"
    override val navPolicies = "পলিসি"
    override val navAudit = "অডিট"
    override val heroTitle = "কন্ট্রোল প্লেন সক্রিয়"
    override val heroSubtitle = "রিয়েল-টাইম Firestore সিঙ্ক · নিরাপদ অ্যাকাউন্ট আইসোলেশন"
    override val kpiTotal = "ডিভাইস"
    override val kpiEnrolled = "এনরোল্ড"
    override val kpiPending = "পেন্ডিং"
    override val kpiBattery = "গড় ব্যাটারি"
    override val enrollThisDevice = "ডিভাইস এনরোল করুন"
    override val syncNow = "সিঙ্ক করুন"
    override val activeAlertStop = "অ্যালার্ট বন্ধ করুন"
    override val activeAlertPrefix = "রিমোট রিং অ্যালার্ট চলছে"
    override val thisDeviceTag = "এই ডিভাইস"
    override val enrolled = "এনরোল্ড"
    override val personal = "পার্সোনাল"
    override val released = "রিলিজড"
    override val adminActive = "অ্যাডমিন সক্রিয়"
    override val adminInactive = "অ্যাডমিন বন্ধ"
    override val deviceOwner = "ডিভাইস ওনার"
    override val noDevicesTitle = "এখনও কোনো ডিভাইস এনরোল করা নেই"
    override val noDevicesBody = "হার্ডওয়্যার টেলিমেট্রি পাঠানো ও রিমোট কমান্ড রিসিভ করতে এই ডিভাইসটি এনরোল করুন।"
    override val battery = "ব্যাটারি"
    override val storage = "স্টোরেজ"
    override val ram = "মেমোরি"
    override val network = "নেটওয়ার্ক"
    override val osVersion = "অ্যান্ড্রয়েড"
    override val securityPatch = "সিকিউরিটি প্যাচ"
    override val temperature = "তাপমাত্রা"
    override val lastSeen = "সর্বশেষ চেক-ইন"
    override val location = "লোকেশন"
    override val policyProfile = "পলিসি প্রোফাইল"
    override val commandCenterTitle = "রিমোট কমান্ড কনসোল"
    override val selectTargetDevice = "টার্গেট ডিভাইস"
    override val commandMessageLabel = "মেসেজ পেলোড (ঐচ্ছিক)"
    override val commandMessageHint = "যেমন: পলিসি আপডেট চেক করুন"
    override val dispatchCommand = "কমান্ড পাঠান"
    override val recentCommands = "কমান্ড কিউ ও ইতিহাস"
    override val noCommandsTitle = "কোনো কমান্ড নেই"
    override val noCommandsBody = "উপরের তালিকা থেকে একটি ডিভাইস সিলেক্ট করে রিমোট কমান্ড পাঠান।"
    override val cmdSync = "টেলিমেট্রি সিঙ্ক"
    override val cmdSyncDesc = "নতুন ব্যাটারি, স্টোরেজ, RAM ও নেটওয়ার্ক ডেটা আনুন"
    override val cmdNotify = "নোটিফিকেশন পাঠান"
    override val cmdNotifyDesc = "ডিভাইসে একটি জরুরি সিস্টেম নোটিফিকেশন দেখান"
    override val cmdRing = "রিং ও ভাইব্রেট"
    override val cmdRingDesc = "ডিভাইস খুঁজতে সাউন্ড অ্যালার্ট বাজান"
    override val cmdLock = "স্ক্রিন লক"
    override val cmdLockDesc = "DevicePolicyManager.lockNow() চালু করুন"
    override val cmdRelease = "পার্সোনাল মার্ক"
    override val cmdReleaseDesc = "ডিভাইসটিকে Personal / Released হিসেবে চিহ্নিত করুন"
    override val cmdUnenroll = "রিমোট আন-এনরোল"
    override val cmdUnenrollDesc = "সার্ভার থেকে MDM প্রোফাইল ও অ্যাডমিন নিরাপদে রিলিজ করুন"
    override val policiesTitle = "ডিভাইস অ্যাডমিন ও পলিসি"
    override val deviceAdminCardTitle = "অ্যান্ড্রয়েড ডিভাইস অ্যাডমিন"
    override val deviceAdminCardBody = "বৈধভাবে রিমোট স্ক্রিন লক করার অনুমতি দেয়। আন-এনরোল কমান্ডে বা সেটিংস থেকে যেকোনো সময় বন্ধ করা যাবে।"
    override val enableDeviceAdmin = "অ্যাডমিন চালু করুন"
    override val disableDeviceAdmin = "অ্যাডমিন বন্ধ করুন"
    override val deviceOwnerCardTitle = "ডিভাইস ওনার (এন্টারপ্রাইজ)"
    override val deviceOwnerCardBody = "ফ্যাক্টরি রিসেট করা টেস্ট ডিভাইসে পূর্ণ Android Enterprise কন্ট্রোলের জন্য ADB কমান্ড:"
    override val copyCommand = "কপি করুন"
    override val copiedSnackbar = "ক্লিপবোর্ডে কপি হয়েছে"
    override val heartbeatInterval = "টেলিমেট্রি বিরতি"
    override val locationConsentTitle = "লোকেশন টেলিমেট্রি (ঐচ্ছিক)"
    override val locationConsentBody = "শুধুমাত্র ফোরগ্রাউন্ডে আনুমানিক লোকেশন শেয়ার করার অনুমতি।"
    override val grantLocation = "অনুমতি দিন"
    override val notificationPermissionTitle = "অ্যালার্ট নোটিফিকেশন"
    override val notificationPermissionBody = "Android 13+ এ রিমোট NOTIFY কমান্ড দেখানোর জন্য প্রয়োজন।"
    override val grantNotification = "চালু করুন"
    override val auditTitle = "অডিট লগ ও গাইড"
    override val clearLogs = "মুছুন"
    override val noLogsTitle = "কোনো অডিট লগ নেই"
    override val noLogsBody = "এনরোলমেন্ট, সিঙ্ক, কমান্ড ও আন-এনরোলমেন্ট লগ এখানে সংরক্ষিত থাকে।"
    override val tabLogs = "অডিট লগ"
    override val tabGuide = "আর্কিটেকচার"
    override val guideSection1Title = "১. সার্ভার থেকে অথরাইজেশন রিমুভ (Unenroll)"
    override val guideSection1Body = "বৈধ MDM সার্ভারে ডিভাইসটি নিবন্ধিত থাকে। অ্যাডমিন UNENROLL কমান্ড পাঠালে ইন্টারনেট পাওয়া মাত্রই ক্লায়েন্ট অ্যাপ পলিসি প্রোফাইল ও ডিভাইস অ্যাডমিন নিরাপদে সরিয়ে নেয়।"
    override val guideSection2Title = "২. জিরো-টাচ প্রোভিশনিং ও ডিভাইস ওনার"
    override val guideSection2Body = "কর্পোরেট পোর্টালে ডিভাইসকে 'Personal' বা 'Released' মার্ক করে দিলে রিসেটের পর MDM সেটআপ আর ডাউনলোড হয় না।"
    override val guideSection3Title = "৩. রিয়েল-টাইম কমান্ড আর্কিটেকচার"
    override val guideSection3Body = "MeshMDM রিয়েল-টাইম Firestore স্ন্যাপশট লিসেনার ব্যবহার করে (MQTT/WebSocket-এর মতো), যাতে অফলাইনে কমান্ড কিউ হয়ে অনলাইনে সাথে সাথে কার্যকর হয়।"
    override val guideSafetyTitle = "নিরাপত্তা ও আইনি সতর্কতা"
    override val guideSafetyBody = "শুধুমাত্র বৈধ সার্ভার-ভিত্তিক আনলক/আন-এনরোল নিরাপদ ও আইনসম্মত। চুরি বা লক করা ডিভাইসে EDL ফ্ল্যাশিং বা অবৈধ বাইপাস সাইবার ক্রাইম ও ফোন ব্রিক হওয়ার ঝুঁকি তৈরি করে।"
    override val detailTitle = "ডিভাইসের বিস্তারিত"
    override val quickActions = "দ্রুত রিমোট অ্যাকশন"
    override val confirmUnenrollTitle = "রিমোট আন-এনরোল নিশ্চিত করবেন?"
    override val confirmUnenrollBody = "এটি অফিসিয়াল UNENROLL কমান্ড পাঠিয়ে MDM প্রোফাইল রিলিজ করবে এবং ডিভাইস অ্যাডমিন বন্ধ করবে।"
    override val confirm = "আন-এনরোল"
    override val cancel = "বাতিল"
    override val reEnrollDevice = "পুনরায় এনরোল"
    override val deleteRecord = "রেকর্ড মুছুন"
    override val errorRetry = "আবার চেষ্টা"
    override val statusPending = "পেন্ডিং"
    override val statusExecuted = "সম্পন্ন"
    override val statusFailed = "ব্যর্থ"
    override val statusRequiresAdmin = "অ্যাডমিন লাগবে"
    override val renameDevice = "ডিভাইসের নাম"
    override val save = "সংরক্ষণ"
    override val securityControlsTitle = "সিকিউরিটি ডিসপ্যাচ অ্যাকশন"
    override val otherCommandsTitle = "টেলিমেট্রি ও ইউটিলিটি"
    override val selectAll = "সব সিলেক্ট"
    override val clearSelection = "মুছুন"
    override val selectedCountSuffix = "টি নির্বাচিত"
    override val adminReadyLabel = "অ্যাডমিন প্রস্তুত"
    override val lockedBadge = "লকড"
    override val cmdUnlock = "আনলক"
    override val cmdUnlockDesc = "MDM লক পলিসি রিলিজ করে ইউজারকে আনলকের নোটিফিকেশন দিন"
    override val cmdWipe = "ফ্যাক্টরি ওয়াইপ"
    override val cmdWipeDesc = "DevicePolicyManager.wipeData() দিয়ে ডিভাইস রিসেট করুন"
    override val confirmWipeTitle = "ফ্যাক্টরি ওয়াইপ নিশ্চিত করবেন?"
    override val confirmWipeBody = "নির্বাচিত ডিভাইসগুলোতে FACTORY_WIPE কমান্ড পাঠানো হবে। হার্ডওয়্যার ওয়াইপ সক্রিয় থাকলে সমস্ত ডেটা স্থায়ীভাবে মুছে যাবে।"
    override val wipeTypePrompt = "নিশ্চিত করতে WIPE লিখুন"
    override val wipeConfirmWord = "WIPE"
    override val armHardwareWipeLabel = "লাইভ হার্ডওয়্যার ওয়াইপ সক্রিয় করুন"
    override val armHardwareWipeDesc = "বন্ধ থাকলে এই টেস্ট ডিভাইসটি রিসেট না করে নিরাপদে রিলিজ ও অডিট লগ করবে।"
    override val wipeActionButton = "ওয়াইপ পাঠান"
    override val pendingWipeTitle = "হার্ডওয়্যার ওয়াইপ অনুরোধ এসেছে"
    override val pendingWipeBody = "এই ডিভাইসে FACTORY_WIPE কমান্ড এসেছে। সত্যিই ডেটা মুছে ফেলতে চাইলে নিচে নিশ্চিত করুন।"
    override val executeWipeNow = "ডিভাইস রিসেট করুন"
    override val markSafeReleased = "শুধু নিরাপদ রিলিজ"
    override val filterAll = "সব"
    override val filterPending = "পেন্ডিং"
    override val filterSecurity = "সিকিউরিটি"
    override val filterExecuted = "সম্পন্ন"
    override val dispatchToSelectedPrefix = "পাঠান"
    override val navTelemetry = "টেলিমেট্রি"
    override val telemetryTitle = "লাইভ টেলিমেট্রি"
    override val liveLabel = "লাইভ"
    override val allDevicesLabel = "সব ডিভাইস"
    override val healthScoreLabel = "ফ্লিট হেলথ"
    override val batteryHealthSection = "ব্যাটারি হেলথ"
    override val chargingCountLabel = "চার্জ হচ্ছে"
    override val maxTempLabel = "সর্বোচ্চ তাপ"
    override val lowBattAlertsLabel = "লো ব্যাটারি"
    override val storageUsageSection = "স্টোরেজ ব্যবহার"
    override val usedLabel = "ব্যবহৃত"
    override val freeLabel = "খালি"
    override val memorySection = "RAM ব্যবহার"
    override val networkSection = "নেটওয়ার্ক সংযোগ"
    override val localIpLabel = "IP"
    override val batteryHealthStatusLabel = "হেলথ"
    override val complianceScoreLabel = "পলিসি কমপ্লায়েন্স"
    override val checkPoliciesButton = "চেক করুন"
    override val passwordPolicyTitle = "পাসওয়ার্ড ও স্ক্রিন লক"
    override val passwordPolicyBody = "ডিভাইসে নিরাপদ PIN, প্যাটার্ন, পাসওয়ার্ড বা বায়োমেট্রিক লক সেট আছে কি না তা যাচাই করে।"
    override val compliantLabel = "সুরক্ষিত"
    override val nonCompliantLabel = "সেট করা প্রয়োজন"
    override val setScreenLockAction = "সিকিউরিটি সেটিংস"
    override val cameraPolicyTitle = "ক্যামেরা পলিসি"
    override val cameraPolicyBody = "DevicePolicyManager এর মাধ্যমে ক্যামেরা চালু বা বন্ধ রাখার স্ট্যাটাস ট্র্যাক করে।"
    override val cameraDisabledLabel = "বন্ধ"
    override val cameraAllowedLabel = "চালু"
    override val encryptionPolicyTitle = "স্টোরেজ এনক্রিপশন"
    override val encryptionPolicyBody = "ডিভাইসের প্রকৃত হার্ডওয়্যার এনক্রিপশন অবস্থা DevicePolicyManager থেকে প্রদর্শন করে।"
    override val forceLockPolicyTitle = "রিমোট লক পলিসি"
    override val forceLockPolicyBody = "device_admin_policies.xml এ force-lock ও wipe-data অনুমতি যুক্ত আছে।"
    override val fleetComplianceTitle = "ফ্লিট কমপ্লায়েন্স তালিকা"
    override val policiesModeCompliance = "কমপ্লায়েন্স"
    override val policiesModeUnenroll = "আন-এনরোল"
    override val unenrollViewTitle = "সার্ভার-অনুমোদিত আন-এনরোলমেন্ট"
    override val unenrollBannerTitle = "সার্টিফিকেট বাতিল ও নিরাপদ রিলিজ"
    override val unenrollBannerBody = "AndroidKeyStore এনরোলমেন্ট সার্টিফিকেট বাতিল করে, সক্রিয় MDM পলিসি মুছে ফেলে এবং নিরাপদে Device Admin বন্ধ করে।"
    override val kpiActiveCerts = "সক্রিয় সার্টি."
    override val kpiRevokedCerts = "বাতিল"
    override val kpiProfilesWiped = "ওয়াইপড"
    override val unenrollWorkflowTitle = "আন-এনরোলমেন্ট ওয়ার্কফ্লো"
    override val workflowStepSelect = "নির্বাচন"
    override val workflowStepAuthorize = "অনুমোদন"
    override val workflowStepComplete = "কার্যকর"
    override val optRevokeCertTitle = "ডিভাইস সার্টিফিকেট বাতিল করুন"
    override val optRevokeCertDesc = "AndroidKeyStore কী মুছে ফেলুন ও REVOKED চিহ্নিত করুন।"
    override val optWipeProfileTitle = "MDM প্রোফাইল ও পলিসি ওয়াইপ করুন"
    override val optWipeProfileDesc = "লক/ক্যামেরা পলিসি মুছে Personal প্রোফাইলে রিসেট ও অ্যাডমিন বন্ধ করুন।"
    override val optReleaseZeroTouchTitle = "পার্সোনাল সেটআপের জন্য রিলিজ"
    override val optReleaseZeroTouchDesc = "ডিভাইসটিকে RELEASED মার্ক করুন যাতে রিসেটের পর MDM না আসে।"
    override val revocationReasonLabel = "অনুমোদনের কারণ"
    override val revocationReasonHint = "ঐচ্ছিক অডিট নোট"
    override val reasonContractEnded = "চুক্তি শেষ"
    override val reasonDeviceReturned = "ডিভাইস ফেরত"
    override val reasonLostCompromised = "নিরাপত্তা ঝুঁকি"
    override val reasonUpgrade = "হার্ডওয়্যার আপগ্রেড"
    override val authorizeUnenrollButton = "আন-এনরোল ও ওয়াইপ অনুমোদন"
    override val revokeCertOnlyButton = "শুধু সার্টিফিকেট বাতিল"
    override val confirmAuthTitle = "সার্ভার অনুমোদন নিশ্চিত করুন"
    override val confirmAuthBody = "এটি অডিটেড সার্ভার কমান্ড পাঠাবে যা অনলাইন ডিভাইসে সাথে সাথে কার্যকর হবে।"
    override val unenrollTypePrompt = "নিশ্চিত করতে শব্দটি লিখুন"
    override val unenrollConfirmWord = "UNENROLL"
    override val revokeConfirmWord = "REVOKE"
    override val managedCertsTitle = "ডিভাইস সার্টিফিকেট ও প্রোফাইল"
    override val certActiveLabel = "সার্টি. সক্রিয়"
    override val certRevokedLabel = "সার্টি. বাতিল"
    override val certNoneLabel = "সার্টি. নেই"
    override val profileWipedBadge = "প্রোফাইল ওয়াইপড"
    override val reissueCertButton = "পুনরায় ইস্যু ও এনরোল"
    override val unenrollQueueTitle = "বাতিল ও আন-এনরোল কিউ"
    override val cmdRevokeCert = "সার্টিফিকেট বাতিল"
    override val exportReportButton = "এক্সপোর্ট"
    override val exportDialogTitle = "ফ্লিট রিপোর্ট এক্সপোর্ট"
    override val exportDialogSubtitle = "লাইভ টেলিমেট্রি ও কমপ্লায়েন্স ডেটা CSV বা JSON ফরম্যাটে সেভ করুন (স্টোরেজ পারমিশন লাগবে না)।"
    override val exportScopeLabel = "রিপোর্টের ধরন"
    override val exportFormatLabel = "ফাইল ফরম্যাট"
    override val scopeCombined = "সম্পূর্ণ"
    override val scopeTelemetry = "টেলিমেট্রি"
    override val scopeCompliance = "কমপ্লায়েন্স"
    override val exportSaveButton = "সেভ করুন"
    override val exportShareButton = "রিপোর্ট শেয়ার করুন"
    override val policiesModeKiosk = "কিওস্ক"
    override val kioskTitle = "কিওস্ক ও অ্যাপ লকিং"
    override val kioskOwnerActiveBadge = "ডিভাইস ওনার"
    override val kioskOwnerRequiredBadge = "পিনিং প্রিভিউ"
    override val kioskOwnerNotice = "পূর্ণ Lock Task অ্যাপ লিস্ট ও সিস্টেম রেস্ট্রিকশন প্রয়োগ করতে রিসেট ডিভাইসে MeshMDM-কে Device Owner হিসেবে সেট করুন। এটি ছাড়া স্ক্রিন পিনিং প্রিভিউ কাজ করবে।"
    override val kioskActiveBadge = "কিওস্ক চালু"
    override val kioskStandardBadge = "সাধারণ মোড"
    override val startKioskButton = "কিওস্ক মোড চালু"
    override val exitKioskButton = "কিওস্ক বন্ধ করুন"
    override val saveKioskPolicyButton = "পলিসি সেভ"
    override val kioskRestrictionsTitle = "সেটিংস ও সিস্টেম রেস্ট্রিকশন"
    override val restrictAppsControlTitle = "অ্যাপ কন্ট্রোল লক"
    override val restrictAppsControlDesc = "DISALLOW_APPS_CONTROL · অ্যাপ ডেটা মোছা বা ফোর্স-স্টপ বন্ধ করে।"
    override val restrictAccountsTitle = "অ্যাকাউন্ট পরিবর্তন লক"
    override val restrictAccountsDesc = "DISALLOW_MODIFY_ACCOUNTS · নতুন অ্যাকাউন্ট যোগ/মোছা বন্ধ করে।"
    override val restrictWifiTitle = "Wi-Fi সেটিংস লক"
    override val restrictWifiDesc = "DISALLOW_CONFIG_WIFI · Wi-Fi নেটওয়ার্ক পরিবর্তন বন্ধ করে।"
    override val restrictResetTitle = "ফ্যাক্টরি রিসেট ব্লক"
    override val restrictResetDesc = "DISALLOW_FACTORY_RESET · সেটিংস থেকে রিসেট বন্ধ করে।"
    override val restrictDebuggingTitle = "USB ডিবাগিং ব্লক"
    override val restrictDebuggingDesc = "DISALLOW_DEBUGGING_FEATURES · শুধুমাত্র MeshMDM Device Owner-এর অধীনে।"
    override val restrictUnknownTitle = "অজানা APK ইনস্টল ব্লক"
    override val restrictUnknownDesc = "DISALLOW_INSTALL_UNKNOWN_SOURCES · সাইডলোড বন্ধ করে।"
    override val kioskAllowlistTitle = "অনুমোদিত অ্যাপ তালিকা"
    override val kioskAllowlistSubtitle = "Lock Task মোডে শুধুমাত্র নির্বাচিত অ্যাপগুলো চলবে। MeshMDM সবসময় সক্রিয় থাকবে।"
    override val kioskSearchHint = "অ্যাপ খুঁজুন…"
    override val controllerLockedLabel = "কন্ট্রোলার"
    override val allowedAppsCountLabel = "অনুমোদিত"
    override val activeRestrictionsCountLabel = "রেস্ট্রিকশন"
    override val kioskTargetDeviceTitle = "টার্গেট লকড ডিভাইস"
    override val kioskFilterLockedOnly = "শুধু লকড"
    override val kioskCustomPackageHint = "প্যাকেজ আইডি লিখুন (যেমন com.company.pos)"
    override val kioskAddPackageButton = "যোগ করুন"
    override val kioskInvalidPackageError = "সঠিক প্যাকেজ আইডি লিখুন (যেমন com.example.app)"
    override val kioskRemoteTargetNote = "রিমোট ডিভাইসের অনুমোদিত অ্যাপ তালিকা পরিবর্তন করছেন। সেভ করলে Firestore-এ সিঙ্ক হবে।"
    override val kioskNoLockedDevicesNote = "কোনো লকড ডিভাইস পাওয়া যায়নি। সব ডিভাইস দেখানো হচ্ছে।"
    override val telemetryModeHardware = "হার্ডওয়্যার"
    override val telemetryModeUsage = "অ্যাপ ব্যবহার"
    override val appUsageTitle = "অ্যাপ ব্যবহার ও স্ক্রিন টাইম"
    override val usageAccessTitle = "Usage Access অনুমতি প্রয়োজন"
    override val usageAccessBody = "সঠিক অ্যাপ ব্যবহারের পরিসংখ্যান দেখতে Android সেটিংস থেকে MeshMDM-এর জন্য Usage Access চালু করুন।"
    override val grantUsageAccessButton = "অনুমতি দিন"
    override val screenTimeLimitTitle = "দৈনিক স্ক্রিন টাইম সীমা"
    override val screenTimeUsedLabel = "আজ"
    override val unlimitedLabel = "সীমা নেই"
    override val saveLimitButton = "সীমা সেভ"
    override val withinLimitBadge = "সীমার মধ্যে"
    override val nearLimitBadge = "সীমার কাছে"
    override val overLimitBadge = "সীমা অতিক্রম"
    override val topAppsTitle = "আজকের শীর্ষ অ্যাপসমূহ"
    override val noUsageDataTitle = "এখনও কোনো ব্যবহারের ডেটা নেই"
    override val noUsageDataBody = "আজ ডিভাইসে অ্যাপ ব্যবহার করে Refresh ট্যাপ করলে আসল ডেটা দেখা যাবে।"
    override val remoteUsageSummaryTitle = "সর্বশেষ সিঙ্ক করা ব্যবহারের সারসংক্ষেপ"
    override val topAppLabelText = "সর্বাধিক ব্যবহৃত অ্যাপ"
    override val policiesModeGeoFence = "জিও-ফেন্স"
    override val geoFenceTitle = "জিও-ফেন্সিং পলিসি"
    override val geoFenceSubtitle = "অনুমোদিত লোকেশন সীমা নির্ধারণ করুন এবং বাইরে গেলে অ্যালার্ট বা অটো-লক চালু করুন।"
    override val geoFencePermissionBody = "চেক-ইনের সময় আসল লোকেশন যাচাই করতে ফোরগ্রাউন্ড লোকেশন অনুমতি দিন।"
    override val geoFenceKpiZones = "সক্রিয় জোন"
    override val geoFenceKpiInside = "ভিতরে"
    override val geoFenceKpiBreached = "বাইরে"
    override val geoFenceRadarTitle = "পেরিমিটার রাডার"
    override val geoFenceNoFixNotice = "এই জোনের জন্য এখনও কোনো GPS লোকেশন পাওয়া যায়নি।"
    override val geoFenceCheckNowButton = "চেক করুন"
    override val geoFenceNewZoneButton = "নতুন জোন"
    override val geoFenceEditZoneTitle = "পেরিমিটার জোন সেটআপ"
    override val geoFenceZoneNameLabel = "জোনের নাম"
    override val geoFenceZoneNameHint = "যেমন: হেড অফিস ক্যাম্পাস"
    override val geoFenceLatLabel = "অক্ষাংশ (Lat)"
    override val geoFenceLngLabel = "দ্রাঘিমাংশ (Lng)"
    override val geoFenceUseCurrentLocButton = "ডিভাইসের লোকেশন নিন"
    override val geoFenceRadiusLabel = "অনুমোদিত ব্যাসার্ধ"
    override val geoFenceActionLabel = "জোনের বাইরে গেলে অ্যাকশন"
    override val geoFenceActionAlertOnly = "শুধু অ্যালার্ট"
    override val geoFenceActionAutoLock = "অটো-লক"
    override val geoFenceActionNotifyLock = "অ্যালার্ট + লক"
    override val geoFenceTargetsLabel = "টার্গেট ডিভাইস"
    override val geoFenceAllDevicesTarget = "সব ডিভাইস"
    override val geoFenceSaveZoneButton = "জোন সেভ"
    override val geoFenceInvalidCoordsError = "সঠিক Latitude (-90..90) এবং Longitude (-180..180) লিখুন"
    override val geoFenceActiveZonesTitle = "সংরক্ষিত জোনসমূহ"
    override val geoFenceNoZonesTitle = "কোনো জিও-ফেন্স জোন নেই"
    override val geoFenceNoZonesBody = "ডিভাইসের অবস্থান মনিটর করতে ও বাইরে গেলে অ্যালার্ট/লক ট্রিগার করতে একটি জোন তৈরি করুন।"
    override val geoFenceFleetStatusTitle = "ফ্লিট পেরিমিটার অবস্থা"
    override val geoFenceInsideBadge = "ভিতরে"
    override val geoFenceBreachedBadge = "বাইরে"
    override val geoFenceUnknownBadge = "লোকেশন নেই"
    override val geoFenceDistanceLabel = "দূরত্ব"
    override val cmdReboot = "রিবুট"
    override val cmdRebootDesc = "DevicePolicyManager.reboot() দিয়ে ডিভাইস রিস্টার্ট করুন"
    override val confirmRebootTitle = "ডিভাইস রিবুট নিশ্চিত করবেন?"
    override val confirmRebootBody = "নির্বাচিত ডিভাইসগুলোতে REBOOT কমান্ড পাঠানো হবে এবং সক্রিয় সেশন রিস্টার্ট হবে।"
    override val rebootActionButton = "রিবুট পাঠান"
    override val rebootOwnerNote = "সাইলেন্ট রিমোট রিবুটের জন্য MeshMDM-কে Device Owner হিসেবে সেট থাকতে হবে।"
    override val enrolledOnlyFilter = "শুধু এনরোল্ড"
    override val securityComplianceSection = "সক্রিয় সিকিউরিটি কমপ্লায়েন্স"
    override val compliantDevicesLabel = "সুরক্ষিত"
    override val attentionNeededLabel = "মনোযোগ প্রয়োজন"
    override val avgRamUsedLabel = "RAM ব্যবহার"
    override val certsActiveLabel = "সার্টি. সক্রিয়"
    override val complianceShortLabel = "সিকিউরিটি"
    override val unenrollImpactTitle = "প্রভাবের সারসংক্ষেপ"
    override val certFilterActive = "সক্রিয়"
    override val certFilterRevoked = "বাতিল"
    override val certFilterWiped = "ওয়াইপড"
    override val copyFingerprintDesc = "SHA-256 ফিঙ্গারপ্রিন্ট কপি"
    override val quickSelectDevice = "নির্বাচন"
    override val adminRemovedOnWipeLabel = "অ্যাডমিন"
    override val signInCancelledHint = "সাইন-ইন বাতিল বা প্রত্যাখ্যাত হয়েছে। GitHub থেকে তৈরি APK-তে বারবার এমন হলে নিচের SHA-1 ফিঙ্গারপ্রিন্ট Firebase Console-এ যুক্ত করুন।"
    override val signingFingerprintTitle = "অ্যাপ সাইনিং ফিঙ্গারপ্রিন্ট"
    override val signingFingerprintHint = "Google লগইন করে অ্যাপে প্রবেশ না করলে এই APK-এর SHA-1 ফিঙ্গারপ্রিন্ট Firebase Console → Project Settings → Android App-এ যুক্ত করুন।"
    override val copySha1Button = "SHA-1 কপি"
    override val copySha256Button = "SHA-256 কপি"
    override val sha1MatchesBadge = "কী মিলেছে"
    override val sha1MismatchBadge = "ভিন্ন কী"
    override val biometricLockTitle = "ফিঙ্গারপ্রিন্ট লক সক্রিয়"
    override val biometricLockSubtitle = "MeshMDM খুলতে আপনার ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক যাচাই করুন।"
    override val biometricUnlockButton = "ফিঙ্গারপ্রিন্ট দিয়ে আনলক"
    override val biometricSwitchAccount = "সাইন আউট / অ্যাকাউন্ট বদলান"
    override val biometricPromptTitle = "MeshMDM আনলক করুন"
    override val biometricPromptSubtitle = "আপনার ফিঙ্গারপ্রিন্ট বা ডিভাইস লক নিশ্চিত করুন"
    override val biometricPromptNegative = "বাতিল"
    override val biometricCardTitle = "ফিঙ্গারপ্রিন্ট অ্যাপ লক"
    override val biometricCardBody = "সাইন-ইন করার পর প্রতিবার অ্যাপ খুললে বা ফিরে এলে Android BiometricPrompt (ফিঙ্গারপ্রিন্ট / স্ক্রিন লক) দিয়ে কনসোল সুরক্ষিত রাখবে।"
    override val biometricEnabledBadge = "চালু"
    override val biometricDisabledBadge = "বন্ধ"
    override val biometricNotEnrolledBadge = "সেট করা নেই"
    override val biometricUnavailableBadge = "সাপোর্ট নেই"
    override val biometricTestButton = "ফিঙ্গারপ্রিন্ট যাচাই করুন"
    override val biometricLockNowDesc = "ফিঙ্গারপ্রিন্ট দিয়ে লক করুন"
    override val biometricEnableSuccess = "ফিঙ্গারপ্রিন্ট লক চালু হয়েছে"
    override val biometricNotEnrolledMsg = "প্রথমে ফোনের Settings থেকে ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক সেট করুন।"
    override val fleetViewList = "ডিভাইস লিস্ট"
    override val fleetViewMesh = "মেশ হাব"
    override val meshHeroTitle = "জিরো-ট্রাস্ট মেশ রিলে"
    override val meshHeroSubtitle = "AES-256-GCM · ECDSA P-256 · অফলাইন LAN UDP (47891)"
    override val meshGatewayOnline = "গেটওয়ে অনলাইন"
    override val meshGatewayOffline = "অফলাইন মেশ"
    override val meshRelayStart = "রিলে চালু"
    override val meshRelayStop = "রিলে বন্ধ"
    override val meshKpiTrusted = "ট্রাস্টেড"
    override val meshKpiRelayed = "হপস"
    override val meshKpiOutbox = "আউটবক্স"
    override val meshKpiDropped = "ড্রপড"
    override val meshTopologyTitle = "ভিজ্যুয়াল মেশ টপোলজি"
    override val meshTopologyHint = "IP, E2EE ট্রাস্ট, হপ পথ ও গেটওয়ে অবস্থা দেখতে যেকোনো নোডে ট্যাপ করুন।"
    override val meshCloudCoreLabel = "ক্লাউড ব্রিজ"
    override val meshE2eeTitle = "জিরো-ট্রাস্ট E2EE সিকিউরিটি"
    override val meshE2eeBody = "প্রতিটি মেশ প্যাকেট AES-256-GCM এনক্রিপ্টেড এবং AndroidKeyStore EC P-256 কী দিয়ে স্বাক্ষরিত থাকে।"
    override val meshRunSelfTest = "ট্যাম্পার টেস্ট"
    override val meshRotateKey = "কী বদলান"
    override val meshSelfTestPassed = "E2EE ও ট্যাম্পার প্রতিরক্ষা সফল"
    override val meshSelfTestFailed = "সিকিউরিটি সেলফ-টেস্ট ব্যর্থ"
    override val meshPairingTitle = "ট্রাস্টেড পিয়ার পেয়ারিং"
    override val meshPairingBody = "এনক্রিপ্টেড মেশ রিলে অনুমোদন করতে এই সাইনড QR বা টোকেন অন্য MeshMDM ফোনে শেয়ার করুন।"
    override val meshGenerateQr = "পেয়ারিং QR দেখান"
    override val meshImportTokenHint = "MESHMDM-PAIR-v1:… টোকেন পেস্ট করুন"
    override val meshPairNodeButton = "ট্রাস্ট ও পেয়ার করুন"
    override val meshTrustedPeersTitle = "অনুমোদিত ট্রাস্টেড পিয়ার"
    override val meshNoTrustedPeers = "এখনও কোনো পিয়ার পেয়ার হয়নি। অপরিচিত LAN প্যাকেট স্বয়ংক্রিয়ভাবে বাতিল হবে।"
    override val meshRevokePeer = "বাতিল"
    override val meshBridgeTitle = "হাইব্রিড ক্লাউড-টু-মেশ ব্রিজ"
    override val meshBridgeBody = "অফলাইন লগ লোকাল আউটবক্সে জমা থাকে এবং ইন্টারনেট এলেই Firestore-এ সিঙ্ক হয়।"
    override val meshSendBeaconButton = "E2EE ব্রডকাস্ট"
    override val meshFlushOutboxButton = "ক্লাউডে সিঙ্ক"
    override val meshPacketLogTitle = "লাইভ মেশ প্যাকেট ফিড"
    override val meshNoPacketsYet = "আসল প্যাকেট দেখতে LAN রিলে চালু করুন বা E2EE ব্রডকাস্ট পাঠান।"
    override val doQrCardTitle = "এন্টারপ্রাইজ Device Owner QR"
    override val doQrCardBody = "ফ্যাক্টরি রিসেট করা ফোনের ওয়েলকাম স্ক্রিনে ৬ বার ট্যাপ করে এই অফিসিয়াল QR স্ক্যান করুন।"
    override val doQrUrlLabel = "APK ডাউনলোড URL (HTTPS)"
    override val doQrWifiSsidLabel = "Wi-Fi SSID (ঐচ্ছিক)"
    override val doQrWifiPassLabel = "Wi-Fi পাসওয়ার্ড (ঐচ্ছিক)"
    override val doQrSkipEncLabel = "এনক্রিপশন ধাপ স্কিপ করুন"
    override val doQrLeaveAppsLabel = "সব সিস্টেম অ্যাপ রাখুন"
    override val doQrCopyJson = "JSON কপি"
    override val doQrShareJson = "শেয়ার"
    override val doQrChecksumLabel = "সিগনেচার চেকসাম (URL-Safe Base64 SHA-256)"
    override val doQrScanHint = "এই QR-এ বর্তমান APK-এর আসল সাইনিং সার্টিফিকেট চেকসাম ব্যবহৃত হয়েছে।"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
