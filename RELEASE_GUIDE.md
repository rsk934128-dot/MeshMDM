# MeshMDM — GitHub APK Release Guide

## বাংলা নির্দেশিকা

এই প্রজেক্টে **GitHub Actions** ওয়ার্কফ্লো (`.github/workflows/release-apk.yml`) যুক্ত করা হয়েছে, যাতে GitHub থেকেই স্বয়ংক্রিয়ভাবে Android APK বিল্ড ও রিলিজ করা যায়।

### ১. GitHub-এ কোড পুশ করুন
- AI Studio চ্যাটের **GitHub** বাটনে ক্লিক করে আপনার রিপোজিটরিতে প্রজেক্টটি সিঙ্ক/পুশ করুন।

### ২. সাথে সাথে APK বিল্ড ও রিলিজ করুন
- **পদ্ধতি ক (ট্যাগ পুশ করে — স্বয়ংক্রিয় GitHub Release):**
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
  এরপর GitHub-এর **Releases** ট্যাবে `MeshMDM-v1.0.0-debug.apk` (অথবা সিক্রেট থাকলে `release`) ডাউনলোডের জন্য পাওয়া যাবে।

- **পদ্ধতি খ (GitHub ওয়েবসাইট থেকে ম্যানুয়ালি):**
  1. GitHub রিপোজিটরিতে **Actions → Build & Release Android APK** খুলুন।
  2. **Run workflow** ক্লিক করুন।
  3. চাইলে `release_tag` ঘরে `v1.0.0` লিখে দিন (তাহলে সরাসরি Releases-এ APK পাবলিশ হবে)।

### ৩. প্রোডাকশন Signed Release APK (ঐচ্ছিক)
ডিফল্টভাবে কোনো সিক্রেট ছাড়াই প্রজেক্টের `debug.keystore.base64` দিয়ে ইনস্টলযোগ্য **debug APK** তৈরি হবে। Play Store বা প্রোডাকশন রিলিজের জন্য GitHub রিপোজিটরির **Settings → Secrets and variables → Actions**-এ নিচের ৩টি Secret যোগ করুন (কী-এর alias হতে হবে `upload`):
- `RELEASE_KEYSTORE_BASE64` — আপনার `.jks` কি-স্টোর ফাইলের base64 টেক্সট (`base64 -w 0 my-upload-key.jks`)
- `STORE_PASSWORD` — কি-স্টোর পাসওয়ার্ড
- `KEY_PASSWORD` — কি পাসওয়ার্ড
- `GOOGLE_SERVICES_JSON_BASE64` *(Firebase ও Google Sign-In সক্রিয় রাখতে)* — AI Studio-এর `app/google-services.json` ফাইলের base64 টেক্সট (`base64 -w 0 app/google-services.json`)

---

## English Quick Guide

1. Sync this project to GitHub using the **GitHub** button in AI Studio.
2. Push a version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) or trigger **Actions → Build & Release Android APK → Run workflow** with an optional `release_tag`.
3. Download the APK from **GitHub Releases** (for tags) or **Workflow Artifacts** (on pushes to `main`/`master`).
4. Optional signed release APKs & Firebase config: add `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias: `upload`) for release signing, and add `GOOGLE_SERVICES_JSON_BASE64` (base64-encoded `app/google-services.json`) to enable Firebase Auth & Firestore inside the GitHub-built APK. Without those secrets, the workflow still builds an installable debug APK using Gradle 9.3.1.
