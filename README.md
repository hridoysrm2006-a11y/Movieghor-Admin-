# MovieGhor Admin — Independent Enterprise Super Admin Application

**MovieGhor Admin** is a dedicated, standalone Android administration console (Kotlin, Jetpack Compose, Material 3, MVVM, Repository Pattern) built to manage the **MovieGhor** movie, series, and anime streaming ecosystem without merging codebases with the consumer client.

---

## 1. Architecture Overview

- **Package / Application ID**: `com.aistudio.movieghoradmin.kxmpzq` (isolated from consumer MovieGhor)
- **UI**: Jetpack Compose + Material 3 dark cinematic OTT theme (`ObsidianBlack` / `DeepCharcoal` / `VioletPrimary` / `ElectricCyan`), custom bundled Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), custom Canvas charts, adaptive `PermanentNavigationDrawer` (tablet/wide) & `ModalNavigationDrawer` (mobile).
- **State & Architecture**: MVVM + Repository pattern (`AdminSessionViewModel`, `CatalogViewModel`, `CommunityUsersViewModel`, `OperationsViewModel`) backed by real-time Firestore `snapshots()` Flows and `UiState<T>`.
- **Backend & Security**:
  - **Authentication**: Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` + `GetGoogleIdOption` auto-sign-in). No insecure local boolean or hardcoded email shortcuts; no client-editable privileges.
  - **App Check**: Initialized in `MainActivity.onCreate()` before any Firebase or ViewModel call (`DebugAppCheckProviderFactory` in debug / `RecaptchaAppCheckProviderFactory` in release).
  - **Media Playback Testing**: `androidx.media3:media3-exoplayer` + `media3-exoplayer-hls` + `media3-exoplayer-dash` + `media3-ui` for live stream validation inside `StreamingScreen`.
  - **AI Intelligence**: Firebase AI Logic (`Firebase.ai`) with `gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover for the **AI Admin Assistant** and structured **Smart Analytics Insights** (`AiAdminRepository`).

---

## 2. Firebase Setup Guide

1. **Firebase Project & Firestore Database**:
   - The MovieGhor consumer repository currently identifies Firebase project ID `streaming-5a058` in its `app/google-services.json`.
   - The consumer app calls `FirebaseFirestore.getInstance()`, which selects the **default Firestore database**. MovieGhor Admin now also calls `FirebaseFirestore.getInstance()`; it no longer selects the AI Studio-generated named database.
   - Both apps must use project `streaming-5a058` and the same default Firestore database before any shared-data feature is enabled.
2. **Register MovieGhor Admin as a second Android app**:
   - In Firebase Console, open project `streaming-5a058` -> Project settings -> Your apps -> Add app -> Android.
   - Register the exact Admin application ID: `com.aistudio.movieghoradmin.kxmpzq`.
   - Download the newly generated `google-services.json` for that Admin app and place it at `app/google-services.json` in this repository. Do **not** simply copy the consumer app's JSON: its Android package is different.
   - Register the Admin app's debug/release SHA-1 and SHA-256 fingerprints for Google Sign-In and App Check. Keep the existing application ID unless you intentionally register a different one.
3. **Shared collections**:
   - Shared data collections must be mapped to the consumer app's real schema before enabling Admin writes. Do not assume every proposed collection already exists in the consumer app.
   - Keep `admins`, `admin_roles`, `admin_audit_logs`, and `admin_tasks` restricted to authorized administrator identities.
4. **App Check & OAuth SHA Fingerprints**:
   - Verify the Admin app's debug/release SHA-1 / SHA-256 certificates in Firebase Console. Enable App Check enforcement only after both app registrations and providers have been tested.
3. **App Check & OAuth SHA Fingerprints**:
   - Ensure debug & release SHA-1 / SHA-256 certificates are registered in Firebase Console -> Project Settings -> Your Android App, and enable App Check enforcement once verified.

---

## 3. Admin Role & Super Admin Setup Guide

