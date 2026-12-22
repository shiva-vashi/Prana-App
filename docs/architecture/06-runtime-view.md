---
title: 6. Runtime view
last_updated: 2026-12-21
---

# 6. Runtime view

[Docs](../README.md) › Architecture › Runtime view

## Tap to count

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as CounterScreen
    participant VM as CounterViewModel
    participant UC as AdjustCountUseCase
    participant Repo as CountsRepositoryImpl
    participant DB as SQLite

    User->>UI: Tap (or volume key, if enabled)
    UI->>UI: Click sound / haptic (if enabled)
    UI->>VM: onIntent(Increment)
    VM->>UC: invoke(id, +1)
    UC->>Repo: adjust(id, 1)
    Repo->>DB: BEGIN; adjust (only if not completed); add delta to today's daily row; COMMIT
    DB-->>Repo: Query change notifies Flow
    Repo-->>VM: Outcome.Success
    DB-->>VM: observeCount emits new Count
    VM-->>UI: new CounterState
    Note over Repo,DB: Exceptions become Outcome.Failure(AppError.Storage)
```

## Write and error handling

```mermaid
flowchart TD
    A([User intent]) --> B[ViewModel runWrite]
    B --> C[Use case]
    C --> D[Repository storageCatching on IO dispatcher]
    D --> E{Exception?}
    E -- No --> F[Outcome.Success]
    E -- Yes --> G[Outcome.Failure AppError.Storage]
    F --> H([Flow re-emits; UI updates])
    G --> I[toUiError → state.error]
    I --> J([Snackbar: Couldn't save — please try again.])
```

## Completing counts

A count with a goal locks once `done >= goal` **and** the user returns to the list.
`CountListScreen` sends `CountListIntent.Shown`, which runs
`CompleteReachedCountsUseCase`. Locked counts reject `adjust` and `setDone` at the
SQL level (`WHERE completedAt IS NULL`).

## Daily reminder (Android)

```mermaid
flowchart TD
    A([Switch turned on]) --> B{Notifications allowed?}
    B -- No --> C[Ask for the permission]
    C --> D{Allowed now?}
    D -- No --> E([Stays off; the page says how to allow it])
    B -- Yes --> F[Save it, then schedule]
    D -- Yes --> F
    F --> G[One inexact alarm at nextReminder]
    G --> H[ReminderReceiver: set the next alarm]
    H --> I([Show the notification, if allowed])
    J([Restart, app update, clock or zone change, app opened]) --> K{Saved as on?}
    K -- Yes --> G
    K -- No --> L([Cancel any alarm])
```

`nextReminder(now, time, zone)` is a pure function: the first moment after `now`
at that local time. A time skipped when clocks go forward moves later by the gap;
a time that comes twice when they go back counts only once. Android may delay the
alarm by up to an hour to save battery, and a reminder missed while the phone is off isn't made up.
On iOS one repeating notification needs none of this.

## Importing a shared group

```mermaid
flowchart TD
    A([Link tapped or pasted]) --> B{Opened app via link?}
    B -- Yes --> C[Platform shell calls IncomingGroupLinks.offer]
    C --> C2[AppNavHost opens the Japa list]
    C2 --> D[CountListHost consumes it]
    B -- Pasted in New group dialog --> E[Dialog reads text]
    D --> F[ImportGroup intent → ImportGroupUseCase]
    E --> F
    F --> G{GroupShare.parse valid? name + target > 0}
    G -- No --> H([Notice: That link isn't a Prana group])
    G -- Yes --> K{Group with same name exists?}
    K -- Yes --> L([Notice: Group already exists])
    K -- No --> I[Create group with no counts]
    I --> J([Notice: Added group])
```

## Group progress

`ObserveGroupProgressUseCase` combines groups, memberships and counts into
`GroupProgress`. A group's `done` is the sum of its counts' totals; `daysLeft` and
`dailyPace` come from the target date and today. Groups that are complete or past
their date move to the Completed section.
