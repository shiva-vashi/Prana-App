---
title: 8. Cross-cutting concepts
last_updated: 2026-12-22
---

# 8. Cross-cutting concepts

[Docs](../README.md) › Architecture › Cross-cutting concepts

## Error handling

- `AppError` (`Storage`, `Network`, `Validation`, `Unknown`) is the only error type that crosses layers.
- Repository writes return `Outcome<T>` (`Success` / `Failure`); they never throw across a boundary.
- `storageCatching` runs each write on the IO dispatcher and maps any exception to `AppError.Storage`.
- ViewModels map `AppError` to `UiError` and show a message: "Couldn't save — please try again." or "Something went wrong."

## Dependency injection

Each module exposes a Koin module. `composeApp/.../di/AppModules.kt` lists them
(`commonModule`, `analyticsModule`, `driverModule`, `databaseModule`, `dataModule`,
`domainModule`, `counterModule`). Android starts Koin in `PranaApplication`; iOS
starts it in `MainViewController`. `AppModulesTest` verifies the graph resolves.

## Presentation pattern

Each screen has a `*Contract.kt` with an immutable `State` and a sealed `Intent`.
The ViewModel exposes `StateFlow<State>` and one `onIntent(intent)` entry point. The
composable is stateless and receives `state` and `onIntent`.

## Concurrency

`DispatcherProvider` supplies `main`, `io` and `default`. Tests replace it with a
test dispatcher. SQLDelight flows map on `io`.

## Platform-specific code

`expect`/`actual` is used only where needed:

| Concern | Android | iOS |
| --- | --- | --- |
| SQL driver | `AndroidSqliteDriver` | `NativeSqliteDriver` |
| Dispatchers | `Dispatchers.IO` | `Dispatchers.IO` (native) |
| Click sound | `Feedback.android.kt` | `Feedback.ios.kt` |
| Vibration | `Haptics.android.kt` in `:core:designsystem` | `Haptics.ios.kt` |
| Keep screen on, reduced motion, sharing text | `DeviceControls.android.kt` in `:core:designsystem` | `DeviceControls.ios.kt` |
| Volume keys, system back | `DeviceControls.android.kt` in `:feature:counter` (`MainActivity` passes the keys on) | `DeviceControls.ios.kt` (no volume keys) |
| Daily reminder | `AndroidReminderController` in `:androidApp` (`AlarmManager`, receivers) | `IosReminderController` (repeating `UNUserNotificationCenter` request) |
| Notification permission | `NotificationPermission.android.kt` | `NotificationPermission.ios.kt` |
| Email, rate, open link | `PlatformActions.android.kt` | `PlatformActions.ios.kt` |

## Logging, analytics and crash reporting

`AppLogger` is the logging interface. `AnalyticsTracker` and `CrashReporter` are
vendor-neutral and wired to no-op implementations, which keeps the app fully
offline. `CrashReportingLogger` is ready to forward error logs if a vendor is ever
added, which would need a privacy policy change first.

## Security and privacy

- No internet permission; no accounts; data lives only in `prana.db`.
- Android permissions: `VIBRATE`; `POST_NOTIFICATIONS`, asked for only when the daily
  reminder is turned on; and `RECEIVE_BOOT_COMPLETED`, to set the reminder again after a
  restart. No exact-alarm permission. The reminder's receivers are not exported and its
  pending intents are immutable.
- The reminder can show on the lock screen, so its text is generic.
- Release builds are minified and resource-shrunk with R8.
- Signing material and personal config are gitignored; gitleaks scans every PR.

## Configuration

See [configuration reference](../reference/configuration.md).
