# Orbit — Project Handover & Continuity Record

> **Purpose:** Single source of truth so any developer or AI coding agent can resume Orbit accurately without conversation history.

**Last Updated:** 2026-12-07  
**Project Name:** Orbit (`com.praxis.orbit`)  
**Current Version:** `0.1.0-m3`  
**Git Baseline:** M0 (`7f468b2`), M1 (`aaac730`), M2 (`6289d0e`) — M3 Phase 1 in working tree  
**Current Milestone:** **M3 — SLM Benchmarking (Phase 1 Ready — Awaiting Download Approval for Live Phone Runs)**

---

## 1. M3 Phase 1 Summary (Completed Without Downloading Any Large Model)

- **Target Hardware Budget Locked:** Engineered for universal ₹5k–₹6k entry-level Android devices (**4 GB RAM**, **CPU-only `gpuLayers = 0`**, **`threads = 2`**, **`contextSize = 512`**, **`<= 400 MB` model download**, **`<= 950 MB` peak app PSS**).
- **Runtime Evaluation (`docs/MODEL_BENCHMARKING.md`):** Chose `dev.ffmpegkit-maintained:llama-android:0.1.1` (`2.06 MB` `arm64-v8a` `llama.cpp` AAR, Kotlin `2.0.21`) over `LiteRT-LM 0.20.1` (Kotlin `2.4.0` + `kotlin-reflect` requirement, `10.07 MB` AAR + `litert-gpu`, gated Hugging Face Gemma `.litertlm` repos, flagship-SoC focus).
- **Candidate Shortlist (Verified Sizes & SHA-256, all ≤ 400 MB):**
  1. `Gemma 3 270M IT (Q4_K_M)` — `241.4 MB` (`253,115,424 B`)
  2. `FunctionGemma 270M IT (Q4_K_M)` — `241.4 MB` (`253,127,904 B`)
  3. `Qwen3 0.6B (Q4_K_M, /no_think)` — `378.3 MB` (`396,705,472 B`)
  4. `Qwen2.5 0.5B Instruct (Q4_K_M)` — `379.4 MB` (`397,808,192 B`)
  *(Gemma 3 1B IT at `768.7 MB` was excluded from the 4 GB budget tier.)*
- **Dataset & Evaluator:** `benchmarks/datasets/orbit_bench_v1.jsonl` (55 prompts across 13 categories), `benchmarks/scripts/evaluate_benchmark.py`, `test_evaluator.py`, and `environment.yml`.
- **Android Harness (`0.1.0-m3`):** Added `PromptBuilder.kt`, `OutputParser.kt`, `BudgetPhoneProfile.kt`, `BenchmarkCandidates.kt`, `SlmBenchmarkRunner.kt`, and UI integration inside `ModelSetupScreen.kt` & `OrbitViewModel.kt`.

---

## 2. Build & Verification Results (M3 Phase 1)

- **Python Evaluator (`python benchmarks/scripts/test_evaluator.py -v`):** **2 tests passed** (`0.033s`).
- **Gradle Unit & `MockWebServer` Tests (`.\gradlew.bat testDebugUnitTest --no-daemon --console=plain`):** **BUILD SUCCESSFUL — 38 tests passed, 0 failed, 0 skipped**.
- **Debug APK (`.\gradlew.bat assembleDebug --no-daemon --console=plain`):** **BUILD SUCCESSFUL** — `app-debug.apk` (**16,707,692 bytes** / ~15.93 MB) pushed wirelessly to `/sdcard/Download/Orbit-0.1.0-m3.apk`.
- **Laptop Resource Check:** `FreeRAM_GB = 4.48 GB`, `0` lingering `java.exe` processes.

---

## 3. Pending M3 Phase 2 Actions & Required User Approval

- **Completed:** Pulled and scored `Gemma 3 270M IT (Q4_K_M)` Run #1 (zero-shot) and Run #2 (1-shot user turn) on Redmi Note 13 Pro+ 5G in 4 GB Budget Phone Mode (`445.8 MB` Peak PSS, `520 ms` cold start, `22.29 tok/s`, `0` crashes, `98.2%` JSON valid, `5.5%` v1 schema valid, `2.6%` field accuracy).
- **Awaiting User Approval:** Confirm whether to proceed to **M4 (Intelligence Implementation)** with `Gemma 3 270M IT` as the initial `OnDeviceSLMEngine` model (replaceable later) or benchmark `Qwen2.5 0.5B Instruct (Q4_K_M)` (`379.4 MB`) first.
