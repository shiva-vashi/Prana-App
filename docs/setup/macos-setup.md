# Prana App — macOS Setup Guide

Step-by-step setup for a **Mac with Apple Silicon** (M1 / M2 / M3 / M4), from
nothing installed to building and running Prana on the **iOS Simulator** and on
a **physical iPhone**.

This guide complements [setup.md](setup.md) (Windows / Android).

> **TL;DR**: install Xcode from the App Store (no CLI shortcut), then in the repo root run:
> ```zsh
> ./deployments/setup/setup.sh
> ```
> Then open a **new** terminal (so the env vars take effect). Everything below
> is what that script does, spelled out, plus troubleshooting.

---

## Automated setup (recommended)

[`deployments/setup/setup.sh`](../../deployments/setup/setup.sh) is the macOS
twin of `setup.ps1`. It installs JDK 17 and the Android SDK, writes
`local.properties`, persists `JAVA_HOME` / `ANDROID_HOME` to `~/.zprofile`,
checks Xcode (selects it, accepts the license, downloads an iOS simulator
runtime if none), and builds the debug APK.

| Flag | Effect |
|---|---|
| `--skip-build` | Install the toolchain but don't run Gradle |
| `--with-emulator` | Also install the Android emulator + system image, create an AVD, boot, install, launch |
| `--skip-ios` | Don't check or configure Xcode |
| `--sdk-root <path>` | Use a custom Android SDK location (default `~/Library/Android/sdk`) |

It is **idempotent**, so re-running skips anything already installed. If Xcode is
missing it says so and sets up everything else; install Xcode and re-run. The
Xcode steps may ask for your Mac password (`sudo`).

The sections below are the manual equivalent.

---

## 0. Prerequisites

| Requirement | Check | If missing |
|---|---|---|
| **macOS 14+** (Sonoma or later) | `sw_vers` | Update through System Settings → Software Update |
| **Homebrew** | `brew --version` | `/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"` |
| **git** | `git --version` | Comes with the Xcode Command Line Tools |
| **~25 GB free disk** | — | Xcode ~13 GB, simulators ~5 GB, JDK + Gradle caches ~2 GB |

Clone the repo:

```zsh
git clone <your-repo-url> "Prana-App"
cd "Prana-App"
```

---

## 1. Install Xcode

Xcode is required for the iOS simulator, device signing, and the Apple
toolchain. The Command Line Tools alone are **not** enough.

1. Open the **App Store**, search for **Xcode**, and install it (~13 GB).
2. After installation, open Xcode once and accept the license agreement.
3. Point `xcode-select` at the full Xcode:

```zsh
sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
```

4. Verify:

```zsh
xcodebuild -version          # should print the Xcode version and its build
xcrun simctl list devices     # should list available simulators
```

### Install an iOS Simulator runtime

Xcode may not ship with a simulator runtime. Install one:

```zsh
xcodebuild -downloadPlatform iOS
```

Or in Xcode: **Settings → Platforms → +** → pick the iOS version you want.

---

## 2. Install JDK 17

Gradle and Kotlin Multiplatform need a JDK. The project targets JDK 17.

```zsh
brew install openjdk@17
```

Link it so macOS can find it:

```zsh
sudo ln -sfn "$(brew --prefix openjdk@17)/libexec/openjdk.jdk" \
  /Library/Java/JavaVirtualMachines/openjdk-17.jdk
```

Set `JAVA_HOME` for the current shell and persist it:

```zsh
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
echo 'export JAVA_HOME=$(/usr/libexec/java_home -v 17)' >> ~/.zprofile
```

Verify:

```zsh
java -version   # openjdk 17.x.x
```

---

## 3. Android SDK (required, even for iOS-only work)

Every shared module applies the Android plugin, so Gradle needs the Android SDK
to configure the project even when you only build the iOS target.

```zsh
brew install --cask android-commandlinetools
```

Set `ANDROID_HOME`:

```zsh
export ANDROID_HOME="$HOME/Library/Android/sdk"
echo 'export ANDROID_HOME="$HOME/Library/Android/sdk"' >> ~/.zprofile
```

Then accept licenses and install the platform there. Without `--sdk_root`, Homebrew's `sdkmanager` installs into its own folder:

```zsh
sdkmanager --sdk_root="$ANDROID_HOME" --licenses
sdkmanager --sdk_root="$ANDROID_HOME" "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
```

Write `local.properties` in the repo root:

```zsh
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
```

---

## 4. Build the project

From the repo root:

```zsh
./gradlew :androidApp:assembleDebug
```

This downloads the Gradle distribution and all dependencies on first run
(several minutes). A successful build confirms the JDK, Kotlin, and Compose
Multiplatform toolchain are working.

---

## 5. Run on the iOS Simulator

1. Open the Xcode project:

```zsh
open iosApp/iosApp.xcodeproj
```

2. In Xcode, pick an iPhone simulator from the device selector.
3. Press **⌘R** (Run).

Xcode's **Compile Kotlin Framework** build phase runs
[`iosApp/build-kotlin-framework.sh`](../../iosApp/build-kotlin-framework.sh),
which finds JDK 17 (Xcode doesn't read `~/.zprofile`) and runs
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`. Xcode then compiles
the Swift host app and launches it.

### From the command line

```zsh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -destination 'platform=iOS Simulator,name=<a simulator from xcrun simctl list devices>' \
  -derivedDataPath iosApp/build build
```

The app lands in `iosApp/build/Build/Products/Debug-iphonesimulator/iosApp.app`.
To compile only the shared Kotlin code for iOS:
`./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64`.

---

## 6. Install on a physical iPhone (free Apple ID)

No paid Apple Developer account needed. See
[install-on-iphone.md](install-on-iphone.md) for detailed steps. Summary:

1. In Xcode → **Settings → Accounts**, add your Apple ID.
2. Set the signing team to **Personal Team** in the project's Signing &
   Capabilities.
3. Connect your iPhone via USB, enable **Developer Mode** on it
   (Settings → Privacy & Security → Developer Mode).
4. Run from Xcode (⌘R).
5. On the iPhone: **Settings → General → VPN & Device Management** → trust the
   developer certificate.

**Free signing limits:** the app expires after **7 days**. Re-run from Xcode to
refresh. A free account allows up to 3 of your own apps on a device.

---

## 7. Toolchain versions

| Tool | Version | Install method |
|---|---|---|
| Xcode | latest from the App Store (tested with 27.2) | App Store |
| JDK | 17 (Homebrew OpenJDK) | `brew install openjdk@17` |
| Gradle | 9.9.4 (via wrapper) | committed in repo |
| Kotlin | 2.5.0 | pinned in `libs.versions.toml` |
| Compose Multiplatform | 1.13.0 | pinned in `libs.versions.toml` |
| SQLDelight | 2.4.1 | pinned in `libs.versions.toml` |
| Koin | 4.2.2 | pinned in `libs.versions.toml` |

All library/plugin versions are pinned in
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml).

---

## Troubleshooting

**`xcodebuild` says "requires Xcode, but active developer directory is Command Line Tools"**
Run `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer` and retry.

**`JAVA_HOME is not set` / `java: not found`**
Open a new terminal (so `~/.zprofile` is sourced), or run
`export JAVA_HOME=$(/usr/libexec/java_home -v 17)` in the current one.

**Gradle: `SDK location not found`**
Create `local.properties` with `sdk.dir` pointing to your Android SDK, or
re-run `./deployments/setup/setup.sh`.

**Xcode: "Unable to boot device in current state"**
Delete the broken simulator and re-create it:
`xcrun simctl delete <device-id>` then pick a new simulator in Xcode.

**Xcode: signing error / "No signing certificate"**
Make sure you selected **Personal Team** (not "None") and that the bundle ID
(`com.shivavashi.prana`) hasn't been used by three other apps on this free
account.

**iOS build: "No such module 'ComposeApp'"**
The **Compile Kotlin Framework** build phase failed or didn't run. Its Gradle
error is in Xcode's Report navigator (⌘9). Clean the build folder (⇧⌘K) and
rebuild.

**iOS link error: `Undefined symbols … _sqlite3_…`**
The app target's **Other Linker Flags** must include `-lsqlite3` (SQLDelight's
native driver uses the system SQLite). It's set in the committed project.

**Simulator doesn't appear / "No runtimes installed"**
Install a simulator runtime: `xcodebuild -downloadPlatform iOS`, or in
Xcode → Settings → Platforms → **+**.
