# Orbit — Project Handover & Continuity Record

> **Purpose:** Single source of truth so any developer or AI coding agent can resume Orbit accurately without conversation history.

**Last Updated:** 2026-12-07  
**Project Name:** Orbit (`com.praxis.orbit`)  
**Current Version:** `0.1.0-m0`  
**Current Milestone:** **M0 — Environment & Foundation (Completed — Awaiting User Approval for M1)**

---

## 1. Product Vision Summary

Orbit is a lightweight, privacy-first, offline-capable (post-model-download) Android personal productivity and execution assistant. Users provide natural-language voice or text requests; an on-device SLM extracts minimal flat structured tasks; deterministic Kotlin (`java.time`) resolves dates, checks conflicts, and detects missing details; and `ActionOrchestrator` requires explicit user approval before triggering Android Calendar or Clock intents per task.

---

## 2. Current Architecture (M0 Baseline)

- **Option B Model Packaging:** APK contains UI, orchestration, and runtime integration only; SLM weights will be downloaded separately into private internal storage after user approval (implemented in M2).
- **Approved Hybrid SLM + Deterministic Kotlin Split:** SLM produces a minimal flat canonical JSON schema (v1); Kotlin (`java.time`) resolves relative dates/timezones, detects missing fields, checks conflicts, and enforces explicit approval.
- **M0 App Layer:** Single minimal Jetpack Compose screen (`OrbitFoundationScreen` in `MainActivity.kt`) using Material 3 (`OrbitTheme` supporting light & dark modes). No M1+ voice/mock-SLM screens or empty placeholder files exist yet.

---

## 3. Milestone M0 Completed Tasks

1. Inspected HP Pavilion 14-dv0xxx Windows 11 environment (i5-1135G7, 15.77 GB RAM / ~3.59 GB free baseline, disks, pre-installed Git/Python/Conda/VS Code).
2. Installed portable Eclipse Temurin JDK `17.0.21.1+2` into `E:\Android\jdk-17` (`JAVA_HOME` configured).
3. Installed minimal CLI-only Android SDK into `E:\Android\Sdk` (`cmdline-tools/latest`, `platform-tools 37.0.3` / ADB `1.0.41`, `platforms;android-35`, `build-tools;35.0.0`, plus `34.0.0` auto-fetched by AGP 8.7.3). Excluded Android Studio and Emulators.
4. Redirected `GRADLE_USER_HOME` to `E:\Android\.gradle` and configured RAM-capped Gradle (`org.gradle.daemon=false`, `-Xmx1536m`, `workers.max=2`). Total `E:\Android` footprint: `1,993.9 MB`.
5. Initialized Git repository in `E:\Praxis\ORBIT` with `.gitignore` and gitignored `local.properties`. Kept `Prompt.txt` completely untouched (`44,383 bytes`).
6. Created Orbit documentation suite in `docs/` (`PRODUCT_VISION.md`, `SYSTEM_ARCHITECTURE.md`, `TECH_STACK.md`, `DEVELOPMENT_ROADMAP.md`, `ARCHITECTURE_DECISIONS.md`, `PERMISSIONS_AND_PRIVACY.md`, `TESTING_STRATEGY.md`, `MODEL_BENCHMARKING.md`, `ENVIRONMENT_REPORT.md`, `KNOWN_ISSUES.md`, `PROJECT_HANDOVER.md`) plus `README.md` and `CHANGELOG.md`.
7. Bootstrapped Gradle Wrapper `8.11.1`, scaffolded minimal Jetpack Compose app (`com.praxis.orbit`), ran unit tests, and built debug APK.

---

## 4. Pending Tasks

- **M0 Review:** User approval to proceed to **Milestone M1 (APK Foundation)** (and optional initial `git commit` if desired).
- **M1 Tasks (Next Milestone):** Home screen UI, text & voice input (`SpeechRecognizer` + runtime offline check + `RECORD_AUDIO` permission flow), input preview, navigation, `StateFlow` app state, `SLMEngine` + `MockSLMEngine`, model status display, and physical Android phone installation/testing via `adb`.

---

## 5. Key Decisions Recorded

See [ARCHITECTURE_DECISIONS.md](ARCHITECTURE_DECISIONS.md):
- **ADR-001:** Project renamed `TaskPilot` -> `Orbit` (`com.praxis.orbit`).
- **ADR-002:** Option B model packaging (separate user-approved download).
- **ADR-003:** CLI-only Android SDK on `E:\Android\Sdk` + non-daemon RAM-capped Gradle.
- **ADR-004:** Hybrid SLM minimal flat JSON + deterministic `java.time` Kotlin split.
- **ADR-005:** `minSdk 26` + runtime on-device speech availability check + per-task Calendar/Alarm intent triggers.
- **ADR-006:** Defer Python `orbit-bench` environment creation until M3.

---

## 6. Dependencies & Pinned Versions

- **Gradle Wrapper:** `8.11.1`
- **AGP:** `8.7.3`
- **Kotlin & Compose Compiler Plugin:** `2.0.21`
- **Jetpack Compose BOM:** `2024.12.01`
- **AndroidX:** `core-ktx 1.15.0`, `lifecycle-runtime-ktx 2.8.7`, `activity-compose 1.9.3`
- **Testing:** `junit 4.13.2`
- **SDK Targets:** `compileSdk 35`, `minSdk 26`, `targetSdk 35`

---

## 7. Build Commands & Verified Results (M0)

```powershell
.\gradlew.bat testDebugUnitTest --no-daemon --console=plain
.\gradlew.bat assembleDebug --no-daemon --console=plain
```

- **Unit Tests (`testDebugUnitTest`):** `BUILD SUCCESSFUL` — `OrbitFoundationTest`: **2 tests, 0 failures, 0 errors, 0 skipped** (`0.011s`).
- **Debug APK (`assembleDebug`):** `BUILD SUCCESSFUL` — Output: `app/build/outputs/apk/debug/app-debug.apk` (**9,436,164 bytes** / ~9.0 MB).
- **Post-Build Laptop State:** `FreeRAM_GB = 4.06 GB`, **0 lingering `java.exe` processes**.

---

## 8. Known Errors / Limitations

- No physical Android phone has been connected over `adb` yet (`adb devices` returned empty list during M0). Physical-device verification and hardware inspection will happen during M1/M3.
- Current APK displays only the M0 foundation verification screen; voice, text input, and mock SLM are not implemented yet (planned for M1).

---

## 9. Next Exact Action & Required User Input

- **Required User Input:** Explicit approval that **Milestone M0** meets acceptance criteria and permission to begin **Milestone M1 — APK Foundation** (plus connecting an Android phone with USB debugging enabled when ready to test M1 on hardware).
- **Next Exact Command/Step (once M1 is approved):** Inspect connected device via `adb devices` (if plugged in) and implement M1 Compose screens (`HomeScreen`, `MockSLMEngine`, `SpeechInputManager`, `PermissionManager`, `AppState`).
