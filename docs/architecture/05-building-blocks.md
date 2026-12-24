---
title: 5. Building blocks
last_updated: 2026-12-23
---

# 5. Building blocks

[Docs](../README.md) › Architecture › Building blocks

## Containers (C4 level 2)

```mermaid
C4Container
    title Container Diagram - Prana

    Person(user, "Practitioner")

    Container_Boundary(app, "Prana") {
        Container(android, "Android shell", "Kotlin, Activity", "MainActivity, PranaApplication starts Koin")
        Container(ios, "iOS shell", "Swift, SwiftUI", "PranaApp.swift hosts MainViewController")
        Container(shared, "Shared app", "Kotlin Multiplatform, Compose", "Navigation, screens, logic")
        ContainerDb(db, "prana.db", "SQLite via SQLDelight", "Counts, groups, daily totals, settings")
    }

    Rel(user, android, "Uses")
    Rel(user, ios, "Uses")
    Rel(android, shared, "Hosts App()")
    Rel(ios, shared, "Hosts App() via ComposeUIViewController")
    Rel(shared, db, "Reads/writes", "SQL")
```

## Module graph

```mermaid
flowchart TD
    android[":androidApp"] --> app
    app[":composeApp"] --> counter[":feature:counter"]
    app --> reminder[":feature:reminder"]
    app --> crash[":feature:crash"]
    app --> widget[":feature:widget"]
    app --> shortcuts[":feature:shortcuts"]
    app --> settings[":feature:settings"]
    app --> backup[":feature:backup"]
    app --> breath[":feature:breath"]
    app --> sankalpa[":feature:sankalpa"]
    app --> lotus[":feature:lotus"]
    app --> silence[":feature:silence"]
    app --> domain
    app --> designsystem
    android --> counter
    android --> crash
    android --> reminder
    android --> silence
    android --> widget
    android --> shortcuts
    android --> designsystem
    android --> domain
    reminder --> domain
    reminder --> designsystem
    settings --> domain
    settings --> designsystem
    backup --> domain
    backup --> designsystem
    silence --> domain
    silence --> designsystem
    lotus --> domain
    lotus --> designsystem
    sankalpa --> domain
    sankalpa --> designsystem
    breath --> domain
    breath --> designsystem
    app --> data[":core:data"]
    app --> database[":core:database"]
    counter --> domain[":core:domain"]
    counter --> designsystem[":core:designsystem"]
    data --> domain
    data --> database
    database --> common
    domain --> model[":core:model"]
    domain --> common[":core:common"]
    crash --> common
    crash --> designsystem
    widget --> domain
    widget --> designsystem
    shortcuts --> domain
    shortcuts --> designsystem
    testing[":core:testing"] -. fakes .-> domain
```

`:core:domain` brings `:core:model` and `:core:common` with it, so arrows to those from its users are left out.

Features depend on `:core:domain` interfaces, never on `:core:data`. Only the app
module sees the implementations and wires them through Koin.

Features don't depend on each other either. Where one leads to another, or shows a piece of another, the app
module passes it in: `AppNavHost` gives `settingsSection` the way to the Reminders and backup pages, and
`GlobalSettingsFields` from `:feature:counter`, so the Settings page and the ⚙ dialog on the Japa page show the same fields.

## Modules

