# Changelog

All notable changes to **Orbit** will be documented in this file.

## [0.1.0-m5] - 2026-12-07 (Milestone M5 — Android Actions & MVP Completion)
### Added
- Implemented Room local persistence (`TaskEntity`, `TaskDao`, `TaskDatabase`, `RoomTaskRepository` with Room `2.6.1` + KSP `2.0.21-1.0.27`).
- Implemented `ActionOrchestrator` security boundary with deterministic schedule conflict detection against persisted approved/executed tasks.
- Implemented per-task Android system intent adapters (`CalendarAdapter` using `CalendarContract.Events.CONTENT_URI` + `AlarmAdapter` using `AlarmClock.ACTION_SET_ALARM` with `EXTRA_SKIP_UI = false`), requiring zero invasive Calendar/Exact-Alarm permissions.
- Updated `TaskPreviewScreen`, `OrbitViewModel`, `AppState`, and `MainActivity` with per-task **Add to Calendar / Set Alarm / Save Task / Reject** controls.
- Added `ActionOrchestratorTest` (44 total Gradle unit/integration tests passing) and pushed `Orbit-0.1.0-m5.apk` (`16,740,519 bytes`) to `/sdcard/Download/Orbit-0.1.0-m5.apk`.

## [0.1.0-m4] - 2026-12-07 (Milestone M4 — Intelligence Implementation)
### Added
- Implemented `OnDeviceSLMEngine` (`llama.cpp` CPU-only under `BudgetPhoneProfile`: `gpuLayers=0`, `threads=2`, `contextSize=768`) with non-reentrant `Mutex` protection, automatic fallback to safe clarification responses on invalid/error output, and clean `release()`.
- Implemented deterministic `DateTimeResolver` (`java.time`) for relative/ISO/weekday date parsing without inventing missing values.
- Wired `OrbitViewModel` to automatically activate `OnDeviceSLMEngine` (`ModelStatus.READY`) when verified model weights are installed and fall back cleanly to `MockSLMEngine` when deleted.
- Added `DateTimeResolverTest` (2) and `OnDeviceSLMEngineTest` (2); 42 total Gradle unit tests passing (`app-debug.apk`, `0.1.0-m4`).

## [0.1.0-m3] - 2026-12-07 (M3 Phase 1 — Benchmark Harness & Runtime Evaluation)
### Added
- Completed runtime compatibility analysis (`llama.cpp Android` vs `LiteRT-LM`) and shortlisted 4 sub-400 MB `Q4_K_M` GGUF candidates compatible with ₹5k–6k 4 GB RAM CPU-only Android devices (`Gemma-3-270M-IT`, `FunctionGemma-270M-IT`, `Qwen3-0.6B` with `/no_think`, `Qwen2.5-0.5B-Instruct`). Disqualified `Gemma-3-1B-IT` (`768.7 MB`) from the 4 GB budget tier.
- Created reproducible 55-prompt benchmark dataset (`benchmarks/datasets/orbit_bench_v1.jsonl` + bundled app asset) across 13 categories and lightweight Python evaluator (`benchmarks/scripts/evaluate_benchmark.py` + `test_evaluator.py`, `environment.yml`).
- Integrated `dev.ffmpegkit-maintained:llama-android:0.1.1` (2.06 MB CPU-only `arm64-v8a` `llama.cpp` AAR), canonical v1 `PromptBuilder`, strict `OutputParser`, `BudgetPhoneProfile` (`gpuLayers = 0`, `threads = 2`, `contextSize = 512`, `maxPssMb = 950`), `BenchmarkCandidates`, and `SlmBenchmarkRunner`.
- Updated `ModelSetupScreen` and `OrbitViewModel` with candidate selector & 55-prompt on-device benchmark runner (still requiring explicit user download approval).
- Added 5 new Kotlin unit tests (`PromptBuilderTest`, `OutputParserTest`, `BenchmarkCandidatesTest`; 38 total Gradle tests passing) + 2 Python evaluator tests passing; staged `Orbit-0.1.0-m3.apk` (`16,707,692 bytes`) to `/sdcard/Download/Orbit-0.1.0-m3.apk`.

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
