---
title: Architecture
last_updated: 2026-12-29
---

# Architecture

[Docs](../README.md) › Architecture

How Prana is built, and why. What happens at runtime is in [how it works](how-it-works.md).

## Introduction

Prana is a devotional app for counting japa (mantra repetitions). It is fully offline: no
internet permission, no accounts and no analytics. It is Android-first, built on Kotlin
Multiplatform (KMP) with Compose Multiplatform, and the same shared code runs on iPhone.

### Main features (v1.1.0)

- **Japa:** named counts with an optional goal, three counter layouts, malas of 108, eyes-closed counting.
- **Groups:** a shared target over several counts, an optional date with a daily pace, and links that share a group's definition.
- **Insights:** daily totals per group, per count and for all japa, with streaks and averages. Deleted counts stay in them and can
  be restored.
- **Sankalpa:** a vow of up to 10 actions, daily, weekly, monthly or once by a date, or a number to reach by a date.
- **Lotus:** a pond that grows with all japa.
- **Breathe and Silence:** a breathing and Om timer, and a timed sitting with a bell, thoughts and a graph.
- **Reminders:** up to 8, for japa or a sankalpa. None by default.
- **Shortcuts and widget:** up to 5 shortcuts on Home, and an Android home screen widget.
- **Backup:** everything but the reminders, in a file the user chooses.
- **Clean up data:** erases the parts the user ticks.
- **Languages:** English, Hindi and Telugu.

A scripture reader and a regional calendar (panchang) are planned, each as its own `:feature:*` module.

### Quality goals

| Priority | Goal | Meaning for Prana |
| --- | --- | --- |
| 1 | Privacy | Nothing leaves the device. No network permission at all. |
| 2 | Reliability | A tap is never lost. Writes are transactional; errors are shown, not swallowed. |
| 3 | Maintainability | New features copy the counter's module pattern without touching others. |
| 4 | Portability | Logic and UI are shared, so iOS needs only a thin shell. |
| 5 | Responsiveness | Counting feels instant; database work runs off the main thread. |

### Stakeholders

| Who | Concern |
| --- | --- |
| Users (practitioners) | Simple, fast counting that never loses data |
| Maintainer | Clear module boundaries, fast CI, one-command setup |
| Shiva Vashi (publisher) | Signed releases on Google Play, once the listing is live |

## Constraints

### Technical

| Constraint | Detail |
| --- | --- |
| Language | Kotlin 2.5.0, JVM target 17 |
| UI | Compose Multiplatform 1.13.0, Material 3 |
| Android | compileSdk 37.2, targetSdk 37, minSdk 31, AGP 9.5.3 (Gradle 9.9) |
| iOS | Built on a Mac with Xcode; signed with a free Apple ID (7-day profile) |
| Storage | SQLite through SQLDelight 2.4.1; one local file, `prana.db` |
| Network | None |
| Versions | All in `gradle/libs.versions.toml` |

### Organizational

