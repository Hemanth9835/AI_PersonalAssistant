# Orbit — Technology Stack

| Layer | Technology | Pinned Version / Config | Responsibility |
|---|---|---|---|
| **Language** | Kotlin | `2.0.21` | Primary Android implementation language |
| **UI Framework** | Jetpack Compose + Material 3 | Compose BOM `2024.12.01` | Mobile-first UI (light/dark theme) |
| **Build Tool** | Gradle Wrapper (Kotlin DSL) | `8.11.1` | Project build & APK packaging |
| **Android Gradle Plugin** | AGP | `8.7.3` | Android build pipeline |
| **Java Runtime** | Eclipse Temurin JDK | `17.0.21.1+2` (`E:\Android\jdk-17`) | Kotlin/Gradle compilation |
| **Android SDK** | Android SDK CLI Only | `compileSdk 35`, `targetSdk 35`, `minSdk 26`, `build-tools 35.0.0` | Android platform APIs & `adb` |
| **Core AndroidX** | `core-ktx`, `lifecycle-runtime-ktx`, `activity-compose` | `1.15.0`, `2.8.7`, `1.9.3` | Activity & Compose lifecycle host |
| **Testing (M0)** | JUnit 4 | `4.13.2` | Unit tests (`testDebugUnitTest`) |
| **State Management (M1+)** | Kotlin Flow / StateFlow | Standard coroutines | Reactive UI & orchestrator state |
| **Voice Input (M1+)** | Android `SpeechRecognizer` | Runtime on-device check (`API 31+`) | Local transcription with text fallback |
| **Model Downloads (M2)** | OkHttp + WorkManager | `4.12.0`, `2.10.0` | User-approved HTTPS download, Range resume & SHA-256 verification |
| **Local Storage (M2/M5)** | Jetpack DataStore (`preferences`) + Room (M5) | `1.1.1` (DataStore) | Model status persistence + structured tasks (M5) |
| **On-Device SLM (M3/M4)** | `SLMEngine` interface (LiteRT-LM / llama.cpp evaluated in M3) | TBD in M3 benchmarks | Local natural-language extraction |
| **System Actions (M5)** | Android Intents (`CalendarContract`, `AlarmClock`) | Planned for M5 | Per-task explicit user-approved scheduling |
| **Backend** | None | N/A | Zero backend in MVP |
| **Python Evaluation (M3)** | Minimal Python/Conda env (deferred to M3) | Deferred | Model accuracy/latency evaluation scripts |

---

## Laptop Resource Guardrails (`gradle.properties`)

To keep builds safe on a 16 GB Windows 11 laptop (~3.6 GB free RAM baseline) without Android Studio or Emulators:
- `org.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8`
- `org.gradle.daemon=false` (ensures zero lingering Gradle Java RAM after builds)
- `org.gradle.parallel=false`
- `org.gradle.workers.max=2`
- `GRADLE_USER_HOME=E:\Android\.gradle`