1. **Zero-Trust Enforcement**:
   - Administrator access is verified server-side against `/admins/{uid}` where `status == 'active'` and `role in ['super_admin', 'admin', 'content_manager', 'moderator', 'support_manager', 'analyst', 'custom']`.
   - Regular Google users without an active `/admins/{uid}` document are blocked on the **Unauthorized Access** screen and denied at the Firestore Security Rules layer.
2. **Initial Super Admin Bootstrap**:
   - Signing in with the designated verified project owner Google account allows one-click creation of `/admins/{uid}` with `role = "super_admin"` (enforced by `isBootstrapOwner()` in `firestore.rules`).
   - Once bootstrapped, open **Governance & Security -> Super Admin Control** or **Roles & Permissions** to invite additional admins, assign granular permissions (`AdminPermission`), or suspend/revoke accounts.
3. **Recommended Production Hardening**:
   - For large multi-region teams, mirror `/admins/{uid}.role` into Firebase Auth Custom Claims (`request.auth.token.admin == true`) via a Cloud Function trigger on `/admins/{uid}`.

---

## 4. Firestore Security Rules Integration Guide

- Canonical rules live in `/firestore.rules`, schema documentation in `/firebase-blueprint.json`, and emulator tests in `/firestore.test.js`.
- Key protections enforced by `/firestore.rules`:
  - **Default Deny**: `match /{document=**} { allow read, write: if false; }`
  - **Immutable Audit Logs**: `/admin_audit_logs` allows `create` only when `adminUid == request.auth.uid`; `update` and `delete` are permanently `false`.
  - **Admin-Only Catalog & Ops**: All 21 collections require `isAdmin()`, with destructive deletes (`admins`, `admin_roles`, `movies`, `series`, `anime`, `users`, `reports`, `app_config`) further restricted to `isSuperAdmin()`.
  - **Field & Type Validation**: Every collection enforces strict schema checks (`isValidMovie`, `isValidStreamSource`, `isValidManagedRecord`, etc.) and server timestamps (`request.time`).
- Local emulator verification:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```

---

## 5. Project Build Instructions

1. Ensure JDK 11+ and Android SDK (API 36) are configured (`ANDROID_SDK_ROOT` environment variable).
2. Register `com.aistudio.movieghoradmin.kxmpzq` as an Android app in Firebase project `streaming-5a058`, then place that app-specific downloaded file at `app/google-services.json`. The consumer app's JSON cannot be reused unless it contains a matching Android client entry.
3. The app uses the default Firestore database via `FirebaseFirestore.getInstance()`; do not restore the old AI Studio named database ID.
3. Never store API keys in source code or `local.properties`; use the Secrets panel / `.env` if external third-party secrets are added later.
4. Build debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```

---

## 6. Feature Implementation Status

