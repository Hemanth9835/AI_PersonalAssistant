# Orbit — Product Vision

**Project Name:** Orbit  
**Category:** On-device AI personal productivity and execution assistant  
**Initial Platform:** Android (`minSdk 26`, `targetSdk 35`)  
**Package ID:** `com.praxis.orbit`

---

## 1. What Is Orbit?

Orbit is a personal AI execution assistant that turns natural-language intentions into organized, actionable plans directly on a user's Android device.

Instead of forcing users to manually split thoughts into separate tasks, compute durations, check dates, and open multiple Calendar or Clock screens, Orbit accepts natural voice or text input (for example: *"I want to practise AI engineering for two hours and then I have a meeting at 12"*), extracts structured tasks, asks for clarification when critical details are missing, and presents an explicit user-approved proposal before invoking Android Calendar or Clock intents.

---

## 2. Core Product Philosophy

- **Local-First & Offline-Capable:** Core AI inference runs locally on the device after the user approves and downloads the model weights.
- **Privacy-First:** User conversations, prompts, and tasks stay on the device; no backend server or telemetry is used in the MVP.
- **Lightweight:** Small APK (~no bundled model weights — **Option B** packaging), minimal background activity, and capped resource footprint suitable for ordinary Android phones.
- **User-Controlled:** The SLM never directly modifies device state or fires Android actions silently. Every Calendar/Alarm action requires explicit user approval.
- **Modular & Replaceable:** Inference runtime, UI, local database, and Android system adapters sit behind clean interfaces (`SLMEngine`, `ActionOrchestrator`).
- **Reliable Over Clever:** Determinism handles calendar math, conflict detection, and validation; the SLM handles natural-language intent extraction.

---

## 3. Initial MVP Scope (Milestones M0–M5)

1. Minimal Jetpack Compose Android UI (light & dark theme).
2. Text input and on-device/runtime-checked voice input (`SpeechRecognizer`).
3. Recognized/typed input preview.
4. Option B model setup & user-approved download screen (progress, retry/resume, SHA-256 verification, atomic internal storage).
5. Local SLM loading and inference behind `SLMEngine`.
6. Minimal flat structured task extraction + deterministic Kotlin `java.time` date/time resolution & conflict checks.
7. Clarification flow for missing required information.
8. Explicit user-approval Task Proposal screen with **per-task** Calendar (`ACTION_INSERT`) and Alarm (`ACTION_SET_ALARM`) intent triggers.
9. Basic local persistence (Room for tasks, DataStore for preferences & model status).

---

## 4. Future Roadmap (Post-MVP Only)

Do not implement during MVP unless explicitly approved:

- **Phase 2 (Intelligent Planning):** Calendar read integration (with explicit permission review), schedule optimization, goal/aspiration decomposition, habit tracking.
- **Phase 3 (Multimodal AI):** Camera/screenshot/PDF/handwritten timetable extraction using VLM-capable runtimes.
- **Phase 4 (Context-Aware Assistant):** User-controlled local personal memory and configurable proactive reminders.
- **Phase 5 (Ecosystem):** Widgets, Android system shortcuts, optional encrypted backup/sync.