- One maintainer. Work reaches `main` through pull requests that pass the [required checks](releasing.md#cicd); no approval is needed.
- Releases are started by hand from GitHub Actions ([ADR-007](#adr-007-release-the-android-app-on-google-play-only)).
- Secrets (keystore, `secrets.json`, `Signing.local.xcconfig`) are gitignored.

### Conventions

- Every module applies one `prana.*` convention plugin from `build-logic`. Package root: `com.shivavashi.prana`.
- Style: ktlint and Detekt (`config/detekt/detekt.yml`).
- [Conventional Commits](https://www.conventionalcommits.org/), [Keep a Changelog](https://keepachangelog.com/) and SemVer.

## Context

### System context (C4 level 1)

```mermaid
C4Context
    title System Context - Prana

    Person(user, "Practitioner", "Counts japa, sets goals and groups")
    Person(friend, "Friend", "Receives a shared group link")

    System(prana, "Prana app", "Offline japa counter on Android and iOS")

    System_Ext(os, "Phone OS", "Share sheet, haptics, sound, reminder alarm and notification, email and store intents")
    System_Ext(pages, "GitHub Pages", "Privacy policy and g.html link hand-off page")
    System_Ext(play, "Google Play", "Offers the Android app, once the listing is live")

    Rel(user, prana, "Counts, edits, shares")
    Rel(prana, os, "Shares links, plays click, vibrates, reminds")
    Rel(friend, pages, "Opens group link")
    Rel(pages, prana, "Hands off prana://group?...")
    Rel(user, play, "Gets the app")
```

### External interfaces

| Interface | Direction | Format |
| --- | --- | --- |
| Group link | in / out | `prana://group?…`, or `https://shiva-vashi.github.io/Prana-App/g.html?…` with the same query; see [group share links](data-models.md#group-share-links) |
| Privacy policy | out (link) | `docs/privacy-policy.md` served by GitHub Pages |
| Reminders | out | OS notification; generic text, never a count's name |
| Feedback, updates, sharing the app | out | Email draft, download page and share sheet |
| Backup file | in / out | JSON file the user chooses; see [backup file](data-models.md#backup-file) |
| Crash report | out | Email draft or share menu, only when the user sends it |
| Widget (Android) | in | Buttons on the phone's home screen that open a page |

Group links never carry counts or progress. Those leave the app only in a backup file the user saves.

## Solution strategy

| Quality goal | Approach |
| --- | --- |
| Privacy | Local SQLite; no network library; no analytics; crash reports stay on the phone unless the user sends them |
| Reliability | Repository writes run in transactions and return `Outcome`; failures become a visible message |
| Maintainability | Layered modules (model → domain → data → feature → app) with Koin DI and Gradle convention plugins |
| Portability | KMP `commonMain` for logic and UI; `expect`/`actual` only for platform APIs |
| Responsiveness | Reactive SQLDelight `Flow`s on an IO dispatcher; each screen renders a single `StateFlow` |

Screens follow MVI: a State, Intents, a ViewModel with `onIntent`, and a stateless composable. Navigation
Compose gives type-safe `@Serializable` routes. The [decision records](#decisions) have the reasoning.

## Building blocks

### Containers (C4 level 2)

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

### Module graph

```mermaid
flowchart TD
    android[":androidApp"] --> app[":composeApp"]
    android --> features
    app --> features[":feature:*"]
    app --> data[":core:data"]
    app --> database[":core:database"]
    features --> domain[":core:domain"]
    features --> designsystem[":core:designsystem"]
    data --> domain
    data --> database
    database --> common
    domain --> model[":core:model"]
    domain --> common[":core:common"]
    testing[":core:testing"] -. fakes .-> domain
```

`:feature:crash` is the exception: it needs `:core:common`, `:core:domain` and `:core:designsystem`.

- Features depend on `:core:domain` interfaces, never on `:core:data`. Only the app module sees the
  implementations and wires them through Koin.
- Features never depend on each other. Where one leads to another, or shows a piece of it, `AppNavHost` passes it in.

### Modules

| Module | Responsibility |
| --- | --- |
| `:androidApp` | Android shell: activity, application, manifest, signing; the alarms, receivers and notifications of reminders and of the silence bell |
| `:composeApp` | Shared app: iOS entry point, `AppNavHost`, Koin graph (`appModules`) and the Home page |
| `:feature:counter` | Count list, counter, groups, insights, and the fields of the app-wide settings |
| `:feature:reminder` | Reminders page, the `ReminderController` interface and its iOS implementation |
| `:feature:settings` | More, Settings, About, Privacy and Licences; `PlatformActions` |
| `:feature:backup` | Back up and restore page and file picker, and the Clean up data page. The file format is in `:core:data` |
| `:feature:breath` | Breath and Om timer |
| `:feature:sankalpa` | Vows |
| `:feature:silence` | Timed silence, its form and insights; `SilenceKeeper` and the `SilenceAlarm` interface |
| `:feature:lotus` | The lotus pond and its summary, drawn on a Canvas |
| `:feature:shortcuts` | Home's shortcuts and the page to choose them. Each feature offers its own through a `ShortcutSource` |
| `:feature:crash` | Keeps the last crash report on the phone; the user can read, send or delete it |
| `:feature:widget` | The Android home screen widget and the page to choose its buttons |
| `:core:model` | Pure data classes and functions |
| `:core:domain` | Repository interfaces and use cases |
| `:core:data` | Repository implementations and the backup format |
| `:core:database` | SQLDelight schema (`*.sq`), migrations, platform drivers |
| `:core:common` | `Outcome`/`AppError`, dispatchers, logging, flow helpers |
| `:core:designsystem` | Theme, icons, formatting, shared UI pieces and phone controls |
| `:core:testing` | Fakes of the repositories and other test helpers |
| `build-logic` | Convention plugins `prana.*` |

Each shared module has `commonMain`, and small `androidMain` and `iosMain` folders where it needs platform
code. Tests are in `src/androidHostTest` next to the code.

The pond's pictures were made with Gemini's image generator and `feature/lotus/tools/pond_litter.py`.
`pond_bottom_original.jpeg` next to it is the original of the pond's bottom; it is not in the app.

### Counter feature components (C4 level 3)

```mermaid
C4Component
    title Component Diagram - :feature:counter

    Container_Boundary(f, ":feature:counter") {
        Component(nav, "CounterNavigation", "NavGraphBuilder", "Routes: CountList, Counter, Group, GroupInsights, CountInsights, AllInsights, DeletedCounts")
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

## Cross-cutting concepts

### Error handling

- `AppError` is the only error type that crosses layers. Repository writes return `Outcome<T>` and never throw across a boundary.
- Every repository uses the database through `StorageAccess` in `:core:data`:
  - `catching` runs a write on the IO dispatcher, logs an exception and maps it to `AppError.Storage`. Writes take turns, and
    one that was asked for is finished even if its page is closed.
  - `observeList`, `observeOne` and `guarded` turn queries into flows. A failed read is logged and tried again after 1 to 30
    seconds. Nothing is emitted meanwhile, because an empty list would look like lost data.
  - `observeAll` follows several tables and reads them again together. The read runs in one transaction, as `readVows` does,
    so a change to more than one of them is never seen half made.
- Because such a flow can make `first()` wait, a save that depends on one needs a time limit.
- Settings are changed with a function, `update { it.copy(sound = false) }`, so quick changes can't undo each other.
- A saved enum name that this version doesn't know (`enumOrNull`) becomes a usual one, not a crash.
- `runAsync` runs the work of a broadcast, logs a failure and finishes the broadcast after 8 seconds at most.
- ViewModels keep a failure in their state, and pages show it with `MessageEffect`: "Couldn't save — please try again."

### Dependency injection

Each module exposes a Koin module; `composeApp/.../di/AppModules.kt` lists them. Android starts Koin in
`PranaApplication`, iOS in `MainViewController`. `AppModulesTest` verifies that the graph resolves.

### Presentation pattern

- Each screen has an immutable `State`, a sealed `Intent` if the user can change something, a ViewModel with
  `StateFlow<State>` and `onIntent(intent)`, and a stateless composable.
- A `when` over intents, dialogs or menu actions has no `else`, so the compiler points out one that nothing handles.
- A ViewModel has one job and at most 8 constructor parameters (Detekt checks). A page that does more has two, which its host
  composable connects: the counter (`CounterViewModel`, `CountGroupsViewModel`) and silence (`SilenceViewModel`, `SilenceFormViewModel`).
- State is shared only while the page is open, and 5 seconds longer:
  - `combine(stored, local) { … }.stateIn(viewModelScope, WhilePageIsOpen, …)` is the usual way. What isn't stored, such as an
    open dialog, is in the `local` `MutableStateFlow`.
  - `_state.whilePageIsOpen(viewModelScope, updates)` is for a next state that depends on the last one.
- `state.value` is only current while something collects it. Work that must go on without a page runs in a
  `LaunchedEffect` of `App`, as `SilenceKeeper` does.
- What the user typed survives the system closing the app: `SavedStateHandle` in a ViewModel, `rememberSaveable` in a dialog.
- Open pages with `navigateOnce`, so a double tap doesn't open one twice.
- Number fields clean their text with `typedDigits` or `typedDecimal`, which also read Hindi and other digits.

### Concurrency and time

`DispatcherProvider`, `Clock` and `TimeZoneProvider` are injected, so tests choose the dispatcher, the moment and the place.

### Platform-specific code

`expect`/`actual` files are named `*.android.kt` and `*.ios.kt`: click sound, haptics, screen and sharing controls and the
notification permission in `:core:designsystem`, the rest in the feature that needs them. Where the platforms differ:

| Concern | Android | iOS |
| --- | --- | --- |
| Reminders | `AndroidReminderController` in `:androidApp` (`AlarmManager`) | `IosReminderController` (`UNUserNotificationCenter`, 64 requests at most) |
| Recording a crash | `UncaughtExceptionHandler` | `setUnhandledExceptionHook`, Kotlin code only |
| Widget | `:feature:widget` | None |

### Logging

`AppLogger` only prints. Log the exception alone, never titles, notes or other user content. There is no analytics or
crash vendor; see [reporting a crash](how-it-works.md#reporting-a-crash).

### Security and privacy

- No internet permission; no accounts; data stays on the phone.
- Android permissions: `VIBRATE`; `POST_NOTIFICATIONS`, asked for only when a reminder is turned on or a silence started;
  `RECEIVE_BOOT_COMPLETED`, to set alarms again after a restart; and `SCHEDULE_EXACT_ALARM`, which the user can allow in settings.
- The receivers are not exported and their pending intents are immutable.
- Group links and backup files are untrusted input. A link's group is added only after the user agrees.
- The `FileProvider` is not exported and serves only the `crash` cache folder.
- Reminders and the bell can show on the lock screen, so their text is generic.
- Release builds are minified with R8. Signing material is gitignored; gitleaks scans every PR.

Build and app settings: [configuration reference](releasing.md).

## Decisions

### ADR-001: Kotlin Multiplatform with Compose Multiplatform

- **Status:** Accepted
- **Context:** The app is Android-first, but iOS and desktop should be possible without a rewrite.
- **Decision:** Write logic and UI in KMP `commonMain` with Compose Multiplatform.
- **Consequences:** iOS needed only a Swift shell and a few `actual`s.

### ADR-002: Fully offline, no network permission

- **Status:** Accepted
- **Context:** Devotional practice is personal; users should not have to trust a server.
- **Decision:** Store everything locally. Ship no analytics or crash vendor.
- **Consequences:** No sync; moving to another phone takes a backup file. We hear of a crash only if the user sends its report.

### ADR-003: SQLDelight for storage

- **Status:** Accepted
- **Context:** Need typed queries, transactions and reactive reads on both platforms.
- **Decision:** SQLDelight 2 with Android and native drivers.
- **Consequences:** Every schema change ships as a numbered migration (`1.sqm`–`25.sqm` so far).

### ADR-004: Layered modules with convention plugins

- **Status:** Accepted
- **Context:** New features should not tangle with the counter.
- **Decision:** Split into `:core:*` and `:feature:*` modules. Features depend only on domain interfaces. Shared Gradle setup lives in `build-logic`.
- **Consequences:** More modules, but a new feature copies `:feature:counter`'s shape.

### ADR-005: Outcome instead of exceptions across layers

- **Status:** Accepted
- **Context:** Silent failures would lose taps.
- **Decision:** Repositories return `Outcome`; ViewModels always surface failures.
- **Consequences:** Slightly more boilerplate at call sites.

### ADR-006: Groups count each member's full total

- **Status:** Accepted (supersedes an earlier baseline design)
- **Context:** The first design counted only japa done after a count joined a group.
- **Decision:** A group counts each member's whole total.
- **Consequences:** Adding a count to a group immediately raises the group's progress.

### ADR-007: Release the Android app on Google Play only

- **Status:** Accepted, not live yet
- **Decision:** Google Play is the only place to get the Android app. GitHub has the source code ([code release](releasing.md#code-release)).
- **Consequences:** The app already links to its Play page, so it must not be released to users before the listing is live. What still has to switch is in [pending items](pending-items.md).

## Quality scenarios

| Attribute | Scenario | Expected response |
| --- | --- | --- |
| Reliability | Storage write fails during a tap | Snackbar error; count is unchanged; no crash |
| Reliability | User deletes a count, then taps Undo | Count, memberships and daily history return |
| Security | App is inspected for network use | No internet permission in the manifest |
| Maintainability | Developer adds `:feature:reader` | No changes inside `:feature:counter` |
| Performance | Rapid tapping | Each tap is one transactional write, off the main thread |

## Risks and technical debt

### Risks

| Risk | Impact | Mitigation |
| --- | --- | --- |
| No sync; backup is manual | Losing the phone loses what changed since the last backup | More → Back up and restore |
| Schema change without migration | An update crashes or wipes data | A numbered `.sqm` migration for every change; `PranaDatabaseSchemaTest` checks the schema |
| Lost upload keystore | No updates that install over the old app | Keep an offline backup of the keystore and passwords |
| iOS free provisioning | App stops opening after 7 days | Re-run from Xcode; a paid account for wider use |
| Detekt is an alpha version, because its stable one doesn't fit the next Gradle versions | An upgrade can break its checks, not the app | Pinned in the catalog; upgrade deliberately |

### Technical debt

- Native crashes and freezes are never reported.
- iOS has no automated tests. CI only builds it.
- `androidApp/src/main/baseline-prof.txt` is written by hand, so a renamed class drops out of it without a warning. Generating
  it needs two new packages ([pending items](pending-items.md)).

### Known issues

- **iOS status bar ignores the in-app theme:** its icons follow the phone's light/dark setting, because `App`'s
  `onDarkThemeChange` isn't used on iOS yet.
- **Screenshots differ slightly by OS:** see [screenshot baselines](testing.md#screenshot-baselines).

## Glossary

| Term | Meaning |
| --- | --- |
| Japa | Repetition of a mantra, usually counted |
| Mala | 108 japa, one round of a string of beads |
| Count | One named japa tally (`Count`) |
| Done | How many japa a count has so far |
| Goal | Optional target for one count; reaching it and leaving the counter locks the count |
| Completed (count) | Locked count: no more counting, correcting or resetting. It can still be renamed. A higher goal, no goal, or a reset of its group unlocks it |
| Group | Shared target across several counts (`CountGroup`), optionally by a date |
| Target date | Date a group aims to finish by |
| Days left | Days from today to the target date; negative once passed |
| Daily pace | Japa per day needed to finish on time, counting today |
| Ended (group) | Not complete and past its target date |
| Big Plus / Big Minus / Classic | Counter layouts: large add button, countdown from goal, or compact |
| Insights | Charts and figures on daily totals, for a group, for one count or for all japa |
| Deleted count | A count out of the list that can still be restored (`DeletedCount`) |
| Streak | Local days in a row with a net total above 0; the current one still stands while today has nothing yet |
| Sankalpa (vow) | Up to 10 actions that the user ticks every day, on chosen weekdays, every month or once by a date, or a number to reach by a date (`Vow`, `VowRhythm`) |
| Turn | The day or days in which a vow asks for its actions once: a day, a month, or all days up to its date (`VowTurn`) |
| Lotus pond | Flowers that grow with all japa: one red flower for each mala, and 100 of a colour become one of the next |
| Silence | A timed sitting with a bell at its end (`SilenceSession`) |
| Shortcut | A small button at the top of Home that opens a page, a count, a group or a sankalpa |
| Section | A part of the app with its own tile on Home, such as Japa or Breathe |
| Group link | `prana://group?…` or the `g.html` web link that shares a group's definition |
| KMP / CMP | Kotlin Multiplatform / Compose Multiplatform |
| MVI | Model-View-Intent: a State and Intents per screen |
| AAB | Android App Bundle, the Play upload format |
