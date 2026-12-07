# Orbit

**Orbit** is a lightweight, privacy-first, on-device AI personal productivity and execution assistant for Android.

It accepts natural-language voice or text commands, extracts structured task proposals locally using a Small Language Model (SLM) combined with deterministic Kotlin (`java.time`) date/validation logic, asks clarifying questions when information is missing, and requests explicit user approval before triggering Android Calendar or Clock actions.

---

## Core Architecture Highlights

- **Option B Model Packaging:** Model weights are **not** bundled inside the APK. After installation, Orbit requests explicit user approval before downloading and verifying model files via SHA-256 into app-private internal storage.
- **Hybrid SLM + Deterministic Kotlin Split:** The on-device SLM produces a minimal flat v1 JSON schema, while Kotlin (`java.time`) handles relative-date math, timezone/midnight edge cases, missing-field detection, and conflict checks.
- **Action Orchestrator Boundary:** The SLM never invokes Android APIs directly. All external Calendar (`ACTION_INSERT`) and Clock (`ACTION_SET_ALARM`) actions are triggered per task only after explicit user approval.

---

## Technology Stack (Current M1 Baseline)

- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3
- **Lifecycle & State:** `lifecycle-runtime-compose` & `lifecycle-viewmodel-compose` (`2.8.7`), Kotlin `StateFlow`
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

## Current Project Structure (M1)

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
│       │   │   ├── models/
│       │   │   │   ├── AppState.kt
│       │   │   │   └── TaskResponse.kt
│       │   │   ├── permissions/
│       │   │   │   └── PermissionManager.kt
│       │   │   └── ui/
│       │   │       ├── HomeScreen.kt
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

## Current Status & Limitations (M1)

- **Current Milestone:** M1 — APK Foundation (`0.1.0-m1`, awaiting physical-device install check and user approval to begin M2).
- **Implemented & Unit-Tested:** Home screen, voice/text input controls, live input preview, `StateFlow` state management, `SLMEngine` + `MockSLMEngine`, privacy-first on-device `SpeechRecognizer` wrapper with text fallback, and `TaskPreviewScreen` (14 unit tests passing).
- **Pending Verification:** Physical Android device installation and interactive UI/voice test via `adb` (no USB phone attached yet).
- **Not Yet Implemented (Planned for M2–M5):** Option B HTTPS model downloader/verifier, physical-phone SLM benchmarking, on-device SLM inference runtime, Room/DataStore persistence, and Calendar/Alarm action intents.
