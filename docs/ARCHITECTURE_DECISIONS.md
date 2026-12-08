# Orbit — Architecture Decision Records (ADRs)

## ADR-001: Project Naming & Package Identifier (`Orbit` / `com.praxis.orbit`)
- **Date:** 2026-12-07
- **Context:** Original specification draft used the placeholder name `TaskPilot` (`com.taskpilot`). The product owner confirmed the product name is **Orbit**.
- **Decision:** Standardize the Android project, application label, documentation, and package namespace to **Orbit** (`com.praxis.orbit`) starting in M0, while preserving `Prompt.txt` untouched as historical reference.
- **Alternatives Considered:** Keeping `com.taskpilot` internally and renaming only the app label.
- **Reason:** Changing Android package IDs after introducing Room schemas, intents, or signing configs causes migration friction.
- **Consequences:** All source files, docs, and Gradle configs use `Orbit` and `com.praxis.orbit`.
- **Reversible:** Easy only before M1/M2 persistence; costly after public release.

---

## ADR-002: Option B Model Packaging (Separate User-Approved Download)
- **Date:** 2026-12-07
- **Context:** Packaging hundreds of megabytes of SLM weights inside the APK bloats install size and violates Play/APK size constraints.
- **Decision:** Ship a lightweight APK and download verified model weights over HTTPS into app-private `files/models/active/` only after explicit user consent.
- **Alternatives Considered:** Bundling weights in APK assets (Option A) or calling a cloud API.
- **Reason:** Preserves small APK size, offline privacy after setup, and independent model updates.
- **Consequences:** Requires M2 download manager, resume/retry, SHA-256 verification, and atomic install logic.
- **Reversible:** Yes, via `ModelManager`.

---

## ADR-003: Ultra-Lightweight CLI-Only Android Tooling & RAM-Capped Gradle
- **Date:** 2026-12-07
- **Context:** Development machine has 15.77 GB total RAM (~3.6 GB free baseline) and limited SSD headroom. Android Studio + Emulator + Gradle Daemon would exhaust memory and disk.
- **Decision:** Skip Android Studio and Emulators completely. Install portable Temurin JDK 17 (`E:\Android\jdk-17`), minimal Android Command-Line Tools (`E:\Android\Sdk`: `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`), redirect `GRADLE_USER_HOME` to `E:\Android\.gradle`, disable Gradle Daemon (`org.gradle.daemon=false`), cap JVM heap (`-Xmx1536m`), and limit workers (`org.gradle.workers.max=2`). Test directly on a physical Android phone via `adb`.
- **Alternatives Considered:** Installing Android Studio + local AVD emulator.
- **Reason:** Prevents OOM crashes and preserves ~15–20 GB of disk space; physical device testing is also required by M3–M5 benchmarks.
- **Consequences:** Slightly slower cold Gradle runs (no persistent daemon), zero idle RAM consumption between builds.
- **Reversible:** Yes, `gradle.properties` and IDE choices can change anytime.

---

## ADR-004: Hybrid SLM Extraction + Deterministic Kotlin `java.time` Validation
- **Date:** 2026-12-07
- **Context:** `Prompt.txt` contained two slightly inconsistent JSON schemas (Section 3.3 vs 9.2) and tasked <1B SLMs with 14 fields including relative date arithmetic and conflict detection.
- **Decision:** Unify on one **minimal flat canonical v1 JSON schema** for the SLM (`intent`, `tasks[]` with `title`, `raw_date_text`, `start_time`, `duration_minutes`, `priority`, `action_type`) and perform all relative date resolution (`java.time`), conflict checking, missing-field detection, and approval enforcement deterministically in Kotlin (`OutputValidator` + `ActionOrchestrator`).
- **Alternatives Considered:** Asking the SLM to compute calendar ISO dates and output nested metadata directly.
- **Reason:** Small on-device models (270M–1B) hallucinate date math and fail deep nested JSON; decoupling extraction from date math drastically improves accuracy and safety.
- **Consequences:** Prompt templates stay compact and fast; Kotlin unit tests guarantee exact date/timezone behavior.
- **Reversible:** Yes, behind `SLMEngine` and `OutputValidator`.

---

## ADR-005: `minSdk 26` with Runtime Speech Check & Per-Task Intent Triggers
- **Date:** 2026-12-07
- **Context:** `SpeechRecognizer.createOnDeviceSpeechRecognizer` requires API 31+ and system offline packs that not all phones ship. Additionally, firing multiple `ACTION_INSERT` / `ACTION_SET_ALARM` intents simultaneously drops earlier intents.
- **Decision:** Set `minSdk = 26` (Android 8.0) and `targetSdk = 35` for broad device compatibility; check `SpeechRecognizer.isOnDeviceRecognitionAvailable()` at runtime on API 31+ with clean fallback to text input (never silently sending audio to cloud). Trigger Calendar and Clock intents **per approved task** on the Task Proposal screen.
- **Alternatives Considered:** Requiring `minSdk = 31` or writing directly to CalendarProvider/AlarmManager using broad permissions.
- **Reason:** Supports ordinary phones while upholding strict privacy and zero invasive permissions in the MVP.
- **Consequences:** Users tap once per task to finalize each Calendar event or Alarm in their system app.
- **Reversible:** Yes; direct Calendar integration can be evaluated in Phase 2 if approved.

---

## ADR-006: Defer Python Benchmark Environment to Milestone M3
- **Date:** 2026-12-07
- **Context:** Anaconda (`Python 3.14.6`, `conda 26.5.3`) is already installed, while Android APK development does not use Python. Creating a duplicate Conda env with JupyterLab in M0 consumes ~1.5 GB unnecessarily.
- **Decision:** Skip creating `orbit-bench` in M0 and create a minimal evaluation environment only when entering M3 (SLM Benchmarking).
- **Alternatives Considered:** Creating `orbit-bench` with JupyterLab during M0.
- **Reason:** Keeps disk usage minimal during M0–M2 Android development.
- **Consequences:** `environment.yml` and benchmark scripts will be created at the start of M3.
- **Reversible:** Yes.
