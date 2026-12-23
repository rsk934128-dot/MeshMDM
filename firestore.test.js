const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const DEVICE_ID = "dev_pixel9_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDevicePayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    deviceName: "Pixel 9 Enterprise",
    model: "Pixel 9",
    manufacturer: "Google",
    osVersion: "15",
    securityPatch: "2026-12-01",
    sdkInt: 35,
    enrollmentStatus: "ENROLLED",
    adminActive: true,
    deviceOwner: false,
    batteryPercent: 82,
    batteryCharging: true,
    batteryTempC: 31.5,
    storageTotalMb: 128000,
    storageFreeMb: 64200,
    ramTotalMb: 12288,
    ramFreeMb: 5400,
    networkType: "WIFI",
    localIp: "192.168.1.42",
    policyProfile: "CORPORATE",
    heartbeatIntervalSec: 60,
    createdAt: now,
    updatedAt: now,
    lastSeenAt: now,
  };
}

function validCommandPayload(uid, deviceId = DEVICE_ID, now = new Date(Date.now() - 3000)) {
  return {
    userId: uid,
    deviceId,
    deviceName: "Pixel 9 Enterprise",
    commandType: "NOTIFY",
    payloadMessage: "Please sync policy update",
    status: "PENDING",
    resultNote: "",
    createdAt: now,
    updatedAt: now,
  };
}

function validAuditPayload(uid, deviceId = DEVICE_ID, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    deviceId,
    action: "DEVICE_ENROLLED",
    severity: "SUCCESS",
    details: "Device enrolled into MeshMDM console",
    createdAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/devices`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID).set(validDevicePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/commands`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/audit_logs`).get());
});

test("Owner can create, read, list, and partially update devices; invalid payloads denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);

  await assertSucceeds(deviceRef.set(validDevicePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/devices`).get());

  // Partial telemetry sync update
  const later = new Date(Date.now() - 1000);
  await assertSucceeds(
    deviceRef.update({
      batteryPercent: 79,
      batteryCharging: false,
      locationLabel: "23.8103, 90.4125",
      updatedAt: later,
      lastSeenAt: later,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    deviceRef.update({
      createdAt: later,
      updatedAt: later,
      lastSeenAt: later,
    })
  );

  // Reject future timestamp
  await assertFails(
    deviceRef.update({
      batteryPercent: 70,
      updatedAt: new Date(Date.now() + 120000),
      lastSeenAt: later,
    })
  );

  // Reject ghost field / @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/devices`).doc("dev_bad_id").set({
      id: "dev_bad_id",
      ...validDevicePayload(ALICE_UID),
    })
  );

  // Reject invalid battery bound
  await assertFails(
    deviceRef.update({
      batteryPercent: 150,
      updatedAt: later,
      lastSeenAt: later,
    })
  );
});

test("Cross-user access to devices, commands, and audit logs is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection(`users/${BOB_UID}/devices`).doc(DEVICE_ID).set(validDevicePayload(BOB_UID));
    await db.collection(`users/${BOB_UID}/commands`).doc("cmd_1").set(validCommandPayload(BOB_UID));
    await db.collection(`users/${BOB_UID}/audit_logs`).doc("log_1").set(validAuditPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/devices`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/devices`).doc(DEVICE_ID).get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/devices`).doc(DEVICE_ID).update({ batteryPercent: 10 })
  );
  await assertFails(aliceDb.collection(`users/${BOB_UID}/commands`).doc("cmd_1").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/audit_logs`).doc("log_1").get());
});

