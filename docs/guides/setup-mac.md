---
title: Setup on a Mac, and install on an iPhone
last_updated: 2026-12-23
---

# Setup on a Mac, and install on an iPhone

[Docs](../README.md) › Setup on a Mac, and install on an iPhone

Step-by-step setup for a **Mac with Apple Silicon** (M1 / M2 / M3 / M4), from
nothing installed to building and running Prana on the **iOS Simulator** and on
a **physical iPhone**.

> **TL;DR**: install Xcode from the App Store (no CLI shortcut), then in the repo root run:
> ```zsh
> ./deployments/setup/setup.sh
> ```
> Then open a **new** terminal (so the env vars take effect). Everything below
> is what that script does, spelled out, plus troubleshooting.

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

## 4. Build the project

From the repo root:

```zsh
./gradlew :androidApp:assembleDebug
```

This downloads the Gradle distribution and all dependencies on first run
(several minutes). A successful build confirms the JDK, Kotlin, and Compose
Multiplatform toolchain are working.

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

## 6. Install on your iPhone

Put the app on your own iPhone straight from this project, using a **free Apple ID**. No App Store, no TestFlight, no paid developer account. About 15 minutes the first time, about 1 minute after that.

> **The catch with a free Apple ID:** the app stops opening after **7 days**. Plug the iPhone in and press Run in Xcode again to refresh it. Your counts are kept. A free Apple ID can also have at most **3 of your own apps** on a device at once.

### What you need

- ✅ A Mac with this project already building.
- ✅ An iPhone (or iPad) on **iOS 16 or newer**, and a cable to connect it to the Mac.
- ✅ An Apple ID (the one you use for the App Store is fine).

### Step 1 — Add your Apple ID to Xcode (one time)

1. Open the project: `open iosApp/iosApp.xcodeproj`
2. In the menu bar: **Xcode → Settings… → Accounts**.
3. Click **+** at the bottom left → **Apple ID** → sign in.
4. Close the Settings window.

### Step 2 — Set signing to your Personal Team (one time)

1. In the left sidebar, click the blue **iosApp** project icon at the top.
2. Under **Targets**, pick **iosApp**, then open the **Signing & Capabilities** tab.
3. Leave **Automatically manage signing** ticked.
4. Set **Team** to **Your Name (Personal Team)**.

If Xcode says the bundle identifier **com.shivavashi.prana** "is not available", someone else's Apple ID has it. Change **Bundle Identifier** to something unique, such as `com.shivavashi.prana.yourname`.

#### Keep your team ID out of git

Picking a Team makes Xcode write your team ID (e.g. `DEVELOPMENT_TEAM = AB12CD34EF`) into `iosApp/iosApp.xcodeproj/project.pbxproj`. Move it to a local file instead, so it's never committed:

1. Create `iosApp/Signing.local.xcconfig` (gitignored) with one line: `DEVELOPMENT_TEAM = AB12CD34EF`, using your own ID.
2. Undo Xcode's change to the project file: `git checkout -- iosApp/iosApp.xcodeproj/project.pbxproj`

The committed `iosApp/Signing.xcconfig` reads the local file, so Xcode keeps signing with your team.

### Step 3 — Connect the iPhone and turn on Developer Mode (one time)

1. Unlock the iPhone and plug it into the Mac. Tap **Trust** on the iPhone if asked, and enter its passcode.
2. In Xcode's device menu at the top (next to the **iosApp** scheme), pick your iPhone. Xcode may spend a few minutes "preparing" it the first time.
3. On the iPhone: **Settings → Privacy & Security → Developer Mode** → turn it **on**. The iPhone restarts. After it restarts, tap **Turn On** and enter your passcode.
   - Developer Mode only appears in Settings after the iPhone has been connected to Xcode once.

### Step 4 — Run

1. In Xcode, press **⌘R** (or the ▶ button).
2. The first build takes a few minutes: Gradle compiles the shared Kotlin code before Xcode builds the app.
3. Xcode installs the app. The first time, it can't open it yet; you'll see *"Untrusted Developer"*.

### Step 5 — Trust yourself as a developer (one time)

1. On the iPhone: **Settings → General → VPN & Device Management**.
2. Under **Developer App**, tap your Apple ID → **Trust "Apple Development: …"** → **Trust**.
3. Open **Prana** from the home screen, or press **⌘R** in Xcode again.

### Every 7 days

When Prana stops opening (it shows "no longer available"), refresh it:

1. Plug the iPhone into the Mac and open `iosApp/iosApp.xcodeproj`.
2. Pick the iPhone in the device menu and press **⌘R**.

Your counts and groups stay. Only the signature is renewed.

### iPhone troubleshooting

**"Could not launch iosApp" / "Untrusted Developer"**
Do Step 5.

**"No Account for Team" or "Signing requires a development team"**
Do Steps 1 and 2.

**"Failed to register bundle identifier"**
Change the Bundle Identifier as described in Step 2.

**"Maximum number of apps for free development profiles"**
A free Apple ID allows 3 of your own apps per device. Delete one you built earlier from the iPhone, then run again.

**The iPhone isn't in Xcode's device menu**
Unlock it, re-plug the cable and tap **Trust**. In Xcode: **Window → Devices and Simulators** shows whether the Mac sees it.

**Build fails in "Compile Kotlin Framework"**
Run `./deployments/setup/setup.sh` again; it checks the JDK and Android SDK the Kotlin build needs. The full Gradle error is in Xcode's **Report navigator** (⌘9), under the latest build.

**Group links (`prana://group?...`) don't open the app**
Install the app first. Links open Prana only once it's on the phone.

## 7. Toolchain versions

All versions are pinned in [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml). Tested with Xcode 27.2.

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
