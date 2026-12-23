<div align="center">

<img src="app/src/main/res/drawable/app_icon_meshmdm.jpg" alt="MeshMDM Logo" width="112" style="border-radius: 24px;" />

# MeshMDM

**Enterprise Mobile Device Management Console & Real-Time Telemetry Agent**  
**এন্টারপ্রাইজ মোবাইল ডিভাইস ম্যানেজমেন্ট কনসোল ও রিয়েল-টাইম টেলিমেট্রি এজেন্ট**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Firestore%20%26%20Auth-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)
![GitHub Actions](https://img.shields.io/badge/CI%2FCD-APK%20Release-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)

<br />

<img src="app/src/main/res/drawable/img_mdm_hero.jpg" alt="MeshMDM Enterprise Mesh Security Hero Banner" width="100%" />

</div>

---

## Visual Feature Gallery

| Live Telemetry & Analytics | Server-Authorized Unenrollment |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_telemetry_banner_1798013833273.jpg" alt="Live Hardware Telemetry Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_security_unenroll_1798013834146.jpg" alt="Certificate Revocation and Unenrollment Banner" width="100%" /> |
| Real-time battery health, RAM allocation, storage bars, network status & active security compliance badges. | Multi-device batch revocation of AndroidKeyStore certificates, pre-flight impact summary & safe profile release. |

| Geo-Fencing Perimeters | Device Enrollment & Policies |
| :---: | :---: |
| <img src="app/src/main/res/drawable/img_geofence_radar_1798013833437.jpg" alt="Geo-Fencing Perimeter Radar Banner" width="100%" /> | <img src="app/src/main/res/drawable/img_device_enroll.jpg" alt="Device Enrollment Banner" width="100%" /> |
| Authorized location zones, live perimeter radar, breach alerts & automatic device locking on exit. | Google Sign-In fleet onboarding, Device Admin activation, kiosk allowlists & compliance tracking. |

---

## Key Features (English)

- **Fleet Management & Auth**: Google Sign-In via Jetpack Credential Manager with isolated per-account Cloud Firestore data, device renaming, enrollment state tracking (`ENROLLED`, `PERSONAL`, `RELEASED`), and real-time sync.
- **Real-Time Telemetry Dashboard**: Live fleet health score, compliance ring gauge, battery levels/temperature/health, storage & RAM usage bars per device, network connectivity breakdown, and active security compliance badges.
- **App Usage & Screen Time Limits**: Foreground app usage tracking via Android `UsageStatsManager` with configurable daily screen-time limits and status alerts.
- **Remote Command Dispatch**: Queue and execute `SYNC_TELEMETRY`, `NOTIFY`, `RING`, `LOCK`, `UNLOCK`, `REBOOT`, `FACTORY_WIPE`, `REVOKE_CERT`, and `UNENROLL` across one or multiple enrolled devices with confirmation safeguards.
- **Device Admin & Kiosk Policies**: Monitor screen-lock password compliance, camera restriction, and storage encryption. Configure allowed application packages per locked device and manage Lock Task / system restrictions (full silent enforcement under Device Owner).
- **Geo-Fencing Policies**: Define location zones and radius perimeters with an interactive radar view, foreground location evaluation, and configurable exit actions (`ALERT_ONLY`, `AUTO_LOCK`, `NOTIFY_AND_LOCK`).
- **Server-Authorized Unenrollment**: Batch-select devices, review a live pre-flight impact summary, filter certificates (`All`, `Active`, `Revoked`, `Wiped`), copy SHA-256 fingerprints, revoke `AndroidKeyStore` EC identity keys, and clear policies before deactivating Device Admin.
- **Exportable Reports**: Export live telemetry and compliance data as **CSV** or **JSON** using Android's zero-permission system file picker or share sheet.
- **Bilingual UI & Audit Trail**: Instant one-tap switching between **English** and **বাংলা (Bengali)** plus a timestamped audit log of all fleet events.

---

## প্রধান বৈশিষ্ট্যসমূহ (বাংলা)

- **ফ্লিট ম্যানেজমেন্ট ও নিরাপত্তা**: Google Sign-In এবং Cloud Firestore-এর মাধ্যমে প্রতিটি অ্যাকাউন্টের জন্য আলাদা নিরাপদ ডেটাবেস ও রিয়েল-টাইম ডিভাইস সিঙ্ক।
- **লাইভ টেলিমেট্রি ড্যাশবোর্ড**: ব্যাটারি লেভেল, তাপমাত্রা, হেলথ, স্টোরেজ ও RAM মেমোরি ব্যবহারের বার, নেটওয়ার্ক সংযোগ (Wi-Fi/Cellular/IP) এবং সক্রিয় সিকিউরিটি কমপ্লায়েন্স স্কোর।
- **অ্যাপ ব্যবহার ও স্ক্রিন টাইম**: `UsageStatsManager`-এর মাধ্যমে দৈনিক অ্যাপ ব্যবহারের হিসাব এবং স্ক্রিন টাইম লিমিট নির্ধারণ।
- **রিমোট কমান্ড কনসোল**: এক বা একাধিক ডিভাইসে `SYNC`, `NOTIFY`, `RING`, `LOCK`, `UNLOCK`, `REBOOT`, `FACTORY_WIPE` এবং `UNENROLL` কমান্ড পাঠানো।
- **কিওস্ক, কমপ্লায়েন্স ও জিও-ফেন্সিং**: পাসওয়ার্ড/ক্যামেরা/এনক্রিপশন চেক, নির্দিষ্ট অ্যাপ allowlist, এবং অনুমোদিত লোকেশন সীমার বাইরে গেলে অ্যালার্ট বা অটো-লক।
- **সার্টিফিকেট বাতিল ও আন-এনরোলমেন্ট**: ব্যাচ সিলেকশন, প্রি-ফ্লাইট প্রভাবের সারসংক্ষেপ, SHA-256 ফিঙ্গারপ্রিন্ট কপি এবং নিরাপদ MDM প্রোফাইল রিলিজ।
- **রিপোর্ট এক্সপোর্ট ও দ্বিভাষিক ইন্টারফেস**: এক ট্যাপে **CSV / JSON** রিপোর্ট সেভ ও শেয়ার এবং পুরো অ্যাপ **ইংরেজি ↔ বাংলা** ভাষায় ব্যবহারের সুবিধা।

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material Design 3 (Obsidian Dark Theme) |
| **Architecture** | MVVM (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`) |
| **Backend & Sync** | Firebase Firestore (Real-time snapshot listeners), Firebase Auth |
| **Identity & Keys** | Jetpack Credential Manager (Google Sign-In), `AndroidKeyStore` EC keys |
| **MDM APIs** | `DevicePolicyManager`, `UsageStatsManager`, Lock Task Mode |
| **CI/CD** | GitHub Actions (Automated Debug / Signed Release APK builds) |

---

## Device Owner Provisioning (Enterprise Testing)

For full Android Enterprise capabilities (silent remote reboot, Lock Task allowlists, and advanced system restrictions) on a freshly factory-reset device with no accounts added:

```bash
adb shell dpm set-device-owner com.aistudio.meshmdm.kpxqrt/com.example.mdm.MeshDeviceAdminReceiver
```

---

## Build & Release APK via GitHub Actions

This repository includes an automated workflow at `.github/workflows/release-apk.yml` that builds and publishes Android APKs directly from GitHub:

1. Push a version tag to create a **GitHub Release** with the APK attached:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
2. Or go to **Actions → Build & Release Android APK → Run workflow** to trigger a manual build with an optional `release_tag`.
3. For signed production release APKs, add these GitHub Repository Secrets (**Settings → Secrets and variables → Actions**):
   - `RELEASE_KEYSTORE_BASE64` — base64-encoded `.jks` keystore (alias: `upload`)
   - `STORE_PASSWORD` — keystore password
   - `KEY_PASSWORD` — key password

Without release secrets, the workflow safely decodes `debug.keystore.base64` (preserving the Firebase/Google Sign-In fingerprint) and builds an installable debug APK using Gradle 9.3.1.

See [RELEASE_GUIDE.md](RELEASE_GUIDE.md) for the complete bilingual release guide.

---

## Security & Authorized Use Notice

MeshMDM is built strictly for **authorized enterprise device administration**. All unenrollment, certificate revocation, and policy release actions require authenticated admin authorization and use official Android `DevicePolicyManager` and `AndroidKeyStore` APIs. Unauthorized bypass tools or exploits are not supported.