| Module | Plugin | Responsibility |
| --- | --- | --- |
| `:androidApp` | `prana.android.application` | Android app shell: `MainActivity`, `PranaApplication`, manifest, resources, signing, build types; the reminders' alarms, receivers and notifications (`reminder/`: `AndroidReminderController`, `ReminderReceivers`, `androidReminderModule`), and the alarm of a silence's bell (`silence/`: `AndroidSilenceAlarm`, `SilenceAlarmReceiver`, `androidSilenceModule`) |
| `:composeApp` | `prana.kmp.app` | Shared app library: iOS entry point and framework, `AppNavHost`, Koin graph (`appModules`), and the Home page (`home/HomeScreen`, one `HomeTile` per section, with today's practice from `HomeViewModel`) |
| `:feature:counter` | `prana.kmp.feature` | Count list, counter, groups, group and count insights; ViewModels, dialogs, share, and the fields of the app-wide settings (`GlobalSettingsFields`) |
| `:feature:reminder` | `prana.kmp.feature` | Reminders page: `ReminderScreen`, `ReminderCard`, `PurposeChoice`, `RepeatChoice`, `ReminderViewModel`, the `ReminderController` interface with its iOS implementation, `reminderSection` and `reminderModule` |
| `:feature:settings` | `prana.kmp.feature` | The pages about the app: More, Settings, About, Privacy and Licences (`MoreScreens`, `SettingsScreen`, `SettingsViewModel`), `AppInfo`, `PlatformActions` (`expect`/`actual`), `settingsSection` and `settingsModule` |
| `:feature:backup` | `prana.kmp.feature` | Back up and restore: `BackupScreen`, `BackupViewModel`, `BackupFilePicker` (`expect`/`actual`), `backupSection` and `backupModule`. The file format and the restore are in `:core:data` |
| `:feature:breath` | `prana.kmp.feature` | Breath and Om timer: `BreathPattern` and `BreathRhythm` (pure timing), `BreathViewModel`, `BreathScreen`, `OmGuide` (the A-U-M bar and the ॐ), `breathSection` and `breathModule` |
| `:feature:sankalpa` | `prana.kmp.feature` | Vows: `SankalpaScreen`, `NewVowScreen`, their ViewModels, `sankalpaSection` and `sankalpaModule` |
| `:feature:silence` | `prana.kmp.feature` | Timed silence: `SilenceScreen` (length, countdown, bell, form), `SilenceInsightsScreen` with `SilenceChart`, `SilenceViewModel` (from the length to the bell), `SilenceFormViewModel` (the form that closes a sitting), `SilenceInsightsViewModel`, `SilenceKeeper` (rings the bell while the app is open), and the `SilenceAlarm` interface with its iOS implementation |
| `:feature:lotus` | `prana.kmp.feature` | The lotus pond: `PondScreen` with `PondPanel` below it (beside it when wide), and `SummaryScreen`, the Canvas drawing in `PondDrawing`, `LotusDrawing`, `KoiDrawing`, `PondBottom` and `DiyaDrawing`, `PondPictures` (the photos in `composeResources/drawable`, in several sizes; they were made with Gemini's image generator, and `tools/pond_bottom_original.jpeg` is the original of the pond's bottom, which is not in the app), `PondMotion`, `Koi` and `Ripples` (what moves while nothing grows), `PondFrame` (what is where during the animation), `PondPlaces` (where every flower floats), `Litter` (lotus leaves, fallen leaves and twigs between them; `tools/pond_litter.py` made the pictures, and those of the light on the bottom), `Weed` (the water grass and bushes that koi hide under), `PondMap` (the pond's size and zoom), `LotusViewModel`, `lotusSection` and `lotusModule` |
| `:feature:shortcuts` | `prana.kmp.feature` | The shortcuts on Home (`HomeShortcuts`) and the page to choose them (`EditShortcutsScreen`), `ChosenShortcuts` (the same ones for the widget), `ShortcutsViewModel`, `shortcutsSection` and `shortcutsModule`. It knows no other feature: each binds a `ShortcutSource` (`:core:designsystem`) |
| `:core:model` | `prana.kmp.library` | Pure data: `Count`, `CountChange`, `CountSettings`, `CountGroup`, `GroupInput`, `GroupProgress`, `CounterSettings`, `GroupShare`, `Vow` and `vowProgress`, `LotusGrowth` and `PondSection`, `Reminder`, `SilenceSession`, `BreathChoices`, `ShortcutTarget`, `BackupData` |
| `:core:domain` | `prana.kmp.library` | Repository interfaces and use cases |
| `:core:data` | `prana.kmp.library` | `CountsRepositoryImpl`, `SettingsRepositoryImpl`, `GroupsRepositoryImpl`, `VowsRepositoryImpl`, `LotusRepositoryImpl`, `BreathRepositoryImpl`, `SilenceRepositoryImpl`, `ShortcutsRepositoryImpl`, `ReminderRepositoryImpl`, `BackupRepositoryImpl` with the file format (`backup/`) |
| `:core:database` | `prana.kmp.library` | SQLDelight schema (`*.sq`), platform drivers |
| `:core:common` | `prana.kmp.library` | `Outcome`/`AppError`, `DispatcherProvider`, `AppLogger`, `WhilePageIsOpen` and `whilePageIsOpen` (how ViewModels share their state), `retryLater` (starts a failed flow again) |
| `:core:designsystem` | `prana.kmp.feature` | `PranaTheme`, colors, formatting (`formatCount`, `formatDays`, `formatDay`, `formatTime`, `formatClock`), `PranaIcons` (the icons on controls, drawn as vectors), `PageIcons` (the colourful icons for pages), `BackButton`, `ConfirmDialog`, `PageScaffold`, `SwitchRow`, `StatRow`, `NumberField`, `OrderList` (a short list to put in order by dragging or with arrows), `SectionHeader`, `Hint` and `SmallHint`, `MessageEffect` (a message in the snackbar), and the phone's controls that features share (`device/`: `Haptics`, `AppTapFeedback`, `KeepScreenOn`, `rememberShareText`, `rememberReduceMotion`), and `navigateOnce` and `popBackStackSafely` (`navigation/`) |
| `:feature:crash` | `prana.kmp.feature` | Crash reports: `CrashReports` records the last crash on the phone, `CrashReportQuestion` asks once whether to send it, `CrashReportScreen` shows it, `SendReport` (`expect`/`actual`) opens the email app or the share menu; `crashSection` and `crashModule`. Its Android manifest has the `FileProvider` |
| `:feature:widget` | `prana.kmp.feature` | The Android home screen widget: `ShortcutsWidget` with its layouts, texts and manifest entries; `widgetGrid`, which divides its buttons over rows for its size; `WidgetSettingsActivity`, where its buttons are chosen and put in order, and `WidgetChoices`, which keeps them; `AndroidWidgetButtonsRepository`, which puts them in backups; `WidgetHomeShortcuts`, the widget's copy of Home's shortcuts; `HomeShortcutsSource`, which `:androidApp` binds to give that page Home's shortcuts; `IncomingShortcuts` (what a button asks for) and `widgetModule` |
| `:core:testing` | `prana.kmp.library` | `FakeCountsRepository`, `FakeSettingsRepository`, `FakeGroupsRepository`, `FakeVowsRepository` and others |
| `build-logic` | — | Convention plugins: `prana.kmp.library`, `prana.kmp.feature`, `prana.kmp.app`, `prana.android.application`, `prana.quality` |

## Layers at a glance

For readers coming from a layered backend (ui / bl / sa / core / common / config / tests):

| Backend layer | Where it lives here |
| --- | --- |
| ui | `:feature:counter`, `:feature:reminder`, `:feature:settings`, `:feature:backup`, `:feature:breath`, `:feature:sankalpa`, `:feature:lotus`, `:feature:silence`, `:feature:crash`, `:feature:widget`, `:feature:shortcuts` (screens and ViewModels), Home in `:composeApp` |
| bl (business logic) | `:core:domain` (use cases, repository interfaces) |
| sa (data access) | `:core:data` (repository implementations) and `:core:database` (SQLDelight) |
| core (entities) | `:core:model` |
| common | `:core:common`, `:core:designsystem` |
| config | `di/` packages (Koin), `:composeApp`, `:androidApp`, `build-logic`, `config/detekt` |
| tests | `src/androidHostTest` next to the code in each module; shared fakes in `:core:testing` |

Each module has `commonMain` (shared by Android and iOS), plus small `androidMain`
and `iosMain` folders for the `expect`/`actual` platform code.

## Counter feature packages

Everything is under `com.shivavashi.prana.feature.counter`:

| Package | Contents |
| --- | --- |
| `list` | Master page and group page: `CountListScreen`, `GroupScreen`, `CountRow`, `ListControls`, `ListDialogs`, `CountListViewModel` and `GroupViewModel` (what is on screen, one for each page), `PageChanges` (what both do: dialogs, changes, undo, errors) with `CountActions` and `GroupActions` (what is saved), `CountListContract`, `GroupContract` |
| `detail` | One count: `CounterScreen`, `CounterLayouts`, `EyesClosedCounter`, `CountingPulses`, `CounterViewModel` (counting, the count's settings, and which dialog is open) with `CounterContract`, `CountGroupsViewModel` (saves the count's groups) with `CountGroupsContract` |
| `groups` | Group widgets and dialogs (`GroupsUi`, `GroupDialogs`), `IncomingGroupLinks` |
| `insights` | `GroupInsightsScreen`, `GroupInsightsViewModel`, `CountInsightsScreen`, `CountInsightsViewModel`, `dayRange` (the days both draw) |
| `common` | Shared within the feature: count dialogs, `SettingsDialogs`, `Format`, `Feedback` (what mutes the app-wide feedback on the counter), `UiError`, `TestTags` |
| `navigation` | `CounterNavigation`: routes and `counterSection` |
| `di` | `counterModule` |

## Counter feature components (C4 level 3)

```mermaid
C4Component
    title Component Diagram - :feature:counter

    Container_Boundary(f, ":feature:counter") {
        Component(nav, "CounterNavigation", "NavGraphBuilder", "Routes: CountList, Counter, Group, GroupInsights, CountInsights")
        Component(listVm, "CountListViewModel", "ViewModel", "The list; group links, sort order")
        Component(groupVm, "GroupViewModel", "ViewModel", "One group's page")
        Component(changes, "PageChanges", "class", "Dialogs, changes, undo and errors of both pages")
        Component(actions, "CountActions, GroupActions", "class", "What both pages save")
        Component(counterVm, "CounterViewModel", "ViewModel", "One count; tap, edit, settings")
        Component(countGroupsVm, "CountGroupsViewModel", "ViewModel", "The groups of that count")
        Component(insVm, "Insights ViewModels", "ViewModel", "Daily totals chart, count streaks")
        Component(links, "IncomingGroupLinks", "Koin single", "Holds a link the app was opened with")
    }
    Component(uc, "Use cases", ":core:domain")

    Rel(nav, listVm, "koinViewModel()")
    Rel(nav, groupVm, "koinViewModel(groupId)")
    Rel(nav, counterVm, "koinViewModel(countId)")
    Rel(nav, countGroupsVm, "koinViewModel(countId)")
    Rel(nav, insVm, "koinViewModel(groupId)")
    Rel(links, listVm, "OpenGroupLink intent")
    Rel(listVm, changes, "PageIntent")
    Rel(groupVm, changes, "PageIntent")
    Rel(changes, actions, "CountChange, GroupChange")
    Rel(listVm, uc, "Observes")
    Rel(groupVm, uc, "Observes")
    Rel(actions, uc, "Calls")
    Rel(counterVm, uc, "Calls")
    Rel(countGroupsVm, uc, "Calls")
    Rel(insVm, uc, "Calls")
```
