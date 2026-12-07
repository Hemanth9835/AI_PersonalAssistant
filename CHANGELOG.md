# Changelog

All notable changes to **Orbit** will be documented in this file.

## [0.1.0-m2] - 2026-12-07
### Added (Milestone M2 — Model Management)
- Implemented Option B model management stack under `com.praxis.orbit.modelmanager`:
  - `ModelManifest` + `ModelManifestValidator` (HTTPS-only enforcement, 64-char SHA-256 regex, path-traversal filename checks, minimum app version check).
  - `ModelVerifier` (streaming 64 KB buffer SHA-256 & byte-size validation).
  - `ModelStorage` (`files/models/active/` + `temporary/` + rollback backup for atomic installation, storage safety margin check, stale partial cleanup, and user model deletion).
  - `ModelDownloader` + `ModelDownloadWorker` (OkHttp `4.12.0` + WorkManager `2.10.0` with HTTP `Range` resume, progress callbacks, cancellation, and retries).
  - `AndroidNetworkMonitor` + `DataStoreModelMetadataStore` (`datastore-preferences 1.1.1`) for metered-network confirmation and offline persistence.
  - `ModelManager` state machine enforcing explicit user consent before downloads/updates and preserving older active models if an update fails verification.
- Added `ModelSetupScreen` (`OrbitScreen.ModelSetup`) wired to `OrbitViewModel` and `MainActivity`, enforcing `android:usesCleartextTraffic="false"` in `AndroidManifest.xml`.
- Added 19 new M2 unit and OkHttp `MockWebServer` integration tests (`ModelManifestTest`, `ModelVerifierTest`, `ModelStorageTest`, `ModelManagerDownloadTest`; 33 total unit/integration tests passing) and built `app-debug.apk` (`11,113,893 bytes`).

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
