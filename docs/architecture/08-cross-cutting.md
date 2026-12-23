---
title: 8. Cross-cutting concepts
last_updated: 2026-12-23
---

# 8. Cross-cutting concepts

[Docs](../README.md) › Architecture › Cross-cutting concepts

## Error handling

- `AppError` is the only error type that crosses layers. `Storage` is its only case, since the app has no network.
- Repository writes return `Outcome<T>` (`Success` / `Failure`); they never throw across a boundary.
- Every repository uses the database through `StorageAccess` in `:core:data`:
  - `catching` runs each write on the IO dispatcher, logs an exception and maps it to `AppError.Storage`. Writes take
    turns in the order they were asked for, and one that was asked for is finished even if its page is closed.
  - `observeList` and `observeOne` turn a query into a flow. A read that fails is logged and tried again after 1, 2, 3…
    and at most 30 seconds. Nothing is emitted meanwhile, because an empty list would look like lost data. `guarded`
    does the same for a flow made of several queries. The waiting is `retryLater` in `:core:common`, which the reminders
    and the widget use too.
- Settings are changed with a function, not a whole new value: `update { it.copy(sound = false) }`. It is applied
  to what is stored at that moment, so quick changes can't undo each other. `SettingsRepository` and
  `ShortcutsRepository` work this way.
- A saved name of a setting or status that this version doesn't know (`enumOrNull`) becomes a usual one, not a crash.
- `runAsync` runs the work of a broadcast. It logs a failure and always finishes the broadcast, after 8 seconds at most.
  Work that takes longer is cancelled. A database call can't be, so it may still end after the broadcast has finished.
- The app follows the saved reminders while the process lives (`keepInStep` on both platforms, built on `follow` in
  `:feature:reminder`). A failure is logged, and the next change is still followed.
- A flow that emits nothing while reads fail makes `first()` wait. Where that would hold up a save, the wait has a limit:
  the Reminders page gives up a change after 5 seconds and says that it couldn't save.
- ViewModels keep a failure in their state (`UiError` in `:feature:counter`, usually `hasError` elsewhere) and show a message: "Couldn't save — please try again." Pages show it with
  `MessageEffect` from `:core:designsystem`, which tells the ViewModel to clear it once it is gone.

## Dependency injection

Each module exposes a Koin module. `composeApp/.../di/AppModules.kt` lists them
(`commonModule`, `driverModule`, `databaseModule`, `dataModule`,
`domainModule`, and one for each feature, such as `counterModule`, `reminderModule` and `settingsModule`). Android starts Koin in `PranaApplication`; iOS
starts it in `MainViewController`. `AppModulesTest` verifies the graph resolves.

`VolumeKeys` isn't in Koin: only an activity gets key presses, so each `MainActivity` has its own and hands it to the
screens as `LocalVolumeKeys`.

## Presentation pattern

Each screen has an immutable `State` and, if the user can change something, a sealed `Intent`. The counter, list and group
pages have them in a `*Contract.kt`, the others next to their ViewModel.
The ViewModel exposes `StateFlow<State>` and one `onIntent(intent)` entry point. The
composable is stateless and receives `state` and `onIntent`.
A `when` over intents, dialogs or menu actions has no `else`, so the compiler points out a new one that nothing handles.
Where there are many, related intents share a sealed sub-interface that a collaborator handles. `PageIntent` is what the
list and a group's page have in common, and `PageChanges` handles it for both ViewModels. Of these, `CountChange` and
`GroupChange` go on to `CountActions` and `GroupActions`.

A ViewModel has one job and at most 8 constructor parameters, which Detekt checks. A page that does more has two of them:
the counter (`CounterViewModel`, `CountGroupsViewModel`) and silence (`SilenceViewModel`, `SilenceFormViewModel`). Its
host composable collects both states and hands them to the screen, and the two don't know each other.

State is collected with `collectAsStateWithLifecycle`, so a page of an app in the background isn't updated. ViewModels
stop their work too, 5 seconds after the page is gone (`:core:common`). Turning the phone is quicker, so it stops nothing.
There are two ways:

- `combine(stored, local) { … }.stateIn(viewModelScope, WhilePageIsOpen, …)`, the usual one. What isn't stored, such as an
  open dialog or an error, is in the `local` `MutableStateFlow`, so it outlasts the page.
- `_state.whilePageIsOpen(viewModelScope, updates)`, where the next state depends on the last one, as in
  `CounterViewModel` and `SettingsViewModel`. `updates` changes `_state`, and only runs while the page is open.

A ViewModel's `state.value` is only current while something collects it, so its own logic reads `state.value` only for
what the user does on the page. Work that must go on without a page, such as `SilenceKeeper` and its bell, runs in a
`LaunchedEffect` of `App` instead.

