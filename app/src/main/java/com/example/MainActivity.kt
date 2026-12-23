package com.example

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.os.SystemClock
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.BiometricAvailability
import com.example.auth.BiometricLockManager
import com.example.auth.findActivity
import com.example.auth.signOutUser
import com.example.data.DeviceRecord
import com.example.data.MdmRepository
import com.example.data.UiState
import com.example.mdm.DeviceTelemetryCollector
import com.example.mdm.ExportFormat
import com.example.mdm.GeneratedReport
import com.example.mdm.KioskPolicyManager
import com.example.mdm.MeshDeviceAdminReceiver
import com.example.mdm.RemoteCommandExecutor
import com.example.mdm.ReportExporter
import com.example.mdm.ReportScope
import com.example.mdm.UsageStatsCollector
import com.example.mesh.CryptoSelfTestReport
import com.example.mesh.MeshCryptoEngine
import com.example.mesh.MeshLanTransport
import com.example.mesh.TrustedPeerStore
import com.example.ui.MdmViewModel
import com.example.ui.components.ExportReportDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.BengaliStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AuditScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.CommandsScreen
import com.example.ui.screens.DeviceDetailSheet
import com.example.ui.screens.FleetScreen
import com.example.ui.screens.PoliciesScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.MeshMdmTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MdmTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FLEET(Icons.Filled.Devices, Icons.Outlined.Devices),
    TELEMETRY(Icons.Filled.MonitorHeart, Icons.Outlined.MonitorHeart),
    COMMANDS(Icons.Filled.Terminal, Icons.Outlined.Terminal),
    POLICIES(Icons.Filled.Security, Icons.Outlined.Security),
    AUDIT(Icons.Filled.History, Icons.Outlined.History)
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            var language by remember { mutableStateOf(AppLanguage.EN) }
            val strings = if (language == AppLanguage.BN) BengaliStrings else EnglishStrings
            val toggleLanguage = {
                language = if (language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
            }

            CompositionLocalProvider(LocalAppStrings provides strings) {
                MeshMdmTheme(useBengali = language == AppLanguage.BN) {
                    MeshMdmRoot(
                        language = language,
                        onToggleLanguage = toggleLanguage
                    )
                }
            }
        }
    }
}

