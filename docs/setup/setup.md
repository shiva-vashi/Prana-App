# Prana App — Setup Guide

Complete, step-by-step setup for a fresh **Windows 10/11** machine, from nothing
installed to a **running app**. KMP + Compose Multiplatform, Android-first.

This is the **Phase 0 scaffold**: a themed blank screen proving the skeleton
builds and launches. See [the implementation plan](../plan/implementation-plan.md)
for the full roadmap.

> **TL;DR** — in the repo root:
> ```powershell
> pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1 -WithEmulator
> ```
> Then open a **new** terminal (so the env vars take effect). Everything below
> is what that script does, spelled out, plus troubleshooting.

---

## 0. Prerequisites

You need only these two — the script installs everything else:

| Requirement | Check | If missing |
| --- | --- | --- |
| **winget** (App Installer) | `winget --version` | Install "App Installer" from the Microsoft Store |
| **git** | `git --version` | Script installs `Git.Git` via winget, or grab it from git-scm.com |

Recommended:

- **PowerShell 7** (`pwsh`). Windows PowerShell 5.1 also works. Check: `$PSVersionTable.PSVersion`.
- **~10 GB free disk** (JDK ~0.3 GB, SDK + build-tools ~1 GB, emulator + system image ~4 GB, Gradle caches ~1 GB).
- **Hardware virtualization enabled** in BIOS/UEFI — required for the emulator
  (see [Troubleshooting](#troubleshooting)). Not needed if you only build or use
  a physical device.

Clone the repo and enter it:

```powershell
git clone <your-repo-url> "Prana App"
cd "Prana App"
```

The Gradle wrapper (`gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) is
committed, so you do **not** need Gradle pre-installed.

---

## 1. Automated setup (recommended)

```powershell
# Toolchain + build only:
pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1

# Toolchain + build + emulator + install + launch:
pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1 -WithEmulator
```

Flags:

| Flag | Effect |
| --- | --- |
| `-SkipBuild` | Install the toolchain but don't run Gradle |
| `-WithEmulator` | Also install emulator + system image, create AVD, boot, install, launch |
| `-SdkRoot <path>` | Use a custom Android SDK location (default `%LOCALAPPDATA%\Android\Sdk`) |

The script is **idempotent** — re-running skips anything already installed. It
triggers **one UAC elevation prompt** (the JDK installer); approve it.

> **Important:** environment variables (`JAVA_HOME`, `ANDROID_HOME`) are
> persisted at user scope. **Open a new terminal** after setup so new shells pick
> them up. The script itself sets them for its own session.

If the automated path works, you're done. The rest of this document is the
manual equivalent and troubleshooting.

---

## 2. Manual setup (every step)

Run these from the repo root in PowerShell. Each step matches a section of
`setup.ps1`.

### 2.1 Install JDK 17

```powershell
winget install --id Microsoft.OpenJDK.17 --accept-package-agreements --accept-source-agreements -e
```

Find where it landed and set `JAVA_HOME` (persisted for future terminals **and**
this one):

```powershell
$jdk = (Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory |
    Where-Object { $_.Name -like "jdk-17*" } | Sort-Object Name -Descending | Select-Object -First 1).FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "User")
$env:JAVA_HOME = $jdk
& "$jdk\bin\java.exe" -version    # verify
```

### 2.2 Install the Android command-line tools

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force -Path "$sdk\cmdline-tools" | Out-Null
$tmp = "$env:TEMP\cmdline-tools.zip"
Invoke-WebRequest "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -OutFile $tmp -UseBasicParsing
Expand-Archive -Path $tmp -DestinationPath "$sdk\cmdline-tools" -Force
# sdkmanager requires the tools under cmdline-tools\latest\
Rename-Item "$sdk\cmdline-tools\cmdline-tools" "latest" -Force
Remove-Item $tmp -Force
```

Set `ANDROID_HOME` / `ANDROID_SDK_ROOT`:

```powershell
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $sdk, "User")
$env:ANDROID_HOME = $sdk; $env:ANDROID_SDK_ROOT = $sdk
```

### 2.3 Accept licenses and install SDK packages

```powershell
$sm = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
("y`n" * 100) | & $sm --licenses --sdk_root="$sdk"
& $sm --sdk_root="$sdk" "platform-tools" "platforms;android-35" "build-tools;34.0.0"
```

Verify:

```powershell
& $sm --sdk_root="$sdk" --list_installed
```

You should see `platform-tools`, `platforms;android-35`, `build-tools;34.0.0`.
(Build-tools 34 is the default for AGP 8.7.3; nothing in the project sets
`buildToolsVersion`.)

### 2.4 Write local.properties

`local.properties` is **gitignored** (machine-specific) and must exist for the
Android build. Use forward slashes:

```powershell
"sdk.dir=$($sdk -replace '\\','/')" | Set-Content ".\local.properties" -Encoding ascii
```

### 2.5 Build the debug APK

```powershell
.\gradlew.bat assembleDebug --no-daemon --console=plain
```

First run downloads the Gradle 8.11.1 distribution and all dependencies (several
minutes). Output APK:

```
composeApp\build\outputs\apk\debug\composeApp-debug.apk
```

---

## 3. Running the app

### 3.1 On a physical device

Enable **Developer options → USB debugging**, connect over USB, accept the RSA
prompt on the phone, then:

```powershell
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb devices                                   # confirm it shows as 'device'
& $adb install -r composeApp\build\outputs\apk\debug\composeApp-debug.apk
& $adb shell am start -n "com.shivavashi.prana.dev/com.shivavashi.prana.MainActivity"
```

> Debug builds use the application id **`com.shivavashi.prana.dev`** (the `.dev`
> suffix, per Section 10 of the plan). Release builds drop the suffix.

### 3.2 On an emulator (no device needed)

```powershell
$sdk = "$env:ANDROID_HOME"
$sm  = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
$am  = "$sdk\cmdline-tools\latest\bin\avdmanager.bat"
$adb = "$sdk\platform-tools\adb.exe"
$image = "system-images;android-35;google_apis;x86_64"

# 1. Install the emulator + a system image (first run ~4 GB)
("y`n" * 100) | & $sm --sdk_root="$sdk" "emulator" $image

# 2. Sanity-check the image downloaded fully (must contain system.img)
Test-Path "$sdk\system-images\android-35\google_apis\x86_64\system.img"

# 3. Create the AVD (once)
"no" | & $am create avd -n prana_pixel -k $image -d pixel_6 --force

# 4. Boot it (opens a window; omit -no-window to watch)
Start-Process "$sdk\emulator\emulator.exe" -ArgumentList "-avd","prana_pixel","-no-snapshot","-no-boot-anim","-gpu","auto"

# 5. Wait for boot, then install + launch
& $adb wait-for-device
do { Start-Sleep 3; $b = "$(& $adb shell getprop sys.boot_completed 2>$null)".Trim() } until ($b -eq "1")
& $adb install -r composeApp\build\outputs\apk\debug\composeApp-debug.apk
& $adb shell am start -n "com.shivavashi.prana.dev/com.shivavashi.prana.MainActivity"
```

### 3.3 In Android Studio

Open the project folder in **Android Studio** (it bundles its own JDK and the
AVD manager), let it sync Gradle, pick a device/emulator, and press **Run**.
Android Studio writes its own `local.properties`, so step 2.4 is optional there.

---

## 4. Verification checklist

```powershell
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb devices                                   # device/emulator listed
& $adb shell pidof com.shivavashi.prana.dev      # prints a PID when running
& $adb exec-out screencap -p > screen.png        # capture the screen
```

You should see **"Prana — Phase 0 — skeleton is alive."** centered on a themed
Material 3 surface.

---

## 5. Toolchain versions

| Tool | Version |
| --- | --- |
| JDK | 17 (Microsoft OpenJDK) |
| Gradle | 8.11.1 (via wrapper) |
| AGP | 8.7.3 |
| Kotlin | 2.1.0 |
| Compose Multiplatform | 1.7.3 |
| compileSdk / minSdk / targetSdk | 35 / 24 / 35 |
| Android system image | `android-35;google_apis;x86_64` |
| cmdline-tools | `11076708` |

All library/plugin versions are pinned in
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml).

---

## 6. Project layout (Phase 0)

- `composeApp/` — the Android application module. Shared UI in `commonMain`
  (`App.kt`), Android entry point in `androidMain` (`MainActivity.kt`). **Only
  wired module so far.**
- `core/*`, `feature/counter/`, `build-logic/`, `iosApp/` — placeholder
  directories matching Section 4 of the plan; their build scripts land in later
  phases.
- `docs/` — guides, plans and release notes; see [docs/README.md](../README.md).

---

## Troubleshooting

**`JAVA_HOME is not set` / `java` not found.**
Open a **new** terminal after setup, or set it in the current one:
`$env:JAVA_HOME = (Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory | ? Name -like "jdk-17*").FullName`.

**Gradle: `SDK location not found`.**
`local.properties` is missing or `ANDROID_HOME` isn't set. Redo step 2.4, or run
`setup.ps1` again.

**System image "contains no system images" / AVD creation fails.**
The download was truncated — `system.img` is absent. Delete and re-pull:
```powershell
Remove-Item "$env:ANDROID_HOME\system-images\android-35" -Recurse -Force
("y`n" * 100) | & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "system-images;android-35;google_apis;x86_64"
```
`setup.ps1 -WithEmulator` does this repair automatically.

**Emulator hangs at boot / `boot_completed` never becomes 1.**
Hardware acceleration isn't available. On Windows:
- Enable **Virtualization (VT-x / AMD-V)** in BIOS/UEFI.
- Enable the **Windows Hypervisor Platform** feature:
  `Enable-WindowsOptionalFeature -Online -FeatureName HypervisorPlatform` (admin), reboot.
- Verify with `& "$env:ANDROID_HOME\emulator\emulator.exe" -accel-check`.
As a fallback, use a physical device (§3.1), or add `-gpu swiftshader_indirect`
to the emulator launch.

**`adb` shows the device as `offline`.**
Give the emulator more time to boot, or `& $adb kill-server; & $adb start-server`.

**winget prompts about the `msstore` source / region.**
Accept it once; the `--accept-source-agreements` flag handles it non-interactively.

**Corporate proxy blocks downloads.**
Set `HTTP_PROXY`/`HTTPS_PROXY` before running, and configure Gradle proxy
settings in `%GRADLE_USER_HOME%\gradle.properties` if needed.