What the user typed survives the system closing the app. A form held by a ViewModel is saved in its `SavedStateHandle`,
which Koin supplies (`NewVowViewModel`, `SilenceFormViewModel`); one held by a dialog uses `rememberSaveable` (`GroupDialog`),
and the ViewModel saves that the dialog is open. Dialogs that ask little, such as Rename, aren't kept.

Pages are opened with `navigateOnce` from `:core:designsystem`, so a double tap doesn't open one twice.

The top bar's `BackButton` and the plain `ConfirmDialog` (a title, a text, one action and "Cancel") come from
`:core:designsystem`, with their own strings. A dialog with other content is built where it is used. `NumberField`,
`SectionHeader`, `Hint` and `SmallHint` come from there too.

Number fields clean what is typed with `typedDigits` or `typedDecimal` from `:core:model`, each with its own limit. Digits
of Hindi and other keyboards become 0 to 9, and a comma counts as a decimal point.

## Concurrency

`DispatcherProvider` supplies `main`, `io` and `default`. Tests replace it with a
test dispatcher. SQLDelight flows map on `io`.

`Clock` and `TimeZoneProvider` are injected too, so tests choose the moment and the place. `FakeClock` in
`:core:testing` stands still until the test moves it.

## Platform-specific code

`expect`/`actual` is used only where needed:

| Concern | Android | iOS |
| --- | --- | --- |
| SQL driver | `AndroidSqliteDriver` | `NativeSqliteDriver` |
| Dispatchers | `Dispatchers.IO` | `Dispatchers.IO` (native) |
| Click sound | `TapFeedback.android.kt` in `:core:designsystem` | `TapFeedback.ios.kt` |
| Vibration | `Haptics.android.kt` in `:core:designsystem` | `Haptics.ios.kt` |
| Keep screen on, reduced motion, sharing text | `DeviceControls.android.kt` in `:core:designsystem` | `DeviceControls.ios.kt` |
| Volume keys, system back | `DeviceControls.android.kt` in `:feature:counter` (`MainActivity` passes the keys on) | `DeviceControls.ios.kt` (no volume keys) |
| Reminders | `AndroidReminderController` in `:androidApp` (`AlarmManager`, receivers) | `IosReminderController` in `:feature:reminder` (`UNUserNotificationCenter` requests, 64 at most) |
| Asking for notifications | `NotificationPermission.android.kt` in `:core:designsystem` | `NotificationPermission.ios.kt` |
| Whether notifications are allowed | `canNotify` in `:androidApp` | `areNotificationsAllowed` in `NotificationPermission.ios.kt` |
| Sending a crash report | `SendReport.android.kt` in `:feature:crash` | `SendReport.ios.kt` (share sheet) |
| Email, store page, open link, language, share | `PlatformActions.android.kt` in `:feature:settings` | `PlatformActions.ios.kt` |
| Recording a crash | `CrashReports.android.kt` in `:feature:crash` (`UncaughtExceptionHandler`) | `CrashReports.ios.kt` (`setUnhandledExceptionHook`, Kotlin code only) |
| The widgets' buttons in a backup | `AndroidWidgetButtonsRepository` in `:feature:widget` | Nothing (`WidgetButtonsModule.ios.kt`): there are no widgets |
| Choosing a backup file | `BackupFilePicker.android.kt` in `:feature:backup` | `BackupFilePicker.ios.kt` |

## Logging and crash reporting

`AppLogger` is the logging interface. `StorageAccess`, `runAsync` and `keepInStep` log failures with it: the exception
only, never titles, notes or other user content. `commonModule` binds it to
`DefaultLogger`, which only prints. There is no analytics and no crash reporting vendor, which keeps the app fully offline.

`CrashReports` keeps the last crash's report on the phone, and only the user can send it: see
[the runtime view](06-runtime-view.md#reporting-a-crash).

## Security and privacy

- No internet permission; no accounts; data lives only in `prana.db`.
- Android permissions: `VIBRATE`; `POST_NOTIFICATIONS`, asked for only when a
  reminder is turned on or a silence started; `RECEIVE_BOOT_COMPLETED`, to set the reminders
  and the bell of a silence again after a restart; and `SCHEDULE_EXACT_ALARM`, for the bell of a silence and the reminders, which the
  user can allow in settings. The receivers are not exported and their pending intents are
  immutable.
- Group links and backup files are untrusted input. A link's group is added only after the user agrees.
- The `FileProvider` is not exported and serves only the `crash` cache folder, to the one app the user sends the report with.
- Reminders and the bell can show on the lock screen, so their text is generic.
- Release builds are minified and resource-shrunk with R8.
- Signing material and personal config are gitignored; gitleaks scans every PR.

## Configuration

See [configuration reference](../reference/configuration.md).
