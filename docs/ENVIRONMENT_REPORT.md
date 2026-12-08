# Orbit — Development Environment Setup Report

**Date:** 2026-12-07  
**Workspace:** `E:\Praxis\ORBIT`  
**Setup Strategy:** Ultra-lightweight CLI-only Android toolchain on `E:\Android\` (No Android Studio, No Emulator, No duplicate Conda env)

---

## 1. Host Machine Inspection (Baseline Before Setup)

| Property | Observed Value |
|---|---|
| **Model** | HP Pavilion Laptop 14-dv0xxx |
| **OS** | Microsoft Windows 11 Home Single Language (64-bit) |
| **CPU** | 11th Gen Intel(R) Core(TM) i5-1135G7 @ 2.40GHz (4 Cores / 8 Logical Processors) |
| **GPU** | Intel(R) Iris(R) Xe Graphics (integrated, shared RAM) |
| **RAM** | 15.77 GB Total (~3.59 GB Free baseline) |
| **Disks (Baseline)** | `C:` 132.83 GB free • `D:` 65.13 GB free • `E:` 65.75 GB free |

---

## 2. Installed & Configured Tools

| Component | Status | Location / Version |
|---|---|---|
| **Git** | Pre-installed | `git version 2.55.0.windows.3` |
| **VS Code** | Pre-installed | `C:\Users\HP\AppData\Local\Programs\Microsoft VS Code\bin\code.cmd` |
| **Python / Conda** | Pre-installed | Anaconda (`Python 3.14.6`, `conda 26.5.3`); separate `orbit-bench` env deferred to M3 |
| **JDK 17** | Installed (M0) | Portable Eclipse Temurin `17.0.21.1+2` at `E:\Android\jdk-17` |
| **Android CLI / SDK** | Installed (M0) | `E:\Android\Sdk` (`cmdline-tools/latest`, `platform-tools 37.0.3` / ADB `1.0.41`, `platforms;android-35`, `build-tools;35.0.0`) |
| **Gradle Wrapper** | Bootstrapped (M0) | Gradle `8.11.1` (`GRADLE_USER_HOME` set to `E:\Android\.gradle`) |
| **Android Studio / Emulator** | **Intentionally Excluded** | Testing will run directly on a physical Android phone via USB (`adb`) |

---

## 3. User Environment Variables Configured

- `JAVA_HOME = E:\Android\jdk-17`
- `ANDROID_HOME = E:\Android\Sdk`
- `ANDROID_SDK_ROOT = E:\Android\Sdk`
- `GRADLE_USER_HOME = E:\Android\.gradle`
- User `PATH` includes: `E:\Android\jdk-17\bin`, `E:\Android\Sdk\platform-tools`, `E:\Android\Sdk\cmdline-tools\latest\bin`

---

## 4. VS Code Extensions Guidance

To keep VS Code lightweight under ~3.6 GB free RAM:
- **Required:** None strictly needed for CLI builds (`.\gradlew.bat`), though basic Kotlin syntax highlighting (`fwcd.kotlin` or `mathiasfrohlich.Kotlin`) is optional and lightweight.
- **Avoid:** Heavy Java/Gradle language server packs (such as `Extension Pack for Java`) which consume ~1 GB+ RAM in the background.

---

## 5. Target Physical Android Device (Inspected via Wireless ADB)

| Property | Observed Value |
|---|---|
| **Market Name / Model** | Redmi Note 13 Pro+ 5G (`23090RA98I`, `zircon_in`) |
| **OS / API Level** | Android `16` (`SDK 36`), HyperOS `OS3.0.301.0.WNOINXM` |
| **SoC / ABI** | MediaTek `MT6886` (`arm64-v8a`) |
| **Total Memory (`MemTotal`)** | `11,659,224 kB` (~11.12 GB) |
| **Internal Storage (`/data`)** | `464 GB` total • `327 GB` available (`30%` used) |
| **Connection Method** | Wireless ADB over Wi-Fi (`192.168.0.136:45543`) |
