---
title: Setup on Windows
last_updated: 2026-12-24
---

# Setup on Windows

[Docs](../README.md) › Setup on Windows

From a fresh **Windows 10/11** machine to a running app. On a Mac, see [setup on a Mac](setup-mac.md).

## 0. Prerequisites

You need only these three — the script installs everything else:

| Requirement | Check | If missing |
| --- | --- | --- |
| **winget** (App Installer) | `winget --version` | Install "App Installer" from the Microsoft Store |
| **git** | `git --version` | Script installs `Git.Git` via winget, or grab it from git-scm.com |
| **PowerShell 7** | `pwsh --version` | `winget install Microsoft.PowerShell`. Windows PowerShell 5.1 can't run the script |

Recommended:

- **~10 GB free disk** (JDK ~0.3 GB, SDK + build-tools ~1 GB, emulator + system image ~4 GB, Gradle caches ~1 GB).
- **Hardware virtualization enabled** in BIOS/UEFI — required for the emulator
  (see [Troubleshooting](#troubleshooting)). Not needed if you only build or use
  a physical device.

Clone the repo and enter it:

```powershell
git clone <your-repo-url> "Prana App"
cd "Prana App"
```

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

Open a **new** terminal afterwards, so it picks up `JAVA_HOME` and `ANDROID_HOME`. If this worked, you're done: the rest is
the manual equivalent and troubleshooting.

## 2. Manual setup (every step)

Run these from the repo root in PowerShell.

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
& $sm --sdk_root="$sdk" "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
```

Verify:

```powershell
& $sm --sdk_root="$sdk" --list_installed
```

You should see `platform-tools`, `platforms;android-37.2`, `build-tools;36.0.0`.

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

First run downloads the Gradle 9.9.4 distribution and all dependencies (several
minutes). Output APK:

```
androidApp\build\outputs\apk\debug\androidApp-debug.apk
```

## 3. Running the app

### 3.1 On a physical device

A phone gets the release build only:

```powershell
.\deployments\phone\phone.ps1 install
```

See [install-on-phone.md](install-on-phone.md) for connecting the phone.

> Debug builds use the application id **`com.shivavashi.prana.dev`** (the `.dev`
> suffix) and belong on the emulator. Release builds drop the suffix.

### 3.2 On an emulator (no device needed)

```powershell
$sdk = "$env:ANDROID_HOME"
$sm  = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
$am  = "$sdk\cmdline-tools\latest\bin\avdmanager.bat"
$adb = "$sdk\platform-tools\adb.exe"
$image = "system-images;android-37.2;google_apis;x86_64"

# 1. Install the emulator + a system image (first run ~4 GB)
("y`n" * 100) | & $sm --sdk_root="$sdk" "emulator" $image

# 2. Sanity-check the image downloaded fully (must contain system.img)
Test-Path "$sdk\system-images\android-37.2\google_apis\x86_64\system.img"

# 3. Create the AVD (once)
"no" | & $am create avd -n prana_pixel -k $image -d pixel_6 --force
#    Its default 800 MB of storage is too small to install the app on Android 17: make it 6 GB
$ini = "$HOME\.android\avd\prana_pixel.avd\config.ini"
(Get-Content $ini) -replace '^disk\.dataPartition\.size=.*', 'disk.dataPartition.size=6442450944' | Set-Content $ini
#    Older avdmanagers can't read "37.2" and write android-0, which makes the emulator crash
$avdIni = "$HOME\.android\avd\prana_pixel.ini"
[IO.File]::WriteAllText($avdIni, ([IO.File]::ReadAllText($avdIni) -replace '(?m)^target=[^\r\n]*', 'target=android-37.2'))

# 4. Boot it (opens a window; omit -no-window to watch)
Start-Process "$sdk\emulator\emulator.exe" -ArgumentList "-avd","prana_pixel","-no-snapshot","-no-boot-anim","-gpu","auto"

# 5. Wait for boot, then install + launch
$serial = "emulator-5554"   # from: & $adb devices. Never leave it out: a phone may be connected too
do { Start-Sleep 3; $b = "$(& $adb -s $serial shell getprop sys.boot_completed 2>$null)".Trim() } until ($b -eq "1")
& $adb -s $serial install -r androidApp\build\outputs\apk\debug\androidApp-debug.apk
& $adb -s $serial shell am start -n "com.shivavashi.prana.dev/com.shivavashi.prana.MainActivity"
```

### 3.3 In Android Studio

Open the project folder in **Android Studio** (it bundles its own JDK and the
AVD manager), let it sync Gradle, pick a device/emulator, and press **Run**.
Android Studio writes its own `local.properties`, so step 2.4 is optional there.

### 3.4 After a change

Build and install again. Name the emulator, so the debug app can't land on a connected phone:

```powershell
$env:ANDROID_SERIAL = "emulator-5554"; .\gradlew.bat :androidApp:installDebug
```

### 3.5 Start the emulator

Once `prana_pixel` exists (step 3.2), this starts it. Use the full path: the setup doesn't put `emulator` or `adb` on the PATH.

```powershell
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" -ArgumentList "-avd","prana_pixel"
```

Wait until this prints `1`. If a phone or another emulator is connected too, `& $adb devices` shows which serial is which:

```powershell
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb -s emulator-5554 shell getprop sys.boot_completed
```

If it is slow or stuck, close it and start it afresh by adding `"-no-snapshot-load"` to the arguments. The app's data stays.
The [smoke test](testing.md#emulator-smoke-test) always does that itself.

## 4. Verification checklist

```powershell
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb devices                                   # device/emulator listed
$serial = "emulator-5554"                        # the emulator from that list
& $adb -s $serial shell pidof com.shivavashi.prana.dev   # prints a PID when running
& $adb -s $serial exec-out screencap -p > screen.png     # capture the screen
```

You should see Home with its tiles. Tap **Japa**, create a count, tap it a few times, then
reopen the app: the count is still there.

## 5. Toolchain versions

| Tool | Version |
| --- | --- |
| JDK | 17 (Microsoft OpenJDK) |
| Gradle | 9.9.4 (via wrapper) |
| AGP | 9.5.3 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 |
| compileSdk / minSdk / targetSdk | 37.2 / 31 / 37 |
| Android system image | `android-37.2;google_apis;x86_64` |
| cmdline-tools | `11076708` |

All library/plugin versions are pinned in
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml).

Warnings fail the build (`allWarningsAsErrors`), and Gradle lists every deprecation. The ones left come from plugins and are
harmless on Gradle 9; update the plugin when a fix is released:

| Plugin | Deprecated call | Removed in | Fix |
| --- | --- | --- | --- |
| Kover 0.9.11 | `Configuration.setVisible` | Gradle 11 | [kotlinx-kover#838](https://github.com/Kotlin/kotlinx-kover/pull/838) |
| Kover 0.9.11 | `Task.getAnt` | Gradle 10 | [kotlinx-kover#842](https://github.com/Kotlin/kotlinx-kover/issues/842) |
| SQLDelight 2.4.1 | `Configuration.setVisible` | Gradle 11 | [sqldelight#6394](https://github.com/sqldelight/sqldelight/pull/6394) |

Don't move to Gradle 10 before Kover is updated. Detekt stays on a 2.0 alpha until 2.0 is stable, because 1.23.8 uses calls
that Gradle 10 and 11 remove. "Compiler errors found during analysis" in its output is Detekt missing generated code, not a build error.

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
Remove-Item "$env:ANDROID_HOME\system-images\android-37.2" -Recurse -Force
("y`n" * 100) | & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "system-images;android-37.2;google_apis;x86_64"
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

**Other problems**

| Symptom | Cause | Fix |
| --- | --- | --- |
| `verifyRoborazziAndroidHostTest` fails | UI changed | Check `*_compare.png`; re-record if intended |
| Detekt or ktlint fails | Style issue | `.\gradlew.bat ktlintFormat`, then fix Detekt findings in code |
| The emulator's own services keep crashing (`hasReadColorBufferDma` in the crash log) | An older `avdmanager` couldn't read "37.2" and wrote `target=android-0` | In `~/.android/avd/prana_pixel.ini` set `target=android-37.2`, then start the emulator again. The setup script does this too |
| "Couldn't save — please try again." | Storage write failed | Check free space; see the logs |

Logs: `adb -s emulator-5554 logcat | Select-String prana`. Database: Android Studio → App Inspection → Database Inspector (`prana.db`),
debug build only. Problems with a phone are in [install on your phone](install-on-phone.md#troubleshooting).
