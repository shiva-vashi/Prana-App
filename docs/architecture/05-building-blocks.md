---
title: 5. Building blocks
last_updated: 2026-12-05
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
    app[":composeApp"] --> counter[":feature:counter"]
    app --> data[":core:data"]
    app --> database[":core:database"]
    app --> analytics[":core:analytics"]
    counter --> domain[":core:domain"]
    counter --> designsystem[":core:designsystem"]
    data --> domain
    data --> database
    domain --> model[":core:model"]
    domain --> common[":core:common"]
    analytics --> common
    testing[":core:testing"] -. fakes .-> domain
```

Features depend on `:core:domain` interfaces, never on `:core:data`. Only the app
module sees the implementations and wires them through Koin.

## Modules

| Module | Plugin | Responsibility |
| --- | --- | --- |
| `:composeApp` | `prana.android.application` | Android/iOS entry points, `AppNavHost`, Koin graph (`appModules`), More / About / Privacy / Licences screens |
| `:feature:counter` | `prana.kmp.feature` | Count list, counter, group page, group insights; ViewModels, dialogs, share and feedback |
| `:core:model` | `prana.kmp.library` | Pure data: `JapaCount`, `JapaGroup`, `GroupProgress`, `CounterSettings`, `GroupShare` |
| `:core:domain` | `prana.kmp.library` | Repository interfaces and use cases |
| `:core:data` | `prana.kmp.library` | `CountsRepositoryImpl`, `GroupsRepositoryImpl` |
| `:core:database` | `prana.kmp.library` | SQLDelight schema (`*.sq`), platform drivers |
| `:core:common` | `prana.kmp.library` | `Outcome`/`AppError`, `DispatcherProvider`, `AppLogger` |
| `:core:designsystem` | `prana.kmp.library` | `PranaTheme`, colors, iOS share sheet |
| `:core:analytics` | `prana.kmp.library` | `AnalyticsTracker`, `CrashReporter` (no-op today) |
| `:core:testing` | `prana.kmp.library` | `FakeCountsRepository`, `FakeGroupsRepository` |
| `build-logic` | — | Convention plugins: `prana.kmp.library`, `prana.kmp.feature`, `prana.android.application`, `prana.quality` |

## Counter feature components (C4 level 3)

```mermaid
C4Component
    title Component Diagram - :feature:counter

    Container_Boundary(f, ":feature:counter") {
        Component(nav, "CounterNavigation", "NavGraphBuilder", "Routes: CountList, Counter, Group, GroupInsights")
        Component(listVm, "CountListViewModel", "ViewModel", "List and group page state; dialogs; undo")
        Component(counterVm, "CounterViewModel", "ViewModel", "One count; tap, edit, settings")
        Component(insVm, "GroupInsightsViewModel", "ViewModel", "Daily totals chart")
        Component(links, "IncomingGroupLinks", "object", "Holds a link the app was opened with")
    }
    Component(uc, "Use cases", ":core:domain")

    Rel(nav, listVm, "koinViewModel()")
    Rel(nav, counterVm, "koinViewModel()")
    Rel(nav, insVm, "koinViewModel(groupId)")
    Rel(links, listVm, "ImportGroup intent")
    Rel(listVm, uc, "Calls")
    Rel(counterVm, uc, "Calls")
    Rel(insVm, uc, "Calls")
```
