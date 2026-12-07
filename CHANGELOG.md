# Changelog

All notable changes to **Orbit** will be documented in this file.

## [0.1.0-m1] - 2026-12-07
### Added (Milestone M1 — APK Foundation)
- Added Jetpack Compose `HomeScreen`, `TaskPreviewScreen`, and `ModelStatusCard` with accessible touch targets and light/dark `OrbitTheme`.
- Added reactive state management via `OrbitViewModel` and `StateFlow<AppState>` plus back-handled navigation between Home and Task Preview.
- Added replaceable `SLMEngine` contract, canonical v1 `TaskResponse` / `ExtractedTask` models, and deterministic `MockSLMEngine`.
- Added `TextInputManager`, `PermissionManager`, and privacy-first `SpeechInputManager` (checks on-device offline speech availability on API 31+ without cloud audio fallback; `RECORD_AUDIO` requested only when Voice Input is tapped; `<queries>` added for `RecognitionService`).
- Added 12 new JUnit + Coroutines unit tests (`MockSLMEngineTest`, `TextInputManagerTest`, `OrbitViewModelTest`; 14 total unit tests passing) and verified debug APK build (`app-debug.apk`, 9,535,033 bytes).

## [0.1.0-m0] - 2026-12-07
### Added (Milestone M0 — Environment & Foundation)
- Initialized Git repository and `.gitignore` (excluding build outputs, keystores, and downloaded SLM weights).
- Configured ultra-lightweight development environment on `E:\Android\`:
  - Portable Eclipse Temurin JDK `17.0.21.1+2`
  - Android Command-Line SDK (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
  - Redirected `GRADLE_USER_HOME` to `E:\Android\.gradle`
- Created initial Orbit project documentation in `docs/` and `README.md` while keeping `Prompt.txt` untouched as reference.
- Scaffolded minimal Kotlin + Jetpack Compose Android project (`com.praxis.orbit`) with RAM-capped Gradle settings (`org.gradle.daemon=false`, `-Xmx1536m`, `workers.max=2`).
- Added initial JUnit 4 foundation sanity test and verified debug APK build (`app-debug.apk`).
