# Orbit

**Orbit** is a lightweight, privacy-first, on-device AI personal productivity and execution assistant for Android.

It accepts natural-language voice or text commands, extracts structured task proposals locally using a Small Language Model (SLM) combined with deterministic Kotlin (`java.time`) date/validation logic, asks clarifying questions when information is missing, and requests explicit user approval before triggering Android Calendar or Clock actions.

---

## Core Architecture Highlights

- **Option B Model Packaging:** Model weights are **not** bundled inside the APK. After installation, Orbit requests explicit user approval before downloading and verifying model files via SHA-256 into app-private internal storage.
- **Hybrid SLM + Deterministic Kotlin Split:** The on-device SLM produces a minimal flat v1 JSON schema, while Kotlin (`java.time`) handles relative-date math, timezone/midnight edge cases, missing-field detection, and conflict checks.
- **Action Orchestrator Boundary:** The SLM never invokes Android APIs directly. All external Calendar (`ACTION_INSERT`) and Clock (`ACTION_SET_ALARM`) actions are triggered per task only after explicit user approval.

---

## Technology Stack (Current M2 Baseline)

- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3
- **Lifecycle & State:** `lifecycle-runtime-compose` & `lifecycle-viewmodel-compose` (`2.8.7`), Kotlin `StateFlow`
- **Model Management (M2):** OkHttp `4.12.0`, WorkManager `2.10.0`, Jetpack DataStore (`1.1.1`)
- **Build System:** Gradle Wrapper `8.11.1` (Kotlin DSL), AGP `8.7.3`
- **JDK:** Portable Eclipse Temurin `17.0.21.1+2` (`E:\Android\jdk-17`)
- **Android SDK:** CLI-only (`E:\Android\Sdk`), `compileSdk 35`, `minSdk 26`, `targetSdk 35`

---

## Build & Test Commands

Run from `E:\Praxis\ORBIT`:

```powershell
# Run unit tests (non-daemon to preserve laptop RAM)
.\gradlew.bat testDebugUnitTest --no-daemon

# Build debug APK
.\gradlew.bat assembleDebug --no-daemon

# Install onto a USB-connected physical Android phone (when authorized in adb devices)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Expected debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Current Project Structure (M2)

```text
ORBIT/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/praxis/orbit/
│       │   │   ├── MainActivity.kt
│       │   │   ├── input/
│       │   │   │   ├── SpeechInputManager.kt
│       │   │   │   └── TextInputManager.kt
│       │   │   ├── intelligence/
│       │   │   │   ├── MockSLMEngine.kt
│       │   │   │   └── SLMEngine.kt
│       │   │   ├── modelmanager/
│       │   │   │   ├── ModelDownloader.kt
│       │   │   │   ├── ModelDownloadWorker.kt
│       │   │   │   ├── ModelManager.kt
│       │   │   │   ├── ModelManifest.kt
│       │   │   │   ├── ModelPreferencesStore.kt
│       │   │   │   ├── ModelStorage.kt
│       │   │   │   ├── ModelVerifier.kt
│       │   │   │   └── NetworkStatusChecker.kt
│       │   │   ├── models/
│       │   │   │   ├── AppState.kt
│       │   │   │   └── TaskResponse.kt
│       │   │   ├── permissions/
│       │   │   │   └── PermissionManager.kt
│       │   │   └── ui/
│       │   │       ├── HomeScreen.kt
│       │   │       ├── ModelSetupScreen.kt
│       │   │       ├── OrbitViewModel.kt
│       │   │       ├── TaskPreviewScreen.kt
│       │   │       ├── components/ModelStatusCard.kt
│       │   │       └── theme/Theme.kt
│       │   └── res/
│       └── test/
│           └── java/com/praxis/orbit/
│               ├── OrbitFoundationTest.kt
│               ├── input/TextInputManagerTest.kt
│               ├── intelligence/MockSLMEngineTest.kt
│               ├── modelmanager/
│               │   ├── ModelManagerDownloadTest.kt
│               │   ├── ModelManifestTest.kt
│               │   ├── ModelStorageTest.kt
│               │   └── ModelVerifierTest.kt
│               └── ui/OrbitViewModelTest.kt
├── docs/
│   ├── ARCHITECTURE_DECISIONS.md
│   ├── DEVELOPMENT_ROADMAP.md
│   ├── ENVIRONMENT_REPORT.md
│   ├── KNOWN_ISSUES.md
│   ├── MODEL_BENCHMARKING.md
│   ├── PERMISSIONS_AND_PRIVACY.md
│   ├── PRODUCT_VISION.md
│   ├── PROJECT_HANDOVER.md
│   ├── SYSTEM_ARCHITECTURE.md
│   ├── TECH_STACK.md
│   └── TESTING_STRATEGY.md
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── Prompt.txt (original reference specification, kept untouched)
├── build.gradle.kts
├── CHANGELOG.md
├── gradle.properties
├── README.md
└── settings.gradle.kts
```

---

## Current Status & Limitations (M2)

- **Current Milestone:** M2 — Model Management (`0.1.0-m2`, awaiting user approval to commit and begin M3).
- **Implemented & Verified:** Option B model manifest validator, resumable HTTPS `ModelDownloader` + `WorkManager`, streaming SHA-256 `ModelVerifier`, atomic `ModelStorage`, DataStore persistence, `AndroidNetworkMonitor`, `ModelSetupScreen`, and 33 passing unit/integration tests.
- **Not Yet Implemented (Planned for M3–M5):** Physical-phone SLM benchmarking (M3), on-device SLM inference runtime integration & `java.time` resolver (M4), Room task persistence & per-task Calendar/Alarm intent execution (M5).
