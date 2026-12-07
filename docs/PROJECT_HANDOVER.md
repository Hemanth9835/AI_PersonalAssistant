# Orbit — Project Handover & Continuity Record

**Last Updated:** 2026-12-07  
**Project Name:** Orbit (`com.praxis.orbit`)  
**Current Version:** `0.1.0-m4`  
**Git Baseline:** M0 (`7f468b2`), M1 (`aaac730`), M2 (`6289d0e`), M3 (`0462cd6`) — M4 ready in working tree  
**Current Milestone:** **M4 — Intelligence Implementation (Completed — Awaiting User Approval for M5)**

## 1. Milestone M4 Summary
- **`OnDeviceSLMEngine.kt`:** Runs verified `.gguf` weights via `llama.cpp` (`BudgetPhoneProfile`: `gpuLayers=0`, `threads=2`, `contextSize=768`) with `Mutex` safety and safe clarification fallback on invalid/error output.
- **`DateTimeResolver.kt`:** Deterministic `java.time` resolver for `today`, `tomorrow`, `day after tomorrow`, ISO dates, and weekdays without inventing missing values.
- **`OrbitViewModel.kt`:** Automatically switches to `OnDeviceSLMEngine` (`ModelStatus.READY`) when `ModelInstallState.Installed` is active, and falls back to `MockSLMEngine` when deleted.

## 2. Verification Results (M4)
- **Unit & Integration Tests (`.\gradlew.bat testDebugUnitTest --no-daemon --console=plain`):** **BUILD SUCCESSFUL — 42 tests passed, 0 failed, 0 skipped** (`DateTimeResolverTest` +2, `OnDeviceSLMEngineTest` +2).
- **Debug APK (`.\gradlew.bat assembleDebug --no-daemon --console=plain`):** **BUILD SUCCESSFUL** (`0.1.0-m4`).

## 3. Next Exact Action & Required User Input
- **Required User Input:** Approve **Milestone M4** and authorize proceeding to **Milestone M5 — Android Actions & MVP Completion** (`ActionOrchestrator`, per-task Calendar `ACTION_INSERT` & Alarm `ACTION_SET_ALARM` intent adapters, Room persistence, privacy/edge-case tests, and release candidate APK).
