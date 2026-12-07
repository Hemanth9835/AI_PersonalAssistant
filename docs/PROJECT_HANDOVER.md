# Orbit — Project Handover & Continuity Record

> **Purpose:** Single source of truth so any developer or AI coding agent can resume Orbit accurately without conversation history.

**Last Updated:** 2026-12-07  
**Project Name:** Orbit (`com.praxis.orbit`)  
**Current Version:** `0.1.0-m2`  
**Git Baseline:** M0 committed at `7f468b2`, M1 committed at `aaac730` (`M2` changes ready in working tree for review/commit)  
**Current Milestone:** **M2 — Model Management (Implemented & Tested — Awaiting User Approval for M3)**

---

## 1. Product Vision Summary

Orbit is a lightweight, privacy-first, offline-capable (post-model-download) Android personal productivity and execution assistant. Users provide natural-language voice or text requests; an on-device SLM extracts minimal flat structured tasks; deterministic Kotlin (`java.time`) resolves dates, checks conflicts, and detects missing details; and `ActionOrchestrator` requires explicit user approval before triggering Android Calendar or Clock intents per task.

---

## 2. Current Architecture (M2)

- **Option B Model Packaging (`com.praxis.orbit.modelmanager`):**
  - `ModelManifest` & `ModelManifestValidator`: HTTPS-only URL checks, 64-char hex SHA-256, safe filename regex, byte bounds, and semantic `minimumAppVersion` check.
  - `ModelStorage`: Private internal layout (`files/models/active/<file>` + `model-metadata.json`, `files/models/temporary/model.partial` + `.meta`, temporary backup/rollback during atomic install), 64 MB storage headroom check, and clean model deletion.
  - `ModelDownloader` & `ModelDownloadWorker`: OkHttp `4.12.0` streaming downloader with HTTP `Range` resume, progress callbacks, cancellation, early-EOF handling, and bounded retries, backed by WorkManager `2.10.0`.
  - `ModelVerifier`: Streaming 64 KB buffer SHA-256 and exact byte-size check before installation.
  - `AndroidNetworkMonitor` & `DataStoreModelMetadataStore`: Unmetered/metered/offline detection and DataStore `1.1.1` persistence.
  - `ModelManager`: State machine gating every download and update behind explicit user consent (`AwaitingUserConfirmation`).
- **UI & Input Layer:** `MainActivity` navigates between `HomeScreen`, `TaskPreviewScreen`, and `ModelSetupScreen` via `OrbitViewModel` (`StateFlow<AppState>`). `SLMEngine` remains backed by `MockSLMEngine` until M3 selects the real SLM and M4 integrates its runtime.

---

## 3. Completed Milestones

- **M0 (Committed `7f468b2`):** Portable Temurin JDK `17.0.21.1+2`, CLI Android SDK (`E:\Android\Sdk`), Gradle `8.11.1` wrapper (`GRADLE_USER_HOME=E:\Android\.gradle`), RAM-capped `gradle.properties`, Git repo, and core docs.
- **M1 (Committed `aaac730`):** Compose UI, `OrbitViewModel`, `SLMEngine` + `MockSLMEngine`, `TextInputManager`, `PermissionManager`, privacy-first `SpeechInputManager`, and Redmi Note 13 Pro+ 5G (`23090RA98I`) hardware inspection.
- **M2 (Implemented & Verified):** Complete Option B `modelmanager/` stack, `ModelSetupScreen`, manifest `usesCleartextTraffic="false"`, and 19 new unit/`MockWebServer` tests.

---

## 4. Pending Tasks

- **M2 Review & Commit:** User approval of Milestone M2 and committing M2 changes before **Milestone M3 (SLM Benchmarking)**.
- **M3 Tasks (Next Milestone):**
  1. Confirm physical phone hardware baseline (`Redmi Note 13 Pro+ 5G`, Android `16 / SDK 36`, MediaTek `MT6886`, `arm64-v8a`, `~11.12 GB` RAM, `327 GB` free).
  2. Create minimal Python benchmark environment (`orbit-bench`) and 50+ natural-language command dataset.
  3. Evaluate candidate runtimes (LiteRT-LM vs llama.cpp Android on MediaTek `MT6886` CPU/GPU) and candidate models (`Qwen3-0.6B-Instruct`, `FunctionGemma-270M`, `Gemma 3-270M-IT`, `Gemma 3-1B-IT`, fallback `Qwen2.5-0.5B` / `Llama-3.2-1B`).
  4. Present real-device metrics & model recommendation for user approval before selecting final SLM.

---

## 5. Pinned Dependencies (M2)

- **Gradle Wrapper:** `8.11.1` | **AGP:** `8.7.3` | **Kotlin & Compose Compiler:** `2.0.21`
- **Compose BOM:** `2024.12.01` | **AndroidX:** `core-ktx 1.15.0`, `lifecycle-* 2.8.7`, `activity-compose 1.9.3`
- **M2 Libraries:** `okhttp 4.12.0`, `work-runtime-ktx 2.10.0`, `datastore-preferences 1.1.1`
- **Testing:** `junit 4.13.2`, `kotlinx-coroutines-test 1.9.0`, `okhttp-mockwebserver 4.12.0`, `org.json:json 20240303`
- **SDK Targets:** `compileSdk 35`, `minSdk 26`, `targetSdk 35`

---

## 6. Build Commands & Verified Results (M2)

```powershell
.\gradlew.bat testDebugUnitTest --no-daemon --console=plain
.\gradlew.bat assembleDebug --no-daemon --console=plain
```

- **Unit & MockWebServer Tests (`testDebugUnitTest`):** `BUILD SUCCESSFUL` — **33 tests, 0 failures, 0 errors, 0 skipped**:
  - `OrbitFoundationTest`: 2
  - `TextInputManagerTest`: 3
  - `MockSLMEngineTest`: 4
  - `OrbitViewModelTest`: 5
  - `ModelManifestTest`: 5
  - `ModelVerifierTest`: 4
  - `ModelStorageTest`: 4
  - `ModelManagerDownloadTest`: 6
- **Debug APK (`assembleDebug`):** `BUILD SUCCESSFUL` — Output: `app/build/outputs/apk/debug/app-debug.apk` (**11,113,893 bytes** / ~10.60 MB).
- **Post-Build Laptop State:** `FreeRAM_GB = 4.53 GB`, **0 lingering `java.exe` processes**.

---

## 7. Known Errors / Limitations

- No real SLM manifest URL is bundled yet because final SLM selection intentionally happens after **M3** benchmarking.
- Physical phone live download testing of `ModelSetupScreen` against a real HTTPS endpoint is pending M3 candidate model verification (all downloader/resume/hash/offline flows are currently verified against `MockWebServer`).

---

## 8. Next Exact Action & Required User Input

- **Required User Input:** Confirm whether you approve **Milestone M2 — Model Management** and want me to commit M2 and proceed to **Milestone M3 — SLM Benchmarking**.