@Composable
private fun MeshMdmRoot(
    language: AppLanguage,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var biometricAvailability by remember {
        mutableStateOf(BiometricLockManager.checkAvailability(context))
    }
    var biometricLockEnabled by remember {
        mutableStateOf(BiometricLockManager.isLockEnabled(context))
    }
    var isSessionUnlocked by remember {
        val lockActive = BiometricLockManager.isLockEnabled(context) &&
            BiometricLockManager.checkAvailability(context) == BiometricAvailability.AVAILABLE
        mutableStateOf(!lockActive)
    }
    var backgroundedAtMs by remember { mutableStateOf(0L) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    DisposableEffect(lifecycleOwner, biometricLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAtMs = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val freshAvail = BiometricLockManager.checkAvailability(context)
                    biometricAvailability = freshAvail
                    val elapsed = if (backgroundedAtMs > 0L) {
                        SystemClock.elapsedRealtime() - backgroundedAtMs
                    } else 0L
                    if (
                        currentUser != null &&
                        biometricLockEnabled &&
                        freshAvail == BiometricAvailability.AVAILABLE &&
                        elapsed > 15_000L
                    ) {
                        isSessionUnlocked = false
                    }
                    backgroundedAtMs = 0L
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = language,
            onToggleLanguage = onToggleLanguage,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                // Grant immediate access right after interactive Google Sign-In
                isSessionUnlocked = true
            }
        )
    } else if (
        biometricLockEnabled &&
        biometricAvailability == BiometricAvailability.AVAILABLE &&
        !isSessionUnlocked
    ) {
        BiometricLockScreen(
            userEmail = user.email,
            language = language,
            onToggleLanguage = onToggleLanguage,
            onUnlocked = { isSessionUnlocked = true },
            onSignOut = {
                signOutUser(credentialManager, scope) {
                    isSessionUnlocked = false
                }
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedMdmConsole(
                currentUserId = user.uid,
                language = language,
                onToggleLanguage = onToggleLanguage,
                biometricAvailability = biometricAvailability,
                biometricLockEnabled = biometricLockEnabled,
                onBiometricLockEnabledChange = { enabled ->
                    BiometricLockManager.setLockEnabled(context, enabled)
                    biometricLockEnabled = enabled
                },
                onLockWithBiometric = { isSessionUnlocked = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMdmConsole(
    currentUserId: String,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    biometricAvailability: BiometricAvailability,
    biometricLockEnabled: Boolean,
    onBiometricLockEnabledChange: (Boolean) -> Unit,
    onLockWithBiometric: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MdmViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MdmViewModel(
                    repository = MdmRepository(db),
                    collector = DeviceTelemetryCollector(app),
                    commandExecutor = RemoteCommandExecutor(app),
                    currentUserId = currentUserId,
                    kioskPolicyManager = KioskPolicyManager(app),
                    usageStatsCollector = UsageStatsCollector(app)
                )
            }
        }
    )

    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val commandsState by viewModel.commandsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val geoFencesState by viewModel.geoFencesState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isAlertActive by viewModel.commandExecutor.isAlertActive.collectAsStateWithLifecycle()
    val adminActive by viewModel.localAdminActive.collectAsStateWithLifecycle()
    val deviceOwner by viewModel.localDeviceOwner.collectAsStateWithLifecycle()
    val localCompliance by viewModel.localCompliance.collectAsStateWithLifecycle()
    val localKiosk by viewModel.localKiosk.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val localUsage by viewModel.localUsage.collectAsStateWithLifecycle()
    val localCoordinates by viewModel.localCoordinates.collectAsStateWithLifecycle()
    val hasLocationPerm by viewModel.hasLocationPerm.collectAsStateWithLifecycle()
    val hasNotificationPerm by viewModel.hasNotificationPerm.collectAsStateWithLifecycle()
    val selectedHeartbeatSec by viewModel.selectedHeartbeatSec.collectAsStateWithLifecycle()
    val pendingWipePrompt by viewModel.pendingWipePrompt.collectAsStateWithLifecycle()

    val localDeviceLabel = remember {
        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().ifBlank { "MeshMDM Node" }
    }
    val meshCrypto = remember(context) { MeshCryptoEngine(context) }
    val trustedPeerStore = remember(context, meshCrypto) { TrustedPeerStore(context, meshCrypto) }
    val meshTransport = remember(context, meshCrypto, trustedPeerStore, viewModel.thisDeviceId) {
        MeshLanTransport(
            context = context,
            crypto = meshCrypto,
            peerStore = trustedPeerStore,
            localNodeId = viewModel.thisDeviceId,
            localDeviceName = localDeviceLabel
        )
    }
    val meshState by meshTransport.state.collectAsStateWithLifecycle()
    var localMeshFingerprint by remember { mutableStateOf(meshCrypto.getLocalFingerprint()) }
    var trustedPeers by remember { mutableStateOf(trustedPeerStore.listPeers()) }
    var selfTestReport by remember { mutableStateOf<CryptoSelfTestReport?>(null) }
    var pairingToken by remember {
        mutableStateOf(trustedPeerStore.generatePairingToken(viewModel.thisDeviceId, localDeviceLabel))
    }

    DisposableEffect(meshTransport) {
        onDispose { meshTransport.stopRelay() }
    }

    var activeTab by remember { mutableStateOf(MdmTab.FLEET) }
    var inspectedDevice by remember { mutableStateOf<DeviceRecord?>(null) }
    var exportDialogScope by remember { mutableStateOf<ReportScope?>(null) }
    var pendingExportPayload by remember {
        mutableStateOf<Triple<GeneratedReport, ExportFormat, ReportScope>?>(null)
    }

    val saveExportToUri: (android.net.Uri?) -> Unit = { uri ->
        val pending = pendingExportPayload
        pendingExportPayload = null
        if (uri != null && pending != null) {
            val (report, format, reportScope) = pending
            ReportExporter.writeToUri(context, uri, report.content).fold(
                onSuccess = {
                    viewModel.logReportExport(reportScope.name, format.label, report.deviceCount, "Saved")
                    scope.launch {
                        snackbarHostState.showSnackbar("Saved ${report.fileName}")
                    }
                },
                onFailure = { err ->
                    scope.launch {
                        snackbarHostState.showSnackbar(err.message ?: "Failed to save report")
                    }
                }
            )
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = saveExportToUri
    )

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = saveExportToUri
    )

    val adminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshLocalCapabilities()
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocalCapabilities()
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshLocalCapabilities()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLocalCapabilities()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Keep inspected device live with real-time snapshot updates
    val liveInspectedDevice = inspectedDevice?.let { current ->
        (devicesState as? UiState.Success)?.data?.firstOrNull { it.id == current.id } ?: current
    }

    if (liveInspectedDevice != null) {
        DeviceDetailSheet(
            device = liveInspectedDevice,
            isThisDevice = liveInspectedDevice.id == viewModel.thisDeviceId,
            onDismiss = { inspectedDevice = null },
            onSendCommand = { cmd -> viewModel.dispatchCommand(liveInspectedDevice, cmd, "") },
            onReEnroll = { viewModel.enrollOrSyncThisDevice(forceEnroll = true) },
            onRename = { newName -> viewModel.renameDevice(liveInspectedDevice.id, newName) },
            onDelete = { viewModel.deleteDeviceRecord(liveInspectedDevice.id) }
        )
    }

    val activeExportScope = exportDialogScope
    if (activeExportScope != null) {
        val exportableDevices = (devicesState as? UiState.Success)?.data.orEmpty()
        ExportReportDialog(
            devices = exportableDevices,
            initialScope = activeExportScope,
            onDismiss = { exportDialogScope = null },
            onSaveReport = { report, format, reportScope ->
                exportDialogScope = null
                pendingExportPayload = Triple(report, format, reportScope)
                when (format) {
                    ExportFormat.CSV -> createCsvLauncher.launch(report.fileName)
                    ExportFormat.JSON -> createJsonLauncher.launch(report.fileName)
                }
            },
            onShareReport = { report, format, reportScope ->
                exportDialogScope = null
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, report.fileName)
                    putExtra(Intent.EXTRA_TEXT, report.content)
                }
                val launched = runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, report.fileName))
                }.isSuccess
                if (launched) {
                    viewModel.logReportExport(reportScope.name, format.label, report.deviceCount, "Shared")
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar("No app available to share report")
                    }
                }
            }
        )
    }

    if (pendingWipePrompt != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissWipePromptSafeRelease() },
            title = { Text(strings.pendingWipeTitle) },
            text = {
                Text(
                    buildString {
                        append(strings.pendingWipeBody)
                        val note = pendingWipePrompt.orEmpty()
                        if (note.isNotBlank()) {
                            append("\n\n")
                            append(note)
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmExecuteHardwareWipe() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.executeWipeNow)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissWipePromptSafeRelease() }) {
                    Text(strings.markSafeReleased)
                }
            }
        )
    }

    val tabLabels = mapOf(
        MdmTab.FLEET to strings.navFleet,
        MdmTab.TELEMETRY to strings.navTelemetry,
        MdmTab.COMMANDS to strings.navCommands,
        MdmTab.POLICIES to strings.navPolicies,
        MdmTab.AUDIT to strings.navAudit
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("lang_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = language.toggleLabel,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (biometricLockEnabled && biometricAvailability == BiometricAvailability.AVAILABLE) {
                            IconButton(
                                onClick = onLockWithBiometric,
                                modifier = Modifier.testTag("lock_app_biometric_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = strings.biometricLockNowDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                viewModel.stopLocatorAlert()
                                signOutUser(credentialManager, scope)
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = strings.signOut,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        MdmTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab]
                                    )
                                },
                                label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MdmTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab]
                                    )
                                },
                                label = { Text(tabLabels[tab].orEmpty()) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 820.dp)) {
                        when (activeTab) {
                            MdmTab.FLEET -> FleetScreen(
                                devicesState = devicesState,
                                commandsState = commandsState,
                                thisDeviceId = viewModel.thisDeviceId,
                                isBusy = isBusy,
                                isAlertActive = isAlertActive,
                                onStopAlert = viewModel::stopLocatorAlert,
                                onEnrollOrSync = viewModel::enrollOrSyncThisDevice,
                                onDeviceSelected = { inspectedDevice = it },
                                localMeshFingerprint = localMeshFingerprint,
                                meshState = meshState,
                                trustedPeers = trustedPeers,
                                selfTestReport = selfTestReport,
                                pairingToken = pairingToken,
                                onToggleMeshRelay = { enable ->
                                    if (enable) meshTransport.startRelay() else meshTransport.stopRelay()
                                    viewModel.logMeshBridgeEvent(
                                        action = if (enable) "MESH_RELAY_STARTED" else "MESH_RELAY_STOPPED",
                                        details = "LAN UDP port ${MeshLanTransport.MESH_PORT} relay ${if (enable) "active" else "stopped"}"
                                    )
                                },
                                onRunMeshSelfTest = {
                                    val report = meshCrypto.runSecuritySelfTest(viewModel.thisDeviceId, localDeviceLabel)
                                    selfTestReport = report
                                    localMeshFingerprint = report.localFingerprint
                                    viewModel.logMeshBridgeEvent(
                                        action = "MESH_E2EE_SELFTEST",
                                        details = "Passed=${report.passed}, TamperBlocked=${report.tamperRejected}, Latency=${report.latencyMs}ms",
                                        severity = if (report.passed) com.example.data.AuditSeverity.SUCCESS else com.example.data.AuditSeverity.WARNING
                                    )
                                },
                                onRotateMeshKey = {
                                    meshCrypto.rotateMeshGroupKey()
                                    pairingToken = trustedPeerStore.generatePairingToken(viewModel.thisDeviceId, localDeviceLabel)
                                    scope.launch { snackbarHostState.showSnackbar("AES-256 mesh session key rotated") }
                                    viewModel.logMeshBridgeEvent(
                                        action = "MESH_KEY_ROTATED",
                                        details = "Rotated 256-bit AES-GCM group session key"
                                    )
                                },
                                onImportPairingToken = { raw ->
                                    trustedPeerStore.importPairingToken(raw).onSuccess { peer ->
                                        trustedPeers = trustedPeerStore.listPeers()
                                        pairingToken = trustedPeerStore.generatePairingToken(viewModel.thisDeviceId, localDeviceLabel)
                                        viewModel.logMeshBridgeEvent(
                                            action = "MESH_PEER_PAIRED",
                                            details = "Trusted peer ${peer.deviceName} (${peer.fingerprint})",
                                            severity = com.example.data.AuditSeverity.SUCCESS
                                        )
                                    }
                                },
                                onRevokePeer = { nodeId ->
                                    trustedPeerStore.removePeer(nodeId)
                                    trustedPeers = trustedPeerStore.listPeers()
                                    viewModel.logMeshBridgeEvent(
                                        action = "MESH_PEER_REVOKED",
                                        details = "Revoked mesh trust for $nodeId",
                                        severity = com.example.data.AuditSeverity.WARNING
                                    )
                                    scope.launch { snackbarHostState.showSnackbar("Peer revoked") }
                                },
                                onBroadcastMeshBeacon = {
                                    meshTransport.broadcastSignedPacketAsync(
                                        packetType = "POLICY_SYNC",
                                        payload = "{\"gw\":${meshTransport.isInternetValidated()},\"ts\":${System.currentTimeMillis()}}"
                                    ) { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "E2EE packet broadcast on LAN UDP :${MeshLanTransport.MESH_PORT}"
                                                else "LAN unavailable — packet queued in Offline Outbox"
                                            )
                                        }
                                    }
                                },
                                onFlushMeshOutbox = {
                                    val items = meshTransport.drainOutboxForCloudFlush()
                                    viewModel.flushMeshOutboxToCloud(items)
                                },
                                onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                            MdmTab.TELEMETRY -> TelemetryScreen(
                                devicesState = devicesState,
                                usageSnapshot = localUsage,
                                thisDeviceId = viewModel.thisDeviceId,
                                isBusy = isBusy,
                                onSyncNow = { viewModel.enrollOrSyncThisDevice(forceEnroll = false) },
                                onEnrollDevice = { viewModel.enrollOrSyncThisDevice(forceEnroll = true) },
                                onExportReport = { exportDialogScope = ReportScope.TELEMETRY },
                                onGrantUsageAccess = {
                                    val launched = runCatching {
                                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                    }.isSuccess || runCatching {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                    }.isSuccess
                                    if (!launched) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Unable to open Usage Access settings")
                                        }
                                    }
                                },
                                onRefreshUsage = { viewModel.refreshUsageStats(syncToCloud = true) },
                                onSaveScreenTimeLimit = viewModel::saveScreenTimeLimit
                            )
                            MdmTab.COMMANDS -> CommandsScreen(
                                devicesState = devicesState,
                                commandsState = commandsState,
                                isBusy = isBusy,
                                onEnrollDevice = { viewModel.enrollOrSyncThisDevice(forceEnroll = true) },
                                onDispatchCommandToDevices = viewModel::dispatchCommandToDevices
                            )
                            MdmTab.POLICIES -> PoliciesScreen(
                                compliance = localCompliance,
                                kioskState = localKiosk,
                                installedApps = installedApps,
                                controllerPackage = context.packageName,
                                devicesState = devicesState,
                                commandsState = commandsState,
                                geoFencesState = geoFencesState,
                                localCoordinates = localCoordinates,
                                thisDeviceId = viewModel.thisDeviceId,
                                isBusy = isBusy,
                                adminActive = adminActive,
                                deviceOwner = deviceOwner,
                                hasLocationPerm = hasLocationPerm,
                                hasNotificationPerm = hasNotificationPerm,
                                selectedHeartbeatSec = selectedHeartbeatSec,
                                onAuditNow = {
                                    viewModel.refreshLocalCapabilities()
                                    viewModel.enrollOrSyncThisDevice(forceEnroll = false)
                                },
                                onExportReport = { exportDialogScope = ReportScope.COMPLIANCE },
                                onToggleCameraDisabled = viewModel::toggleCameraDisabled,
                                onOpenSecuritySettings = {
                                    val launched = runCatching {
                                        context.startActivity(Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD))
                                    }.isSuccess || runCatching {
                                        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                    }.isSuccess || runCatching {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                    }.isSuccess
                                    if (!launched) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Unable to open security settings")
                                        }
                                    }
                                },
                                onToggleRestriction = viewModel::toggleUserRestriction,
                                onStartKiosk = { allowed ->
                                    val activity = context as? Activity
                                    val mgr = viewModel.kioskPolicyManager
                                    if (activity != null && mgr != null) {
                                        mgr.startKioskMode(activity, allowed).fold(
                                            onSuccess = { fullOwner ->
                                                viewModel.refreshKioskState()
                                                viewModel.emitNotice(
                                                    if (fullOwner) "Kiosk Lock Task active (Device Owner)"
                                                    else "Screen pinning preview started"
                                                )
                                            },
                                            onFailure = { err ->
                                                viewModel.refreshKioskState()
                                                viewModel.emitNotice(err.message ?: "Unable to start kiosk mode")
                                            }
                                        )
                                    }
                                },
                                onExitKiosk = {
                                    val activity = context as? Activity
                                    val mgr = viewModel.kioskPolicyManager
                                    if (activity != null && mgr != null) {
                                        mgr.stopKioskMode(activity).fold(
                                            onSuccess = {
                                                viewModel.refreshKioskState()
                                                viewModel.emitNotice("Exited kiosk mode")
                                            },
                                            onFailure = { err ->
                                                viewModel.refreshKioskState()
                                                viewModel.emitNotice(err.message ?: "Unable to exit kiosk mode")
                                            }
                                        )
                                    }
                                },
                                onSaveKioskPolicy = viewModel::saveKioskPolicy,
                                onRefreshCurrentLocation = viewModel::refreshLocalCoordinates,
                                onSaveGeoFence = viewModel::saveGeoFence,
                                onToggleGeoFence = viewModel::toggleGeoFenceEnabled,
                                onDeleteGeoFence = viewModel::deleteGeoFence,
                                onEvaluateGeoFences = { viewModel.evaluateGeoFencesNow(notifyIfClear = true) },
                                onAuthorizeRevokeCert = viewModel::authorizeCertificateRevocationBatch,
                                onAuthorizeUnenroll = viewModel::authorizeUnenrollmentAndProfileWipeBatch,
                                onReenrollThisDevice = { viewModel.enrollOrSyncThisDevice(forceEnroll = true) },
                                onRequestEnableAdmin = {
                                    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                        putExtra(
                                            DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                            MeshDeviceAdminReceiver.componentName(context)
                                        )
                                        putExtra(
                                            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                            context.getString(R.string.device_admin_description)
                                        )
                                    }
                                    adminLauncher.launch(intent)
                                },
                                onDisableAdmin = {
                                    viewModel.commandExecutor.removeDeviceAdminIfActive()
                                    viewModel.refreshLocalCapabilities()
                                },
                                onRequestLocationPermission = {
                                    locationPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onHeartbeatChanged = viewModel::updateHeartbeatInterval,
                                onCopiedNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                biometricAvailability = biometricAvailability,
                                biometricLockEnabled = biometricLockEnabled,
                                onToggleBiometricLock = { enable ->
                                    val activity = context.findActivity() as? FragmentActivity
                                    if (!enable) {
                                        onBiometricLockEnabledChange(false)
                                    } else if (biometricAvailability != BiometricAvailability.AVAILABLE) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(strings.biometricNotEnrolledMsg)
                                        }
                                    } else if (activity != null) {
                                        BiometricLockManager.showPrompt(
                                            activity = activity,
                                            title = strings.biometricPromptTitle,
                                            subtitle = strings.biometricPromptSubtitle,
                                            negativeButtonText = strings.biometricPromptNegative,
                                            onSuccess = {
                                                onBiometricLockEnabledChange(true)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(strings.biometricEnableSuccess)
                                                }
                                            },
                                            onError = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }
                                },
                                onTestBiometricPrompt = {
                                    val activity = context.findActivity() as? FragmentActivity
                                    if (activity != null) {
                                        BiometricLockManager.showPrompt(
                                            activity = activity,
                                            title = strings.biometricPromptTitle,
                                            subtitle = strings.biometricPromptSubtitle,
                                            negativeButtonText = strings.biometricPromptNegative,
                                            onSuccess = {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Fingerprint verified ✓")
                                                }
                                            },
                                            onError = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }
                                }
                            )
                            MdmTab.AUDIT -> AuditScreen(
                                auditLogsState = auditLogsState,
                                onClearLogs = viewModel::clearAllAuditLogs
                            )
                        }
                    }
                }
            }
        }
    }
}
