# Prana on iPhone (personal install)

> **History.** The plan as it was written, kept because other pages link to it. The app runs on the iPhone since then:
> [Building blocks](../architecture/05-building-blocks.md) says how it is now,
> [Install on your iPhone](../setup/install-on-iphone.md) how to put it there, and
> [Risks](../architecture/11-risks.md#known-issues) what is still open.

Status: **Running on the iPhone.** Steps 1–5, 7 and 8 are done: Prana is installed and opens on the owner's iPhone 14 Pro Max. Step 6 wasn't run in the simulator; check it on the phone instead (counter, groups, insights, data after a restart, Share, opening a `prana://group?...` link). iOS only builds on macOS.

Known gaps:
- The status bar icons follow the phone's light/dark setting, not Prana's in-app theme (`App`'s `onDarkThemeChange` isn't used on iOS yet).
- On macOS, `verifyRoborazziDebug` fails on 5 screenshots because of tiny anti-aliasing differences, even without the iOS changes. The baselines match on Linux, where CI runs.

## Goal

Run Prana on the owner's own iPhone, installed from Xcode with a **free Apple ID** (Personal Team).

- No App Store, no TestFlight, no $99 Apple Developer Program.
- Android must keep working exactly as it does now.

**Free signing limits:**
- The app stops opening after **7 days**. Re-run it from Xcode to refresh it; counts are kept.
- A free account allows 3 apps per device.

## What exists today

- The app is Kotlin Multiplatform with Compose Multiplatform, but **only `androidTarget` is enabled**.
  - Targets are set in `build-logic/convention/src/main/kotlin`: `KmpLibraryConventionPlugin`, `KmpFeatureConventionPlugin` and `AndroidApplicationConventionPlugin`.
- `iosApp/` is empty (only `.gitkeep`).
- Most code is in `commonMain`. These platform pieces need an iOS version:

| `expect` (commonMain) | Android `actual` | iOS `actual` to write |
|---|---|---|
| `core/common` `platformIoDispatcher` | `DispatcherProvider.android.kt` | `Dispatchers.IO` |
| `core/database` `driverModule` | `DatabaseModule.android.kt` (AndroidSqliteDriver) | `NativeSqliteDriver(PranaDatabase.Schema, "prana.db")` (sqldelight `native-driver`) |
| `core/designsystem` `rememberClickSound` | `TapFeedback.android.kt` | `AudioServicesPlaySystemSound(1104)` (keyboard click) |
| `core/designsystem` `rememberHaptics` | `Haptics.android.kt` | `UIImpactFeedbackGenerator` |
| `core/designsystem` `rememberShareText` | `DeviceControls.android.kt` | `UIActivityViewController` from the key window's root view controller |
| `composeApp` `rememberPlatformActions` | `PlatformActions.android.kt` | open URLs with `UIApplication.sharedApplication.openURL`; share with the same share sheet |

These Android-only app pieces also need an iOS equivalent:

- `PranaApplication.kt` (Koin start) → a `MainViewController()` in `composeApp/src/iosMain` that starts Koin once and returns `ComposeUIViewController { App() }`.
- `MainActivity.kt` (group links `prana://group?...`) → register the `prana` URL scheme in the Xcode `Info.plist`.
  - Forward the URL to `IncomingGroupLinks` from SwiftUI's `.onOpenURL`, through a small Kotlin function exposed to Swift.

## Steps

1. **Targets.** Add `iosArm64()` and `iosSimulatorArm64()` to the KMP convention plugins.
   - In `composeApp`, declare a static framework named `ComposeApp`.
   - Add the sqldelight `native-driver` to `core/database` `iosMain`.
   - Check every dependency supports iOS: Koin, navigation-compose (JetBrains), lifecycle-viewmodel (JetBrains) and kotlinx-datetime.
   - Android-only libraries stay in `androidMain`.
2. **actuals.** Write the iOS `actual`s from the table above.
3. **Entry point.** Add `MainViewController.kt` and a Kotlin helper that Swift calls to pass in an opened link.
4. **Xcode project** in `iosApp/`: a SwiftUI app that hosts `MainViewController()`.
   - Add a build phase that runs `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`.
   - Bundle id `com.shivavashi.prana`, display name **Prana**.
   - Supported on iPhone and iPad.
   - Add the `prana` URL scheme and an app icon taken from the Android launcher icon.
5. **Quality.** `QualityConventionPlugin` already lists `src/iosMain/kotlin`. Make sure detekt and ktlint pass, and the Android tests still pass.
6. **Run in the simulator.** Check:
   - the counter, groups, the group page and insights all work;
   - data survives a restart;
   - Share works.
7. **Install on the iPhone.**
   - In Xcode, go to Settings → Accounts, add your Apple ID, and set Signing to *Personal Team*.
   - Plug in the iPhone and turn on Developer Mode on it.
   - Run from Xcode.
   - On the iPhone, trust the developer under Settings → General → VPN & Device Management.
8. **Docs.** Add `docs/setup/install-on-iphone.md` with step 7 and the 7-day refresh, and link it from `docs/README.md`.

## Done when

- Prana runs on the iPhone and keeps counts between launches.
- Tapping a group link (`prana://group?...`) opens the app and imports the group.
- `./gradlew ktlintCheck detekt test` still passes, and the Android build is unchanged.

## Not in scope

App Store, TestFlight, iCloud sync, widgets.
