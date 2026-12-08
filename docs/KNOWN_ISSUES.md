# Orbit — Known Issues & Environment Constraints

Track real blockers, bugs, and hardware/environment constraints transparently. Never omit issues to make a milestone look complete.

## Active Constraints / Observations
1. **Host Laptop Free RAM (~3.6 GB baseline of 15.77 GB):**
   - **Impact:** Running Android Studio, emulators, or background Gradle daemons risks out-of-memory failures.
   - **Mitigation:** Android Studio and Emulators are excluded; `gradle.properties` sets `org.gradle.daemon=false`, `org.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m`, and `org.gradle.workers.max=2`.
2. **Xiaomi HyperOS Wireless `adb install` Guard (`INSTALL_FAILED_USER_RESTRICTED`):**
   - **Impact:** Wireless ADB paired and connected cleanly (`192.168.0.136:45543`) to the Redmi Note 13 Pro+ 5G (`23090RA98I`), and hardware specs were inspected, but direct `adb install -r` failed with `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`. On HyperOS, "Install via USB" requires Mi Account sign-in + brief confirmation popup on-screen.
   - **Workaround & Verification:** Pushed `app-debug.apk` wirelessly to `/sdcard/Download/Orbit-0.1.0-m1.apk` (`9,535,033 bytes`) for one-tap manual install via File Manager, or retry `adb install -r` once "Install via USB" is enabled. Interactive device launch test pending user tap.
3. **Offline Speech Recognition Availability Varies by OEM:**
   - **Impact:** `SpeechRecognizer.createOnDeviceSpeechRecognizer` requires Android 12+ (API 31+) and OEM-provided offline packs.
   - **Planned Resolution:** Runtime check with graceful fallback to text input (implemented in M1).
