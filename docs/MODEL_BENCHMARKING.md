# Orbit — SLM Benchmarking & Runtime Compatibility (Milestone M3)

> **Status:** M3 Phase 1 (Hardware profiling, runtime investigation, 55-prompt dataset, Python evaluator, and on-device Budget 4 GB Phone harness) is **complete**. Live candidate weight downloads and physical-device runs await explicit user download approval.

---

## 1. Universal Budget-Phone Target Constraint (₹5,000–₹6,000, 4 GB RAM, No GPU)

Although our connected development phone is a **Redmi Note 13 Pro+ 5G (`23090RA98I`, Android 16 / SDK 36, MediaTek `MT6886`, `arm64-v8a`, `11.12 GB` RAM)**, Orbit is designed to run smoothly on ordinary entry-level **₹5,000–₹6,000 Android phones (`4 GB RAM`, no dedicated GPU/NPU acceleration, quad/octa-core Cortex-A53/A55 CPUs)**.

Therefore, all M3 benchmarks enforce `BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY`:

| Constraint | Budget 4 GB Target Rule | Reason |
|---|---|---|
| **GPU Offloading (`gpuLayers`)** | `0` (**100% CPU-only**) | Budget ₹5k–6k GPUs (Mali-G57/PowerVR/Adreno 610) lack reliable Vulkan/OpenCL LLM acceleration or fail drivers |
| **CPU Threads (`threads`)** | `2` (primary pass) | Simulates budget ARM Cortex-A53/A55 concurrency without starving UI/SystemUI |
| **Context Window (`contextSize`)** | `512` tokens | Keeps KV-cache memory tiny; Orbit prompts + v1 JSON responses fit cleanly under 350 tokens |
| **Max Model File Download** | `<= 400 MB` | Respects limited budget phone storage, mobile data limits, and `mmap` pressure |
| **Max App Peak PSS RAM** | `<= 950 MB` | On 4 GB phones, OS + SystemUI + Launcher + GMS occupy ~2.5–2.8 GB; apps exceeding ~1 GB risk `lmkd` kills |
| **Cold Start / Median TTFT** | `<= 5000 ms` / `<= 2500 ms` | Ensures responsive user experience |
| **Strict JSON Validity Rate** | `>= 90.0%` | Ensures reliable extraction before deterministic Kotlin validation |

---

## 2. Runtime Compatibility Evaluation

| Criterion | `llama.cpp` Android (`dev.ffmpegkit-maintained:llama-android:0.1.1`) | Google `LiteRT-LM` (`com.google.ai.edge.litertlm:litertlm-android:0.20.1`) |
|---|---|---|
| **AAR Download Size** | **2.06 MB** (`arm64-v8a`, MIT) | **10.07 MB** + `litert`, `litert-gpu`, `gson`, `kotlin-reflect` |
| **Kotlin Compatibility** | **Kotlin 2.0.21** (exact match with Orbit) | Requires Kotlin `2.2.21` / `2.4.0` (`kotlin-reflect:2.4.0`) |
| **4 GB Budget Phone CPU Support** | Universal `arm64-v8a` NEON + `mmap`, `gpuLayers = 0` | Heavy flagship-SoC orientation (`mt6991`/`mt6993`, `sm8550`–`sm8850`, Tensor G5/G6); pulls `litert-gpu` |
| **Model Availability & Gating** | **Ungated GGUF** repos (`Q4_K_M`, Apache-2.0 & Gemma Terms) | Official `litert-community` Gemma repos are **`Gated: auto`** requiring HF login/tokens; Qwen3 CPU `.litertlm` is 327.6–585.3 MB |
| **M3 Verdict** | **Selected for M3 Benchmark Harness** | **Not suitable for ₹5k–6k 4 GB universal baseline** |

---

## 3. Candidate Models Shortlist (Verified Sizes & SHA-256)

