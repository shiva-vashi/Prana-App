---
title: Getting started
last_updated: 2026-12-23
---

# Getting started

[Docs](../README.md) › Guides › Getting started

This tutorial takes you from a fresh clone to Prana running on an emulator or phone.

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | 17 | Required by AGP 9.5; installed by the setup script |
| Android SDK | Platform 37.2, build-tools 36 | Installed by the setup script |
| PowerShell | 7+ | For the Windows setup script |
| Xcode | Current | Only for iOS, on a Mac |

## 1. Run the setup script

Windows, from the repo root:

```powershell
pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1 -WithEmulator
```

macOS: `./deployments/setup/setup.sh --with-emulator`. The script installs the toolchain,
writes `local.properties`, builds the debug APK and, with the emulator option, boots
an emulator and launches the app. There is no script for Linux.

Every manual step is in [setup/setup.md](../setup/setup.md) (Windows) and
[setup/macos-setup.md](../setup/macos-setup.md) (macOS).

## 2. Build and install yourself

On the emulator. Name it, so the debug app can't land on a connected phone:

```powershell
$env:ANDROID_SERIAL = "emulator-5554"; .\gradlew.bat :androidApp:installDebug
```

The debug app installs as **prana-debug** with package `com.shivavashi.prana.dev`. The release app is called **Prana**.

## 3. Verify

1. The app opens on Home. Tap Japa.
2. Create a count, open it, tap a few times.
3. Go back and reopen the app: the count is still there.
4. Run the checks: `.\gradlew.bat testAndroidHostTest :androidApp:testDebugUnitTest detekt ktlintCheck` passes.

## Next steps

- Your own phone: [install-on-phone.md](../setup/install-on-phone.md)
- iPhone: [macos-setup.md](../setup/macos-setup.md), then [install-on-iphone.md](../setup/install-on-iphone.md)
- Day-to-day work: [development guide](development.md)
- Problems: [troubleshooting](troubleshooting.md)
