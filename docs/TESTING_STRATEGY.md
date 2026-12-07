# Orbit — Testing Strategy

Testing is mandatory across every milestone. No feature is marked verified without observed passing execution.

## 1. Unit Tests (`./gradlew.bat testDebugUnitTest --no-daemon`)
- **M0:** Package/version sanity verification.
- **M1:** State management (`AppState`), `MockSLMEngine` contract compliance.
- **M2:** Model manifest parsing/validation, SHA-256 checksum verification, download state transitions (idle, confirming, downloading, paused/failed, verifying, ready).
- **M4:** Canonical JSON v1 parsing, malformed/hostile SLM output rejection, duration/time bounds validation, deterministic `java.time` relative-date & timezone calculations, missing-information detection.
- **M5:** `ActionOrchestrator` boundary rules (no action without explicit approval), conflict detection against local tasks, per-task Calendar/Alarm intent construction.

## 2. Integration & Instrumentation Tests
- Room DAO persistence & deletion tests (M5).
- Model downloader temp-to-active atomic move and corrupt hash rejection (M2).
- Intent resolution verification for Calendar & Clock handlers (M5).

## 3. Real-Device Verification (Physical Phone via `adb`)
- Install & launch debug APK (`M0`/`M1`).
- Permission request & denial recovery for microphone (`M1`).
- Interrupted download recovery & low-storage error handling (`M2`).
- Airplane-mode / offline inference verification (`M4`–`M5`) — Orbit will **only** be claimed offline-capable after voice/text input, local inference, and local persistence are verified with network disabled.
- Physical RAM, latency, battery, and thermal observation (`M3` & `M5`).

## 4. Privacy Verification Checklist
- Verify zero hidden network calls containing user text/prompts.
- Verify no automatic audio upload when offline speech recognition is unavailable.
- Verify zero model downloads before explicit confirmation.
- Verify zero Calendar/Alarm launches without user approval tap.