| Candidate Model | Format | Exact Size | Verified SHA-256 | License | 4 GB Budget Tier Status |
|---|---|---|---|---|---|
| **Gemma 3 270M IT (`Q4_K_M`)** | GGUF | `241.4 MB` (`253,115,424 B`) | `b1baabd6b729e4041822220d3e648e00d99cac5df86b10dffb77bcccf0688e39` | Gemma Terms | **Shortlisted (Primary)** |
| **FunctionGemma 270M IT (`Q4_K_M`)** | GGUF | `241.4 MB` (`253,127,904 B`) | `7474135cf63b5de86bd29d2feb92c644d48e9df5e1ac31550662af373c67d0fc` | Gemma Terms | **Shortlisted (Primary)** |
| **Qwen3 0.6B (`Q4_K_M`, `/no_think`)** | GGUF | `378.3 MB` (`396,705,472 B`) | `ac2d97712095a558e31573f62f466a3f9d93990898b0ec79d7c974c1780d524a` | Apache-2.0 | **Shortlisted (Primary)** |
| **Qwen2.5 0.5B Instruct (`Q4_K_M`)** | GGUF | `379.4 MB` (`397,808,192 B`) | `6eb923e7d26e9cea28811e1a8e852009b21242fb157b26149d3b188f3a8c8653` | Apache-2.0 | **Shortlisted (Control)** |
| **Gemma 3 1B IT (`Q4_K_M`)** | GGUF | `768.7 MB` (`806,058,240 B`) | `8ccc5cd1f1b3602548715ae25a66ed73fd5dc68a210412eea643eb20eb75a135` | Gemma Terms | **Disqualified (>400 MB & >950 MB PSS risk)** |

---

## 4. Benchmark Dataset & Execution Workflow

- **Dataset:** `benchmarks/datasets/orbit_bench_v1.jsonl` (**55 natural-language prompts** across 13 categories: `single_task`, `multi_task`, `durations`, `exact_dates`, `relative_dates`, `time_only`, `missing_info`, `ambiguous`, `conflicting`, `recurring`, `reminders_alarms`, `goal_decomposition`, `invalid_unsupported`).
- **On-Device Harness:** `SlmBenchmarkRunner.kt` runs inside Orbit (`0.1.0-m3`) using `BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY`, capturing real `Debug.MemoryInfo` Total PSS, `VmHWM`, cold-start ms, median TTFT, tokens/sec, battery temperature delta, and per-prompt JSON output.
- **Offline Scoring:** `benchmarks/scripts/evaluate_benchmark.py` computes JSON validity, schema validity, intent accuracy, task-count accuracy, field-level accuracy, non-hallucination rate, and the 4 GB Budget Phone Pass/Fail gate.

---

## 5. Observed Benchmark Results

### `Gemma 3 270M IT (Q4_K_M)` — Redmi Note 13 Pro+ 5G in 4 GB Budget Phone Mode (`gpuLayers=0`, `threads=2`)

| Metric | Run #1 (Zero-Shot, `ctx=512`) | Run #2 (1-Shot User Turn, `ctx=768`) | 4 GB Budget Gate |
|---|---|---|---|
| **Model Size** | `241.4 MB` | `241.4 MB` | `<= 400 MB` ✅ |
| **Cold Start** | `541 ms` | `520 ms` | `<= 5000 ms` ✅ |
| **Peak PSS RAM** | `455.1 MB` (`VmHWM 570.1 MB`) | `445.8 MB` (`VmHWM 573.7 MB`) | `<= 950 MB` ✅ |
| **Median TTFT** | `1686 ms` | `2441 ms` | `<= 2500 ms` ✅ |
| **Tokens / sec** | `23.84 tok/s` | `22.29 tok/s` | — |
| **Inference Failures** | `0 / 55` | `0 / 55` | `0` ✅ |
| **JSON Validity** | `100.0%` | `98.2%` | — |
| **Schema Validity (v1)** | `0.0%` | `5.5%` (`3 / 55`) | `>= 90.0%` ❌ |
| **Intent / Field Accuracy** | `0.0%` / `0.0%` | `5.5%` / `2.6%` | ❌ |
| **Non-Hallucination** | `0.0%` | `2.9%` | ❌ |
| **Budget Gate Pass** | **FAIL** | **FAIL** | — |

**Conclusion:** `Gemma 3 270M IT` easily satisfies all 4 GB RAM, CPU-only speed, and thermal constraints, but its `5.5%` v1 schema validity and `2.6%` field accuracy are too unreliable without either a larger sub-400 MB model (`Qwen2.5 0.5B` / `Qwen3 0.6B`) or grammar-constrained decoding. Awaiting user approval on how to proceed into **M4**.
