---
title: Troubleshooting
last_updated: 2026-12-23
---

# Troubleshooting

[Docs](../README.md) › Guides › Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `SDK location not found` | No `local.properties` | Run the setup script, or write `sdk.dir=…` |
| Build uses wrong Java | JDK other than 17 on `PATH` | Set `JAVA_HOME` to JDK 17 |
| `verifyRoborazziAndroidHostTest` fails | UI changed | Check `*_compare.png`; re-record if intended |
| Detekt or ktlint fails | Style issue | `.\gradlew.bat ktlintFormat`, then fix Detekt findings in code |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Installed app signed with another key | Uninstall the old app first (this deletes its data) |
| The emulator's own services keep crashing (`hasReadColorBufferDma` in the crash log) | An older `avdmanager` couldn't read "37.2" and wrote `target=android-0` | In `~/.android/avd/prana_pixel.ini` set `target=android-37.2`, then start the emulator again. The setup script does this too |
| Phone not listed by `adb devices` | USB debugging off or not authorized | Enable it and accept the prompt; see [install-on-phone.md](../setup/install-on-phone.md) |
| Wi-Fi install fails | Pair port/code changed | Update `secrets.json` from Wireless debugging |
| iOS app won't open after a week | Free profile expired | Run again from Xcode; see [install-on-iphone.md](../setup/install-on-iphone.md) |
| Xcode: no signing team | `Signing.local.xcconfig` missing | Create it with `DEVELOPMENT_TEAM = <team ID>` |
| "Couldn't save — please try again." | Storage write failed | Check free space; see logs below |

## Debugging

- Android logs: `adb logcat | Select-String prana`
- Inspect the database: Android Studio → App Inspection → Database Inspector (`prana.db`), debug build only.
- More setup issues: the troubleshooting section of [setup/setup.md](../setup/setup.md#troubleshooting).
