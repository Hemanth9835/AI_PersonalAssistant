# Orbit — Project Handover & Continuity Record

> **Purpose:** Single source of truth so any developer or AI coding agent can resume Orbit accurately without conversation history.

**Last Updated:** 2026-12-07  
**Project Name:** Orbit (`com.praxis.orbit`)  
**Current Version:** `0.1.0-m1`  
**Git Baseline:** M0 committed at `7f468b2` (`M1` changes in working tree awaiting verification/commit)  
**Current Milestone:** **M1 — APK Foundation (Code/Build Complete — Pending Device Verification & User Approval for M2)**

---

## 1. Product Vision Summary

Orbit is a lightweight, privacy-first, offline-capable (post-model-download) Android personal productivity and execution assistant. Users provide natural-language voice or text requests; an on-device SLM extracts minimal flat structured tasks; deterministic Kotlin (`java.time`) resolves dates, checks conflicts, and detects missing details; and `ActionOrchestrator` requires explicit user approval before triggering Android Calendar or Clock intents per task.

---

## 2. Current Architecture (M1)

- **Option B Model Packaging:** APK ships without model weights; `ModelStatusCard` and info dialog explain upcoming M2 download/verification setup.
- **UI & State Layer:** `MainActivity` collects `OrbitViewModel.uiState` (`StateFlow<AppState>`) and switches cleanly between `HomeScreen` and `TaskPreviewScreen` (with `BackHandler`).
- **Input & Permission Layer:**
  - `TextInputManager`: whitespace collapsing, non-blank validation, 1000-char limit.
  - `PermissionManager`: checks `RECORD_AUDIO` only when the user taps **Voice Input**.
  - `SpeechInputManager` (`VoiceInputController`): checks Android 12+ (`API 31+`) `SpeechRecognizer.isOnDeviceRecognitionAvailable()` and uses `createOnDeviceSpeechRecognizer()`; never silently falls back to cloud audio recognition (`VoiceEvent.OfflineUnavailable` redirects cleanly to text mode).
- **Replaceable AI Layer:** `SLMEngine` interface implemented in M1 by deterministic `MockSLMEngine` returning canonical v1 `TaskResponse` (`requiresApproval = true`, missing details flagged without invention).

---

## 3. Completed Milestones & Tasks

- **M0 (Completed & Committed `7f468b2`):** Portable Temurin JDK `17.0.21.1+2`, CLI Android SDK (`E:\Android\Sdk`), Gradle `8.11.1` wrapper (`GRADLE_USER_HOME=E:\Android\.gradle`), RAM-capped `gradle.properties`, Git repo, and core docs.
- **M1 (Implemented & Build/Test Verified):**
  - Updated `AndroidManifest.xml` (`RECORD_AUDIO` + `<queries>` for `RecognitionService`).
  - Implemented `TaskResponse`, `AppState`, `SLMEngine`, `MockSLMEngine`, `PermissionManager`, `TextInputManager`, `SpeechInputManager`, `OrbitViewModel`, `ModelStatusCard`, `HomeScreen`, `TaskPreviewScreen`, and `MainActivity`.
  - Added unit tests: `MockSLMEngineTest` (4), `TextInputManagerTest` (3), `OrbitViewModelTest` (5), plus `OrbitFoundationTest` (2).

---

## 4. Pending Tasks

- **M1 Task 10 (Physical Device Test):** Wireless ADB connected (`192.168.0.136:45543`, Redmi Note 13 Pro+ 5G `23090RA98I`, Android 16 / SDK 36, MediaTek `MT6886`, `arm64-v8a`, ~11.12 GB RAM, 327 GB free). Direct `adb install -r` hit Xiaomi HyperOS `INSTALL_FAILED_USER_RESTRICTED`, so `app-debug.apk` (`9,535,033 bytes`) was pushed to `/sdcard/Download/Orbit-0.1.0-m1.apk`. Pending user install confirmation & live launch/voice test.
- **M1 Approval & Git Commit:** Obtain user approval for M1 and commit M1 changes before beginning **Milestone M2 (Model Management)**.
- **M2 Tasks (Next Milestone):** Versioned `ModelManifest`, `ModelStorage` (`files/models/active/` & `temporary/`), `ModelSetupScreen`, download confirmation & network check, OkHttp/WorkManager downloader with retry/resume/progress, SHA-256 `ModelVerifier`, atomic install, and delete/update flow.

---

## 5. Key Decisions & Dependencies

- **Gradle Wrapper:** `8.11.1` | **AGP:** `8.7.3` | **Kotlin & Compose Compiler:** `2.0.21`
- **Compose BOM:** `2024.12.01` | **AndroidX:** `core-ktx 1.15.0`, `lifecycle-runtime-ktx / runtime-compose / viewmodel-compose 2.8.7`, `activity-compose 1.9.3`
- **Testing:** `junit 4.13.2`, `kotlinx-coroutines-test 1.9.0`
- **SDK Targets:** `compileSdk 35`, `minSdk 26`, `targetSdk 35`

---

## 6. Build Commands & Verified Results (M1)

```powershell
.\gradlew.bat testDebugUnitTest --no-daemon --console=plain
.\gradlew.bat assembleDebug --no-daemon --console=plain
```

- **Unit Tests (`testDebugUnitTest`):** `BUILD SUCCESSFUL` — **14 tests, 0 failures, 0 errors, 0 skipped**:
  - `OrbitFoundationTest`: 2 passed
  - `MockSLMEngineTest`: 4 passed
  - `TextInputManagerTest`: 3 passed
  - `OrbitViewModelTest`: 5 passed
- **Debug APK (`assembleDebug`):** `BUILD SUCCESSFUL` — Output: `app/build/outputs/apk/debug/app-debug.apk` (**9,535,033 bytes** / ~9.09 MB).
- **Post-Build Laptop State:** `FreeRAM_GB = 3.81 GB`, **0 lingering `java.exe` processes**.

---

## 7. Known Errors / Limitations

- Wireless `adb install -r` on Xiaomi HyperOS (`OS3.0.301.0.WNOINXM`) hit `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`; APK staged at `/sdcard/Download/Orbit-0.1.0-m1.apk` via `adb push` pending on-phone tap-to-install (or enabling "Install via USB").
- `MockSLMEngine` uses deterministic regex/clause rules for M1 preview only; real on-device SLM inference arrives in M4 after M3 benchmarking.

---

## 8. Next Exact Action & Required User Input

- **Test Orbit M1 on Redmi Note 13 Pro+ 5G Now:** Either tap **`Orbit-0.1.0-m1.apk`** in the phone's **Files → Downloads** folder to install, OR enable **Install via USB** in Developer options and tell me to retry `adb install -r`.
- **Required User Input:** Confirm once Orbit opens and works on your phone (text input, preview, voice check), and approve committing M1 and starting **Milestone M2 — Model Management**.
