# Orbit — Known Issues & Environment Constraints

Track real blockers, bugs, and hardware/environment constraints transparently. Never omit issues to make a milestone look complete.

## Active Constraints / Observations
1. **Host Laptop Free RAM (~3.6 GB baseline of 15.77 GB):**
   - **Impact:** Running Android Studio, emulators, or background Gradle daemons risks out-of-memory failures.
   - **Mitigation:** Android Studio and Emulators are excluded; `gradle.properties` sets `org.gradle.daemon=false`, `org.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m`, and `org.gradle.workers.max=2`.
2. **Physical Android Phone Specs Not Yet Inspected:**
   - **Impact:** Target phone Android API level, ABI, RAM, and on-device `SpeechRecognizer` availability are not yet verified because no device was connected via `adb` during M0.
   - **Planned Resolution:** Connect target phone over USB debugging during M1 device verification and inspect full hardware specs before M3 SLM benchmarking.
3. **Offline Speech Recognition Availability Varies by OEM:**
   - **Impact:** `SpeechRecognizer.createOnDeviceSpeechRecognizer` requires Android 12+ (API 31+) and OEM-provided offline packs.
   - **Planned Resolution:** Runtime check with graceful fallback to text input (implemented in M1).