### 35 Core Admin Modules
| # | Group | Module | Status | Backing Collection / Service |
|---|---|---|---|---|
| 1 | Command | Dashboard | Implemented | Multi-collection live flows + DataStore widgets |
| 2 | Command | Analytics | Implemented | `analytics_events`, catalog/user telemetry, CSV Share |
| 3 | Command | AI Admin Assistant & Insights | Implemented | Firebase AI Logic (`Firebase.ai` Gemini 4 / 3.5) |
| 4 | Command | Tasks & Approvals | Implemented | `admin_tasks`, `reports`, `movie_requests`, `stream_sources` |
| 5 | Catalog | Movies CMS | Implemented | `movies` (CRUD, bulk ops, JSON import/export) |
| 6 | Catalog | Series / Seasons / Episodes | Implemented | `series`, `seasons`, `episodes` |
| 7 | Catalog | Anime Catalog | Implemented | `anime` (subbed/dubbed/dual-audio) |
| 8 | Catalog | Streaming Control | Implemented | `stream_sources` + Media3 ExoPlayer + HTTP probe |
| 9 | Catalog | Content Quality Control | Implemented | Automated catalog & metadata audit scanner |
| 10 | Community | Users Directory | Implemented | `users` (block/suspend/verify/force-logout/notes) |
| 11 | Community | Community & Comments | Implemented | `community_posts`, `comments`, `app_config` |
| 12 | Community | Community Engagement | Implemented | `homepage_config` (polls, quizzes, challenges, badges) |
| 13 | Community | Reports Management | Implemented | `reports` (triage, priority, investigation notes) |
| 14 | Community | Movie Requests | Implemented | `movie_requests` (approve/reject/duplicate checks) |
| 15 | Discovery | Homepage Configuration | Implemented | `homepage_config` (drag/swap order + live preview) |
| 16 | Discovery | Categories & Search | Implemented | `categories` (genres/tags + search rules/synonyms) |
| 17 | Discovery | Notifications | Implemented | `notifications` (FCM dispatch queue for Cloud Functions) |
| 18 | Discovery | Advertisements | Implemented | `app_config` (`ad_placement`) |
| 19 | Discovery | Marketing & Growth | Implemented | `app_config` (`marketing_campaign`, `promo_code`, `referral_config`) |
| 20 | Discovery | Support & FAQs | Implemented | `support_tickets` (tickets, FAQs, feedback/CSAT) |
| 21 | Platform | App Settings | Implemented | `app_config/general_settings` |
| 22 | Platform | Version Control | Implemented | `app_config/version_control` |
| 23 | Platform | Downloads Control | Implemented | `app_config/downloads_config` + catalog stats |
| 24 | Platform | Database Manager | Implemented | Live 21-collection count, orphan check, JSON export |
| 25 | Platform | API Management | Implemented | `app_config` (`api_integration`) + live OkHttp ping |
| 26 | Platform | Storage Manager | Implemented | Catalog media audit + `app_config` (`storage_asset`) |
| 27 | Platform | Automation Center | Implemented | `app_config` (`automation_rule` scheduler policies) |
| 28 | Platform | Cache & Performance | Implemented | Live Coil memory/disk cache clear + TTL config |
| 29 | Governance | Security Center | Implemented | `app_config/security_policy` + auth/App Check status |
| 30 | Governance | Roles & Permissions | Implemented | `admin_roles` + `admins` 15-permission RBAC matrix |
| 31 | Governance | Audit Logs | Implemented | `admin_audit_logs` (immutable + CSV export) |
| 32 | Governance | Legal & Compliance | Implemented | `app_config` (policies, DMCA, licenses, deletions) |
| 33 | Governance | System Health & Control | Implemented | Live diagnostics + `app_config/system_emergency` |
| 34 | Governance | Super Admin Control | Implemented | `admins` provisioning, suspension & role editor |
| 35 | Governance | Admin Profile | Implemented | Personal profile, DataStore prefs, Credential Manager Sign-Out |

### 15 Enterprise Capabilities Included
- AI Admin Assistant (streaming chat + live snapshot context)
- Smart Analytics Insights (structured JSON scoring & recommendations)
- Approval Workflows (`ADMIN_TASKS`, `REPORTS`, `COMMUNITY`, `MOVIE_REQUESTS`)
- Global Command Search (`GlobalSearchDialog` across modules + live data)
- Live Activity Monitor (real-time Firestore audit & dashboard feed)
- Widget Customization (persisted via Jetpack DataStore)
- Advanced Filtering & Saved Filter Presets
- Bulk Actions (bulk status/featured updates on movies)
- Import / Export Center (JSON movie import/export, collection JSON export, CSV analytics & audit export)
- Admin Notification & Alerts Center (TopBar badge + `ADMIN_TASKS`)
- Multi-Step Confirmation Dialogs (`MultiStepCriticalDialog` requiring keyword `"CONFIRM"`)
- Data Change Tracking (Before/After summaries in `admin_audit_logs`)
- System Alerts Center (`SYSTEM_HEALTH` + `ADMIN_TASKS`)
- Live ExoPlayer Stream Diagnostics (`StreamTestPlayer`)
- Live OkHttp Endpoint Connectivity Probe (`ApiManagementScreen`)
