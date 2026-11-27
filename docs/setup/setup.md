# Prana App — Setup

KMP + Compose Multiplatform, Android-first. This is the **Phase 0 scaffold**: a
themed blank screen proving the skeleton builds and launches. See the
implementation plan for the full roadmap.

## Prerequisites

- Windows 10/11 with PowerShell 7 (`pwsh`)
- `winget` and `git` (both ship with current Windows)

Everything else (JDK 17, Android SDK) is installed by the setup script.

## Quick start

```powershell
pwsh -ExecutionPolicy Bypass -File .\setup.ps1
```

This will:

1. Install **Microsoft OpenJDK 17** (if missing) and set `JAVA_HOME`.
2. Download the **Android command-line tools**, install `platform-tools`,
   `platforms;android-35`, `build-tools;35.0.0`, and accept the SDK licenses.
3. Set `ANDROID_HOME` and write `local.properties`.
4. Build the debug APK.

Re-running is safe — it skips anything already present. Use `-SkipBuild` to set
up the toolchain without building.

## Building manually

```powershell
.\gradlew.bat assembleDebug
```

The APK lands at
`composeApp\build\outputs\apk\debug\composeApp-debug.apk`.

## Running on a physical device

Enable USB debugging, connect the device, then:

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r composeApp\build\outputs\apk\debug\composeApp-debug.apk
```

Or just open the folder in **Android Studio** (bundles its own JDK and AVD
manager) and press Run.

## Running on an emulator (no device needed)

`setup.ps1 -WithEmulator` performs all of the following; the manual steps are:

1. Install the emulator package and a system image, accepting licenses:

   ```powershell
   $sm = "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat"
   ("y`n" * 50) | & $sm "emulator" "system-images;android-35;google_apis;x86_64"
   ```

2. Create an AVD (once):

   ```powershell
   $am = "$env:ANDROID_HOME\cmdline-tools\latest\bin\avdmanager.bat"
   "no" | & $am create avd -n prana_pixel -k "system-images;android-35;google_apis;x86_64" -d pixel_6
   ```

3. Boot it (headless, background):

   ```powershell
   & "$env:ANDROID_HOME\emulator\emulator.exe" -avd prana_pixel -no-snapshot -no-boot-anim
   ```

4. Wait for boot, install, and launch:

   ```powershell
   $adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
   & $adb wait-for-device
   & $adb install -r composeApp\build\outputs\apk\debug\composeApp-debug.apk
   & $adb shell am start -n com.shivavashi.prana.dev/com.shivavashi.prana.MainActivity
   ```

   Note the `.dev` applicationId suffix on debug builds (Section 10 of the plan).

## Toolchain versions

| Tool | Version |
| --- | --- |
| JDK | 17 (Microsoft OpenJDK) |
| Gradle | 8.11.1 (via wrapper) |
| AGP | 8.7.3 |
| Kotlin | 2.1.0 |
| Compose Multiplatform | 1.7.3 |
| compileSdk / minSdk / targetSdk | 35 / 24 / 35 |

All library/plugin versions are pinned in `gradle/libs.versions.toml`.

## Project layout (Phase 0)

- `composeApp/` — the Android application module (shared UI in `commonMain`,
  Android entry point in `androidMain`). **Only wired module so far.**
- `core/*`, `feature/counter/`, `build-logic/`, `iosApp/` — placeholder
  directories matching Section 4 of the plan; their build scripts are added in
  later phases.
- `docs/adr/` — architecture decision records.
