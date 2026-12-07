# Orbit — SLM Benchmarking Plan (Executed in Milestone M3)

> **Status:** Planning baseline only. No model has been selected or downloaded yet; target hardware has now been inspected via Wireless ADB.

## Target Physical Device Baseline
- **Device:** Redmi Note 13 Pro+ 5G (`23090RA98I`)
- **SoC / ABI:** MediaTek `MT6886` (`arm64-v8a`) — ensure M3 evaluates CPU (`arm64-v8a` XNNPACK/KleidiAI/NEON) and GPU/MediaTek NeuroPilot compatibility rather than assuming Snapdragon NPU delegates.
- **RAM / Storage:** `11,659,224 kB` (~11.12 GB) RAM • `327 GB` free `/data`
- **OS:** Android `16` (`SDK 36`)

## 1. Candidate Models to Evaluate in M3
1. `Qwen3-0.6B-Instruct`
2. `FunctionGemma-270M`
3. `Gemma 3-270M-IT`
4. `Gemma 3-1B-IT`
5. Additional fallback candidates if quantization/license/runtime friction arises: `Qwen2.5-0.5B-Instruct` / `Llama-3.2-1B-Instruct`

## 2. Candidate Runtimes to Evaluate in M3
- **Google LiteRT-LM** (`.litertlm` / `.task` compatibility check)
- **llama.cpp Android (JNI / GGUF)** with grammar-constrained JSON output (GBNF)
- Compatibility criteria: Android API level support, ARM64 CPU/GPU/NPU behavior, exact file format match, license compatibility, and peak RAM on the target physical phone.

## 3. Evaluation Dataset & Metrics (M3)
- Minimum **50 natural-language test commands** covering single tasks, multi-task requests, durations, exact & relative dates, time-only inputs, missing durations, ambiguous AM/PM, conflicts, recurring requests, reminders, goal requests, and unsupported/invalid inputs.
- **Mandatory physical-device metrics** (emulator results will never be reported as device benchmarks):
  - Model file download size (MB)
  - Cold start initialization latency (ms)
  - Time to first token (ms) & tokens/sec
  - Peak RSS / PSS RAM (MB)
  - JSON schema validity rate (%) using canonical v1 schema
  - Field-level extraction accuracy (%) and clarification detection accuracy (%)
  - Stability (crash/OOM rate), thermal behavior, and battery impact
