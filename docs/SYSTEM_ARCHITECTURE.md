# Orbit — System Architecture

## 1. High-Level Architectural Boundaries

Orbit separates natural-language understanding (untrusted probabilistic SLM output) from deterministic date math, validation, and Android system integration:

```text
User Input (Text / SpeechRecognizer)
          │
          ▼
     SLMEngine (MockSLMEngine in M1 -> OnDeviceSLMEngine in M4)
          │   [Minimal flat JSON v1: title, raw_date_text, start_time, duration_minutes, priority, action_type]
          ▼
   OutputValidator + Kotlin java.time Resolver (Deterministic)
          │   [Schema validation, date/timezone resolution, missing-field detection, conflict checks]
          ▼
   ActionOrchestrator (Security & Execution Boundary)
          │
          ├── Missing details? ──► Clarification Prompt to User
          │
          └── Valid proposal ────► Task Proposal Screen (Explicit User Approval)
                                          │
                                          ▼ (User taps Approve per task)
                                   CalendarAdapter / AlarmAdapter (System Intents)
```

---

## 2. Option B — Model Packaging & Storage Strategy

Model weights are **never** bundled in the APK.

- **APK Contents:** Jetpack Compose UI, Kotlin domain/orchestration logic, Room/DataStore persistence, Model Manager (OkHttp + WorkManager + SHA-256 verifier), selected inference runtime library, prompts, and output validators.
- **Private Model Storage Layout (`context.filesDir`):**
  ```text
  files/
    models/
      active/
        <model-file>
        model-metadata.json
      temporary/
        model.partial
  ```
- **User Consent Rules:**
  - Never download a model automatically without explicit user approval and connection-type confirmation.
  - Never load an unverified or corrupted model file (mandatory SHA-256 verification before atomic move from `temporary/` to `active/`).
  - Never execute downloaded content as code.
  - Provide user-triggered model deletion and version-checked updates.

---

## 3. Approved Hybrid SLM + Deterministic Kotlin Split

Sub-1B on-device models frequently struggle with calendar math (e.g., resolving *"next Wednesday"*, AM/PM ambiguity, or DST boundaries) and break JSON schemas when asked for 14 deeply nested fields.

Orbit addresses this with a strict separation of duties:

1. **SLM Responsibility (Language Extraction Only):**
   - Outputs a **minimal flat canonical JSON schema (v1)** via grammar-constrained decoding (when supported by the selected runtime) and strict validation.
   - Extracts: `schema_version`, `intent`, and `tasks[]` containing `title`, `raw_date_text`, `start_time` (`HH:mm` 24h or `null`), `duration_minutes` (`Int?`), `priority` (`low | medium | high | null`), and `action_type` (`calendar_event | alarm | task_only`).
   - **Never** computes calendar dates, **never** invents missing values, and **never** controls `requires_approval`.
2. **Deterministic Kotlin Responsibility (`java.time` + `OutputValidator` + `ActionOrchestrator`):**
   - Resolves `raw_date_text` (`"today"`, `"tomorrow"`, `"Friday"`, explicit ISO dates) relative to device `ZonedDateTime.now()` and local `ZoneId`.
   - Validates duration bounds, time formats, and unsupported action rejections.
   - Detects missing required fields (e.g., missing start time for an alarm or calendar event) and generates deterministic clarification questions.
   - Checks schedule overlaps against locally persisted Orbit tasks.
   - Hardcodes `requires_approval = true` for all external Android actions.

---

## 4. Per-Task Android System Intent Execution

Because Orbit uses zero-permission Android system intents in the MVP (`CalendarContract.Events.CONTENT_URI` via `Intent.ACTION_INSERT` and `AlarmClock.ACTION_SET_ALARM`), launching multiple intents simultaneously causes Android to overwrite or obscure earlier screens.

Therefore, on the **Task Proposal Screen**, Orbit approves/persists the planned tasks locally and presents **per-task action buttons** (*Add to Calendar* / *Set Alarm*) so the user can review and confirm each system intent one at a time cleanly.