test("Commands enforce PENDING creation and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const cmdRef = aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_001");

  // Reject creating already-executed command
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_bad").set({
      ...validCommandPayload(ALICE_UID),
      status: "EXECUTED",
    })
  );

  // Valid PENDING create
  await assertSucceeds(cmdRef.set(validCommandPayload(ALICE_UID)));

  // Valid transition PENDING -> EXECUTED
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    cmdRef.update({
      status: "EXECUTED",
      resultNote: "Notification posted",
      updatedAt: now,
    })
  );

  // Terminal state lock: EXECUTED cannot be mutated again
  await assertFails(
    cmdRef.update({
      status: "PENDING",
      resultNote: "Replay attempt",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Audit logs are append-only (no updates) and owner-deletable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb.collection(`users/${ALICE_UID}/audit_logs`).doc("log_001");

  await assertSucceeds(logRef.set(validAuditPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/audit_logs`).get());
  await assertFails(logRef.update({ action: "TAMPERED" }));
  await assertSucceeds(logRef.delete());
});

test("Device remoteLocked flag and UNLOCK / FACTORY_WIPE commands succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    deviceRef.set({
      ...validDevicePayload(ALICE_UID, now),
      remoteLocked: false,
      batteryHealth: "GOOD",
      passwordCompliant: true,
      cameraDisabled: false,
      encryptionStatus: "ACTIVE_PER_USER",
      complianceScore: 100,
    })
  );
  await assertSucceeds(
    deviceRef.update({
      remoteLocked: true,
      batteryHealth: "OVERHEAT",
      cameraDisabled: true,
      encryptionStatus: "ACTIVE",
      complianceScore: 85,
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    deviceRef.update({
      complianceScore: 150,
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    deviceRef.update({
      batteryHealth: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    deviceRef.update({
      remoteLocked: "yes",
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_unlock").set({
      ...validCommandPayload(ALICE_UID, DEVICE_ID, now),
      commandType: "UNLOCK",
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_reboot").set({
      ...validCommandPayload(ALICE_UID, DEVICE_ID, now),
      commandType: "REBOOT",
      payloadMessage: "Scheduled maintenance reboot",
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_wipe").set({
      ...validCommandPayload(ALICE_UID, DEVICE_ID, now),
      commandType: "FACTORY_WIPE",
      payloadMessage: "Authorized wipe request",
    })
  );
});

test("Certificate revocation fields and REVOKE_CERT command are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    deviceRef.set({
      ...validDevicePayload(ALICE_UID, now),
      certificateFingerprint: "A4:3F:91:0B:22:CC:81:1E",
      certificateStatus: "ACTIVE",
      revocationReason: "",
      profileWiped: false,
    })
  );

  // Valid revocation + profile wipe update
  await assertSucceeds(
    deviceRef.update({
      certificateStatus: "REVOKED",
      revocationReason: "Contract ended",
      profileWiped: true,
      revokedAt: new Date(Date.now() - 1000),
      enrollmentStatus: "RELEASED",
      policyProfile: "PERSONAL",
      adminActive: false,
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid certificateStatus enum
  await assertFails(
    deviceRef.update({
      certificateStatus: "EXPIRED_BYPASS",
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );

  // Reject future revokedAt timestamp
  await assertFails(
    deviceRef.update({
      revokedAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );

  // Valid REVOKE_CERT command creation
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/commands`).doc("cmd_revoke_cert").set({
      ...validCommandPayload(ALICE_UID, DEVICE_ID, now),
      commandType: "REVOKE_CERT",
      payloadMessage: "Contract ended",
    })
  );
});

test("Kiosk mode allowlist and restriction policy flags are validated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    deviceRef.set({
      ...validDevicePayload(ALICE_UID, now),
      kioskModeEnabled: false,
      kioskAllowedPackages: ["com.aistudio.meshmdm.kpxqrt"],
      restrictSettingsChanges: false,
      restrictFactoryReset: false,
      restrictDebugging: false,
      restrictUnknownSources: false,
    })
  );

  await assertSucceeds(
    deviceRef.update({
      kioskModeEnabled: true,
      kioskAllowedPackages: ["com.aistudio.meshmdm.kpxqrt", "com.android.chrome"],
      restrictSettingsChanges: true,
      restrictFactoryReset: true,
      restrictDebugging: true,
      restrictUnknownSources: true,
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );

  // Reject oversized kioskAllowedPackages list (>50)
  await assertFails(
    deviceRef.update({
      kioskAllowedPackages: Array.from({ length: 51 }, (_, i) => `com.example.app${i}`),
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-boolean restriction flag
  await assertFails(
    deviceRef.update({
      restrictSettingsChanges: "locked",
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
});

test("Screen time limit and daily app usage summary fields are bounded", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    deviceRef.set({
      ...validDevicePayload(ALICE_UID, now),
      screenTimeLimitMin: 120,
      dailyScreenTimeMin: 64,
      topUsedAppLabel: "Chrome",
      topUsedAppMin: 38,
    })
  );

  await assertSucceeds(
    deviceRef.update({
      screenTimeLimitMin: 90,
      dailyScreenTimeMin: 95,
      updatedAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );

  // Reject screenTimeLimitMin > 1440 (24h)
  await assertFails(
    deviceRef.update({
      screenTimeLimitMin: 2000,
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
});

test("Geo-fence zones validate bounds, owner isolation, and device status fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const later = new Date(Date.now() - 1000);

  const zoneRef = aliceDb.collection(`users/${ALICE_UID}/geofences`).doc("zone_hq");
  await assertSucceeds(
    zoneRef.set({
      userId: ALICE_UID,
      name: "HQ Office Perimeter",
      centerLat: 23.8103,
      centerLng: 90.4125,
      radiusMeters: 250,
      enabled: true,
      actionOnExit: "NOTIFY_AND_LOCK",
      targetDeviceIds: [DEVICE_ID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // List & update succeed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/geofences`).get());
  await assertSucceeds(
    zoneRef.update({
      radiusMeters: 500,
      enabled: false,
      actionOnExit: "ALERT_ONLY",
      updatedAt: later,
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection(`users/${ALICE_UID}/geofences`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/geofences`).doc("zone_hq").delete());

  // Reject invalid radius (<50) and invalid actionOnExit
  await assertFails(
    zoneRef.update({
      radiusMeters: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    zoneRef.update({
      actionOnExit: "ERASE_EVERYTHING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    zoneRef.update({
      centerLat: 120.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Device geofence status fields accepted and bounded
  const deviceRef = aliceDb.collection(`users/${ALICE_UID}/devices`).doc(DEVICE_ID);
  await assertSucceeds(deviceRef.set(validDevicePayload(ALICE_UID, now)));
  await assertSucceeds(
    deviceRef.update({
      lastLat: 23.812,
      lastLng: 90.414,
      geoFenceStatus: "BREACHED",
      geoFenceZoneName: "HQ Office Perimeter",
      lastGeoCheckAt: later,
      updatedAt: later,
      lastSeenAt: later,
    })
  );
  await assertFails(
    deviceRef.update({
      geoFenceStatus: "OUT_OF_RANGE",
      updatedAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
});
