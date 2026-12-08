# Orbit — Permissions and Privacy Specification

## 1. Core Privacy Guarantees

1. **Zero Cloud AI Telemetry:** User prompts, voice transcripts, and task records are never transmitted to external AI APIs or analytics servers.
2. **No Silent Audio Uploads:** If on-device `SpeechRecognizer` is unavailable on the device, Orbit explains the limitation and defaults to text input. Network-based speech recognition is never triggered silently.
3. **No Silent Model Downloads:** Model downloads require explicit user confirmation (including connection type acknowledgement) before `INTERNET` network access is initiated.
4. **No Silent Device Mutations:** The SLM cannot access Android APIs directly. All Calendar and Alarm actions pass through `ActionOrchestrator` and require explicit user approval.
5. **User-Owned Storage & Deletion:** Users can delete stored tasks and delete downloaded model weights cleanly from app storage.
6. **Production Log Hygiene:** Sensitive prompt/task strings must never be logged in release builds.

---

## 2. MVP Permission Matrix

| Permission | Milestone Introduced | Trigger Condition | Purpose | Denied / Unavailable Fallback |
|---|---|---|---|---|
| `android.permission.INTERNET` | M2 (Model Management) | Only after user confirms model download | HTTPS model download & manifest fetch | Offline mode / retry prompt; app UI remains usable |
| `android.permission.ACCESS_NETWORK_STATE` | M2 (Model Management) | Pre-download check | Warn user on metered/cellular connections before large download | Proceed with manual user confirmation |
| `android.permission.RECORD_AUDIO` | M1 (Voice Input) | Requested *only* when user taps Voice button | Local `SpeechRecognizer` transcription | Explain denial cleanly; continue with text input |
| `READ_CALENDAR` / `WRITE_CALENDAR` | **Not used in MVP** | N/A | N/A (MVP uses `Intent.ACTION_INSERT`) | User confirms event inside system Calendar UI |
| `SCHEDULE_EXACT_ALARM` / `SET_ALARM` | **Not used in MVP** | N/A | N/A (MVP uses `AlarmClock.ACTION_SET_ALARM` intent without silent background alarms) | Fallback/error notice if no Clock handler exists |
| `POST_NOTIFICATIONS` | Deferred unless needed by WorkManager foreground progress in M2 | Evaluated in M2 | Optional download progress notification on Android 13+ | In-app progress bar continues working |

---

## 3. Data Storage & Deletion Behavior

- **Model Files:** Stored exclusively inside app-private `context.filesDir/models/` (never cache or public external storage). Deleted via Model Manager action or app uninstall.
- **Tasks & Preferences (M1/M2/M5):** Stored locally in private Room database and Jetpack DataStore; user can delete tasks and reset local state.
